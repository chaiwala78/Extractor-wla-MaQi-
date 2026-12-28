package com.example.data.downloader

import android.content.Context
import android.os.StatFs
import android.util.Log
import com.example.data.extractor.DirectStreamResolver
import com.example.data.extractor.ExtractResult
import com.example.data.extractor.ExtractedSubtitleTrack
import com.example.data.extractor.CoreOmegaExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Result of an offline episode or movie download (supports both HLS .m3u8 and Direct .mp4).
 */
data class HlsDownloadResult(
    val localM3u8Path: String,
    val localDirPath: String,
    val totalBytes: Long,
    val totalSegments: Int,
    val quality: String,
    val language: String
)

class StorageFullException(message: String) : IOException(message)
class StreamExtractionException(message: String) : IOException(message)
class DownloadPausedException : Exception("Download paused by user")

/**
 * Universal Offline Downloader supporting:
 * - Direct MP4 streams (Way2Movies Server 31, 33, 39, 42) with HTTP Range byte-offset pause & resume
 * - Multi-track HLS (.m3u8) streams (JustAnime, Ravok, Filmsnaps HLS) with per-segment progress.json resume
 * - Offline sidecar subtitles (.vtt / .srt) downloaded into the local folder and indexed via subtitles.json
 * - Request metadata persistence (request_meta.json) so paused downloads resume cleanly across app restarts
 */
class HlsDownloader(private val context: Context) {

    companion object {
        private const val TAG = "DownloadDebug"
        private const val MIN_STORAGE_RESERVE_BYTES = 50L * 1024L * 1024L // 50 MB
        private const val MAX_SEGMENT_RETRIES = 5
        private const val MAX_DIRECT_RECONNECTS = 5
        private const val MAX_FALLBACK_ALTERNATES = 2
        const val DEFAULT_HLS_PARALLEL_WORKERS = 4 // Prevents CDN 429/503 throttling & socket resets
        private const val HLS_PARALLEL_WORKERS = DEFAULT_HLS_PARALLEL_WORKERS
        private const val PROGRESS_FILE_NAME = "progress.json"
        private const val META_FILE_NAME = "request_meta.json"
        private const val SUBTITLES_FILE_NAME = "subtitles.json"

        /** Global download speed limit in bytes/sec (0 = unlimited). */
        @Volatile
        var speedLimitBytesPerSec: Long = 0L
    }

