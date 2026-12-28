package com.example.data.extractor

import android.content.Context
import com.example.data.api.ResilientDns
import com.example.data.security.AppSecurityUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Unified Direct Stream & Fast Download Resolver (v4.0 Backend Vault + 15-Min RAM Cache):
 *
 * 1. **15-Minute Client RAM Cache**:
 *    - Instant 0ms response when switching between Player and Download Bottom Sheet or replaying an episode.
 * 2. **Primary Cloudflare Worker Backend (`/api/v1/direct-streams`)**:
 *    - Calls the authenticated MaQi Edge Worker with Dynamic HMAC-SHA256 (`X-Maqi-Sig`) + Zero-Leak Vault (`X-Maqi-Vault: v2`).
 *    - Decrypts `encrypted_vault` strictly in RAM so zero upstream URLs or provider names are exposed in network traffic or APK code.
 * 3. **Seamless Local Fallback**:
 *    - Automatically falls back to on-device resolution if the Edge Worker route is not yet deployed or unreachable.
 */
object DirectStreamResolver {

    private const val CACHE_TTL_MS = 15L * 60L * 1000L // 15 minutes RAM cache

    private data class CachedResolveEntry(
        val timestampMs: Long,
        val result: ExtractResult
    )

    private val memoryCache = ConcurrentHashMap<String, CachedResolveEntry>()
    private val inFlightJobs = ConcurrentHashMap<String, kotlinx.coroutines.Deferred<ExtractResult?>>()
    private val resolverScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + Dispatchers.IO
    )

    data class LiveEnrichmentEvent(
        val tmdbId: Int,
        val isMovie: Boolean,
        val seasonNumber: Int,
        val episodeNumber: Int,
        val result: ExtractResult
    )

    private val _liveEnrichedStreams = kotlinx.coroutines.flow.MutableSharedFlow<LiveEnrichmentEvent>(
        replay = 0,
        extraBufferCapacity = 8
    )
    val liveEnrichedStreams: kotlinx.coroutines.flow.SharedFlow<LiveEnrichmentEvent> = _liveEnrichedStreams

    private val workerHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun isDataSaverEnabled(context: Context): Boolean {
        return try {
            com.example.data.DataSaverManager.isEnabled(context)
        } catch (_: Throwable) {
            false
        }
    }

    private fun buildCacheKey(
        tmdbId: Int,
        imdbId: String,
        anilistId: Int?,
        isMovie: Boolean,
        isAnime: Boolean,
        seasonNumber: Int,
        episodeNumber: Int,
        preferredAudio: String,
        dataSaverEnabled: Boolean = false,
        title: String = ""
    ): String = buildString {
        append(if (isAnime) "anime" else if (isMovie) "movie" else "tv")
        append("_").append(tmdbId)
        append("_").append(imdbId)
        append("_").append(anilistId ?: 0)
        if (tmdbId <= 0 && imdbId.isBlank() && (anilistId == null || anilistId <= 0) && title.isNotBlank()) {
            append("_t").append(title.lowercase().replace(Regex("[^a-z0-9]"), "").take(48))
        }
        append("_s").append(seasonNumber).append("e").append(episodeNumber)
        append("_").append(preferredAudio.lowercase())
        append(if (dataSaverEnabled) "_ds1" else "_ds0")
    }

    /**
     * Silent background pre-fetch called when the user opens AnimeDetailsScreen or switches Season,
     * warming the 15-minute RAM cache so tapping Play starts in 0ms.
     */
    fun prefetch(
        context: Context,
        tmdbId: Int,
        imdbId: String = "",
        anilistId: Int? = null,
        title: String = "",
        year: String = "",
        isMovie: Boolean,
        isAnime: Boolean = false,
        seasonNumber: Int = 1,
        episodeNumber: Int = 1,
        preferredAudio: String = "hi"
    ) {
        val dataSaverEnabled = isDataSaverEnabled(context)
        val cacheKey = buildCacheKey(
            tmdbId = tmdbId,
            imdbId = imdbId,
            anilistId = anilistId,
            isMovie = isMovie,
            isAnime = isAnime,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            preferredAudio = preferredAudio,
            dataSaverEnabled = dataSaverEnabled,
            title = title
        )
        val now = System.currentTimeMillis()
        memoryCache[cacheKey]?.let { cached ->
            if (now - cached.timestampMs < CACHE_TTL_MS && cached.result.streamLinks.isNotEmpty()) {
                return
            }
        }
        if (inFlightJobs[cacheKey]?.isActive == true) return

        val appCtx = context.applicationContext
        resolverScope.async {
            try {
                resolve(
                    context = appCtx,
                    tmdbId = tmdbId,
                    imdbId = imdbId,
                    anilistId = anilistId,
                    title = title,
                    year = year,
                    isMovie = isMovie,
                    isAnime = isAnime,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    preferredAudio = preferredAudio
                )
            } catch (_: Exception) {}
        }
    }

    suspend fun resolve(
        context: Context,
        tmdbId: Int,
        imdbId: String = "",
        anilistId: Int? = null,
        title: String = "",
        year: String = "",
        isMovie: Boolean,
        isAnime: Boolean = false,
        seasonNumber: Int = 1,
        episodeNumber: Int = 1,
        preferredAudio: String = "hi",
        candidateEmbedUrl: String? = null,
        onStatusUpdate: ((String) -> Unit)? = null
    ): ExtractResult? = withContext(Dispatchers.IO) {
        val trimmedEmbed = candidateEmbedUrl?.trim().orEmpty()

        // Fast-path: If candidateEmbedUrl is already a direct .m3u8 or .mp4 stream URL
        if (trimmedEmbed.startsWith("http") &&
            (trimmedEmbed.contains(".m3u8", ignoreCase = true) ||
                (trimmedEmbed.contains(".mp4", ignoreCase = true) && !trimmedEmbed.contains("/embed", ignoreCase = true)))
        ) {
            val hdrs = mutableMapOf(
                "User-Agent" to "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
                "Referer" to trimmedEmbed
            )
            val directLink = ExtractedStreamLink(
                id = "direct_fast_0",
                name = "1080p · Original Audio",
                quality = CoreBetaExtractor.inferQualityFromUrl(trimmedEmbed),
                url = trimmedEmbed,
                type = if (trimmedEmbed.contains(".m3u8", ignoreCase = true)) "hls" else "mp4",
                audio = "Hindi Dub",
                headers = hdrs
            )
            return@withContext ExtractResult(
                url = trimmedEmbed,
                headers = hdrs,
                streamLinks = listOf(directLink),
                downloadLinks = listOf(directLink),
                sourceName = "Direct HD"
            )
        }

        // 1. Check 15-Minute Android RAM Cache first (0ms instant hit for Player <-> Pre-fetched Details)
        val dataSaverEnabled = isDataSaverEnabled(context)
        val cacheKey = buildCacheKey(
            tmdbId = tmdbId,
            imdbId = imdbId,
            anilistId = anilistId,
            isMovie = isMovie,
            isAnime = isAnime,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            preferredAudio = preferredAudio,
            dataSaverEnabled = dataSaverEnabled,
            title = title
        )

        val now = System.currentTimeMillis()
        memoryCache[cacheKey]?.let { cached ->
            if (now - cached.timestampMs < CACHE_TTL_MS && cached.result.streamLinks.isNotEmpty()) {
                return@withContext cached.result
            } else {
                memoryCache.remove(cacheKey)
            }
        }

        // 2. Join existing in-flight pre-fetch job if already running for this title/episode
        inFlightJobs[cacheKey]?.let { existingJob ->
            if (existingJob.isActive) {
                onStatusUpdate?.invoke("⚡ Locking Pre-Fetched HD Stream...")
                val joined = try {
                    existingJob.await()
                } catch (_: Exception) {
                    null
                }
                if (joined != null && joined.streamLinks.isNotEmpty()) {
                    return@withContext joined
                }
            }
        }

        val appCtx = context.applicationContext
        val newJob = resolverScope.async {
            performParallelResolve(
                context = appCtx,
                cacheKey = cacheKey,
                tmdbId = tmdbId,
                imdbId = imdbId,
                anilistId = anilistId,
                title = title,
                year = year,
                isMovie = isMovie,
                isAnime = isAnime,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                preferredAudio = preferredAudio,
                trimmedEmbed = trimmedEmbed,
                dataSaverEnabled = dataSaverEnabled,
                onStatusUpdate = onStatusUpdate
            )
        }
        inFlightJobs[cacheKey] = newJob
        try {
            newJob.await()
        } finally {
            inFlightJobs.remove(cacheKey, newJob)
        }
    }

    private suspend fun performParallelResolve(
        context: Context,
        cacheKey: String,
        tmdbId: Int,
        imdbId: String,
        anilistId: Int?,
        title: String,
        year: String,
        isMovie: Boolean,
        isAnime: Boolean,
        seasonNumber: Int,
        episodeNumber: Int,
        preferredAudio: String,
        trimmedEmbed: String,
        dataSaverEnabled: Boolean = false,
        onStatusUpdate: ((String) -> Unit)?
    ): ExtractResult? = coroutineScope {
        onStatusUpdate?.invoke("⚡ Preparing Best Direct HD Stream...")

        val fastWinner = kotlinx.coroutines.CompletableDeferred<ExtractResult?>()

        // Track A: Optional Cloudflare Worker Backend (only invoked if DIRECT_WORKER_GATEWAY is enabled in vault; 0 extra Worker hop by default)
        val workerJob = async {
            val gatewayOverride = com.example.data.api.CloudflareConfigManager.getVaultDirectEngineUrl("DIRECT_WORKER_GATEWAY")
            if (gatewayOverride.isNullOrBlank()) return@async null
            val rawRes = withTimeoutOrNull(3800L) {
                fetchFromCloudflareWorkerBackend(
                    context = context,
                    tmdbId = tmdbId,
                    imdbId = imdbId,
                    anilistId = anilistId ?: 0,
                    title = title,
                    year = year,
                    isMovie = isMovie,
                    isAnime = isAnime,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    preferredAudio = preferredAudio
                )
            }
            val res = if (rawRes != null && rawRes.streamLinks.isNotEmpty() && dataSaverEnabled) {
                val filteredStreams = rankUnifiedStreams(
                    links = com.example.data.DataSaverManager.filterLinksForDataSaver(rawRes.streamLinks, isMovie),
                    isAnime = isAnime,
                    preferredAudio = preferredAudio,
                    dataSaverEnabled = true
                )
                val filteredDownloads = rankForDownload(
                    links = com.example.data.DataSaverManager.filterLinksForDataSaver(
                        rawRes.downloadLinks.ifEmpty { rawRes.streamLinks },
                        isMovie
                    ),
                    isAnime = isAnime,
                    preferredAudio = preferredAudio,
                    dataSaverEnabled = true
                )
                val win = filteredStreams.first()
                rawRes.copy(
                    url = win.url,
                    headers = win.headers.ifEmpty { rawRes.headers },
                    streamLinks = filteredStreams,
                    downloadLinks = filteredDownloads,
                    sourceName = win.name.ifBlank { rawRes.sourceName }
                )
            } else {
                rawRes
            }
            if (res != null && res.streamLinks.isNotEmpty()) {
                fastWinner.complete(res)
            }
            res
        }

        // Track B0: CoreBeta Fast Fallback (S31 MP4 / S46 1080p HLS / S42 HLS — ~317-750ms reliable backup)
        // Launched in parallel, does NOT hijack fastWinner ahead of HDHub 1080p/2160p unless HD takes >1.75s
        val way2MoviesJob = async {
            if (tmdbId > 0 || imdbId.isNotBlank() || title.isNotBlank()) {
                withTimeoutOrNull(5500L) {
                    CoreBetaExtractor.extractStreams(
                        tmdbId = tmdbId,
                        imdbId = imdbId,
                        title = title,
                        year = year,
                        isMovie = isMovie,
                        seasonNumber = seasonNumber,
                        episodeNumber = episodeNumber,
                        preferredAudio = preferredAudio
                    )
                }
            } else {
                null
            }
        }

        // Track B: CoreDelta Direct Extractor launched at t=0ms (for Anime titles)
        val justAnimeJob = async {
            if (isAnime || (anilistId != null && anilistId in 1..9_999_999)) {
                val jaRes = withTimeoutOrNull(5500L) {
                    CoreDeltaExtractor.extractStreams(
                        anilistId = anilistId,
                        title = title,
                        episodeNumber = episodeNumber,
                        preferredAudio = preferredAudio
                    )
                }
                if (jaRes != null && jaRes.streamLinks.isNotEmpty()) {
                    val built = buildFinalExtractResult(
                        rawLinks = jaRes.streamLinks,
                        rawSubs = jaRes.subtitles,
                        isAnime = isAnime,
                        preferredAudio = preferredAudio,
                        introSkip = jaRes.introSkip,
                        outroSkip = jaRes.outroSkip,
                        isMovie = isMovie,
                        dataSaverEnabled = dataSaverEnabled
                    )
                    if (built != null) {
                        fastWinner.complete(built)
                    }
                }
                jaRes
            } else {
                null
            }
        }

        // Track C: Fast IMDb Resolution (~150ms) -> Parallel HDHub Direct API (True 1080p & 2160p 4K) + Pengu (1080p Hindi/Eng)
        val imdbDeferred = async {
            withTimeoutOrNull(2400L) {
                CoreAlphaExtractor.resolveImdbId(
                    context = context,
                    tmdbId = tmdbId,
                    isMovie = isMovie,
                    knownImdbId = imdbId,
                    title = title,
                    year = year
                )
            }.orEmpty()
        }

        val lastWorkingKey = rememberLastWorkingKey(context, isMovie, tmdbId)

        val fastImdbApisJob = async {
            val resolvedImdb = imdbDeferred.await()
            if (!resolvedImdb.startsWith("tt")) return@async null

            val firstHdSignal = kotlinx.coroutines.CompletableDeferred<Unit>()

            val hdHubDirectJob = async {
                val links = withTimeoutOrNull(3800L) {
                    CoreGammaExtractor.fetchHdHubDirectApi(
                        imdbId = resolvedImdb,
                        isMovie = isMovie,
                        seasonNumber = seasonNumber,
                        episodeNumber = episodeNumber
                    )
                }.orEmpty()
                if (links.isNotEmpty()) firstHdSignal.complete(Unit)
                links
            }

            // When tmdbId == 0 and caller passed no imdbId, retry CoreBeta with resolvedImdb in parallel with HDHub
            val w2mWithImdbJob = if (tmdbId <= 0 && !imdbId.startsWith("tt")) {
                async {
                    val alreadyHit = way2MoviesJob.isCompleted &&
                        (way2MoviesJob.await()?.streamLinks?.isNotEmpty() == true)
                    if (alreadyHit) {
                        null
                    } else {
                        withTimeoutOrNull(4500L) {
                            CoreBetaExtractor.extractStreams(
                                tmdbId = tmdbId,
                                imdbId = resolvedImdb,
                                title = title,
                                year = year,
                                isMovie = isMovie,
                                seasonNumber = seasonNumber,
                                episodeNumber = episodeNumber,
                                preferredAudio = preferredAudio
                            )
                        }
                    }
                }
            } else null

            val hdDoneWatcher = async {
                hdHubDirectJob.await()
                firstHdSignal.complete(Unit)
            }

            // Wait until HDHub Direct API (1080p/2160p) responds
            firstHdSignal.await()
            hdDoneWatcher.cancel()

            // Brief grace window so CoreBeta joins the very first quality/server list
            val hdLinks = if (hdHubDirectJob.isCompleted) {
                hdHubDirectJob.await()
            } else {
                withTimeoutOrNull(350L) { hdHubDirectJob.await() }.orEmpty()
            }
            val w2mRes = if (way2MoviesJob.isCompleted) {
                way2MoviesJob.await()
            } else {
                withTimeoutOrNull(180L) { way2MoviesJob.await() }
            }
            val w2mImdbRes = when {
                w2mWithImdbJob == null -> null
                w2mWithImdbJob.isCompleted -> w2mWithImdbJob.await()
                else -> withTimeoutOrNull(if (hdLinks.isEmpty()) 2500L else 250L) { w2mWithImdbJob.await() }
            }
            val w2mLinks = (w2mRes?.streamLinks.orEmpty() + w2mImdbRes?.streamLinks.orEmpty()).distinctBy { it.url }
            val w2mSubs = (w2mRes?.subtitles.orEmpty() + w2mImdbRes?.subtitles.orEmpty()).distinctBy { it.url }

            val mergedFastLinks = hdLinks + w2mLinks
            if (mergedFastLinks.isNotEmpty()) {
                val introDbSegments = if (!isMovie && seasonNumber > 0 && episodeNumber > 0) {
                    withTimeoutOrNull(1800L) {
                        IntroDbClient.fetchSegments(resolvedImdb, seasonNumber, episodeNumber)
                    }
                } else null
                val built = buildFinalExtractResult(
                    rawLinks = mergedFastLinks,
                    rawSubs = w2mSubs,
                    isAnime = isAnime,
                    preferredAudio = preferredAudio,
                    introSkip = introDbSegments?.intro?.toRangePair(),
                    outroSkip = introDbSegments?.outro?.toRangePair(),
                    lastWorkingKey = lastWorkingKey,
                    isMovie = isMovie,
                    dataSaverEnabled = dataSaverEnabled
                )
                if (built != null) {
                    fastWinner.complete(built)
                    // Background enrich RAM cache + push live to active Player Server/Quality Switcher!
                    resolverScope.async {
                        try {
                            val fullHd = hdHubDirectJob.await()
                            val fullW2mRes = way2MoviesJob.await()
                            val fullW2mImdbRes = w2mWithImdbJob?.await()
                            val fullW2m = (fullW2mRes?.streamLinks.orEmpty() + fullW2mImdbRes?.streamLinks.orEmpty()).distinctBy { it.url }
                            val fullSubs = (fullW2mRes?.subtitles.orEmpty() + fullW2mImdbRes?.subtitles.orEmpty()).distinctBy { it.url }
                            val fullLinks = fullHd + fullW2m
                            if (fullLinks.isNotEmpty()) {
                                buildFinalExtractResult(
                                    rawLinks = fullLinks,
                                    rawSubs = fullSubs,
                                    isAnime = isAnime,
                                    preferredAudio = preferredAudio,
                                    introSkip = built.introSkip,
                                    outroSkip = built.outroSkip,
                                    lastWorkingKey = lastWorkingKey,
                                    isMovie = isMovie,
                                    dataSaverEnabled = dataSaverEnabled
                                )?.let { enriched ->
                                    cacheResult(cacheKey, enriched)
                                    _liveEnrichedStreams.tryEmit(
                                        LiveEnrichmentEvent(
                                            tmdbId = tmdbId,
                                            isMovie = isMovie,
                                            seasonNumber = seasonNumber,
                                            episodeNumber = episodeNumber,
                                            result = enriched
                                        )
                                    )
                                }
                            }
                        } catch (_: Exception) {}
                    }
                    return@async built
                }
            }
            null
        }

        // Smart Quality-First Fallback Timer:
        // If HDHub (1080p/2160p) + Pengu haven't finished within 1.75s, promote CoreBeta (Fast 720p/1080p) immediately
        // so playback NEVER stalls — and when HDHub/Pengu finish a moment later, push 1080p/4K live into the switcher!
        val fastFallbackTimerJob = async {
            if (tmdbId > 0 || imdbId.isNotBlank() || title.isNotBlank()) {
                kotlinx.coroutines.delay(1750L)
                if (!fastWinner.isCompleted) {
                    val w2mRes = if (way2MoviesJob.isCompleted) way2MoviesJob.await() else withTimeoutOrNull(450L) { way2MoviesJob.await() }
                    if (w2mRes != null && w2mRes.streamLinks.isNotEmpty()) {
                        buildFinalExtractResult(
                            rawLinks = w2mRes.streamLinks,
                            rawSubs = w2mRes.subtitles,
                            isAnime = isAnime,
                            preferredAudio = preferredAudio,
                            introSkip = null,
                            outroSkip = null,
                            isMovie = isMovie,
                            dataSaverEnabled = dataSaverEnabled
                        )?.let { fastWinner.complete(it) }
                    }
                }
            }
        }

        // Watcher: if all fast tracks finish without completing fastWinner, unblock fastWinner
        val fastWatcherJob = async {
            val cRes = fastImdbApisJob.await()
            val w2mRes = way2MoviesJob.await()
            val wRes = workerJob.await()
            val jRes = justAnimeJob.await()
            val fallbackFast = cRes ?: w2mRes?.let {
                buildFinalExtractResult(
                    rawLinks = it.streamLinks,
                    rawSubs = it.subtitles,
                    isAnime = isAnime,
                    preferredAudio = preferredAudio,
                    introSkip = null,
                    outroSkip = null,
                    isMovie = isMovie,
                    dataSaverEnabled = dataSaverEnabled
                )
            } ?: wRes ?: jRes?.let {
                buildFinalExtractResult(
                    rawLinks = it.streamLinks,
                    rawSubs = it.subtitles,
                    isAnime = isAnime,
                    preferredAudio = preferredAudio,
                    introSkip = it.introSkip,
                    outroSkip = it.outroSkip,
                    isMovie = isMovie,
                    dataSaverEnabled = dataSaverEnabled
                )
            }
            fastWinner.complete(fallbackFast)
        }

        // Wait for the Quality-First winning stream!
        val winningFastResult = fastWinner.await()
        fastWatcherJob.cancel()
        fastFallbackTimerJob.cancel()

        if (winningFastResult != null && winningFastResult.streamLinks.isNotEmpty()) {
            workerJob.cancel()
            cacheResult(cacheKey, winningFastResult)
            // Enrich cache & push newly arrived 1080p/2160p/720p links live to the Player's Server/Quality list
            resolverScope.async {
                try {
                    val fullW2m = way2MoviesJob.await()?.streamLinks.orEmpty()
                    val imdbRes = fastImdbApisJob.await()
                    val extraLinks = (imdbRes?.streamLinks.orEmpty()) + (imdbRes?.downloadLinks.orEmpty()) + fullW2m
                    val mergedAll = (winningFastResult.streamLinks + extraLinks).distinctBy { it.url }
                    if (mergedAll.size > winningFastResult.streamLinks.size) {
                        buildFinalExtractResult(
                            rawLinks = mergedAll,
                            rawSubs = winningFastResult.subtitleTracks + (imdbRes?.subtitleTracks.orEmpty()),
                            isAnime = isAnime,
                            preferredAudio = preferredAudio,
                            introSkip = winningFastResult.introSkip,
                            outroSkip = winningFastResult.outroSkip,
                            isMovie = isMovie,
                            dataSaverEnabled = dataSaverEnabled
                        )?.let { enriched ->
                            cacheResult(cacheKey, enriched)
                            _liveEnrichedStreams.tryEmit(
                                LiveEnrichmentEvent(
                                    tmdbId = tmdbId,
                                    isMovie = isMovie,
                                    seasonNumber = seasonNumber,
                                    episodeNumber = episodeNumber,
                                    result = enriched
                                )
                            )
                        }
                    }
                } catch (_: Exception) {}
            }
            return@coroutineScope winningFastResult
        }

        // 4. Deep Fallback (only reached if Way2Movies + Worker + Pengu + HDHubDirectApi + JustAnime all returned 0 streams)
        onStatusUpdate?.invoke("⚡ Optimizing Direct HD Stream...")
        val resolvedImdbId = imdbDeferred.await()

        val hdHubVegaRes = if (tmdbId > 0 || title.isNotBlank() || resolvedImdbId.startsWith("tt")) {
            withTimeoutOrNull(6500L) {
                CoreGammaExtractor.extractStreams(
                    tmdbId = tmdbId,
                    imdbId = resolvedImdbId,
                    title = title,
                    year = year,
                    isMovie = isMovie,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    preferredAudio = preferredAudio
                )
            }
        } else {
            null
        }

        val combinedLinks = mutableListOf<ExtractedStreamLink>()
        val combinedSubtitles = mutableListOf<ExtractedSubtitleTrack>()

        hdHubVegaRes?.let {
            combinedLinks.addAll(it.streamLinks)
            combinedSubtitles.addAll(it.subtitles)
        }

        var webExtracted: ExtractResult? = null
        if (combinedLinks.isEmpty() && trimmedEmbed.startsWith("http")) {
            webExtracted = withTimeoutOrNull(6500L) {
                CoreOmegaExtractor(context).extract(trimmedEmbed)
            }
            if (webExtracted != null) {
                if (webExtracted.streamLinks.isNotEmpty()) {
                    combinedLinks.addAll(webExtracted.streamLinks)
                } else if (webExtracted.url.isNotBlank()) {
                    val q = CoreBetaExtractor.inferQualityFromUrl(webExtracted.url)
                    combinedLinks.add(
                        ExtractedStreamLink(
                            id = "web_sniffer_0",
                            name = "$q · Hindi / Original",
                            quality = q,
                            url = webExtracted.url,
                            type = if (webExtracted.url.contains(".mp4", ignoreCase = true)) "mp4" else "hls",
                            audio = "Hindi Dub",
                            headers = webExtracted.headers,
                            subtitles = webExtracted.subtitleTracks
                        )
                    )
                }
                combinedSubtitles.addAll(webExtracted.subtitleTracks)
            }
        }

        val fallbackResult = buildFinalExtractResult(
            rawLinks = combinedLinks,
            rawSubs = combinedSubtitles,
            isAnime = isAnime,
            preferredAudio = preferredAudio,
            introSkip = webExtracted?.introSkip,
            outroSkip = webExtracted?.outroSkip,
            lastWorkingKey = lastWorkingKey,
            isMovie = isMovie,
            dataSaverEnabled = dataSaverEnabled
        )

        if (fallbackResult != null) {
            cacheResult(cacheKey, fallbackResult)
        }
        fallbackResult
    }

    private fun rememberLastWorkingKey(context: Context, isMovie: Boolean, tmdbId: Int): String? {
        return try {
            LastWorkingSourceStore.get(context, isMovie, tmdbId)
        } catch (_: Exception) {
            null
        }
    }

    private fun buildFinalExtractResult(
        rawLinks: List<ExtractedStreamLink>,
        rawSubs: List<ExtractedSubtitleTrack>,
        isAnime: Boolean,
        preferredAudio: String,
        introSkip: Pair<Long, Long>?,
        outroSkip: Pair<Long, Long>?,
        lastWorkingKey: String? = null,
        isMovie: Boolean = true,
        dataSaverEnabled: Boolean = false
    ): ExtractResult? {
        if (rawLinks.isEmpty()) return null

        val cleanedLinks = rawLinks.distinctBy { it.url }.map { link ->
            val cleanQuality = link.quality.ifBlank { "1080p" }
            val cleanAudio = link.audio.ifBlank { "Original" }
            val sizeSuffix = if (link.sizeLabel.isNotBlank()) " • ${link.sizeLabel}" else ""
            val displayName = when {
                link.name.startsWith("Server ", ignoreCase = true) -> link.name
                link.cdnHost.startsWith("Server ", ignoreCase = true) -> "${link.cdnHost} • $cleanAudio ($cleanQuality)$sizeSuffix"
                link.id.startsWith("pengu_", ignoreCase = true) -> "Pengu Server • $cleanAudio ($cleanQuality)$sizeSuffix"
                link.id.startsWith("justanime_", ignoreCase = true) -> {
                    val srvTag = link.cdnHost.ifBlank { "Anime HD" }.replaceFirstChar { it.uppercase() }
                    "$srvTag • $cleanAudio ($cleanQuality)"
                }
                link.cdnHost.isNotBlank() -> "${link.cdnHost} • $cleanAudio ($cleanQuality)$sizeSuffix"
                else -> "$cleanQuality · $cleanAudio$sizeSuffix"
            }
            link.copy(name = displayName)
        }

        val streamCandidatesRaw = cleanedLinks.filter { !it.isDownloadOnly }.ifEmpty { cleanedLinks }
        val streamCandidates = if (dataSaverEnabled) {
            com.example.data.DataSaverManager.filterLinksForDataSaver(streamCandidatesRaw, isMovie)
        } else {
            streamCandidatesRaw
        }
        val downloadCandidates = if (dataSaverEnabled) {
            com.example.data.DataSaverManager.filterLinksForDataSaver(cleanedLinks, isMovie)
        } else {
            cleanedLinks
        }

        val rankedStreamLinksRaw = rankUnifiedStreams(
            links = streamCandidates,
            isAnime = isAnime,
            preferredAudio = preferredAudio,
            dataSaverEnabled = dataSaverEnabled
        )
        // Promote last working source (query-string stripped) when not known dead
        val rankedStreamLinks = if (!lastWorkingKey.isNullOrBlank()) {
            val match = rankedStreamLinksRaw.firstOrNull {
                LastWorkingSourceStore.urlKeyOf(it.url) == lastWorkingKey && !StreamValidator.isKnownDead(it.url)
            }
            if (match != null) listOf(match) + rankedStreamLinksRaw.filter { it.url != match.url }
            else rankedStreamLinksRaw
        } else {
            rankedStreamLinksRaw
        }

        val rankedDownloadLinks = rankForDownload(
            links = downloadCandidates,
            isAnime = isAnime,
            preferredAudio = preferredAudio,
            dataSaverEnabled = dataSaverEnabled
        )

        val winningLink = rankedStreamLinks.first()

        val mergedSubs = (winningLink.subtitles +
            rawSubs +
            cleanedLinks.flatMap { it.subtitles })
            .distinctBy { it.url }

        val enrichedStreamLinks = rankedStreamLinks.map { link ->
            if (link.subtitles.isEmpty() && mergedSubs.isNotEmpty()) {
                link.copy(subtitles = mergedSubs)
            } else {
                link
            }
        }

        val enrichedDownloadLinks = rankedDownloadLinks.map { link ->
            if (link.subtitles.isEmpty() && mergedSubs.isNotEmpty()) {
                link.copy(subtitles = mergedSubs)
            } else {
                link
            }
        }

        return ExtractResult(
            url = winningLink.url,
            headers = winningLink.headers,
            subtitles = mergedSubs.map { it.url },
            subtitleTracks = mergedSubs,
            streamLinks = enrichedStreamLinks,
            downloadLinks = enrichedDownloadLinks,
            introSkip = introSkip,
            outroSkip = outroSkip,
            sourceName = winningLink.name.ifBlank { "${winningLink.quality.ifBlank { "1080p" }} • ${winningLink.audio.ifBlank { "HD" }}" }
        )
    }

    private fun cacheResult(key: String, result: ExtractResult) {
        if (memoryCache.size > 120) {
            val oldestKey = memoryCache.entries.minByOrNull { it.value.timestampMs }?.key
            if (oldestKey != null) memoryCache.remove(oldestKey)
        }
        memoryCache[key] = CachedResolveEntry(System.currentTimeMillis(), result)
    }

    /**
     * Calls the Cloudflare Worker Backend (`/api/v1/direct-streams`) with HMAC-SHA256 + Vault v2 encryption,
     * decrypts `encrypted_vault` strictly in RAM, and parses `streamLinks`, `downloadLinks`, and `subtitles`.
     */
    private fun fetchFromCloudflareWorkerBackend(
        context: Context,
        tmdbId: Int,
        imdbId: String,
        anilistId: Int,
        title: String,
        year: String,
        isMovie: Boolean,
        isAnime: Boolean,
        seasonNumber: Int,
        episodeNumber: Int,
        preferredAudio: String
    ): ExtractResult? {
        try {
            val workerBase = AppSecurityUtil.getWorkerBaseUrl().trimEnd('/')
            if (!workerBase.startsWith("https://")) return null

            val mediaType = when {
                isAnime -> "anime"
                isMovie -> "movie"
                else -> "tv"
            }
            val encodedTitle = URLEncoder.encode(title, "UTF-8")
            val endpointUrl = buildString {
                append(workerBase).append("/api/v1/direct-streams?")
                append("tmdbId=").append(tmdbId)
                append("&imdbId=").append(URLEncoder.encode(imdbId, "UTF-8"))
                append("&anilistId=").append(anilistId)
                append("&title=").append(encodedTitle)
                append("&year=").append(URLEncoder.encode(year, "UTF-8"))
                append("&type=").append(mediaType)
                append("&isAnime=").append(if (isAnime) "1" else "0")
                append("&season=").append(seasonNumber)
                append("&episode=").append(episodeNumber)
                append("&audio=").append(URLEncoder.encode(preferredAudio, "UTF-8"))
            }

            val httpUrl = endpointUrl.toHttpUrlOrNull() ?: return null
            val reqBuilder = Request.Builder().url(httpUrl).get()
            AppSecurityUtil.attachSecureWorkerHeaders(reqBuilder, httpUrl, "GET", context)

            val rawResponse = workerHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string().orEmpty()
            }
            if (!rawResponse.trim().startsWith("{")) return null

            val outerJson = JSONObject(rawResponse)
            val payloadJson: JSONObject = if (outerJson.has("encrypted_vault")) {
                val decryptedStr = AppSecurityUtil.decryptVaultPayload(
                    outerJson.optString("encrypted_vault", ""),
                    outerJson.optString("vault_ts", "")
                ) ?: return null
                if (!decryptedStr.trim().startsWith("{")) return null
                JSONObject(decryptedStr)
            } else {
                outerJson
            }

            if (payloadJson.optString("status") == "empty") return null

            val subtitles = parseSubtitleArray(payloadJson.optJSONArray("subtitles"))
            val streamLinks = parseStreamLinksArray(payloadJson.optJSONArray("streamLinks"), subtitles)
            if (streamLinks.isEmpty()) return null

            val downloadLinks = parseStreamLinksArray(payloadJson.optJSONArray("downloadLinks"), subtitles)
                .ifEmpty { rankForDownload(streamLinks, isAnime, preferredAudio) }

            val winning = streamLinks.first()
            val topHeaders = parseHeadersMap(payloadJson.optJSONObject("headers")).ifEmpty { winning.headers }

            val introSkip = parseSkipPair(payloadJson.optJSONArray("introSkip"))
            val outroSkip = parseSkipPair(payloadJson.optJSONArray("outroSkip"))

            return ExtractResult(
                url = payloadJson.optString("url", winning.url).ifBlank { winning.url },
                headers = topHeaders,
                subtitles = subtitles.map { it.url },
                subtitleTracks = subtitles,
                streamLinks = streamLinks,
                downloadLinks = downloadLinks,
                introSkip = introSkip,
                outroSkip = outroSkip,
                sourceName = payloadJson.optString(
                    "sourceName",
                    "${winning.quality.ifBlank { "1080p" }} • ${winning.audio.ifBlank { "HD" }}"
                )
            )
        } catch (_: Exception) {
            return null
        }
    }

    private fun parseStreamLinksArray(
        arr: JSONArray?,
        defaultSubs: List<ExtractedSubtitleTrack>
    ): List<ExtractedStreamLink> {
        if (arr == null) return emptyList()
        val list = mutableListOf<ExtractedStreamLink>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url", "").trim()
            if (!url.startsWith("http")) continue
            val linkSubs = parseSubtitleArray(obj.optJSONArray("subtitles")).ifEmpty { defaultSubs }
            list.add(
                ExtractedStreamLink(
                    id = obj.optString("id", "edge_$i"),
                    name = obj.optString("name", "1080p · Multi-Audio (Hindi)"),
                    quality = obj.optString("quality", "1080p"),
                    url = url,
                    type = obj.optString("type", if (url.contains(".m3u8", ignoreCase = true)) "hls" else "mp4"),
                    audio = obj.optString("audio", "Multi-Audio (Hindi)"),
                    headers = parseHeadersMap(obj.optJSONObject("headers")),
                    subtitles = linkSubs,
                    sizeBytes = obj.optLong("sizeBytes", 0L),
                    sizeLabel = obj.optString("sizeLabel", ""),
                    codec = obj.optString("codec", ""),
                    cdnHost = obj.optString("cdnHost", ""),
                    isDownloadOnly = obj.optBoolean("isDownloadOnly", false)
                )
            )
        }
        return list
    }

    private fun parseSubtitleArray(arr: JSONArray?): List<ExtractedSubtitleTrack> {
        if (arr == null) return emptyList()
        val list = mutableListOf<ExtractedSubtitleTrack>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url", "").trim()
            if (!url.startsWith("http")) continue
            list.add(
                ExtractedSubtitleTrack(
                    url = url,
                    lang = obj.optString("lang", "English").ifBlank { "English" },
                    isDefault = obj.optBoolean("isDefault", i == 0)
                )
            )
        }
        return list
    }

    private fun parseHeadersMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val map = mutableMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k, "")
            if (v.isNotBlank()) map[k] = v
        }
        return map
    }

    private fun parseSkipPair(arr: JSONArray?): Pair<Long, Long>? {
        if (arr == null || arr.length() < 2) return null
        val start = arr.optLong(0, -1L)
        val end = arr.optLong(1, -1L)
        return if (start >= 0L && end > start) Pair(start, end) else null
    }

    /**
     * Quality-First Smart Stream Ranking (v5.0 — True 1080p & 2160p 4K Priority):
     * - Auto-plays crisp 1080p (HDHub Direct API / Pengu) #1
     * - Keeps 2160p (4K) directly selectable at the top of Quality/Server switcher (never hidden!)
     * - Keeps CoreBeta (S31/S46/S42) as ultra-fast backup / low-data option
     */
    fun rankUnifiedStreams(
        links: List<ExtractedStreamLink>,
        isAnime: Boolean,
        preferredAudio: String = "hi",
        dataSaverEnabled: Boolean = false
    ): List<ExtractedStreamLink> {
        val prefersHindi = preferredAudio.startsWith("hi", ignoreCase = true)
        return links.sortedWith(
            compareBy<ExtractedStreamLink> { link ->
                // Step 1: Only push explicit download-only links to the bottom
                if (link.isDownloadOnly) 1 else 0
            }.thenBy { link ->
                // Step 2: Audio Language priority (Multi-Audio Hindi & Hindi Dub #1)
                val audioLower = link.audio.lowercase()
                when {
                    prefersHindi && (audioLower.contains("hindi") || audioLower.contains("multi") || audioLower.contains("dual")) -> 0
                    audioLower.contains("hindi") || audioLower.contains("multi") -> 1
                    isAnime && audioLower.contains("dub") -> 2
                    isAnime && audioLower.contains("sub") -> 3
                    audioLower.contains("eng") || audioLower.contains("orig") || audioLower.contains("dub") -> 4
                    else -> 5
                }
            }.thenBy { link ->
                // Step 3: True Resolution Priority (under Data Saver: keep 720p/1080p at tier 0 so S31/S42 & lightest size win)
                val q = link.quality.uppercase()
                val urlLower = link.url.lowercase()
                val isCapped720 = urlLower.contains("/720/")
                if (dataSaverEnabled) {
                    when {
                        q.contains("720") || isCapped720 || q.contains("1080") || q == "FHD" -> 0
                        q.contains("AUTO") -> 1
                        q.contains("480") -> 2
                        q.contains("2160") || q.contains("4K") || q.contains("UHD") -> 4
                        else -> 3
                    }
                } else {
                    when {
                        !isCapped720 && (q.contains("1080") || q == "FHD") -> 0
                        q.contains("2160") || q.contains("4K") || q.contains("UHD") -> 1
                        q.contains("720") || isCapped720 -> 2
                        q.contains("AUTO") -> 3
                        q.contains("480") -> 4
                        else -> 5
                    }
                }
            }.thenBy { link ->
                // Step 4: Provider & CDN Reliability within the same resolution tier
                val idLower = link.id.lowercase()
                val cdnLower = link.cdnHost.lowercase()
                if (isAnime) {
                    if (prefersHindi) {
                        when {
                            idLower.startsWith("w2m_s31_") -> 0
                            idLower.startsWith("hdhub_api_") -> 1
                            idLower.startsWith("w2m_s46_") -> 2
                            idLower.startsWith("w2m_s42_") -> 3
                            idLower.startsWith("w2m_") -> 4
                            idLower.startsWith("pengu_") -> 5
                            idLower.startsWith("justanime_momo") -> 6
                            idLower.startsWith("justanime_calm") -> 7
                            idLower.startsWith("justanime_animegg") -> 8
                            idLower.startsWith("justanime_gigi") -> 9
                            else -> 10
                        }
                    } else {
                        when {
                            idLower.startsWith("justanime_momo") -> 0
                            idLower.startsWith("justanime_calm") -> 1
                            idLower.startsWith("justanime_animegg") -> 2
                            idLower.startsWith("justanime_gigi") -> 3
                            idLower.startsWith("hdhub_api_") -> 4
                            idLower.startsWith("pengu_") -> 5
                            idLower.startsWith("w2m_s31_") -> 6
                            idLower.startsWith("w2m_s46_") -> 7
                            idLower.startsWith("w2m_s42_") -> 8
                            idLower.startsWith("w2m_") -> 9
                            else -> 10
                        }
                    }
                } else if (dataSaverEnabled) {
                    when {
                        idLower.startsWith("w2m_s31_") -> 0
                        idLower.startsWith("w2m_s46_") -> 1
                        idLower.startsWith("w2m_s42_") -> 2
                        idLower.startsWith("pengu_") -> 3
                        idLower.startsWith("w2m_") -> 4
                        idLower.startsWith("hdhub_api_") -> 5
                        idLower.startsWith("hdhub_") -> 6
                        else -> 7
                    }
                } else {
                    when {
                        idLower.startsWith("hdhub_api_") && (cdnLower.contains("r2") || cdnLower.contains("pixeldrain") || cdnLower.contains("fsl") || cdnLower.contains("cinejoy")) -> 0
                        idLower.startsWith("hdhub_api_") -> 1
                        idLower.startsWith("pengu_") -> 2
                        idLower.startsWith("w2m_s31_") -> 3
                        idLower.startsWith("w2m_s46_") -> 4
                        idLower.startsWith("w2m_s42_") -> 5
                        idLower.startsWith("w2m_") -> 6
                        idLower.startsWith("hdhub_") -> 7
                        else -> 8
                    }
                }
            }.thenBy { link ->
                // Step 5: Prefer lighter, quick-seeking file sizes within the same quality (e.g. 800MB-3.2GB for 1080p)
                if (dataSaverEnabled) {
                    if (link.sizeBytes > 0L) link.sizeBytes else Long.MAX_VALUE
                } else {
                    if (link.sizeBytes in 100_000_000L..4_500_000_000L) link.sizeBytes else Long.MAX_VALUE
                }
            }
        )
    }

    /**
     * Fast Direct Download Ranking (`filmsnaps` `downloadRank.ts`):
     * Prioritizes direct `.mp4` / `.mkv` files on high-speed CDNs (`Server 31 HakunaMatata MP4`, `PixelDrain`, `Cloudflare R2`, `FSLv2`, `10Gbps`)
     * with Multi-Audio / Hindi and known file sizes so downloads run at maximum parallel HTTP Range speed.
     */
    fun rankForDownload(
        links: List<ExtractedStreamLink>,
        isAnime: Boolean,
        preferredAudio: String = "hi",
        dataSaverEnabled: Boolean = false
    ): List<ExtractedStreamLink> {
        val prefersHindi = preferredAudio.startsWith("hi", ignoreCase = true)
        return links.sortedWith(
            compareBy<ExtractedStreamLink> { link ->
                // Step 1: Prefer Direct MP4/MKV file over segmented HLS for 5x faster multi-connection downloading
                if (link.type.equals("mp4", ignoreCase = true)) 0 else 1
            }.thenBy { link ->
                // Step 2: Prefer Hindi / Multi-Audio
                val audioLower = link.audio.lowercase()
                when {
                    prefersHindi && (audioLower.contains("hindi") || audioLower.contains("multi") || audioLower.contains("dual")) -> 0
                    audioLower.contains("hindi") || audioLower.contains("multi") -> 1
                    else -> 2
                }
            }.thenBy { link ->
                // Step 3: Prefer high-throughput direct download CDNs (Server 31 MP4, PixelDrain, FSLv2, 10Gbps, Pengu, Cloudflare R2)
                val cdnLower = link.cdnHost.lowercase()
                val idLower = link.id.lowercase()
                when {
                    idLower.startsWith("w2m_s31_") -> 0
                    dataSaverEnabled && idLower.startsWith("w2m_s42_") -> 1
                    cdnLower.contains("pixeldrain") -> if (dataSaverEnabled) 2 else 1
                    cdnLower.contains("fsl") -> if (dataSaverEnabled) 3 else 2
                    cdnLower.contains("10gbps") -> if (dataSaverEnabled) 4 else 3
                    idLower.startsWith("pengu_") -> if (dataSaverEnabled) 5 else 4
                    cdnLower.contains("r2") -> if (dataSaverEnabled) 6 else 5
                    idLower.startsWith("hdhub_api_") -> if (dataSaverEnabled) 7 else 6
                    idLower.startsWith("w2m_") -> if (dataSaverEnabled) 8 else 7
                    else -> 9
                }
            }.thenBy { link ->
                // Step 4: Prefer links with exact known videoSize bytes (smallest first under Data Saver)
                if (dataSaverEnabled) {
                    if (link.sizeBytes > 0L) link.sizeBytes else Long.MAX_VALUE
                } else {
                    if (link.sizeBytes > 0L) 0L else 1L
                }
            }
        )
    }
}
