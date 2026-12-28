package com.example.data.extractor

import android.net.Uri
import com.example.data.api.ResilientDns
import com.example.data.security.AppSecurityUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Multi-Server Direct Stream Extractor for Movies and TV Series.
 *
 * - Queries Servers 31, 46, and 42 in parallel across both Hindi Dubbed and English audio tracks.
 * - Ranks streams by user's preferred audio language (Hindi Dub first) and server reliability (`31 > 46 > 42`).
 */
object CoreBetaExtractor {

    private val SCRAPER_BASE_URL: String get() = AppSecurityUtil.getWay2MoviesScraperBaseUrl()
    private val API_REFERER: String get() = AppSecurityUtil.getWay2MoviesReferer()
    private val API_ORIGIN: String get() = AppSecurityUtil.getWay2MoviesOrigin()
    private val HAKUNAYMATATA_REFERER: String get() = AppSecurityUtil.getNetfilmReferer()
    private const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    /**
     * Ordered server IDs by upstream reliability and speed (`31 > 46 > 42`).
     * - Server 31: Primary Hindi Dub / English direct MP4.
     * - Server 46: Fast 1080p master.m3u8 HLS (`vedge.cursed.st`, HTTP 206, ~317ms).
     * - Server 42: Reliable backup HLS/MP4.
     * Skipped: Server 33 (slow IP-locked 404), Server 39 (disabled upstream HTTP 400), Servers 34/45 (browser-only HTTP 409).
     */
    val SERVERS = listOf(31, 46, 42)
    val LANGUAGES = listOf("Hindi", "English")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    data class CoreBetaExtraction(
        val streamLinks: List<ExtractedStreamLink>,
        val subtitles: List<ExtractedSubtitleTrack>
    )

    /**
     * Queries CoreBeta servers (31, 46, 42) × 2 languages (Hindi, English) in parallel
     * and returns ranked [ExtractedStreamLink] items + merged [ExtractedSubtitleTrack] tracks.
     */
    suspend fun extractStreams(
        tmdbId: Int,
        imdbId: String = "",
        title: String = "",
        year: String = "",
        isMovie: Boolean,
        seasonNumber: Int = 1,
        episodeNumber: Int = 1,
        preferredAudio: String = "hi"
    ): CoreBetaExtraction = withContext(Dispatchers.IO) {
        if (tmdbId <= 0 && imdbId.isBlank() && title.isBlank()) return@withContext CoreBetaExtraction(emptyList(), emptyList())

        val allLinks = mutableListOf<ExtractedStreamLink>()
        val allSubtitles = mutableListOf<ExtractedSubtitleTrack>()

        coroutineScope {
            val prefersHindi = preferredAudio.startsWith("hi", ignoreCase = true)
            val firstPreferredHit = kotlinx.coroutines.CompletableDeferred<Unit>()
            val firstAnyHit = kotlinx.coroutines.CompletableDeferred<Unit>()

            val tasks = SERVERS.flatMap { serverId ->
                LANGUAGES.map { language ->
                    async {
                        val res = withTimeoutOrNull(4200L) {
                            fetchSingleServerLanguage(
                                serverId = serverId,
                                language = language,
                                tmdbId = tmdbId,
                                imdbId = imdbId,
                                title = title,
                                year = year,
                                isMovie = isMovie,
                                seasonNumber = seasonNumber,
                                episodeNumber = episodeNumber
                            )
                        }
                        if (res != null && res.streamLinks.isNotEmpty()) {
                            firstAnyHit.complete(Unit)
                            val isPreferredLang = if (prefersHindi) {
                                language.equals("Hindi", ignoreCase = true)
                            } else {
                                language.equals("English", ignoreCase = true)
                            }
                            if (isPreferredLang) {
                                firstPreferredHit.complete(Unit)
                            }
                        }
                        res
                    }
                }
            }

            val allDoneWatcher = async {
                tasks.awaitAll()
                firstPreferredHit.complete(Unit)
                firstAnyHit.complete(Unit)
            }

            // Wait for the first preferred-language server (typically ~310-550ms), or max 1900ms before accepting any hit
            val gotPreferredFast = withTimeoutOrNull(1900L) {
                firstPreferredHit.await()
                true
            } ?: false

            if (!gotPreferredFast) {
                withTimeoutOrNull(1800L) {
                    firstAnyHit.await()
                }
            }

            // Give sibling servers a single shared 450ms grace window (never sequential per-task awaits!)
            val incomplete = tasks.filter { !it.isCompleted }
            if (incomplete.isNotEmpty()) {
                withTimeoutOrNull(450L) {
                    incomplete.awaitAll()
                }
            }
            allDoneWatcher.cancel()
            val results = tasks.mapNotNull { job ->
                if (job.isCompleted && !job.isCancelled) {
                    try { job.await() } catch (_: Exception) { null }
                } else {
                    job.cancel()
                    null
                }
            }

            for (res in results) {
                allLinks.addAll(res.streamLinks)
                for (sub in res.subtitles) {
                    if (allSubtitles.none { it.url == sub.url }) {
                        allSubtitles.add(sub)
                    }
                }
            }
        }

        val rankedLinks = rankCoreBetaLinks(
            links = allLinks.distinctBy { "${it.url}|${it.audio}|${it.id}" },
            preferredAudio = preferredAudio
        )

        CoreBetaExtraction(
            streamLinks = rankedLinks,
            subtitles = allSubtitles
        )
    }