    private val httpClient = OkHttpClient.Builder()
        .dns(com.example.data.api.ResilientDns)
        .connectionPool(okhttp3.ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /**
     * Downloads a movie or episode according to user-selected quality and language.
     * Automatically detects whether the stream is a Direct MP4 or an HLS (.m3u8) playlist.
     */
    suspend fun downloadEpisode(
        pageUrl: String,
        animeTitle: String,
        seasonNumber: Int,
        episodeNumber: Int,
        targetQuality: String = "720p",
        targetLanguage: String = "Default",
        directStreamUrl: String = "",
        headersJson: String = "",
        subtitlesJson: String = "",
        animeId: Int = 0,
        parallelWorkers: Int = DEFAULT_HLS_PARALLEL_WORKERS,
        isPauseRequested: () -> Boolean = { false },
        onStreamSwitched: (newUrl: String, newHeadersJson: String, newSubtitlesJson: String) -> Unit = { _, _, _ -> },
        onProgress: suspend (downloadedSegments: Int, totalSegments: Int, downloadedBytes: Long, totalBytes: Long, speedFormatted: String) -> Unit
    ): HlsDownloadResult = withContext(Dispatchers.IO) {
        Log.d(TAG, "Starting offline download for $animeTitle - S${seasonNumber}E${episodeNumber} [$targetQuality, $targetLanguage]")

        val normalizedQuality = targetQuality.ifBlank { "720p" }
        val dirName = DownloadManager.buildDownloadDirName(animeId, animeTitle, seasonNumber, episodeNumber, normalizedQuality, targetLanguage)
        val downloadDir = DownloadStorage.resolveDownloadDir(context, dirName).apply { mkdirs() }
        val metaFile = File(downloadDir, META_FILE_NAME)

        // 1. Save or restore request metadata for rock-solid resume after app kills
        var resolvedDirectUrl = directStreamUrl
        var resolvedHeaders = parseHeadersJson(headersJson)
        var resolvedSubtitles = parseSubtitlesJson(subtitlesJson)
        var resolvedPageUrl = pageUrl
        var previousMetaDirectUrl = ""

        if (metaFile.exists()) {
            try {
                val metaJson = JSONObject(metaFile.readText())
                previousMetaDirectUrl = metaJson.optString("directStreamUrl", "")
                if (resolvedDirectUrl.isBlank()) {
                    if (resolvedPageUrl.isBlank()) resolvedPageUrl = metaJson.optString("pageUrl", "")
                    resolvedDirectUrl = previousMetaDirectUrl
                    if (resolvedHeaders.isEmpty()) resolvedHeaders = parseHeadersJson(metaJson.optString("headersJson", ""))
                    if (resolvedSubtitles.isEmpty()) resolvedSubtitles = parseSubtitlesJson(metaJson.optString("subtitlesJson", ""))
                }
            } catch (_: Exception) {}
        }

        // If user explicitly switched to a different server URL, drop partial files from the previous server
        if (resolvedDirectUrl.isNotBlank() &&
            previousMetaDirectUrl.isNotBlank() &&
            resolvedDirectUrl != previousMetaDirectUrl
        ) {
            Log.w(TAG, "Download URL changed from previous attempt; clearing partial files to prevent corrupt mix")
            clearPartialDownloadFiles(downloadDir)
        }

        if (resolvedDirectUrl.isNotBlank() || resolvedPageUrl.isNotBlank()) {
            saveRequestMeta(
                metaFile = metaFile,
                pageUrl = resolvedPageUrl,
                directStreamUrl = resolvedDirectUrl,
                headers = resolvedHeaders,
                subtitles = resolvedSubtitles
            )
        }

        // 2. Obtain ExtractResult (from direct URL, tmdb:// scheme, or CoreOmegaExtractor)
        val initialResult: ExtractResult = when {
            resolvedDirectUrl.isNotBlank() -> {
                ExtractResult(
                    url = resolvedDirectUrl,
                    headers = resolvedHeaders.ifEmpty { buildDefaultHeadersForUrl(resolvedDirectUrl) },
                    sourceName = "Direct",
                    subtitleTracks = resolvedSubtitles
                )
            }
            resolvedPageUrl.startsWith("tmdb://", ignoreCase = true) -> {
                resolveFromTmdbUri(resolvedPageUrl, animeTitle, seasonNumber, episodeNumber, targetQuality, targetLanguage)
                    ?: throw StreamExtractionException("Unable to extract direct stream for $animeTitle.")
            }
            resolvedPageUrl.startsWith("http://", ignoreCase = true) || resolvedPageUrl.startsWith("https://", ignoreCase = true) -> {
                val lower = resolvedPageUrl.lowercase()
                if (lower.contains(".mp4") || lower.contains(".m3u8") || lower.contains("hakunaymatata") || lower.contains("netfilm")) {
                    ExtractResult(
                        url = resolvedPageUrl,
                        headers = resolvedHeaders.ifEmpty { buildDefaultHeadersForUrl(resolvedPageUrl) },
                        sourceName = "Direct",
                        subtitleTracks = resolvedSubtitles
                    )
                } else {
                    val extractor = CoreOmegaExtractor(context)
                    extractor.extract(resolvedPageUrl)
                        ?: throw StreamExtractionException("Failed to extract stream playlist from page URL.")
                }
            }
            else -> throw StreamExtractionException("No valid stream URL available for download.")
        }

        val triedUrls = mutableSetOf<String>()
        var activeResult = initialResult
        var lastError: Exception? = null

        for (attempt in 0..MAX_FALLBACK_ALTERNATES) {
            coroutineContext.ensureActive()
            if (isPauseRequested()) {
                throw DownloadPausedException()
            }

            triedUrls.add(activeResult.url)

            // Download sidecar subtitles (.vtt / .srt) into downloadDir for offline playback
            if (activeResult.subtitleTracks.isNotEmpty()) {
                downloadOfflineSubtitles(downloadDir, activeResult.subtitleTracks, activeResult.headers)
            }

            try {
                val isHls = isStreamHls(activeResult.url, activeResult.headers)
                return@withContext if (!isHls) {
                    downloadDirectMp4WithResume(
                        streamUrl = activeResult.url,
                        headers = activeResult.headers,
                        downloadDir = downloadDir,
                        qualityTag = normalizedQuality,
                        languageTag = targetLanguage,
                        isPauseRequested = isPauseRequested,
                        onProgress = onProgress
                    )
                } else {
                    downloadHlsStream(
                        initialExtractResult = activeResult,
                        resolvedPageUrl = resolvedPageUrl,
                        metaFile = metaFile,
                        downloadDir = downloadDir,
                        normalizedQuality = normalizedQuality,
                        targetQuality = targetQuality,
                        targetLanguage = targetLanguage,
                        parallelWorkers = parallelWorkers,
                        isPauseRequested = isPauseRequested,
                        onProgress = onProgress
                    )
                }
            } catch (e: Exception) {
                if (e is DownloadPausedException || e is kotlinx.coroutines.CancellationException || e is StorageFullException) {
                    throw e
                }
                lastError = e
                val canTryAlternate = attempt < MAX_FALLBACK_ALTERNATES &&
                    resolvedPageUrl.startsWith("tmdb://", ignoreCase = true)
                if (!canTryAlternate) {
                    throw e
                }

                Log.w(TAG, "Stream failed (${e.message}), resolving fallback server ${attempt + 1}/$MAX_FALLBACK_ALTERNATES from $resolvedPageUrl")
                val fresh = resolveFromTmdbUri(
                    tmdbUri = resolvedPageUrl,
                    title = animeTitle,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    targetQuality = targetQuality,
                    targetLanguage = targetLanguage,
                    excludeUrls = triedUrls
                ) ?: throw e

                if (fresh.url.isBlank() || fresh.url in triedUrls) {
                    throw e
                }

                // Clear partial bytes before switching to a DIFFERENT file/URL so .part data never mixes
                clearPartialDownloadFiles(downloadDir)
                saveRequestMeta(metaFile, resolvedPageUrl, fresh.url, fresh.headers, fresh.subtitleTracks)
                onStreamSwitched(
                    fresh.url,
                    encodeHeadersJson(fresh.headers),
                    encodeSubtitlesJson(fresh.subtitleTracks)
                )
                Log.w(TAG, "Switched download to alternate server (${attempt + 1}/$MAX_FALLBACK_ALTERNATES): ${fresh.sourceName}")
                activeResult = fresh
            }
        }

        throw (lastError ?: StreamExtractionException("Unable to download $animeTitle after trying alternate servers."))
    }

    private suspend fun downloadHlsStream(
        initialExtractResult: ExtractResult,
        resolvedPageUrl: String,
        metaFile: File,
        downloadDir: File,
        normalizedQuality: String,
        targetQuality: String,
        targetLanguage: String,
        parallelWorkers: Int = DEFAULT_HLS_PARALLEL_WORKERS,
        isPauseRequested: () -> Boolean,
        onProgress: suspend (downloadedSegments: Int, totalSegments: Int, downloadedBytes: Long, totalBytes: Long, speedFormatted: String) -> Unit
    ): HlsDownloadResult {
        var extractResult = initialExtractResult
        Log.d(TAG, "HLS Stream playlist extracted: ${extractResult.url}")

        // 4. Parse master playlist for audio tracks & quality variants
        val masterInfo = HlsParser.parseMasterPlaylist(extractResult)

        val selectedVariant = masterInfo.videoVariants.firstOrNull {
            it.resolution.contains(targetQuality, ignoreCase = true) || "${it.height}p" == targetQuality
        } ?: masterInfo.videoVariants.firstOrNull()
        ?: throw IOException("No valid video stream variant found in playlist.")

        val selectedAudio = if (masterInfo.audioTracks.isNotEmpty()) {
            val tl = targetLanguage.trim().lowercase(Locale.US)
            fun matchesLang(track: AudioTrackInfo, query: String): Boolean {
                if (query.isBlank() || query == "default") return false
                val n = track.name.lowercase(Locale.US)
                val l = track.language?.lowercase(Locale.US).orEmpty()
                if (n == query || l == query || n.contains(query) || (l.isNotBlank() && query.contains(l))) return true
                return when {
                    query.contains("hi") -> l.startsWith("hi") || n.contains("hindi")
                    query.contains("tam") || query == "ta" -> l.startsWith("ta") || n.contains("tamil")
                    query.contains("tel") || query == "te" -> l.startsWith("te") || n.contains("telugu")
                    query.contains("mal") || query == "ml" -> l.startsWith("ml") || n.contains("malayalam")
                    query.contains("ben") || query.contains("ban") || query == "bn" -> l.startsWith("bn") || n.contains("bengali") || n.contains("bangla")
                    query.contains("eng") || query == "en" -> l.startsWith("en") || n.contains("english")
                    query.contains("jp") || query.contains("ja") -> l.startsWith("ja") || l.startsWith("jp") || n.contains("japan")
                    else -> false
                }
            }
            masterInfo.audioTracks.firstOrNull { matchesLang(it, tl) }
                ?: masterInfo.audioTracks.firstOrNull { matchesLang(it, "hindi") }
                ?: masterInfo.audioTracks.firstOrNull()
        } else {
            null
        }

        val qualityTag = if (selectedVariant.height > 0) "${selectedVariant.height}p" else normalizedQuality
        val languageTag = selectedAudio?.name ?: targetLanguage.ifBlank { "Default" }
        val progressFile = File(downloadDir, PROGRESS_FILE_NAME)

        // 5. Load or initialize progress.json for segment-level resume
        val completedSegmentNames = java.util.Collections.synchronizedSet(loadProgressJson(progressFile))
        Log.d(TAG, "Resuming HLS with ${completedSegmentNames.size} previously downloaded segments.")

        // 6. Download and parse video variant playlist
        val variantContent = fetchString(selectedVariant.uri, extractResult.headers)
        val (videoSegmentUrls, localVideoM3u8) = parseSegmentsAndBuildLocalM3u8(
            variantUrl = selectedVariant.uri,
            content = variantContent,
            filePrefix = "vid"
        )

        // 7. If separate audio playlist exists, parse it as well
        val audioDir = File(downloadDir, "audio").apply { if (selectedAudio?.uri != null) mkdirs() }
        val (audioSegmentUrls, localAudioM3u8) = if (selectedAudio?.uri != null) {
            val audioContent = fetchString(selectedAudio.uri, extractResult.headers)
            parseSegmentsAndBuildLocalM3u8(
                variantUrl = selectedAudio.uri,
                content = audioContent,
                filePrefix = "aud"
            )
        } else {
            Pair(emptyList<String>(), "")
        }

        val totalSegments = (videoSegmentUrls.size + audioSegmentUrls.size).coerceAtLeast(1)
        val completedSegmentsAtomic = java.util.concurrent.atomic.AtomicInteger(0)
        val accumulatedBytesAtomic = java.util.concurrent.atomic.AtomicLong(0L)
        val speedBytesAtomic = java.util.concurrent.atomic.AtomicLong(0L)
        val speedTimerAtomic = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis())
        val currentSpeedRef = java.util.concurrent.atomic.AtomicReference("0.0 MB/s")
        val lastProgressSaveTime = java.util.concurrent.atomic.AtomicLong(0L)
        val progressMutex = kotlinx.coroutines.sync.Mutex()
        val hlsSemaphore = kotlinx.coroutines.sync.Semaphore(parallelWorkers.coerceIn(1, HLS_PARALLEL_WORKERS))

        suspend fun downloadSegmentsParallel(
            urls: List<String>,
            targetDir: File,
            prefix: String
        ) = kotlinx.coroutines.coroutineScope {
            val deferreds = urls.mapIndexed { idx, segUrl ->
                async(Dispatchers.IO) {
                    hlsSemaphore.acquire()
                    try {
                        coroutineContext.ensureActive()
                        if (isPauseRequested()) {
                            throw DownloadPausedException()
                        }

                        val segFileName = String.format(Locale.US, "${prefix}_%04d.ts", idx)
                        val segFile = File(targetDir, segFileName)

                        if (completedSegmentNames.contains(segFileName) && segFile.exists() && segFile.length() > 0L) {
                            val totalBytesNow = accumulatedBytesAtomic.addAndGet(segFile.length())
                            val doneCount = completedSegmentsAtomic.incrementAndGet()
                            val estimatedTotalBytes = if (doneCount > 0) (totalBytesNow * totalSegments) / doneCount else 0L
                            onProgress(doneCount, totalSegments, totalBytesNow, estimatedTotalBytes, currentSpeedRef.get())
                            return@async
                        }

                        checkAvailableStorage(targetDir)

                        val size = downloadSegmentWithRetry(
                            url = segUrl,
                            destination = segFile,
                            headers = extractResult.headers,
                            retries = MAX_SEGMENT_RETRIES,
                            isPauseRequested = isPauseRequested
                        )

                        val totalBytesNow = accumulatedBytesAtomic.addAndGet(size)
                        val doneCount = completedSegmentsAtomic.incrementAndGet()
                        completedSegmentNames.add(segFileName)

                        val speedAccum = speedBytesAtomic.addAndGet(size)
                        val now = System.currentTimeMillis()
                        val prevTimer = speedTimerAtomic.get()
                        val delta = now - prevTimer
                        if (delta >= 650L && speedTimerAtomic.compareAndSet(prevTimer, now)) {
                            speedBytesAtomic.set(0L)
                            val mbPerSec = ((speedAccum * 1000.0) / delta) / (1024.0 * 1024.0)
                            currentSpeedRef.set(String.format(Locale.US, "%.1f MB/s", mbPerSec))
                        }

                        val prevSave = lastProgressSaveTime.get()
                        if (now - prevSave >= 800L && lastProgressSaveTime.compareAndSet(prevSave, now)) {
                            progressMutex.lock()
                            try {
                                saveProgressJson(progressFile, HashSet(completedSegmentNames))
                            } finally {
                                progressMutex.unlock()
                            }
                        }

                        val estimatedTotalBytes = if (doneCount > 0) (totalBytesNow * totalSegments) / doneCount else 0L
                        onProgress(doneCount, totalSegments, totalBytesNow, estimatedTotalBytes, currentSpeedRef.get())
                    } finally {
                        hlsSemaphore.release()
                    }
                }
            }
            try {
                deferreds.forEach { it.await() }
            } finally {
                saveProgressJson(progressFile, HashSet(completedSegmentNames))
            }
        }

        // 8. Download Video & Audio Segments with Resilient 4x Parallel Engine
        // Auto-refreshes expired anime HLS links once seamlessly using progress.json checkpoint!
        try {
            downloadSegmentsParallel(videoSegmentUrls, downloadDir, "vid")
            if (audioSegmentUrls.isNotEmpty()) {
                downloadSegmentsParallel(audioSegmentUrls, audioDir, "aud")
            }
        } catch (e: Exception) {
            if (e is DownloadPausedException || e is kotlinx.coroutines.CancellationException || e is StorageFullException) {
                throw e
            }
            val msgLower = e.message?.lowercase().orEmpty()
            val canRefreshHlsLink = (msgLower.contains("403") || msgLower.contains("401") || msgLower.contains("410")) &&
                resolvedPageUrl.startsWith("http", ignoreCase = true) &&
                !resolvedPageUrl.contains(".m3u8", ignoreCase = true)
            if (canRefreshHlsLink) {
                Log.w(TAG, "HLS CDN token expired mid-download (${e.message}), re-extracting fresh anime link and resuming from ${completedSegmentNames.size} segments...")
                val refreshed = CoreOmegaExtractor(context).extract(resolvedPageUrl) ?: throw e
                extractResult = refreshed
                saveRequestMeta(metaFile, resolvedPageUrl, refreshed.url, refreshed.headers, refreshed.subtitleTracks)
                val freshMaster = HlsParser.parseMasterPlaylist(refreshed)
                val freshVariant = freshMaster.videoVariants.firstOrNull {
                    it.resolution.contains(targetQuality, ignoreCase = true) || "${it.height}p" == targetQuality
                } ?: freshMaster.videoVariants.firstOrNull() ?: throw e
                val freshVariantContent = fetchString(freshVariant.uri, refreshed.headers)
                val (freshVideoUrls, _) = parseSegmentsAndBuildLocalM3u8(freshVariant.uri, freshVariantContent, "vid")
                accumulatedBytesAtomic.set(0L)
                completedSegmentsAtomic.set(0)
                downloadSegmentsParallel(freshVideoUrls, downloadDir, "vid")
            } else {
                throw e
            }
        }

        val finalAccumulatedBytes = accumulatedBytesAtomic.get()
        if (finalAccumulatedBytes < 256 * 1024L) {
            throw IOException("HLS stream returned insufficient data ($finalAccumulatedBytes bytes)")
        }

        // 10. Write local playlists
        val videoM3u8File = File(downloadDir, "video.m3u8")
        videoM3u8File.writeText(localVideoM3u8)

        val masterM3u8File = File(downloadDir, "master.m3u8")

        if (selectedAudio?.uri != null && localAudioM3u8.isNotBlank()) {
            val audioM3u8File = File(audioDir, "audio.m3u8")
            audioM3u8File.writeText(localAudioM3u8)

            val masterContent = """
                #EXTM3U
                #EXT-X-VERSION:3
                #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="${selectedAudio.name}",DEFAULT=YES,AUTOSELECT=YES,URI="audio/audio.m3u8"
                #EXT-X-STREAM-INF:BANDWIDTH=${selectedVariant.bandwidth},RESOLUTION=${selectedVariant.resolution},AUDIO="audio"
                video.m3u8
            """.trimIndent()
            masterM3u8File.writeText(masterContent)
        } else {
            val singleMaster = """
                #EXTM3U
                #EXT-X-VERSION:3
                #EXT-X-STREAM-INF:BANDWIDTH=${selectedVariant.bandwidth},RESOLUTION=${selectedVariant.resolution}
                video.m3u8
            """.trimIndent()
            masterM3u8File.writeText(singleMaster)
        }

        File(downloadDir, "index.m3u8").writeText(localVideoM3u8)

        return HlsDownloadResult(
            localM3u8Path = masterM3u8File.absolutePath,
            localDirPath = downloadDir.absolutePath,
            totalBytes = finalAccumulatedBytes,
            totalSegments = totalSegments,
            quality = qualityTag,
            language = languageTag
        )
    }

