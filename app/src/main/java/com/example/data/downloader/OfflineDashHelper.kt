package com.example.data.downloader

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.StreamKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.offline.DashDownloader
import androidx.media3.exoplayer.source.MediaSource
import com.example.data.local.DownloadedEpisodeEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Real Media3 1.5.1 offline DASH engine backed by [SimpleCache] + [NoOpCacheEvictor] + [DashDownloader].
 * Stores a `.dash.json` marker next to each cache directory so ExoPlayer plays offline `.mpd`
 * streams seamlessly via [createOfflineMediaSourceFactory].
 */
@OptIn(UnstableApi::class)
object OfflineDashHelper {

    private const val TAG = "OfflineDashHelper"
    const val MARKER_FILE_NAME = ".dash.json"

    data class OfflineDashMeta(
        val cacheDirPath: String,
        val manifestUrl: String,
        val streamKeys: List<StreamKey> = emptyList()
    )

    private val activeCaches = ConcurrentHashMap<String, SimpleCache>()
    private val cacheLock = Any()

    fun isDashMarkerPath(path: String): Boolean =
        path.endsWith(MARKER_FILE_NAME, ignoreCase = true) ||
            path.endsWith("manifest.mpd", ignoreCase = true)

    fun isValidOfflineDownload(entity: DownloadedEpisodeEntity): Boolean {
        if (!entity.state.equals("COMPLETED", ignoreCase = true)) return false
        if (entity.totalBytes <= 0L) return false
        val path = entity.localM3u8Path
        if (path.isBlank()) return false
        val file = File(path)
        return file.exists() && file.length() > 0L
    }

    fun writeDashMeta(
        downloadDir: File,
        manifestUrl: String,
        streamKeys: List<StreamKey> = emptyList()
    ): File {
        val cacheDir = File(downloadDir, "dash_cache").apply { mkdirs() }
        val keysArr = JSONArray()
        streamKeys.forEach { sk ->
            keysArr.put(
                JSONObject()
                    .put("period", sk.periodIndex)
                    .put("group", sk.groupIndex)
                    .put("stream", sk.streamIndex)
            )
        }
        val marker = File(downloadDir, MARKER_FILE_NAME)
        marker.writeText(
            JSONObject()
                .put("cacheDirPath", cacheDir.absolutePath)
                .put("manifestUrl", manifestUrl)
                .put("streamKeys", keysArr)
                .toString()
        )
        return marker
    }