    private fun fetchSingleServerLanguage(
        serverId: Int,
        language: String,
        tmdbId: Int,
        imdbId: String,
        title: String,
        year: String,
        isMovie: Boolean,
        seasonNumber: Int,
        episodeNumber: Int
    ): CoreBetaExtraction? {
        val encodedTitle = Uri.encode(title)
        val encodedYear = Uri.encode(year)
        val encodedImdb = Uri.encode(imdbId)
        val encodedLang = Uri.encode(language)

        val endpoint = if (isMovie) {
            "$SCRAPER_BASE_URL/server/$serverId/movie/$tmdbId?title=$encodedTitle&year=$encodedYear&imdb_id=$encodedImdb&original_language=en&language=$encodedLang"
        } else {
            "$SCRAPER_BASE_URL/server/$serverId/tv/$tmdbId/$seasonNumber/$episodeNumber?title=$encodedTitle&year=$encodedYear&imdb_id=$encodedImdb&original_language=en&language=$encodedLang"
        }

        return try {
            val request = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/json")
                .header("Referer", API_REFERER)
                .header("Origin", API_ORIGIN)
                .header("User-Agent", DEFAULT_USER_AGENT)
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                parseServerResponse(
                    jsonStr = body,
                    serverId = serverId,
                    requestedLanguage = language
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseServerResponse(
        jsonStr: String,
        serverId: Int,
        requestedLanguage: String
    ): CoreBetaExtraction? {
        return try {
            val root = JSONObject(jsonStr)
            val dataObj = root.optJSONObject("data") ?: root
            val mediaUrls = dataObj.optJSONArray("media_urls") ?: return null
            if (mediaUrls.length() == 0) return null

            val rawLang = dataObj.optString("language", requestedLanguage).ifBlank { requestedLanguage }
            val normalizedAudio = when {
                rawLang.contains("hin", ignoreCase = true) || rawLang.equals("hi", ignoreCase = true) -> "Hindi Dub"
                rawLang.contains("eng", ignoreCase = true) || rawLang.equals("en", ignoreCase = true) -> "English"
                else -> rawLang.replaceFirstChar { it.uppercase() }
            }

            val subtitles = mutableListOf<ExtractedSubtitleTrack>()
            val subsArray = dataObj.optJSONArray("subtitles")
            if (subsArray != null) {
                parseSubtitles(subsArray, subtitles)
            }

            val links = mutableListOf<ExtractedStreamLink>()
            for (i in 0 until mediaUrls.length()) {
                val entry = mediaUrls.opt(i)
                val streamUrl = when (entry) {
                    is String -> entry.trim()
                    is JSONObject -> entry.optString("url", entry.optString("file", "")).trim()
                    else -> ""
                }
                if (!streamUrl.startsWith("http://") && !streamUrl.startsWith("https://")) continue

                val streamHeaders = mutableMapOf(
                    "User-Agent" to DEFAULT_USER_AGENT
                )
                val hakunaKey = AppSecurityUtil.getHakunaHostKeyword()
                val netfilmKey = AppSecurityUtil.getNetfilmHostKeyword()
                val isHakunaHost = hakunaKey.isNotBlank() && streamUrl.contains(hakunaKey, ignoreCase = true)
                val isNetfilmHost = netfilmKey.isNotBlank() && streamUrl.contains(netfilmKey, ignoreCase = true)
                val isCursedHost = streamUrl.contains("cursed.st", ignoreCase = true)
                // bcdnt.hakunaymatata.com rejects Referer headers with HTTP 429; omitting Referer yields HTTP 206 video/mp4
                // vedge.cursed.st / cursed.st (Server 46 HLS) returns HTTP 206 with no Referer header
                if (!isHakunaHost && !isNetfilmHost && !isCursedHost) {
                    streamHeaders["Referer"] = API_REFERER
                }

                val jsonQuality = dataObj.optString("quality", "").trim()
                val quality = if (jsonQuality.contains("2160") || jsonQuality.contains("1080") ||
                    jsonQuality.contains("720") || jsonQuality.contains("480") || jsonQuality.contains("360")
                ) {
                    jsonQuality
                } else {
                    inferQualityFromUrl(streamUrl)
                }
                val isHls = streamUrl.contains(".m3u8", ignoreCase = true) ||
                    streamUrl.contains("/hls/", ignoreCase = true) ||
                    streamUrl.contains("/hls_mps/", ignoreCase = true)
                val variantSuffix = if (mediaUrls.length() > 1) " #${i + 1}" else ""

                links.add(
                    ExtractedStreamLink(
                        id = "w2m_s${serverId}_${normalizedAudio.lowercase().replace(" ", "_")}_${quality}_$i",
                        name = "Server $serverId • $normalizedAudio ($quality$variantSuffix)",
                        quality = quality,
                        url = streamUrl,
                        type = if (isHls) "hls" else "mp4",
                        audio = normalizedAudio,
                        headers = streamHeaders,
                        subtitles = subtitles,
                        cdnHost = "Server $serverId"
                    )
                )
            }

            if (links.isEmpty()) null else CoreBetaExtraction(links, subtitles)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseSubtitles(arr: JSONArray, out: MutableList<ExtractedSubtitleTrack>) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val subUrl = obj.optString("url", obj.optString("file", "")).trim()
            if (!subUrl.startsWith("http://") && !subUrl.startsWith("https://")) continue
            val label = obj.optString(
                "label",
                obj.optString("language", obj.optString("lang", "English"))
            ).ifBlank { "English" }
            val isDefault = obj.optBoolean("default", label.contains("eng", ignoreCase = true) || i == 0)
            if (out.none { it.url == subUrl }) {
                out.add(
                    ExtractedSubtitleTrack(
                        lang = label,
                        url = subUrl,
                        isDefault = isDefault
                    )
                )
            }
        }
    }

    /**
     * Infers resolution from URL path segments (e.g., `/1080/`, `/720/`, `/2160/`) or filename tokens.
     */
    fun inferQualityFromUrl(url: String): String {
        val slashDigits = Regex("""/(\d{3,4})/""").find(url)?.groupValues?.getOrNull(1)
        if (slashDigits != null) {
            return when (slashDigits) {
                "2160" -> "4K"
                "1080", "720", "480", "360" -> "${slashDigits}p"
                else -> "${slashDigits}p"
            }
        }
        val lower = url.lowercase()
        return when {
            lower.contains("2160") || lower.contains("4k") -> "4K"
            lower.contains("1080") -> "1080p"
            lower.contains("720") -> "720p"
            lower.contains("480") -> "480p"
            lower.contains("360") -> "360p"
            else -> "1080p"
        }
    }

    /**
     * Ranks CoreBeta streams by:
     * 1. Preferred audio language (Hindi Dub first when user prefers Hindi)
     * 2. Server priority (`Server 31 > Server 46 > Server 42`)
     * 3. Quality (`1080p > 720p > 4K > 480p > 360p`)
     */
    fun rankCoreBetaLinks(
        links: List<ExtractedStreamLink>,
        preferredAudio: String = "hi"
    ): List<ExtractedStreamLink> {
        val prefersHindi = preferredAudio.startsWith("hi", ignoreCase = true)
        return links.sortedWith(
            compareBy<ExtractedStreamLink> { link ->
                val isHindi = link.audio.contains("hindi", ignoreCase = true)
                when {
                    prefersHindi && isHindi -> 0
                    !prefersHindi && !isHindi -> 0
                    isHindi -> 1
                    else -> 2
                }
            }.thenBy { link ->
                when {
                    link.id.contains("_s31_") -> 0
                    link.id.contains("_s46_") -> 1
                    link.id.contains("_s42_") -> 2
                    else -> 3
                }
            }.thenBy { link ->
                when (link.quality.uppercase()) {
                    "1080P" -> 0
                    "720P" -> 1
                    "4K", "2160P" -> 2
                    "480P" -> 3
                    else -> 4
                }
            }
        )
    }
}