    /**
     * Downloads a direct MP4/MKV stream (Way2Movies Server 39/31/42/33, PixelDrain, Cloudflare R2, FSLv2, Pengu) with:
     * - Single-connection HTTP Range byte-offset resume (`Range: bytes=existing-`) with 512 KB buffer (compatible with all signed CDN tokens).
     * - Strict file size validation (>= 512 KB) so 0-byte or error responses are never saved as completed downloads.
     */
    private suspend fun downloadDirectMp4WithResume(
        streamUrl: String,
        headers: Map<String, String>,
        downloadDir: File,
        qualityTag: String,
        languageTag: String,
        isPauseRequested: () -> Boolean,
        onProgress: suspend (downloadedSegments: Int, totalSegments: Int, downloadedBytes: Long, totalBytes: Long, speedFormatted: String) -> Unit
    ): HlsDownloadResult {
        val ext = if (streamUrl.lowercase().contains(".mkv")) "mkv" else "mp4"
        val targetFile = File(downloadDir, "video.$ext")
        val partFile = File(downloadDir, "video.$ext.part")

        if (targetFile.exists() && targetFile.isFile && targetFile.length() >= 512L * 1024L) {
            val len = targetFile.length()
            onProgress(100, 100, len, len, "Completed")
            return HlsDownloadResult(
                localM3u8Path = targetFile.absolutePath,
                localDirPath = downloadDir.absolutePath,
                totalBytes = len,
                totalSegments = 100,
                quality = qualityTag,
                language = languageTag
            )
        } else if (targetFile.exists() && targetFile.length() < 512L * 1024L) {
            targetFile.delete()
        }

        var lastReconnectError: Exception? = null
        var finishedStream = false
        var activeHeaders = headers
        var strippedRefererRetryUsed = false

        for (reconnectAttempt in 0..MAX_DIRECT_RECONNECTS) {
            coroutineContext.ensureActive()
            if (isPauseRequested()) {
                throw DownloadPausedException()
            }

            var existingBytes = if (partFile.exists() && partFile.isFile) partFile.length() else 0L
            val reqBuilder = Request.Builder().url(streamUrl)
            activeHeaders.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) reqBuilder.addHeader(k, v)
            }
            if (existingBytes > 0L) {
                reqBuilder.addHeader("Range", "bytes=$existingBytes-")
            }