    fun readDashMeta(markerPath: String): OfflineDashMeta? {
        return try {
            val file = File(markerPath)
            if (!file.exists() || !file.isFile) return null
            val json = JSONObject(file.readText(Charsets.UTF_8))
            val cacheDir = json.optString("cacheDirPath", "").trim()
            val manifestUrl = json.optString("manifestUrl", "").trim()
            if (cacheDir.isBlank() || manifestUrl.isBlank()) return null

            val streamKeys = mutableListOf<StreamKey>()
            val arr = json.optJSONArray("streamKeys")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    streamKeys.add(
                        StreamKey(
                            obj.optInt("period", 0),
                            obj.optInt("group", 0),
                            obj.optInt("stream", 0)
                        )
                    )
                }
            }
            OfflineDashMeta(
                cacheDirPath = cacheDir,
                manifestUrl = manifestUrl,
                streamKeys = streamKeys
            )
        } catch (e: Exception) {
            Log.w(TAG, "readDashMeta failed for $markerPath: ${e.message}")
            null
        }
    }

    private fun getOrCreateCache(context: Context, cacheDirPath: String): SimpleCache {
        synchronized(cacheLock) {
            activeCaches[cacheDirPath]?.let { return it }
            val cacheDir = File(cacheDirPath).apply { mkdirs() }
            val dbProvider = StandaloneDatabaseProvider(context.applicationContext)
            val cache = SimpleCache(cacheDir, NoOpCacheEvictor(), dbProvider)
            activeCaches[cacheDirPath] = cache
            return cache
        }
    }

    /**
     * Downloads a DASH (`.mpd`) stream into a dedicated [SimpleCache] directory using Media3 [DashDownloader].
     */
    suspend fun downloadDashStream(
        context: Context,
        manifestUrl: String,
        headers: Map<String, String>,
        downloadDir: File,
        qualityTag: String,
        languageTag: String,
        isPauseRequested: () -> Boolean,
        onProgress: suspend (downloadedSegments: Int, totalSegments: Int, downloadedBytes: Long, totalBytes: Long, speedFormatted: String) -> Unit
    ): HlsDownloadResult = withContext(Dispatchers.IO) {
        val cacheDir = File(downloadDir, "dash_cache").apply { mkdirs() }
        val cache = getOrCreateCache(context, cacheDir.absolutePath)

        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(30_000)
            .apply {
                if (headers.isNotEmpty()) {
                    setDefaultRequestProperties(headers)
                }
            }

        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(manifestUrl))
            .setMimeType(MimeTypes.APPLICATION_MPD)
            .build()

        val downloader = DashDownloader(mediaItem, cacheDataSourceFactory)
        var lastBytes = 0L
        var lastTime = System.currentTimeMillis()
        var lastSpeed = "0.0 MB/s"

        try {
            downloader.download { contentLength, bytesDownloaded, percentDownloaded ->
                if (isPauseRequested()) {
                    downloader.cancel()
                    return@download
                }
                val now = System.currentTimeMillis()
                val dt = now - lastTime
                if (dt >= 700L) {
                    val mbps = ((bytesDownloaded - lastBytes).coerceAtLeast(0L) * 1000.0) / dt / (1024.0 * 1024.0)
                    lastSpeed = String.format(java.util.Locale.US, "%.1f MB/s", mbps)
                    lastBytes = bytesDownloaded
                    lastTime = now
                }
                val pct = percentDownloaded.toInt().coerceIn(0, 99)
                kotlinx.coroutines.runBlocking {
                    onProgress(
                        pct,
                        100,
                        bytesDownloaded,
                        contentLength.coerceAtLeast(0L),
                        lastSpeed
                    )
                }
            }
        } catch (e: Exception) {
            if (isPauseRequested()) {
                throw DownloadPausedException()
            }
            throw e
        }

        if (isPauseRequested()) {
            throw DownloadPausedException()
        }

        val finalBytes = cache.cacheSpace.coerceAtLeast(
            cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        )
        val markerFile = writeDashMeta(downloadDir, manifestUrl)
        onProgress(100, 100, finalBytes, finalBytes, "Completed")

        HlsDownloadResult(
            localM3u8Path = markerFile.absolutePath,
            localDirPath = downloadDir.absolutePath,
            totalBytes = finalBytes,
            totalSegments = 100,
            quality = qualityTag,
            language = languageTag
        )
    }

    /**
     * Builds an offline-only [DashMediaSource.Factory] reading directly from the downloaded [SimpleCache].
     */
    fun createOfflineMediaSourceFactory(
        context: Context,
        cacheDirPath: String
    ): Pair<MediaSource.Factory, SimpleCache>? {
        return try {
            val cache = getOrCreateCache(context, cacheDirPath)
            val cacheDataSourceFactory = CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(null) // offline-only: never hits network
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            val dashFactory = DashMediaSource.Factory(cacheDataSourceFactory)
            Pair(dashFactory, cache)
        } catch (e: Exception) {
            Log.e(TAG, "createOfflineMediaSourceFactory failed for $cacheDirPath: ${e.message}")
            null
        }
    }

    fun releaseCache(cacheDirPath: String) {
        synchronized(cacheLock) {
            val cache = activeCaches.remove(cacheDirPath) ?: return
            try {
                cache.release()
            } catch (e: Exception) {
                Log.w(TAG, "releaseCache warning for $cacheDirPath: ${e.message}")
            }
        }
    }
}