            try {
                httpClient.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        if (response.code == 416 && existingBytes >= 512L * 1024L) {
                            partFile.renameTo(targetFile)
                            val len = targetFile.length()
                            return HlsDownloadResult(
                                localM3u8Path = targetFile.absolutePath,
                                localDirPath = downloadDir.absolutePath,
                                totalBytes = len,
                                totalSegments = 100,
                                quality = qualityTag,
                                language = languageTag
                            )
                        }
                        if ((response.code == 401 || response.code == 403) &&
                            !strippedRefererRetryUsed &&
                            activeHeaders.keys.any { it.equals("Referer", true) || it.equals("Origin", true) }
                        ) {
                            strippedRefererRetryUsed = true
                            activeHeaders = activeHeaders.filterKeys { !it.equals("Referer", true) && !it.equals("Origin", true) }
                            Log.w(TAG, "Direct stream returned HTTP ${response.code} with Referer/Origin; retrying without Referer")
                            return@use
                        }
                        throw IOException("HTTP ${response.code} downloading direct stream")
                    }

                    val isPartial = response.code == 206
                    if (!isPartial && existingBytes > 0L) {
                        existingBytes = 0L
                        partFile.delete()
                    }

                    val contentType = response.header("Content-Type")?.lowercase().orEmpty()
                    if (contentType.contains("text/html")) {
                        throw IOException("Stream returned HTML error page instead of video (HTTP ${response.code})")
                    }

                    val body = response.body ?: throw IOException("Empty stream response body")
                    val contentLength = body.contentLength()
                    val totalExpectedBytes = if (contentLength > 0L) {
                        if (isPartial) existingBytes + contentLength else contentLength
                    } else {
                        -1L
                    }

                    var downloadedBytes = existingBytes
                    var speedTimer = System.currentTimeMillis()
                    var speedBytes = 0L
                    var currentSpeedStr = "0.0 MB/s"
                    var lastProgressEmitTime = 0L
                    var streamEndedNaturally = false
                    var throttleWindowStart = System.currentTimeMillis()
                    var throttleWindowBytes = 0L

                    RandomAccessFile(partFile, "rw").use { raf ->
                        if (isPartial && existingBytes > 0L) {
                            raf.seek(existingBytes)
                        } else {
                            raf.setLength(0L)
                        }

                        val buffer = ByteArray(256 * 1024)
                        val input = body.byteStream()

                        try {
                            while (true) {
                                coroutineContext.ensureActive()
                                if (isPauseRequested()) {
                                    throw DownloadPausedException()
                                }

                                val read = input.read(buffer)
                                if (read == -1) {
                                    streamEndedNaturally = true
                                    break
                                }

                                raf.write(buffer, 0, read)
                                downloadedBytes += read
                                speedBytes += read

                                // Token-window speed limiter (0 = unlimited)
                                val limitBps = speedLimitBytesPerSec
                                if (limitBps > 0L) {
                                    throttleWindowBytes += read
                                    if (throttleWindowBytes >= limitBps) {
                                        val elapsed = System.currentTimeMillis() - throttleWindowStart
                                        if (elapsed < 1000L) {
                                            kotlinx.coroutines.delay(1000L - elapsed)
                                        }
                                        throttleWindowStart = System.currentTimeMillis()
                                        throttleWindowBytes = 0L
                                    }
                                }

                                val now = System.currentTimeMillis()
                                val delta = now - speedTimer
                                if (delta >= 650L) {
                                    val bytesPerSec = (speedBytes * 1000.0) / delta
                                    val mbPerSec = bytesPerSec / (1024.0 * 1024.0)
                                    currentSpeedStr = String.format(Locale.US, "%.1f MB/s", mbPerSec)
                                    speedTimer = now
                                    speedBytes = 0L
                                }

                                if (now - lastProgressEmitTime >= 280L) {
                                    lastProgressEmitTime = now
                                    checkAvailableStorage(downloadDir)
                                    val percent = if (totalExpectedBytes > 0L) {
                                        ((downloadedBytes * 100L) / totalExpectedBytes).toInt().coerceIn(1, 99)
                                    } else {
                                        ((downloadedBytes * 100L) / (350L * 1024L * 1024L)).toInt().coerceIn(1, 95)
                                    }
                                    onProgress(
                                        percent,
                                        100,
                                        downloadedBytes,
                                        totalExpectedBytes.coerceAtLeast(0L),
                                        currentSpeedStr
                                    )
                                }
                            }
                        } finally {
                            // Flush OS page cache to disk before closing so resumed offsets never corrupt
                            try { raf.fd.sync() } catch (_: Exception) {}
                        }
                    }

                    // F10 guard: never mark complete unless EOF was reached AND full expected byte count arrived
                    if (!streamEndedNaturally || (totalExpectedBytes > 0L && downloadedBytes < totalExpectedBytes)) {
                        throw IOException("Incomplete download: $downloadedBytes / $totalExpectedBytes bytes")
                    }

                    // Derive real container extension from final redirect URL + Content-Type
                    val resolvedExt = resolveRealVideoExtension(
                        finalUrl = response.request.url.toString(),
                        contentType = contentType,
                        fallbackExt = ext
                    )
                    if (resolvedExt != ext) {
                        val renamedPart = File(downloadDir, "video.$resolvedExt.part")
                        if (renamedPart.exists()) renamedPart.delete()
                        if (partFile.renameTo(renamedPart)) {
                            // Store actual extension by renaming final target below
                        }
                    }
                    finishedStream = true
                }
                if (finishedStream) break
            } catch (e: Exception) {
                if (e is DownloadPausedException || e is kotlinx.coroutines.CancellationException || e is StorageFullException) {
                    throw e
                }
                lastReconnectError = e
                val classified = DownloadErrorClassifier.classify(e)
                // Don't burn retries on permanent errors (403/404/410/451/HTML/ENOSPC); let caller re-extract immediately
                if (classified.permanent || reconnectAttempt == MAX_DIRECT_RECONNECTS) {
                    throw e
                }
                Log.w(TAG, "Direct download hiccup (attempt ${reconnectAttempt + 1}/$MAX_DIRECT_RECONNECTS): ${e.message}. Auto-resuming from byte ${partFile.length()}...")
                kotlinx.coroutines.delay(1500L * (reconnectAttempt + 1))
            }
        }

        if (!finishedStream && lastReconnectError != null) {
            throw lastReconnectError
        }

        // Support real-extension renamed part file if Content-Type/redirect differed from initial URL
        val activePartFile = listOf("mkv", "mp4", "webm", "mov", "ts")
            .map { File(downloadDir, "video.$it.part") }
            .firstOrNull { it.exists() && it.length() > 0L } ?: partFile
        val finalExt = activePartFile.name.removePrefix("video.").removeSuffix(".part").ifBlank { ext }
        val finalTargetFile = File(downloadDir, "video.$finalExt")

        val partLen = if (activePartFile.exists()) activePartFile.length() else 0L
        if (partLen < 512L * 1024L) {
            activePartFile.delete()
            finalTargetFile.delete()
            throw IOException("Stream returned invalid or empty video data ($partLen bytes)")
        }

        if (finalTargetFile.exists()) finalTargetFile.delete()
        if (!activePartFile.renameTo(finalTargetFile)) {
            activePartFile.copyTo(finalTargetFile, overwrite = true)
            activePartFile.delete()
        }

        val finalSize = finalTargetFile.length()
        if (finalSize < 512L * 1024L) {
            finalTargetFile.delete()
            throw IOException("Downloaded file is incomplete ($finalSize bytes)")
        }

        onProgress(100, 100, finalSize, finalSize, "Completed")

        return HlsDownloadResult(
            localM3u8Path = finalTargetFile.absolutePath,
            localDirPath = downloadDir.absolutePath,
            totalBytes = finalSize,
            totalSegments = 100,
            quality = qualityTag,
            language = languageTag
        )
    }

    private fun resolveRealVideoExtension(finalUrl: String, contentType: String, fallbackExt: String): String {
        val cleanPath = finalUrl.substringBefore("?").lowercase(Locale.US)
        when {
            cleanPath.endsWith(".mkv") -> return "mkv"
            cleanPath.endsWith(".webm") -> return "webm"
            cleanPath.endsWith(".mov") -> return "mov"
            cleanPath.endsWith(".mp4") || cleanPath.endsWith(".m4v") -> return "mp4"
            cleanPath.endsWith(".ts") || cleanPath.endsWith(".m2ts") -> return "ts"
        }
        val mime = contentType.substringBefore(";").trim().lowercase(Locale.US)
        return when (mime) {
            "video/x-matroska" -> "mkv"
            "video/webm" -> "webm"
            "video/quicktime" -> "mov"
            "video/mp2t" -> "ts"
            "video/mp4" -> "mp4"
            else -> fallbackExt
        }
    }

    /**
     * Resolves a `tmdb://movie/<id>` or `tmdb://tv/<id>/<season>/<episode>` URI via DirectStreamResolver,
     * prioritizing `downloadLinks` (direct MP4/MKV on PixelDrain, Cloudflare R2, FSLv2) for fast downloading.
     */
    private suspend fun resolveFromTmdbUri(
        tmdbUri: String,
        title: String,
        seasonNumber: Int,
        episodeNumber: Int,
        targetQuality: String,
        targetLanguage: String,
        excludeUrls: Set<String> = emptySet()
    ): ExtractResult? {
        val cleaned = tmdbUri.removePrefix("tmdb://").substringBefore("?")
        val parts = cleaned.split("/")
        val mediaType = parts.getOrNull(0) ?: "movie"
        val rawId = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val isMovie = mediaType.equals("movie", ignoreCase = true)
        val isAnime = mediaType.equals("anime", ignoreCase = true)
        val tmdbId = if (rawId >= 10_000_000) rawId - 10_000_000 else rawId
        val anilistId = if (isAnime && rawId in 1..9_999_999) rawId else null
        val preferredAudio = if (targetLanguage.contains("en", ignoreCase = true) ||
            targetLanguage.contains("orig", ignoreCase = true)
        ) "en" else "hi"

        val extracted = DirectStreamResolver.resolve(
            context = context,
            tmdbId = tmdbId,
            anilistId = anilistId,
            title = title,
            isMovie = isMovie,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            isAnime = isAnime,
            preferredAudio = preferredAudio
        ) ?: return null

        val allPlayable = (extracted.downloadLinks + extracted.streamLinks)
            .distinctBy { it.url }
            .filter { !it.type.equals("dash", ignoreCase = true) && !it.url.contains(".mpd", ignoreCase = true) }
        val filtered = if (excludeUrls.isNotEmpty()) {
            allPlayable.filter { it.url !in excludeUrls }
        } else {
            allPlayable
        }
        if (filtered.isEmpty()) {
            return if (excludeUrls.isNotEmpty()) null else extracted
        }

        val rankedPool = DirectStreamResolver.rankForDownload(
            links = filtered,
            isAnime = isAnime,
            preferredAudio = preferredAudio
        )

        val normTargetQ = targetQuality.trim().lowercase(Locale.US)
        fun matchesQuality(q: String): Boolean {
            val ql = q.lowercase(Locale.US)
            if (normTargetQ.isBlank()) return true
            if (normTargetQ.contains("4k") || normTargetQ.contains("2160")) {
                return ql.contains("4k") || ql.contains("2160")
            }
            return ql.contains(normTargetQ)
        }

        fun matchesAudio(audio: String): Boolean {
            val al = audio.lowercase(Locale.US)
            val tl = targetLanguage.lowercase(Locale.US)
            return when {
                tl.isBlank() || tl == "default" -> true
                al.contains(tl) || tl.contains(al) -> true
                tl.contains("hindi") || tl == "hi" || tl == "hin" -> al.contains("hindi") || al.contains("multi") || al.contains("dual")
                tl.contains("eng") || tl == "en" -> al.contains("eng") || al.contains("orig") || al.contains("multi")
                else -> false
            }
        }

        val matchingLink = rankedPool.firstOrNull { matchesQuality(it.quality) && matchesAudio(it.audio) }
            ?: rankedPool.firstOrNull { matchesQuality(it.quality) }
            ?: rankedPool.firstOrNull { matchesAudio(it.audio) }
            ?: rankedPool.firstOrNull()

        return if (matchingLink != null) {
            extracted.copy(
                url = matchingLink.url,
                headers = matchingLink.headers.ifEmpty { extracted.headers },
                subtitleTracks = matchingLink.subtitles.ifEmpty { extracted.subtitleTracks },
                sourceName = matchingLink.cdnHost.ifBlank { matchingLink.name.ifBlank { matchingLink.type.uppercase(Locale.US) } }
            )
        } else {
            null
        }
    }

    private fun clearPartialDownloadFiles(downloadDir: File) {
        try {
            File(downloadDir, PROGRESS_FILE_NAME).delete()
            File(downloadDir, "master.m3u8").delete()
            File(downloadDir, "video.m3u8").delete()
            File(downloadDir, "index.m3u8").delete()
            File(downloadDir, "audio").deleteRecursively()
            downloadDir.listFiles()?.forEach { file ->
                val name = file.name.lowercase(Locale.US)
                val isVideoPart = name.startsWith("video.") && name.endsWith(".part")
                val isVideoTemp = name in setOf("video.mp4", "video.mkv", "video.webm", "video.mov", "video.ts")
                val isSegment = (name.startsWith("vid_") && name.endsWith(".ts")) || name.endsWith(".tmp")
                if (isVideoPart || isVideoTemp || isSegment) {
                    file.delete()
                }
            }
        } catch (_: Exception) {}
    }

    private fun encodeHeadersJson(headers: Map<String, String>): String {
        if (headers.isEmpty()) return ""
        return try {
            val obj = JSONObject()
            headers.forEach { (k, v) -> obj.put(k, v) }
            obj.toString()
        } catch (_: Exception) {
            ""
        }
    }

    private fun encodeSubtitlesJson(subtitles: List<ExtractedSubtitleTrack>): String {
        if (subtitles.isEmpty()) return ""
        return try {
            val arr = JSONArray()
            subtitles.forEach { sub ->
                arr.put(
                    JSONObject().apply {
                        put("lang", sub.lang)
                        put("url", sub.url)
                        put("isDefault", sub.isDefault)
                    }
                )
            }
            arr.toString()
        } catch (_: Exception) {
            ""
        }
    }

    private fun isStreamHls(url: String, headers: Map<String, String>): Boolean {
        val lower = url.lowercase()
        // Check explicit HLS manifest indicators first (even if proxied via workers.dev)
        if (lower.contains(".m3u8") || lower.contains("/resolve/cj/") || lower.contains("master.m3u")) {
            return true
        }
        // Check explicit video container extensions BEFORE generic keywords like "hls" or "playlist"
        val pathOnly = lower.substringBefore("?").substringBefore("#")
        if (pathOnly.endsWith(".mp4") || pathOnly.endsWith(".mkv") || pathOnly.endsWith(".webm")) {
            return false
        }
        if (lower.contains("pixeldrain") ||
            lower.contains("r2.cloudflarestorage") ||
            lower.contains("r2.dev") ||
            lower.contains("fsl") ||
            lower.contains("polgen") ||
            lower.contains("hakunaymatata")
        ) {
            return false
        }
        if (lower.contains("workers.dev") && !lower.contains("playlist") && !lower.contains("hls")) {
            return false
        }
        return try {
            val reqBuilder = Request.Builder().url(url).addHeader("Range", "bytes=0-128")
            headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val ct = resp.header("Content-Type")?.lowercase().orEmpty()
                if (ct.contains("mpegurl") || ct.contains("m3u8")) return true
                if (ct.contains("video/") || ct.contains("octet-stream") || ct.contains("matroska")) return false
                val peek = resp.body?.string().orEmpty()
                peek.trimStart().startsWith("#EXTM3U")
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun downloadOfflineSubtitles(
        downloadDir: File,
        subtitles: List<ExtractedSubtitleTrack>,
        headers: Map<String, String>
    ) {
        val savedSubsArray = JSONArray()
        subtitles.take(10).forEachIndexed { idx, sub ->
            try {
                val ext = if (sub.url.lowercase().contains(".srt")) "srt" else "vtt"
                val safeLang = sub.lang.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "sub_$idx" }
                val localSubFile = File(downloadDir, "sub_${idx}_$safeLang.$ext")
                if (!localSubFile.exists() || localSubFile.length() == 0L) {
                    val reqBuilder = Request.Builder().url(sub.url)
                    headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
                    httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val content = resp.body?.bytes()
                            if (content != null && content.isNotEmpty()) {
                                localSubFile.writeBytes(content)
                            }
                        }
                    }
                }
                if (localSubFile.exists() && localSubFile.length() > 0L) {
                    val obj = JSONObject().apply {
                        put("lang", sub.lang)
                        put("path", localSubFile.absolutePath)
                        put("isDefault", sub.isDefault || idx == 0)
                    }
                    savedSubsArray.put(obj)
                }
            } catch (_: Exception) {}
        }
        if (savedSubsArray.length() > 0) {
            try {
                File(downloadDir, SUBTITLES_FILE_NAME).writeText(savedSubsArray.toString())
            } catch (_: Exception) {}
        }
    }

    private fun saveRequestMeta(
        metaFile: File,
        pageUrl: String,
        directStreamUrl: String,
        headers: Map<String, String>,
        subtitles: List<ExtractedSubtitleTrack>
    ) {
        try {
            val headersObj = JSONObject()
            headers.forEach { (k, v) -> headersObj.put(k, v) }

            val subsArr = JSONArray()
            subtitles.forEach { sub ->
                subsArr.put(
                    JSONObject().apply {
                        put("lang", sub.lang)
                        put("url", sub.url)
                        put("isDefault", sub.isDefault)
                    }
                )
            }

            val root = JSONObject().apply {
                put("pageUrl", pageUrl)
                put("directStreamUrl", directStreamUrl)
                put("headersJson", headersObj.toString())
                put("subtitlesJson", subsArr.toString())
            }
            metaFile.writeText(root.toString())
        } catch (_: Exception) {}
    }

    private fun parseHeadersJson(jsonStr: String): Map<String, String> {
        if (jsonStr.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(jsonStr)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseSubtitlesJson(jsonStr: String): List<ExtractedSubtitleTrack> {
        if (jsonStr.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<ExtractedSubtitleTrack>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url", "")
                if (url.isNotBlank()) {
                    list.add(
                        ExtractedSubtitleTrack(
                            lang = obj.optString("lang", "English"),
                            url = url,
                            isDefault = obj.optBoolean("isDefault", i == 0)
                        )
                    )
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun loadProgressJson(file: File): MutableSet<String> {
        if (!file.exists()) return mutableSetOf()
        return try {
            val json = JSONObject(file.readText())
            val set = mutableSetOf<String>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (json.optBoolean(key, false)) {
                    set.add(key)
                }
            }
            set
        } catch (_: Exception) {
            mutableSetOf()
        }
    }

    private fun saveProgressJson(file: File, completedNames: Set<String>) {
        try {
            val json = JSONObject()
            for (name in completedNames) {
                json.put(name, true)
            }
            file.writeText(json.toString())
        } catch (_: Exception) {}
    }

    private fun parseSegmentsAndBuildLocalM3u8(
        variantUrl: String,
        content: String,
        filePrefix: String
    ): Pair<List<String>, String> {
        val segmentUrls = mutableListOf<String>()
        val localLines = mutableListOf<String>()
        val baseUri = URI(variantUrl)
        var segmentIndex = 0

        for (line in content.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            if (trimmed.startsWith("#")) {
                localLines.add(trimmed)
            } else {
                val fullUrl = try {
                    baseUri.resolve(trimmed).toString()
                } catch (_: Exception) {
                    trimmed
                }
                segmentUrls.add(fullUrl)

                val localSegmentName = String.format(Locale.US, "${filePrefix}_%04d.ts", segmentIndex)
                localLines.add(localSegmentName)
                segmentIndex++
            }
        }

        if (!localLines.contains("#EXT-X-ENDLIST")) {
            localLines.add("#EXT-X-ENDLIST")
        }

        return Pair(segmentUrls, localLines.joinToString("\n"))
    }

    private suspend fun downloadSegmentWithRetry(
        url: String,
        destination: File,
        headers: Map<String, String>,
        retries: Int,
        isPauseRequested: () -> Boolean = { false }
    ): Long {
        var lastException: Exception? = null
        val tempFile = File(destination.parentFile, "${destination.name}.tmp")

        for (attempt in 0..retries) {
            coroutineContext.ensureActive()
            if (isPauseRequested()) {
                throw DownloadPausedException()
            }
            try {
                val requestBuilder = Request.Builder().url(url)
                headers.forEach { (key, value) ->
                    requestBuilder.addHeader(key, value)
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP error ${response.code} downloading segment")
                    }
                    val body = response.body ?: throw IOException("Empty response body for segment")

                    FileOutputStream(tempFile).use { output ->
                        body.byteStream().use { input ->
                            input.copyTo(output, bufferSize = 32 * 1024)
                        }
                        output.flush()
                    }
                }

                if (tempFile.length() == 0L) {
                    tempFile.delete()
                    throw IOException("Downloaded segment is 0 bytes")
                }

                if (destination.exists()) {
                    destination.delete()
                }
                if (!tempFile.renameTo(destination)) {
                    tempFile.copyTo(destination, overwrite = true)
                    tempFile.delete()
                }

                return destination.length()
            } catch (e: Exception) {
                if (e is DownloadPausedException || e is kotlinx.coroutines.CancellationException) {
                    tempFile.delete()
                    throw e
                }
                lastException = e
                tempFile.delete()
                val msgLower = e.message?.lowercase().orEmpty()
                // If token expired (401/403/410), fail fast after 1 retry so caller can refresh the HLS link!
                val isAuthExpired = msgLower.contains("401") || msgLower.contains("403") || msgLower.contains("410")
                if (attempt == retries || (isAuthExpired && attempt >= 1)) {
                    throw (lastException ?: e)
                }
                val backoffMs = (1200L * (attempt + 1)).coerceAtMost(8000L)
                kotlinx.coroutines.delay(backoffMs)
            }
        }

        throw (lastException ?: IOException("Failed to download segment after retries"))
    }

    private fun fetchString(url: String, headers: Map<String, String>): String {
        val requestBuilder = Request.Builder().url(url)
        headers.forEach { (key, value) ->
            requestBuilder.addHeader(key, value)
        }
        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} fetching from $url")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun buildDefaultHeadersForUrl(url: String): Map<String, String> {
        val ua = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        val lower = url.lowercase()
        return if (lower.contains("netfilm") || lower.contains("hakunaymatata")) {
            mapOf("User-Agent" to ua, "Referer" to "https://netfilm.world/")
        } else {
            mapOf("User-Agent" to ua)
        }
    }

    private fun checkAvailableStorage(targetDir: File = context.filesDir) {
        try {
            val probeDir = if (targetDir.exists()) targetDir else (targetDir.parentFile ?: context.filesDir)
            val stat = StatFs(probeDir.absolutePath)
            val availableBytes = stat.availableBytes
            if (availableBytes < MIN_STORAGE_RESERVE_BYTES) {
                throw StorageFullException("Storage space is critically low (< 50 MB available).")
            }
        } catch (e: StorageFullException) {
            throw e
        } catch (_: Exception) {}
    }
}
