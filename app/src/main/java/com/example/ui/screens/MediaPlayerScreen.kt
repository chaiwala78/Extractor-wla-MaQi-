package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.BorderStroke
import com.example.data.api.StreamingServerConfig
import com.example.ui.theme.BrandRed
import com.example.ui.theme.ContrastOnBrand
import com.example.ui.theme.DeepGrey
import com.example.ui.theme.LightGreyText
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.LocalThemeColor
import com.example.ui.theme.LocalOnThemeColor
import com.example.ui.theme.MazzardFontFamily
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.Anime
import com.example.data.api.CloudflareConfigManager
import com.example.data.api.StreamParams
import com.example.data.extractor.DirectStreamResolver
import com.example.data.extractor.ExtractResult
import com.example.data.extractor.CoreAlphaExtractor
import com.example.ui.player.MaQiWebViewShield
import com.example.ui.player.MaQiPlayerOpeningOverlay
import com.example.ui.player.NativePlayerScreen
import com.example.ui.player.Play4uEmbedResolver
import com.example.ui.player.Play4uNativeSniffer
import com.example.ui.player.PlayerEpisodeItem
import com.example.ui.theme.rememberHapticFeedback

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Android JavaScript Interface bridge to receive real-time video progress
 * and lifecycle events from iframe embed players (VidLink, postMessage, HTML5 video).
 */
class AndroidPlayerBridge(
    private val onTimeUpdate: (currentTime: Double, duration: Double) -> Unit,
    private val onState: (String) -> Unit,
    private val onReady: () -> Unit = {},
    private val onError: (String) -> Unit = {}
) {
    @JavascriptInterface
    fun onStreamReady() {
        onReady()
    }

    @JavascriptInterface
    fun onStreamError(reason: String?) {
        val safeReason = (reason ?: "stream_unavailable").take(80)
        onError(safeReason)
    }

    @JavascriptInterface
    fun onPlayerTimeUpdate(currentTime: Double, duration: Double) {
        // Validate argument types, length, numeric range (0..86400s), and non-NaN/non-Infinite
        if (!currentTime.isNaN() && !currentTime.isInfinite() && currentTime in 0.0..86400.0) {
            val safeDur = if (duration.isNaN() || duration.isInfinite() || duration < 0.0 || duration > 86400.0) 0.0 else duration
            onTimeUpdate(currentTime, safeDur)
            onReady()
        }
    }

    @JavascriptInterface
    fun onPlayerEvent(event: String?) {
        if (event == null || event.length > 50) return
        val safeEvent = event.trim().lowercase()
        if (safeEvent in listOf("play", "playing", "canplay", "loadedmetadata", "ready")) {
            onReady()
        }
        if (safeEvent in listOf("error", "failed", "unavailable")) {
            onError(safeEvent)
            return
        }
        // Whitelist safe playback lifecycle events only
        if (safeEvent in listOf("play", "playing", "pause", "ended", "timeupdate", "buffering", "seeking", "seeked")) {
            onState(safeEvent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaPlayerScreen(
    title: String,
    episodeInfo: String,
    initialProgressSeconds: Int = 0,
    totalSeconds: Int = 1440,
    onProgressUpdate: (currentSeconds: Int, totalSeconds: Int, currentProvider: String) -> Unit = { _, _, _ -> },
    onClose: () -> Unit,
    anime: Anime? = null,
    recommendations: List<Anime> = emptyList(),
    onEpisodeClick: (Int) -> Unit = {},
    episodeNumber: Int = 1,
    seasonNumber: Int = 1,
    playerType: String = "",
    animeId: Int? = null,
    isCleanMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = rememberHapticFeedback()

    val BrandRed = MaterialTheme.colorScheme.primary
    val PureWhite = Color(0xFFFFFFFF)
    val PureBlack = Color(0xFF000000)
    val LightGreyText = Color(0xFFA3A3A3)

    // Retrieve playback preferences & Smart Auto-Server ordering
    val sharedPrefs = remember(context) { context.getSharedPreferences("aniflux_profile_prefs", Context.MODE_PRIVATE) }
    val effectiveAnimeId = animeId ?: anime?.id ?: 0
    val isMovieBoxTarget = false
    val resolvedMovieBoxSubject: Nothing? = null
    val hasAnimeSeasons = !isMovieBoxTarget && anime?.seasonsData != null && anime.seasonsData.isNotEmpty()
    val dynamicKvServers by CloudflareConfigManager.serversFlow.collectAsState()

    val orderedCandidateServers = remember(anime, seasonNumber, episodeNumber, dynamicKvServers, hasAnimeSeasons, isMovieBoxTarget) {
        val list = mutableListOf<String>()
        if (isMovieBoxTarget || !hasAnimeSeasons) {
            list.add("DIRECT")
        }
        // Separate Play4u options for clear testing: Native (.m3u8 sniffer) and Web (embed)
        if (list.none { it.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true) }) {
            list.add(Play4uEmbedResolver.SERVER_ID)
        }
        if (list.none { it.equals(Play4uEmbedResolver.WEB_SERVER_ID, ignoreCase = true) }) {
            list.add(Play4uEmbedResolver.WEB_SERVER_ID)
        }
        val sKey = seasonNumber.toString()
        val epList = anime?.seasonsData?.get(sKey)
            ?: anime?.seasonsData?.get("1")
            ?: anime?.seasonsData?.values?.firstOrNull()
        val epObj = epList?.firstOrNull { it.epNum == episodeNumber } ?: epList?.firstOrNull()
        if (epObj != null && !epObj.server1.isNullOrBlank()) {
            list.add("SERVER1")
        }
        val kvOrdered = CloudflareConfigManager.getOrderedServerIds(context)
            .filter { !it.startsWith("DIRECT", ignoreCase = true) && !Play4uEmbedResolver.isPlay4uServerId(it) }
        for (srv in kvOrdered) {
            if (list.none { it.equals(srv, ignoreCase = true) }) {
                list.add(srv)
            }
        }
        if (hasAnimeSeasons && list.none { it.equals("DIRECT", ignoreCase = true) }) {
            list.add("DIRECT")
        }
        if (list.isEmpty()) {
            list.add("DIRECT")
        }
        list
    }

    val initialServer = remember(playerType, orderedCandidateServers, hasAnimeSeasons, isMovieBoxTarget) {
        when {
            playerType.equals(Play4uEmbedResolver.WEB_SERVER_ID, ignoreCase = true) -> Play4uEmbedResolver.WEB_SERVER_ID
            playerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true) -> Play4uEmbedResolver.SERVER_ID
            isMovieBoxTarget -> "DIRECT"
            playerType.equals("MOVIEBOX_DIRECT", ignoreCase = true) -> "DIRECT"
            playerType.isNotBlank() -> playerType
            hasAnimeSeasons -> orderedCandidateServers.firstOrNull {
                !it.equals("DIRECT", ignoreCase = true) && !Play4uEmbedResolver.isPlay4uServerId(it)
            } ?: "SERVER1"
            else -> "DIRECT"
        }
    }
    var activePlayerType by remember(initialServer) { mutableStateOf(initialServer) }

    // Track Guest & User Media Play Activity on Edge Telemetry Engine
    LaunchedEffect(title, activePlayerType, seasonNumber, episodeNumber) {
        if (title.isNotBlank()) {
            val isMovie = anime?.type.equals("Movie", ignoreCase = true) ||
                episodeInfo.contains("Movie", ignoreCase = true)
            val epLabel = if (isMovie) "Movie" else "S${seasonNumber} E${episodeNumber}"
            com.example.data.analytics.DeviceTelemetryManager.trackMediaPlay(
                context = context,
                title = title,
                category = if (isMovie) "Movie" else "Series",
                server = activePlayerType,
                episodeInfo = epLabel
            )
        }
    }

    var isWebLoading by remember { mutableStateOf(true) }
    var streamConfirmedReady by remember { mutableStateOf(false) }
    val failedServers = remember { mutableStateListOf<String>() }
    var isFallbackSwitching by remember { mutableStateOf(false) }
    var overlayStepIndex by remember { mutableIntStateOf(1) }
    var overlayStatusText by remember { mutableStateOf("⚡ Scanning fastest servers for your network...") }
    var latencyPingBadge by remember { mutableStateOf<String?>(null) }
    var fallbackSignalCounter by remember { mutableIntStateOf(0) }
    var lastFallbackReason by remember { mutableStateOf("") }

    // Universal progress tracking state (reset cleanly per episode)
    var currentPlaybackSeconds by remember(animeId, seasonNumber, episodeNumber) { mutableIntStateOf(initialProgressSeconds) }
    var playbackDurationSeconds by remember(animeId, seasonNumber, episodeNumber) { mutableIntStateOf(if (totalSeconds > 0) totalSeconds else 1440) }
    var lastSavedSeconds by remember(animeId, seasonNumber, episodeNumber) { mutableIntStateOf(-1) }
    var isVideoPaused by remember(animeId, seasonNumber, episodeNumber) { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // JavaScript Bridge instance
    val playerBridge: AndroidPlayerBridge = remember {
        AndroidPlayerBridge(
            onTimeUpdate = { cur, dur ->
                val curSec = cur.toInt()
                val durSec = dur.toInt()
                if (curSec >= 0) {
                    currentPlaybackSeconds = curSec
                    isVideoPaused = false
                    streamConfirmedReady = true
                    isFallbackSwitching = false
                    overlayStepIndex = 3
                    isWebLoading = false
                    CloudflareConfigManager.recordServerSuccess(context, activePlayerType)
                }
                if (durSec > 0) {
                    playbackDurationSeconds = durSec
                }
            },
            onState = { state ->
                if (state == "pause") {
                    isVideoPaused = true
                } else if (state == "play" || state == "playing") {
                    isVideoPaused = false
                    streamConfirmedReady = true
                    isFallbackSwitching = false
                    overlayStepIndex = 3
                    isWebLoading = false
                    CloudflareConfigManager.recordServerSuccess(context, activePlayerType)
                }
            },
            onReady = {
                coroutineScope.launch {
                    streamConfirmedReady = true
                    isFallbackSwitching = false
                    overlayStepIndex = 3
                    overlayStatusText = "✨ Stream Locked • Starting playback..."
                    CloudflareConfigManager.recordServerSuccess(context, activePlayerType)
                    delay(220)
                    isWebLoading = false
                }
            },
            onError = { reason ->
                coroutineScope.launch {
                    if (!streamConfirmedReady) {
                        lastFallbackReason = reason
                        fallbackSignalCounter++
                    }
                }
            }
        )
    }

    // Universal native heartbeat tracker (works for any provider, including sandboxed cross-domain iframes)
    LaunchedEffect(isWebLoading, isVideoPaused) {
        if (!isWebLoading && !isVideoPaused) {
            // Buffer grace period
            delay(2000)
            while (true) {
                delay(1000)
                currentPlaybackSeconds++
                // Periodically persist progress every 3-4 seconds of watching
                if (kotlin.math.abs(currentPlaybackSeconds - lastSavedSeconds) >= 3) {
                    lastSavedSeconds = currentPlaybackSeconds
                    onProgressUpdate(currentPlaybackSeconds, playbackDurationSeconds, activePlayerType)
                }
            }
        }
    }

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var rendererCrashed by remember { mutableStateOf(false) }
    var autoRecoveryAttempted by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val isInPipMode by com.example.util.PipManager.isInPipMode.collectAsState()
    val activityRef = remember(context) { context.findActivity() }

    LaunchedEffect(isVideoPaused, isWebLoading) {
        com.example.util.PipManager.setVideoPlaying(activityRef, !isVideoPaused && !isWebLoading)
    }

    var webBackControlsVisible by remember { mutableStateOf(true) }
    var webBackControlsTouchKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(isWebLoading, webBackControlsTouchKey, activePlayerType) {
        if (!activePlayerType.equals("DIRECT", ignoreCase = true) && !isWebLoading) {
            webBackControlsVisible = true
            delay(3200L)
            webBackControlsVisible = false
        } else {
            webBackControlsVisible = true
        }
    }

    // Lock to landscape and strictly hide status bar (battery/clock/network) & navigation bar during playback
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        if (activity != null) {
            val window = activity.window
            val decorView = window.decorView

            // Dynamic rotation to responsive landscape
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            // Enter fully immersive mode immediately and after orientation transition settles
            com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activity, true)
            decorView.postDelayed({
                if (com.example.ui.theme.AppThemeConfig.isFullscreenPlayerActive.value) {
                    com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activity, true)
                }
            }, 120L)
            decorView.postDelayed({
                if (com.example.ui.theme.AppThemeConfig.isFullscreenPlayerActive.value) {
                    com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activity, true)
                }
            }, 350L)

            @Suppress("DEPRECATION")
            val sysUiListener = android.view.View.OnSystemUiVisibilityChangeListener { visibility ->
                val isFullscreenHidden = (visibility and android.view.View.SYSTEM_UI_FLAG_FULLSCREEN) != 0 &&
                    (visibility and android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) != 0
                if (!isFullscreenHidden && com.example.ui.theme.AppThemeConfig.isFullscreenPlayerActive.value) {
                    decorView.postDelayed({
                        if (com.example.ui.theme.AppThemeConfig.isFullscreenPlayerActive.value) {
                            com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activity, true)
                        }
                    }, 60L)
                }
            }
            @Suppress("DEPRECATION")
            decorView.setOnSystemUiVisibilityChangeListener(sysUiListener)

            val focusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                if (hasFocus && com.example.ui.theme.AppThemeConfig.isFullscreenPlayerActive.value) {
                    com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activity, true)
                }
            }
            decorView.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)

            onDispose {
                @Suppress("DEPRECATION")
                decorView.setOnSystemUiVisibilityChangeListener(null)
                try {
                    decorView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
                } catch (_: Exception) {}
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                com.example.util.PipManager.setVideoPlaying(activity, false)
                // Ensure watch history is saved when exiting player
                onProgressUpdate(currentPlaybackSeconds, playbackDurationSeconds, activePlayerType)
                // Restore status bar and portrait mode
                com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activity, false)
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                try {
                    webViewInstance?.apply {
                        stopLoading()
                        onPause()
                        webChromeClient = null
                        webViewClient = android.webkit.WebViewClient()
                        (parent as? android.view.ViewGroup)?.removeView(this)
                        destroy()
                    }
                    webViewInstance = null
                } catch (e: Exception) {
                    // ignore
                }
            }
        } else {
            onDispose {
                com.example.ui.theme.AppThemeConfig.isFullscreenPlayerActive.value = false
                com.example.util.PipManager.setVideoPlaying(null, false)
                onProgressUpdate(currentPlaybackSeconds, playbackDurationSeconds, activePlayerType)
                try {
                    webViewInstance?.apply {
                        stopLoading()
                        onPause()
                        webChromeClient = null
                        webViewClient = android.webkit.WebViewClient()
                        (parent as? android.view.ViewGroup)?.removeView(this)
                        destroy()
                    }
                    webViewInstance = null
                } catch (e: Exception) {
                    // ignore
                }
            }
        }
    }

    // Lifecycle-aware pause/resume to prevent buffer queue starvation in Chromium (keep playing in PiP!)
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    try {
                        webViewInstance?.onResume()
                    } catch (e: Exception) {
                        // ignore
                    }
                }
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    try {
                        webViewInstance?.onPause()
                    } catch (e: Exception) {
                        // ignore
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Direct embed resolution logic based on movie vs TV series rules
    val rawCandidateId = animeId ?: anime?.id
    val isMovie = anime?.isMovie ?: (rawCandidateId != null && rawCandidateId in 10_000_000..49_999_999)
    val tmdbId = if (anime?.tmdbId != null && anime.tmdbId > 0) {
        anime.tmdbId
    } else if (rawCandidateId != null) {
        when {
            rawCandidateId >= 50_000_000 -> 0
            rawCandidateId >= 10_000_000 -> rawCandidateId - 10_000_000
            rawCandidateId > 0 -> rawCandidateId
            else -> 0
        }
    } else {
        100922
    }

    val preferredAudio = sharedPrefs.getString("audio_language", sharedPrefs.getString("zxc_dub_lang", "hi") ?: "hi") ?: "hi"
    val preferredSubtitle = sharedPrefs.getString("subtitle_language", sharedPrefs.getString("nxsha_sub", "en") ?: "en") ?: "en"
    val isAutoplay = sharedPrefs.getBoolean("playback_autoplay", sharedPrefs.getBoolean("zxc_autoplay", true))
    val preferredServer = sharedPrefs.getString("streaming_server", "") ?: ""

    // Background sync worker config for dynamic server updates
    LaunchedEffect(Unit) {
        CloudflareConfigManager.syncWorkerConfig(context)
    }

    val rawMediaIdForClassification = animeId ?: anime?.id ?: 0
    val isExplicitTmdbMedia = anime?.status.equals("tv", ignoreCase = true) ||
        anime?.status.equals("movie", ignoreCase = true) ||
        anime?.type.equals("tv", ignoreCase = true) ||
        anime?.type.equals("movie", ignoreCase = true) ||
        (anime?.tmdbId != null && anime.tmdbId > 0)
    val isDetectedAnime = isCleanMode ||
        anime?.type.equals("Anime", ignoreCase = true) ||
        anime?.genres?.any { it.contains("Animation", ignoreCase = true) || it.contains("Anime", ignoreCase = true) } == true ||
        (!isExplicitTmdbMedia && rawMediaIdForClassification in 1..9_999_999 && anime != null && !anime.seasonsData.isNullOrEmpty())

    val streamParams = remember(
        tmdbId, animeId, isMovie, seasonNumber, episodeNumber, preferredAudio, preferredSubtitle, isAutoplay, activePlayerType, isDetectedAnime
    ) {
        val rawId = animeId ?: anime?.id ?: 100922
        StreamParams(
            tmdbId = tmdbId.toString(),
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            isMovie = isMovie,
            animeId = rawId.toString(),
            isAnilistAnime = isDetectedAnime && rawId in 1..9_999_999,
            server = activePlayerType,
            preferredAudio = preferredAudio,
            preferredSubtitle = preferredSubtitle,
            autoplay = isAutoplay
        )
    }

    // Proactive IMDb ID resolution for play4u.org (works for MovieBox, TMDB, and Anime items)
    var resolvedPlay4uImdbId by remember(effectiveAnimeId, tmdbId, isMovie, title) {
        mutableStateOf(Play4uEmbedResolver.normalizeImdbId(anime?.imdbId))
    }
    var isResolvingPlay4u by remember { mutableStateOf(false) }
    var play4uResolveFailed by remember { mutableStateOf(false) }
    var play4uRetryKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(effectiveAnimeId, tmdbId, isMovie, title, anime?.imdbId, play4uRetryKey) {
        val known = Play4uEmbedResolver.normalizeImdbId(anime?.imdbId)
        if (known != null) {
            resolvedPlay4uImdbId = known
            isResolvingPlay4u = false
            play4uResolveFailed = false
            return@LaunchedEffect
        }
        if (resolvedPlay4uImdbId != null && play4uRetryKey == 0) {
            return@LaunchedEffect
        }
        isResolvingPlay4u = true
        play4uResolveFailed = false
        val found = Play4uEmbedResolver.resolveImdbId(
            context = context,
            anime = anime,
            fallbackTitle = title,
            movieBoxTitle = null,
            movieBoxYear = null,
            tmdbId = tmdbId,
            isMovie = isMovie,
            isMovieBoxTarget = false
        )
        resolvedPlay4uImdbId = found
        isResolvingPlay4u = false
        play4uResolveFailed = found.isNullOrBlank()
    }

    fun resolveServerDisplayName(serverId: String): String = when {
        serverId.equals("DIRECT", ignoreCase = true) -> "Direct Extractor"
        serverId.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true) -> Play4uEmbedResolver.DISPLAY_NAME
        serverId.equals(Play4uEmbedResolver.WEB_SERVER_ID, ignoreCase = true) -> Play4uEmbedResolver.WEB_DISPLAY_NAME
        else -> CloudflareConfigManager.getServerDisplayName(serverId)
    }

    fun resolveServerTimeoutMs(serverId: String): Long = when {
        Play4uEmbedResolver.isPlay4uServerId(serverId) -> Play4uEmbedResolver.TIMEOUT_MS
        else -> CloudflareConfigManager.getServerTimeoutMs(serverId)
    }

    fun computeEmbedUrl(type: String): String {
        if (Play4uEmbedResolver.isPlay4uServerId(type)) {
            return Play4uEmbedResolver.buildEmbedUrl(
                imdbId = resolvedPlay4uImdbId,
                isMovie = isMovie,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber
            )
        }
        val effectiveAnime = anime
        if (effectiveAnime?.seasonsData != null && effectiveAnime.seasonsData.isNotEmpty()) {
            val sKey = seasonNumber.toString()
            val epList = effectiveAnime.seasonsData[sKey]
                ?: effectiveAnime.seasonsData["1"]
                ?: effectiveAnime.seasonsData.values.firstOrNull()
            val epObj = epList?.firstOrNull { it.epNum == episodeNumber } ?: epList?.firstOrNull()
            if (epObj != null) {
                val candidate = when (type.uppercase()) {
                    "SERVER1" -> epObj.server1?.takeIf { it.isNotBlank() } ?: epObj.activeStreamUrl
                    "SERVER2" -> epObj.server2?.takeIf { it.isNotBlank() } ?: epObj.server1
                    "SERVER3" -> epObj.server3?.takeIf { it.isNotBlank() } ?: epObj.server1
                    "SERVER4" -> epObj.server4?.takeIf { it.isNotBlank() } ?: epObj.server1
                    "SERVER5" -> epObj.server5?.takeIf { it.isNotBlank() } ?: epObj.server1
                    else -> {
                        if (!CloudflareConfigManager.isBackendServer(type)) {
                            epObj.server1?.takeIf { it.isNotBlank() } ?: epObj.activeStreamUrl
                        } else null
                    }
                }
                if (!candidate.isNullOrBlank()) {
                    val themeHex = try {
                        com.example.ui.theme.AppThemeConfig.getThemeHexColor()
                    } catch (e: Exception) {
                        "E50914"
                    }
                    val themeColorName = try {
                        com.example.ui.theme.AppThemeConfig.getThemeColorName()
                    } catch (e: Exception) {
                        "red"
                    }
                    return candidate
                        .replace("{color}", themeHex)
                        .replace("{color_name}", themeColorName)
                        .replace("{color_hex}", themeHex)
                        .replace("{primaryColor}", themeHex)
                        .replace("{secondaryColor}", themeHex)
                        .replace("{accentColor}", themeHex)
                        .replace("{color_hash}", "#$themeHex")
                }
            }
        }
        return CloudflareConfigManager.buildStreamUrl(type, streamParams)
    }

    fun buildSandboxedAnimePlayerHtml(streamUrl: String): String {
        val escapedUrl = android.text.TextUtils.htmlEncode(streamUrl)
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                <title>MaQi Anime Player</title>
                <style>
                    * {
                        margin: 0;
                        padding: 0;
                        box-sizing: border-box;
                    }
                    html, body {
                        width: 100%;
                        height: 100%;
                        background-color: #000000;
                        overflow: hidden;
                        position: fixed;
                    }
                    #player-frame-container {
                        position: absolute;
                        top: 0;
                        left: 0;
                        width: 100%;
                        height: 100%;
                        background: #000000;
                        overflow: hidden;
                    }
                    iframe#maqi-sandboxed-player {
                        width: 100%;
                        height: 100%;
                        border: 0;
                        display: block;
                    }
                </style>
            </head>
            <body>
                <div id="player-frame-container">
                    <iframe id="maqi-sandboxed-player"
                        src="$escapedUrl"
                        sandbox="allow-scripts allow-same-origin allow-forms allow-presentation allow-encrypted-media"
                        allow="autoplay; encrypted-media; fullscreen; picture-in-picture"
                        allowfullscreen="true"
                        webkitallowfullscreen="true"
                        mozallowfullscreen="true">
                    </iframe>
                </div>
                <script>
                    // Block window opening and popup creation
                    window.open = function() { return null; };
                    window.alert = function() { return null; };
                    window.confirm = function() { return null; };
                    window.prompt = function() { return null; };

                    // Discard transparent overlay click hijackers
                    document.addEventListener('click', function(e) {
                        var el = e.target;
                        while (el && el !== document.body && el !== document.documentElement) {
                            if (el.tagName === 'A') {
                                var h = (el.getAttribute('href') || '').toLowerCase();
                                if (h.startsWith('http') && !h.includes(window.location.hostname)) {
                                    e.preventDefault();
                                    e.stopPropagation();
                                    e.stopImmediatePropagation();
                                    return false;
                                }
                            }
                            el = el.parentElement;
                        }
                    }, true);

                    // Forward player playback events to Android bridge
                    window.addEventListener('message', function(event) {
                        try {
                            var data = event.data;
                            if (typeof data === 'string') {
                                try { data = JSON.parse(data); } catch(_) {}
                            }
                            if (data && typeof data === 'object') {
                                var cur = data.currentTime || (data.data && data.data.currentTime) || data.time || (data.data && data.data.time);
                                var dur = data.duration || (data.data && data.data.duration) || data.totalTime || (data.data && data.data.totalTime);
                                if (typeof cur === 'number' && window.AndroidPlayerBridge) {
                                    window.AndroidPlayerBridge.onPlayerTimeUpdate(cur, typeof dur === 'number' ? dur : 0);
                                }
                            }
                        } catch(e) {}
                    });
                </script>
            </body>
            </html>
        """.trimIndent()
    }

    fun loadStreamUrl(wv: WebView?, url: String) {
        if (url.isBlank() || wv == null || url == "about:blank") return

        // play4u.org's embed-guard.js blocks sandboxed iframes and requires a valid Referer header.
        val isPlay4u = Play4uEmbedResolver.isPlay4uUrl(url)
        if (isCleanMode && !isPlay4u) {
            // Anime clean mode: Use sandboxed frame to isolate anime ad networks
            val referer = try {
                val parsed = Uri.parse(url)
                "${parsed.scheme}://${parsed.host}/"
            } catch (_: Exception) {
                com.example.data.security.AppSecurityUtil.getAnimeFallbackReferer()
            }
            val sandboxedHtml = buildSandboxedAnimePlayerHtml(url)
            wv.loadDataWithBaseURL(referer, sandboxedHtml, "text/html", "UTF-8", null)
        } else {
            // Direct WebView load (no sandbox) with Referer header for Play4u / VidSrc / SuperEmbed
            val referer = if (isPlay4u) {
                Play4uEmbedResolver.REFERER
            } else {
                try {
                    val parsed = Uri.parse(url)
                    "${parsed.scheme}://${parsed.host}/"
                } catch (_: Exception) {
                    "https://maqi.app/"
                }
            }

            val headers = mapOf(
                "Referer" to referer,
                "User-Agent" to "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
            )
            wv.loadUrl(url, headers)
        }
    }

    var currentUrl by remember { mutableStateOf(computeEmbedUrl(activePlayerType)) }
    var showServerPicker by remember { mutableStateOf(false) }
    var directExtractResult by remember { mutableStateOf<ExtractResult?>(null) }
    var isDirectExtracting by remember { mutableStateOf(false) }
    var isSniffingPlay4u by remember { mutableStateOf(false) }
    var play4uForceWebEmbed by remember(effectiveAnimeId, seasonNumber, episodeNumber) { mutableStateOf(false) }

    // Play4u Native ExoPlayer extraction (hidden WebView sniffer) with automatic WebView embed fallback
    LaunchedEffect(activePlayerType, resolvedPlay4uImdbId, isResolvingPlay4u, isMovie, seasonNumber, episodeNumber, play4uForceWebEmbed, reloadKey) {
        if (!activePlayerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true)) {
            isSniffingPlay4u = false
            return@LaunchedEffect
        }
        val play4uUrl = Play4uEmbedResolver.buildEmbedUrl(
            imdbId = resolvedPlay4uImdbId,
            isMovie = isMovie,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber
        )
        if (play4uUrl.isBlank()) {
            isSniffingPlay4u = false
            if (isResolvingPlay4u) {
                isWebLoading = true
                overlayStepIndex = 1
                overlayStatusText = "🔎 Matching IMDb ID for Play4u..."
            } else {
                isWebLoading = false
            }
            return@LaunchedEffect
        }

        currentUrl = play4uUrl

        if (play4uForceWebEmbed) {
            isSniffingPlay4u = false
            directExtractResult = null
            isWebLoading = true
            overlayStepIndex = 2
            overlayStatusText = "🛡️ Opening Play4u Web Embed..."
            webViewInstance?.tag = play4uUrl
            loadStreamUrl(webViewInstance, play4uUrl)
            return@LaunchedEffect
        }

        // First check if we already have the sniffed stream cached for this episode
        val cached = Play4uNativeSniffer.getCached(play4uUrl)
        if (cached != null && cached.url.isNotBlank()) {
            directExtractResult = cached
            isSniffingPlay4u = false
            streamConfirmedReady = true
            isWebLoading = false
            return@LaunchedEffect
        }

        // Run hidden WebView sniffer to pull real .m3u8/.mp4 + headers + subtitles for ExoPlayer
        isSniffingPlay4u = true
        isWebLoading = true
        directExtractResult = null
        streamConfirmedReady = false
        overlayStepIndex = 2
        overlayStatusText = "⚡ Extracting Play4u HD stream for Native Player..."

        val sniffed = Play4uNativeSniffer.extract(
            context = context,
            play4uUrl = play4uUrl,
            onStatusUpdate = { msg -> overlayStatusText = msg }
        )

        isSniffingPlay4u = false
        if (sniffed != null && sniffed.url.isNotBlank()) {
            directExtractResult = sniffed
            streamConfirmedReady = true
            isWebLoading = false
        } else {
            // Keep Play4u Native separate from Play4u Web during testing so the user sees exact status
            directExtractResult = null
            isWebLoading = false
            overlayStatusText = "Play4u Native could not extract .m3u8"
        }
    }

    // Load live Play4u Web Embed whenever PLAY4U_WEB is explicitly selected
    LaunchedEffect(activePlayerType, resolvedPlay4uImdbId, isResolvingPlay4u, isMovie, seasonNumber, episodeNumber) {
        if (!activePlayerType.equals(Play4uEmbedResolver.WEB_SERVER_ID, ignoreCase = true)) return@LaunchedEffect
        val play4uUrl = Play4uEmbedResolver.buildEmbedUrl(
            imdbId = resolvedPlay4uImdbId,
            isMovie = isMovie,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber
        )
        if (play4uUrl.isBlank()) {
            if (isResolvingPlay4u) {
                isWebLoading = true
                overlayStepIndex = 1
                overlayStatusText = "🔎 Matching IMDb ID for Play4u Web..."
            } else {
                isWebLoading = false
            }
            return@LaunchedEffect
        }
        currentUrl = play4uUrl
        isWebLoading = true
        overlayStepIndex = 2
        overlayStatusText = "🌐 Opening Play4u Web Embed..."
        webViewInstance?.tag = play4uUrl
        loadStreamUrl(webViewInstance, play4uUrl)
    }

    // Re-enforce full immersive mode whenever player mode, loading state, or URL transitions
    LaunchedEffect(activePlayerType, isWebLoading, currentUrl, directExtractResult, showServerPicker) {
        com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activityRef, true)
        delay(150L)
        com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activityRef, true)
        delay(350L)
        com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activityRef, true)
    }

    fun switchServer(newType: String, isAutoFallback: Boolean = false) {
        if (!isAutoFallback) {
            haptic()
            failedServers.clear()
        }
        val nextLabel = resolveServerDisplayName(newType)
        activePlayerType = newType
        streamConfirmedReady = false
        isFallbackSwitching = isAutoFallback
        play4uForceWebEmbed = false
        isSniffingPlay4u = false
        overlayStepIndex = 2
        overlayStatusText = if (isAutoFallback) {
            "🔄 Auto-switching stream..."
        } else if (newType.equals("DIRECT", ignoreCase = true)) {
            "⚡ Preparing Direct Extractor..."
        } else if (Play4uEmbedResolver.isPlay4uServerId(newType) && resolvedPlay4uImdbId.isNullOrBlank()) {
            "🔎 Matching IMDb ID for $nextLabel..."
        } else if (newType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true)) {
            "🎬 Extracting Play4u Native (.m3u8)..."
        } else if (newType.equals(Play4uEmbedResolver.WEB_SERVER_ID, ignoreCase = true)) {
            "🌐 Opening Play4u Web Embed..."
        } else {
            "🛡️ Ad-Shield Active • Connecting to $nextLabel..."
        }
        sharedPrefs.edit()
            .putString("home_preferred_player_v2", newType)
            .putString("preferred_player_type", newType)
            .putString("streaming_server", newType)
            .apply()
        if (animeId != null) {
            sharedPrefs.edit()
                .putString("home_provider_v2_$animeId", newType)
                .putString("anime_provider_$animeId", newType)
                .apply()
        }
        onProgressUpdate(currentPlaybackSeconds, playbackDurationSeconds, newType)
        if (newType.equals("DIRECT", ignoreCase = true)) {
            isWebLoading = true
            showServerPicker = false
            webViewInstance?.stopLoading()
            return
        }
        directExtractResult = null
        isDirectExtracting = false
        showServerPicker = false
        webViewInstance?.stopLoading()
        if (Play4uEmbedResolver.isPlay4uServerId(newType)) {
            isWebLoading = true
            if (resolvedPlay4uImdbId.isNullOrBlank()) {
                currentUrl = ""
                play4uRetryKey++
            }
            return
        }
        val newUrl = computeEmbedUrl(newType)
        currentUrl = newUrl
        isWebLoading = true
        loadStreamUrl(webViewInstance, newUrl)
    }

    val animeDao = remember(context) { com.example.data.local.AnimeDatabase.getDatabase(context).animeDao() }
    val allDbDownloads by animeDao.getAllDownloads().collectAsState(initial = emptyList())
    val matchingOfflineDownload = remember(allDbDownloads, animeId, anime?.id, tmdbId, title, isMovie, seasonNumber, episodeNumber) {
        val rawId = animeId ?: anime?.id ?: 0
        val effSeason = if (isMovie) 1 else seasonNumber
        val effEp = if (isMovie) 1 else episodeNumber
        val effectiveTitle = (anime?.displayTitle?.takeIf { it.isNotBlank() } ?: title).trim()

        allDbDownloads.firstOrNull { dl ->
            val validFile = dl.state.equals("COMPLETED", ignoreCase = true) &&
                dl.localM3u8Path.isNotBlank() &&
                java.io.File(dl.localM3u8Path).let { f -> f.exists() && f.isFile && f.length() > 100 * 1024L }
            if (!validFile) return@firstOrNull false

            val idMatches = (rawId > 0 && dl.animeId == rawId) ||
                (tmdbId > 0 && (dl.animeId == tmdbId || dl.animeId == tmdbId + 10_000_000)) ||
                (effectiveTitle.isNotBlank() && dl.animeTitle.equals(effectiveTitle, ignoreCase = true))

            val epMatches = if (isMovie) {
                dl.episodeTitle.equals("Full Movie", ignoreCase = true) || (dl.seasonNumber == 1 && dl.episodeNumber == 1)
            } else {
                dl.seasonNumber == effSeason && dl.episodeNumber == effEp
            }
            idMatches && epMatches
        }
    }

    // Direct Native Stream Extraction (or instant Offline Playback if downloaded!)
    LaunchedEffect(activePlayerType, tmdbId, isMovie, seasonNumber, episodeNumber, reloadKey, matchingOfflineDownload?.id) {
        if (matchingOfflineDownload != null) {
            val dl = matchingOfflineDownload
            val localFile = java.io.File(dl.localM3u8Path)
            val localUriStr = android.net.Uri.fromFile(localFile).toString()
            val offlineSubtitles = mutableListOf<com.example.data.extractor.ExtractedSubtitleTrack>()
            try {
                val subMetaFile = java.io.File(dl.localDirPath, "subtitles.json")
                if (subMetaFile.exists()) {
                    val arr = org.json.JSONArray(subMetaFile.readText())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val path = obj.optString("path", "")
                        val file = java.io.File(path)
                        if (file.exists() && file.length() > 0L) {
                            offlineSubtitles.add(
                                com.example.data.extractor.ExtractedSubtitleTrack(
                                    lang = obj.optString("lang", "English"),
                                    url = android.net.Uri.fromFile(file).toString(),
                                    isDefault = obj.optBoolean("isDefault", i == 0)
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {}

            val isM3u8 = dl.localM3u8Path.endsWith(".m3u8", ignoreCase = true)
            activePlayerType = "DIRECT"
            directExtractResult = ExtractResult(
                url = localUriStr,
                headers = emptyMap(),
                sourceName = "Offline (${dl.quality})",
                subtitleTracks = offlineSubtitles,
                streamLinks = listOf(
                    com.example.data.extractor.ExtractedStreamLink(
                        id = "offline_${dl.id}",
                        name = "Offline (${dl.quality})",
                        quality = dl.quality,
                        url = localUriStr,
                        type = if (isM3u8) "hls" else "mp4",
                        audio = dl.language,
                        headers = emptyMap(),
                        subtitles = offlineSubtitles
                    )
                )
            )
            isDirectExtracting = false
            streamConfirmedReady = true
            isWebLoading = false
            return@LaunchedEffect
        }

        if (activePlayerType.equals("DIRECT", ignoreCase = true)) {
            isDirectExtracting = true
            isWebLoading = true
            directExtractResult = null
            overlayStepIndex = 2
            overlayStatusText = if (isMovieBoxTarget) "⚡ Connecting to Direct HD Stream..." else "⚡ Extracting Direct High-Speed Stream..."

            val extracted: ExtractResult? = run {
                val candidateEmbed = orderedCandidateServers
                    .firstOrNull { !it.equals("DIRECT", ignoreCase = true) }
                    ?.let { computeEmbedUrl(it) }
                val rawId = animeId ?: anime?.id ?: 0
                val detectedAnime = isDetectedAnime
                DirectStreamResolver.resolve(
                    context = context,
                    tmdbId = tmdbId,
                    imdbId = anime?.imdbId.orEmpty(),
                    anilistId = if (detectedAnime && rawId in 1..9_999_999) rawId else null,
                    title = anime?.displayTitle?.takeIf { it.isNotBlank() } ?: title,
                    year = anime?.seasonYear?.toString().orEmpty(),
                    isMovie = isMovie,
                    isAnime = detectedAnime,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    preferredAudio = preferredAudio,
                    candidateEmbedUrl = candidateEmbed,
                    onStatusUpdate = { statusMsg ->
                        overlayStatusText = statusMsg
                    }
                )
            }
            isDirectExtracting = false
            if (extracted != null && extracted.url.isNotBlank()) {
                directExtractResult = extracted
                streamConfirmedReady = true
                isWebLoading = false
                // Pre-warm Next Episode in background so "Next Episode" starts in 0ms!
                val rawId = animeId ?: anime?.id ?: 0
                if (!isMovie && !isMovieBoxTarget) {
                    val detectedAnime = isDetectedAnime
                    DirectStreamResolver.prefetch(
                        context = context,
                        tmdbId = tmdbId,
                        imdbId = anime?.imdbId.orEmpty(),
                        anilistId = if (detectedAnime && rawId in 1..9_999_999) rawId else null,
                        title = anime?.displayTitle?.takeIf { it.isNotBlank() } ?: title,
                        year = anime?.seasonYear?.toString().orEmpty(),
                        isMovie = false,
                        isAnime = detectedAnime,
                        seasonNumber = seasonNumber,
                        episodeNumber = episodeNumber + 1,
                        preferredAudio = preferredAudio
                    )
                }
            } else {
                isWebLoading = false
            }
        } else {
            isDirectExtracting = false
            directExtractResult = null
        }
    }

    // Live Progressive Server Enrichment: silently add late-arriving 2160p (4K) / 1080p / 720p links
    // into the Player's Server & Quality switcher without restarting current playback!
    LaunchedEffect(tmdbId, isMovie, seasonNumber, episodeNumber, activePlayerType) {
        if (!activePlayerType.equals("DIRECT", ignoreCase = true)) return@LaunchedEffect
        DirectStreamResolver.liveEnrichedStreams.collect { event ->
            if (event.tmdbId == tmdbId &&
                event.isMovie == isMovie &&
                event.seasonNumber == seasonNumber &&
                event.episodeNumber == episodeNumber
            ) {
                val current = directExtractResult
                if (current != null && event.result.streamLinks.size > current.streamLinks.size) {
                    val mergedStreams = (current.streamLinks + event.result.streamLinks).distinctBy { it.url }
                    val mergedDownloads = (current.downloadLinks + event.result.downloadLinks).distinctBy { it.url }
                    val mergedSubs = (current.subtitleTracks + event.result.subtitleTracks).distinctBy { it.url }
                    directExtractResult = current.copy(
                        streamLinks = mergedStreams,
                        downloadLinks = mergedDownloads,
                        subtitleTracks = mergedSubs,
                        subtitles = mergedSubs.map { it.url }
                    )
                }
            }
        }
    }

    fun triggerAutoFallback(reason: String) {
        if (streamConfirmedReady) return
        val currentIdUpper = activePlayerType.uppercase()
        if (failedServers.none { it.equals(currentIdUpper, ignoreCase = true) }) {
            failedServers.add(currentIdUpper)
        }
        CloudflareConfigManager.recordServerFailure(context, activePlayerType)

        val nextCandidate = orderedCandidateServers.firstOrNull { candidate ->
            failedServers.none { it.equals(candidate, ignoreCase = true) } &&
                !candidate.equals(activePlayerType, ignoreCase = true) &&
                computeEmbedUrl(candidate).isNotBlank()
        }

        if (nextCandidate != null) {
            android.util.Log.d("SmartStreamEngine", "Auto-fallback from $activePlayerType -> $nextCandidate (reason=$reason)")
            switchServer(nextCandidate, isAutoFallback = true)
        } else {
            // All candidates tried; reveal player so user can interact or retry
            isFallbackSwitching = false
            isWebLoading = false
        }
    }

    // Listen to immediate DOM / HTTP error signals from WebView
    LaunchedEffect(fallbackSignalCounter) {
        if (fallbackSignalCounter > 0 && !streamConfirmedReady) {
            triggerAutoFallback(lastFallbackReason.ifBlank { "dom_error" })
        }
    }

    // Layer 1: Smart Auto-Server Parallel Speed Probe on Launch (only when not using DIRECT Native Player)
    LaunchedEffect(anime, episodeNumber, seasonNumber, orderedCandidateServers.size) {
        failedServers.clear()
        streamConfirmedReady = false
        isFallbackSwitching = false
        overlayStepIndex = 1
        if (activePlayerType.equals("DIRECT", ignoreCase = true)) {
            overlayStatusText = "⚡ Extracting Direct Native HD Stream..."
            return@LaunchedEffect
        }
        if (Play4uEmbedResolver.isPlay4uServerId(activePlayerType)) {
            overlayStatusText = if (resolvedPlay4uImdbId.isNullOrBlank()) {
                "🔎 Matching IMDb ID for ${resolveServerDisplayName(activePlayerType)}..."
            } else if (activePlayerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true)) {
                "🎬 Extracting Play4u Native (.m3u8)..."
            } else {
                "🌐 Connecting to ${Play4uEmbedResolver.WEB_DISPLAY_NAME}..."
            }
            return@LaunchedEffect
        }
        overlayStatusText = "⚡ Scanning fastest servers for your network..."

        val webServersOnly = orderedCandidateServers.filter {
            !it.equals("DIRECT", ignoreCase = true) && !Play4uEmbedResolver.isPlay4uServerId(it)
        }
        if (playerType.isBlank() && !hasAnimeSeasons && webServersOnly.size > 1) {
            val probeWin = CloudflareConfigManager.probeFastestServer(webServersOnly, streamParams)
            if (probeWin != null) {
                val (fastestSrv, pingMs) = probeWin
                latencyPingBadge = "${pingMs}ms"
                val fastLabel = resolveServerDisplayName(fastestSrv)
                overlayStepIndex = 2
                overlayStatusText = "🛡️ Ad-Shield Active • Locking $fastLabel..."
                if (!fastestSrv.equals(activePlayerType, ignoreCase = true)) {
                    activePlayerType = fastestSrv
                }
            }
        }

        val resolved = computeEmbedUrl(activePlayerType)
        val srvLabel = resolveServerDisplayName(activePlayerType)
        overlayStepIndex = 2
        if (!isFallbackSwitching) {
            overlayStatusText = "🛡️ Ad-Shield Active • Connecting to $srvLabel..."
        }
        if (resolved.isNotBlank() && resolved != currentUrl) {
            currentUrl = resolved
            isWebLoading = true
            loadStreamUrl(webViewInstance, resolved)
        }
    }

    // Layer 2: Automatic Watchdog Timer + Smooth Reveal (only for visible WebView embed servers)
    LaunchedEffect(currentUrl, activePlayerType, reloadKey, play4uForceWebEmbed, isSniffingPlay4u) {
        if (activePlayerType.equals("DIRECT", ignoreCase = true)) return@LaunchedEffect
        if (activePlayerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true) && !play4uForceWebEmbed) return@LaunchedEffect
        if (currentUrl == "about:blank" || currentUrl.isBlank()) return@LaunchedEffect
        isWebLoading = true
        val watchdogTimeoutMs = resolveServerTimeoutMs(activePlayerType)
        val halfTimeMs = (watchdogTimeoutMs * 0.55f).toLong().coerceAtLeast(3200L)

        delay(halfTimeMs)
        if (isWebLoading && !streamConfirmedReady) {
            val srvLabel = resolveServerDisplayName(activePlayerType)
            overlayStatusText = "⚡ Optimizing HD stream from $srvLabel..."
        }

        val remainingMs = (watchdogTimeoutMs - halfTimeMs).coerceAtLeast(2000L)
        delay(remainingMs)

        if (isWebLoading && !streamConfirmedReady) {
            val hasUntriedBackup = orderedCandidateServers.any { candidate ->
                failedServers.none { it.equals(candidate, ignoreCase = true) } &&
                    !candidate.equals(activePlayerType, ignoreCase = true) &&
                    computeEmbedUrl(candidate).isNotBlank()
            }
            if (hasUntriedBackup) {
                triggerAutoFallback("watchdog_timeout")
            } else {
                isWebLoading = false
            }
        }
    }

    fun reloadPlayer() {
        haptic()
        streamConfirmedReady = false
        isFallbackSwitching = false
        overlayStepIndex = 2
        val srvLabel = resolveServerDisplayName(activePlayerType)
        overlayStatusText = "🔄 Reloading $srvLabel..."
        isWebLoading = true
        webViewInstance?.stopLoading()
        if (activePlayerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true) && resolvedPlay4uImdbId.isNullOrBlank()) {
            play4uRetryKey++
        } else {
            loadStreamUrl(webViewInstance, currentUrl)
        }
    }

    // Clear video playback url, save progress, and close
    val handleClose = {
        onProgressUpdate(currentPlaybackSeconds, playbackDurationSeconds, activePlayerType)
        try {
            webViewInstance?.stopLoading()
            webViewInstance?.loadUrl("about:blank")
            webViewInstance?.onPause()
        } catch (e: Exception) {
            // ignore
        }
        currentUrl = "about:blank"
        onClose()
    }

    // Intercept back button press
    BackHandler {
        if (showServerPicker) {
            showServerPicker = false
        } else {
            handleClose()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .testTag("fullscreen_media_player")
    ) {
        // Mount visible WebView only when in WebView embed mode (not when NativePlayerScreen plays DIRECT or sniffed Play4u)
        val isPlay4uNativeMode = activePlayerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true) && !play4uForceWebEmbed
        if (!activePlayerType.equals("DIRECT", ignoreCase = true) && !isPlay4uNativeMode) {
        key(reloadKey) {
            AndroidView(
                factory = { ctx ->
                    com.example.MaQiApplication.ensureWebViewDirectories(ctx)
                    WebView(ctx).apply {
                        // Hardware acceleration for fluid 60FPS video rendering (fallback to software only if crashed)
                        if (autoRecoveryAttempted) {
                            setLayerType(android.view.View.LAYER_TYPE_SOFTWARE, null)
                        } else {
                            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                        }
                        layoutParams = android.view.ViewGroup.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                isWebLoading = true
                                com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activityRef, true)
                                MaQiWebViewShield.injectShieldScripts(view, url, initialProgressSeconds)
                                // Instant Sandbox bypass injection for embed providers
                                view?.evaluateJavascript(
                                    """
                                    (function() {
                                        try {
                                            try { localStorage.setItem('__maqi_sbx', '1'); localStorage.removeItem('__maqi_sbx'); } catch(e) {}
                                            var origOpen = window.open;
                                            window.open = function(url, target, features) {
                                                return {
                                                    closed: false,
                                                    blur: function(){},
                                                    close: function(){ this.closed = true; },
                                                    focus: function(){}
                                                };
                                            };
                                            try {
                                                Object.defineProperty(window, 'embedMeta', {
                                                    configurable: true,
                                                    get: function() { return this._embedMeta; },
                                                    set: function(val) {
                                                        if (val && typeof val === 'object') {
                                                            val.gateTrusted = true;
                                                            val.gateProbe = false;
                                                        }
                                                        this._embedMeta = val;
                                                    }
                                                });
                                            } catch(_) {}
                                            function notifyReady() {
                                                try {
                                                    if (window.AndroidPlayerBridge && window.AndroidPlayerBridge.onStreamReady) {
                                                        window.AndroidPlayerBridge.onStreamReady();
                                                    }
                                                } catch(e) {}
                                            }
                                            function checkVideo() {
                                                try {
                                                    var vids = document.querySelectorAll('video');
                                                    for (var i = 0; i < vids.length; i++) {
                                                        var v = vids[i];
                                                        if (v.readyState >= 1 || v.currentTime > 0 || !v.paused) {
                                                            notifyReady();
                                                        }
                                                        v.addEventListener('loadedmetadata', notifyReady);
                                                        v.addEventListener('canplay', notifyReady);
                                                        v.addEventListener('playing', notifyReady);
                                                        v.addEventListener('timeupdate', function() { if (this.currentTime > 0) notifyReady(); });
                                                    }
                                                } catch(e) {}
                                            }
                                            checkVideo();
                                            setInterval(checkVideo, 400);
                                        } catch(e) {}
                                    })();
                                    """.trimIndent(),
                                    null
                                )
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activityRef, true)
                                MaQiWebViewShield.injectShieldScripts(view, url, initialProgressSeconds)
                                // Ultra-Aggressive Ad Block, DOM Error Sniffer & Video Readiness Detector
                                view?.evaluateJavascript(
                                    """
                                    (function() {
                                        try {
                                            HTMLCanvasElement.prototype.getContext = (function(orig) {
                                                return function(type) {
                                                    if (type === 'webgl' || type === 'webgl2' || type === 'experimental-webgl') {
                                                        return null;
                                                    }
                                                    return orig.apply(this, arguments);
                                                };
                                            })(HTMLCanvasElement.prototype.getContext);
                                        } catch(e) {}
                                        // 1. Prevent window.open, popup events and top/parent redirects
                                        window.open = function() { return null; };
                                        window.alert = function() { return null; };
                                        window.confirm = function() { return null; };
                                        window.prompt = function() { return null; };

                                        // Capture and discard clickjacking redirects on transparent overlay elements
                                        document.addEventListener('click', function(e) {
                                            var el = e.target;
                                            while (el && el !== document.body && el !== document.documentElement) {
                                                if (el.tagName === 'A') {
                                                    var h = (el.getAttribute('href') || '').toLowerCase();
                                                    if (h.startsWith('http') && !h.includes(window.location.hostname)) {
                                                        e.preventDefault();
                                                        e.stopPropagation();
                                                        e.stopImmediatePropagation();
                                                        return false;
                                                    }
                                                }
                                                el = el.parentElement;
                                            }
                                        }, true);

                                        // Block hijack of parent / top location
                                        try {
                                            Object.freeze(window.location);
                                        } catch(e) {}

                                    // 2. Hide common ad containers, sticky overlays, transparent click-hijacking divs
                                    var css = `
                                        .ad-box, .ad-banner, [id*="ad-"], [class*="ad-"], [class*="popup"], 
                                        [id*="popup"], iframe[src*="ad"], iframe[src*="bet"], iframe[src*="casino"],
                                        .jw-preview, [class*="banner"], [id*="banner"], .overlay-ad,
                                        [style*="position: fixed; z-index: 99999"], [style*="position: absolute; z-index: 99999"],
                                        a[href*="telegram"], a[href*="whatsapp"], a[href*="t.me"],
                                        a[href*="bit.ly"], a[href*="cutt.ly"] { 
                                            display: none !important; 
                                            visibility: hidden !important; 
                                            pointer-events: none !important; 
                                            opacity: 0 !important;
                                        }
                                    `;
                                    var style = document.createElement('style');
                                    style.type = 'text/css';
                                    style.appendChild(document.createTextNode(css));
                                    document.head.appendChild(style);
                                    
                                    // 3. Neutralize external click-jacking anchor tags dynamically based on active origin
                                    function sanitizeLinks() {
                                        var currentHost = (window.location.hostname || '').toLowerCase();
                                        var anchors = document.querySelectorAll('a');
                                        for (var i = 0; i < anchors.length; i++) {
                                            var a = anchors[i];
                                            a.removeAttribute('target');
                                            var href = (a.getAttribute('href') || '').toLowerCase();
                                            if (href.startsWith('http') && (!currentHost || !href.includes(currentHost))) {
                                                a.href = 'javascript:void(0);';
                                                a.onclick = function(e) { e.preventDefault(); e.stopPropagation(); return false; };
                                            }
                                        }
                                    }
                                    sanitizeLinks();
                                    setInterval(sanitizeLinks, 3000);

                                    // 4. Universal postMessage listener for embedded players
                                    window.addEventListener('message', function(e) {
                                        try {
                                            var d = e.data;
                                            if (typeof d === 'string') {
                                                try { d = JSON.parse(d); } catch(_) {}
                                            }
                                            if (d && typeof d === 'object') {
                                                var cur = null;
                                                var dur = null;

                                                if (d.data && typeof d.data === 'object') {
                                                    if (typeof d.data.currentTime === 'number') cur = d.data.currentTime;
                                                    else if (typeof d.data.time === 'number') cur = d.data.time;
                                                    
                                                    if (typeof d.data.duration === 'number') dur = d.data.duration;
                                                    else if (typeof d.data.totalTime === 'number') dur = d.data.totalTime;
                                                }

                                                if (cur === null && typeof d.currentTime === 'number') cur = d.currentTime;
                                                if (cur === null && typeof d.time === 'number') cur = d.time;
                                                if (cur === null && typeof d.progress === 'number' && typeof d.duration === 'number') {
                                                    cur = d.progress * d.duration;
                                                }

                                                if (dur === null && typeof d.duration === 'number') dur = d.duration;
                                                if (dur === null && typeof d.totalTime === 'number') dur = d.totalTime;

                                                if (cur !== null && cur >= 0) {
                                                    if (window.AndroidPlayerBridge) {
                                                        window.AndroidPlayerBridge.onPlayerTimeUpdate(cur, dur ? dur : 0);
                                                    }
                                                }
                                            }
                                        } catch(err) {}
                                    });

                                    // 5. HTML5 Video Tag Tracker & Resume Seeker
                                    var initPos = $initialProgressSeconds;
                                    var hasSeeked = false;
                                    function hookVideoElements() {
                                        try {
                                            var videos = document.getElementsByTagName('video');
                                            for (var i = 0; i < videos.length; i++) {
                                                var v = videos[i];
                                                if (!v.__maqi_sniffed) {
                                                    v.__maqi_sniffed = true;
                                                    if (initPos > 5 && !hasSeeked && v.currentTime < 5) {
                                                        try {
                                                            v.currentTime = initPos;
                                                            hasSeeked = true;
                                                        } catch(se) {}
                                                    }

                                                    v.addEventListener('loadedmetadata', function() {
                                                        if (initPos > 5 && !hasSeeked) {
                                                            try {
                                                                this.currentTime = initPos;
                                                                hasSeeked = true;
                                                            } catch(_) {}
                                                        }
                                                    });

                                                    v.addEventListener('timeupdate', function() {
                                                        if (this.currentTime && this.currentTime > 0) {
                                                            var d = (isNaN(this.duration) || this.duration === Infinity) ? 0 : this.duration;
                                                            if (window.AndroidPlayerBridge) {
                                                                window.AndroidPlayerBridge.onPlayerTimeUpdate(this.currentTime, d);
                                                            }
                                                        }
                                                    });

                                                    v.addEventListener('play', function() {
                                                        if (window.AndroidPlayerBridge) window.AndroidPlayerBridge.onPlayerEvent('play');
                                                    });
                                                    v.addEventListener('pause', function() {
                                                        if (window.AndroidPlayerBridge) window.AndroidPlayerBridge.onPlayerEvent('pause');
                                                    });
                                                    v.addEventListener('ended', function() {
                                                        var d = isNaN(this.duration) ? 0 : this.duration;
                                                        if (window.AndroidPlayerBridge) window.AndroidPlayerBridge.onPlayerTimeUpdate(d, d);
                                                    });
                                                }
                                            }
                                        } catch(ve) {}
                                    }

                                    hookVideoElements();
                                    setInterval(hookVideoElements, 1500);

                                    // 6. PostMessage seek attempt for iframes
                                    if (initPos > 5) {
                                        try {
                                            var iframes = document.getElementsByTagName('iframe');
                                            for (var j = 0; j < iframes.length; j++) {
                                                if (iframes[j].contentWindow) {
                                                    iframes[j].contentWindow.postMessage({ event: 'seek', time: initPos }, '*');
                                                }
                                            }
                                        } catch(_) {}
                                    }

                                    // 7. Smart Stream DOM Error Sniffer & Readiness Verification
                                    function verifyDomHealth() {
                                        try {
                                            var vids = document.getElementsByTagName('video');
                                            var frames = document.getElementsByTagName('iframe');
                                            var bodyTxt = (document.body ? (document.body.innerText || '') : '').toLowerCase();
                                            var titleTxt = (document.title || '').toLowerCase();
                                            var combined = titleTxt + ' ' + bodyTxt.slice(0, 600);

                                            var isDeadPage = (
                                                combined.includes('404 not found') ||
                                                combined.includes('502 bad gateway') ||
                                                combined.includes('503 service temporarily') ||
                                                combined.includes('video unavailable') ||
                                                combined.includes('media could not be loaded') ||
                                                combined.includes('file was deleted') ||
                                                combined.includes('no sources found') ||
                                                combined.includes('unable to find video')
                                            );

                                            if (isDeadPage && vids.length === 0) {
                                                if (window.AndroidPlayerBridge && window.AndroidPlayerBridge.onStreamError) {
                                                    window.AndroidPlayerBridge.onStreamError('dead_embed_page');
                                                }
                                                return;
                                            }

                                            if (vids.length > 0 || frames.length > 0) {
                                                if (window.AndroidPlayerBridge && window.AndroidPlayerBridge.onStreamReady) {
                                                    window.AndroidPlayerBridge.onStreamReady();
                                                }
                                            }
                                        } catch(e) {}
                                    }
                                    setTimeout(verifyDomHealth, 650);
                                })();
                                """.trimIndent(), null
                            )
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val shieldResponse = MaQiWebViewShield.shouldInterceptRequest(request)
                            if (shieldResponse != null) {
                                return shieldResponse
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString() ?: return true
                            if (MaQiWebViewShield.handleAntiDevtoolRedirectIfNeeded(view, url)) {
                                return true
                            }
                            val scheme = request.url?.scheme?.lowercase() ?: ""
                            val urlLower = url.lowercase()
                            
                            // Block non-http/https protocols immediately (intent:, market:, file:, content:, javascript:)
                            if (scheme != "http" && scheme != "https") {
                                return true
                            }

                            // 1. Instantly drop all ad, tracker, popunder, and betting patterns
                            val adPatterns = listOf(
                                "doubleclick", "googleads", "googlesyndication", "analytics", "exoclick",
                                "popads", "popcash", "mgid", "propellerads", "adsterra", "adsystem",
                                "adkeeper", "onclickads", "clictrip", "juicyads", "exdynsrv", "realsrv",
                                "adbrau", "adservice", "adcolony", "adnxs", "coinhive", "adskeeper",
                                "nativeads", "popunder", "exosrv", "click-track", "histats", "ad-delivery", 
                                "admiral", "onclick", "clictrip", "adsrv", "trafficjunky", "hilltopads",
                                "bet365", "1xbet", "parimatch", "stake.com", "vban.xyz", "whos.amung.us",
                                "tsyndicate", "creative.mycontent.me", "mradx", "a-ads", "trafficstars",
                                "zeroredirect", "redirecting", "trackvoluum", "trackjs", "monetag", "adcash",
                                "propellerclick", "clickadu", "bidvertiser", "yllix", "richaudience",
                                "infolinks", "taboola", "outbrain", "revcontent", "onclickpredict",
                                "syndication", "adsco.re", "adxcore", "betway", "melbet", "mostbet",
                                "clicksor", "admaven", "trafficforce", "adreact", "viral9", "banner",
                                "popup", "pop_up", "tracker", "affiliate", "landing"
                            )
                            if (adPatterns.any { urlLower.contains(it) }) {
                                return true // Block completely - no navigation, no popup, no external browser
                            }

                            // 2. Allow if host matches the current active player host
                            val initialHost = try {
                                android.net.Uri.parse(currentUrl).host?.lowercase()
                            } catch (_: Exception) { null }

                            val reqHost = try { request.url?.host?.lowercase() } catch (_: Exception) { null }

                            if (!initialHost.isNullOrBlank() && !reqHost.isNullOrBlank()) {
                                if (reqHost == initialHost || reqHost.endsWith("." + initialHost)) {
                                    return false // Legitimate internal navigation of the player
                                }
                            }
                            
                            // 3. Dynamically check against any server domain decrypted in RAM from Worker KV
                            val kvDomains = (CloudflareConfigManager.currentServers.values + CloudflareConfigManager.currentAnimeServers.values)
                                .flatMap { listOfNotNull(it.base_url, it.stream_url, it.movie, it.tv, it.movie_template, it.tv_template) }
                                .mapNotNull { try { android.net.Uri.parse(it).host?.lowercase() } catch (_: Exception) { null } }
                                .filter { it.isNotBlank() }

                            val matchesKvDomain = kvDomains.any { dom ->
                                reqHost?.contains(dom) == true || dom.contains(reqHost ?: "__")
                            }

                            // 4. Only allow Play4u, KV-configured server domains, sub-frames, or direct media stream paths
                            val isSubFrame = request.isForMainFrame == false
                            val isPlay4uHost = Play4uEmbedResolver.isPlay4uUrl(url)
                            val isAllowed = isPlay4uHost ||
                                             matchesKvDomain ||
                                             isSubFrame ||
                                             urlLower.contains(com.example.data.security.AppSecurityUtil.getAnimeProviderKeyword()) ||
                                             urlLower.contains(".m3u8") || 
                                             urlLower.contains(".mp4") ||
                                             urlLower.contains(".ts") ||
                                             urlLower.contains("blob:") ||
                                             urlLower.contains("/embed") ||
                                             urlLower.contains("/player") ||
                                             urlLower.contains("/video/")
                                             
                            if (isAllowed) {
                                return false // Allow player to load stream
                            }
                            
                            // Silently drop and BLOCK all unwanted popups, external redirects, and ad links
                            return true
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: android.webkit.WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                playerBridge.onStreamError("main_frame_network_error")
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse: WebResourceResponse?
                        ) {
                            super.onReceivedHttpError(view, request, errorResponse)
                            val status = errorResponse?.statusCode ?: 200
                            if (request?.isForMainFrame == true && status in listOf(403, 404, 500, 502, 503, 504, 520, 521, 522)) {
                                playerBridge.onStreamError("http_$status")
                            }
                        }

                        override fun onReceivedSslError(
                            view: WebView?,
                            handler: android.webkit.SslErrorHandler?,
                            error: android.net.http.SslError?
                        ) {
                            // Never proceed on SSL certificate errors
                            handler?.cancel()
                            playerBridge.onStreamError("ssl_error")
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: android.webkit.RenderProcessGoneDetail?
                        ): Boolean {
                            val didCrash = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                detail?.didCrash() == true
                            } else {
                                true
                            }
                            android.util.Log.w("MediaPlayerScreen", "Chromium render process crash/termination intercepted safely (didCrash=$didCrash)")
                            com.example.data.CrashlyticsManager.recordException(
                                RuntimeException("WebView Render Process Gone (didCrash=$didCrash, activePlayer=$activePlayerType)"),
                                "MediaPlayer_RenderCrash"
                            )
                            try {
                                view?.let {
                                    (it.parent as? android.view.ViewGroup)?.removeView(it)
                                    it.destroy()
                                }
                            } catch (e: Exception) {
                                android.util.Log.w("MediaPlayerScreen", "Error disposing dead WebView: ${e.message}")
                            }
                            webViewInstance = null
                            rendererCrashed = true
                            if (!autoRecoveryAttempted) {
                                autoRecoveryAttempted = true
                                coroutineScope.launch {
                                    delay(400)
                                    rendererCrashed = false
                                    reloadKey++
                                }
                            }
                            return true
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            super.onProgressChanged(view, newProgress)
                            if (newProgress >= 90 && isWebLoading && !isFallbackSwitching) {
                                overlayStepIndex = 3
                            }
                        }

                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: android.os.Message?
                        ): Boolean {
                            // Block ALL popup window requests from embeds completely
                            return false
                        }

                        override fun onPermissionRequest(request: android.webkit.PermissionRequest) {
                            request.grant(request.resources)
                        }

                        override fun getDefaultVideoPoster(): android.graphics.Bitmap? {
                            return android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
                        }
                    }
                    setBackgroundColor(android.graphics.Color.BLACK)

                    // Enable third-party cookies for high-speed streaming CDNs and token authentication
                    try {
                        val cookieManager = android.webkit.CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                    } catch (_: Exception) {}

                    // Enable web contents debugging only in debug builds
                    if (com.example.BuildConfig.DEBUG) {
                        WebView.setWebContentsDebuggingEnabled(true)
                    } else {
                        WebView.setWebContentsDebuggingEnabled(false)
                    }

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        allowContentAccess = false
                        allowFileAccess = false
                        allowFileAccessFromFileURLs = false
                        allowUniversalAccessFromFileURLs = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        
                        // Performance and smoothness settings for low-end devices
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        userAgentString = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
                        
                        // Strict Ad Block via Browser constraints
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                    }
                    @Suppress("ClickableViewAccessibility")
                    setOnTouchListener { _, event ->
                        if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                            webBackControlsTouchKey++
                            com.example.ui.theme.AppThemeConfig.applyImmersiveFullscreen(activityRef, true)
                        }
                        false
                    }
                    addJavascriptInterface(playerBridge, "AndroidPlayerBridge")
                    webViewInstance = this
                    tag = currentUrl
                    loadStreamUrl(this, currentUrl)
                }
            },
            update = { webView ->
                webViewInstance = webView
                val previousUrl = webView.tag as? String
                if (previousUrl != currentUrl && currentUrl != "about:blank") {
                    webView.tag = currentUrl
                    loadStreamUrl(webView, currentUrl)
                }
            },
            onRelease = { webView ->
                try {
                    webView.stopLoading()
                    webView.onPause()
                    webView.webChromeClient = null
                    webView.webViewClient = android.webkit.WebViewClient()
                    (webView.parent as? android.view.ViewGroup)?.removeView(webView)
                    webView.destroy()
                } catch (e: Exception) {
                    android.util.Log.w("MediaPlayerScreen", "Error destroying WebView on release: ${e.message}")
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        }
        }

        // Cinematic OpeningOverlay + Smart Stream Engine Status for Home Section Player
        val isPlay4uUnresolvedError = activePlayerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true) &&
            !isResolvingPlay4u &&
            !isSniffingPlay4u &&
            resolvedPlay4uImdbId.isNullOrBlank()
        AnimatedVisibility(
            visible = (isWebLoading || isDirectExtracting || isSniffingPlay4u || (activePlayerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true) && isResolvingPlay4u)) &&
                !isPlay4uUnresolvedError &&
                (currentUrl != "about:blank" || activePlayerType.equals("DIRECT", ignoreCase = true) || activePlayerType.equals(Play4uEmbedResolver.SERVER_ID, ignoreCase = true)) &&
                !rendererCrashed,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(360)),
            modifier = Modifier.fillMaxSize()
        ) {
            val backdropUrl = anime?.bannerImage?.takeIf { it.isNotBlank() }
                ?: anime?.coverImage?.displayImage?.takeIf { it.isNotBlank() }
            val displayTitle = anime?.displayTitle?.takeIf { it.isNotBlank() } ?: title
            val subtitleBadge = if (isMovie) {
                "Movie"
            } else {
                "S${seasonNumber}:E${episodeNumber}"
            }
            val activeServerLabel = resolveServerDisplayName(activePlayerType)

            MaQiPlayerOpeningOverlay(
                title = displayTitle,
                subtitle = subtitleBadge,
                providerName = activeServerLabel,
                statusText = overlayStatusText,
                backdropUrl = backdropUrl,
                logoUrl = anime?.logoUrl,
                isFullscreen = true,
                stepIndex = overlayStepIndex,
                totalSteps = 3,
                latencyBadge = latencyPingBadge,
                isFallbackSwitching = isFallbackSwitching,
                onCloseClick = {
                    haptic()
                    handleClose()
                },
                bottomServerSwitcher = if (orderedCandidateServers.size > 1) {
                    {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isFallbackSwitching) "Auto-switching to backup server • Or tap manually:" else "Smart Auto-Server Active • Tap to switch:",
                                color = PureWhite.copy(alpha = 0.68f),
                                fontSize = 11.sp,
                                fontFamily = MazzardFontFamily
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    orderedCandidateServers.forEachIndexed { idx, srv ->
                                        val isSelected = activePlayerType.equals(srv, ignoreCase = true)
                                        val hasFailed = failedServers.any { it.equals(srv, ignoreCase = true) }
                                        val label = resolveServerDisplayName(srv)
                                        val statusPrefix = when {
                                            isSelected && isFallbackSwitching -> "🔄 "
                                            isSelected -> "⚡ "
                                            hasFailed -> "⚠️ "
                                            idx == 0 -> "★ "
                                            else -> ""
                                        }
                                        Surface(
                                            onClick = { switchServer(srv, isAutoFallback = false) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = when {
                                                isSelected -> BrandRed
                                                hasFailed -> Color.White.copy(alpha = 0.04f)
                                                else -> Color.White.copy(alpha = 0.09f)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    isSelected -> BrandRed
                                                    hasFailed -> Color(0xFFFF5252).copy(alpha = 0.35f)
                                                    else -> Color.White.copy(alpha = 0.15f)
                                                }
                                            )
                                        ) {
                                            Text(
                                                text = "$statusPrefix$label",
                                                color = when {
                                                    isSelected -> LocalOnThemeColor.current
                                                    hasFailed -> PureWhite.copy(alpha = 0.45f)
                                                    else -> PureWhite.copy(alpha = 0.90f)
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontFamily = MazzardFontFamily,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (rendererCrashed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PureBlack),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "Player Recovering...",
                        color = PureWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            rendererCrashed = false
                            reloadKey++
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandRed,
                            contentColor = LocalOnThemeColor.current
                        )
                    ) {
                        Text("Reload Player", color = LocalOnThemeColor.current)
                    }
                }
            }
        }

        // Friendly error card when Play4u couldn't match an IMDb ID for this title
        if (isPlay4uUnresolvedError && !rendererCrashed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PureBlack),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 28.dp)
                ) {
                    Text(
                        text = "Play4u IMDb Match Not Found",
                        color = PureWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MazzardFontFamily
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Could not find an IMDb ID (tt...) for \"$title\" to open play4u.org.",
                        color = PureWhite.copy(alpha = 0.68f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        fontFamily = MazzardFontFamily
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                haptic()
                                switchServer("DIRECT", isAutoFallback = false)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandRed,
                                contentColor = LocalOnThemeColor.current
                            )
                        ) {
                            Text("⚡ Direct Stream", color = LocalOnThemeColor.current, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                haptic()
                                play4uRetryKey++
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text("Retry Play4u", color = PureWhite)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TextButton(onClick = { handleClose() }) {
                        Text("Go Back", color = PureWhite.copy(alpha = 0.65f))
                    }
                }
            }
        }

        // Top Controls Bar for visible WebView embed mode (auto-hides after 3.2s so it never blocks player controls)
        AnimatedVisibility(
            visible = !activePlayerType.equals("DIRECT", ignoreCase = true) &&
                !isPlay4uNativeMode &&
                !isInPipMode &&
                (!isWebLoading || currentUrl == "about:blank") &&
                !isPlay4uUnresolvedError &&
                webBackControlsVisible,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(260)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(top = 12.dp, start = 12.dp, end = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptic()
                        handleClose()
                    },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_back_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { reloadPlayer() },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("player_reload_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reload Player",
                                tint = PureWhite,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptic()
                            showServerPicker = true
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Black.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("player_webview_server_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dns,
                                contentDescription = "Select Server",
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = resolveServerDisplayName(activePlayerType),
                                color = PureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = MazzardFontFamily
                            )
                        }
                    }
                }
            }
        }

        // Native ExoPlayer Mode for DIRECT streams OR Play4u sniffed HLS/MP4 streams
        var showInPlayerDownloadSheet by remember { mutableStateOf(false) }
        val isShowingNativePlayer = (activePlayerType.equals("DIRECT", ignoreCase = true) || isPlay4uNativeMode) &&
            directExtractResult != null &&
            !isDirectExtracting &&
            !isSniffingPlay4u
        if (isShowingNativePlayer) {
            val activeDirectResult = directExtractResult!!
            val thumbUrl = anime?.bannerImage ?: anime?.coverImage?.displayImage
            val rawSeasonEps = remember(anime?.seasonsData, seasonNumber) {
                val sKey = seasonNumber.toString()
                anime?.seasonsData?.get(sKey)
                    ?.sortedBy { it.epNum }
                    ?.distinctBy { it.epNum }
            }
            val epNumbers = remember(rawSeasonEps, anime?.seasons, anime?.episodes, seasonNumber, isMovie) {
                if (isMovie) {
                    emptyList()
                } else if (!rawSeasonEps.isNullOrEmpty()) {
                    rawSeasonEps.map { it.epNum }
                } else {
                    val count = anime?.seasons?.firstOrNull { it.season_number == seasonNumber }?.episode_count
                        ?: anime?.episodes
                        ?: 1
                    (1..count.coerceAtLeast(1)).toList()
                }
            }
            val epCount = epNumbers.size.coerceAtLeast(1)
            val playerEpisodes = remember(epNumbers, rawSeasonEps, thumbUrl, seasonNumber, isMovie) {
                if (isMovie) {
                    emptyList()
                } else {
                    val metaMap = rawSeasonEps?.associateBy { it.epNum }.orEmpty()
                    epNumbers.map { epNum ->
                        val epMeta = metaMap[epNum]
                        PlayerEpisodeItem(
                            episodeNumber = epNum,
                            title = epMeta?.title?.takeIf { it.isNotBlank() } ?: "Episode : $epNum",
                            subtitle = "Episode #$seasonNumber.$epNum",
                            thumbnailUrl = epMeta?.thumbnail?.takeIf { it.startsWith("http") } ?: thumbUrl
                        )
                    }
                }
            }
            val curEpIndex = epNumbers.indexOf(episodeNumber)
            val prevEpisodeNumber = when {
                curEpIndex > 0 -> epNumbers[curEpIndex - 1]
                curEpIndex == -1 && episodeNumber > 1 -> episodeNumber - 1
                else -> null
            }
            val nextEpisodeNumber = when {
                curEpIndex in 0 until epNumbers.size - 1 -> epNumbers[curEpIndex + 1]
                curEpIndex == -1 && episodeNumber < epCount -> episodeNumber + 1
                else -> null
            }
            val activeSourceTag = if (isPlay4uNativeMode) {
                "Play4u Native"
            } else {
                "Direct Extractor"
            }
            NativePlayerScreen(
                result = activeDirectResult,
                title = anime?.displayTitle?.takeIf { it.isNotBlank() } ?: title,
                subtitle = if (isMovie) "Movie • $activeSourceTag" else "S$seasonNumber E$episodeNumber • $activeSourceTag",
                seasonTitle = "Season $seasonNumber",
                currentEpisodeNumber = episodeNumber,
                isMovie = isMovie,
                episodes = playerEpisodes,
                defaultThumbnailUrl = thumbUrl,
                initialProgressSeconds = currentPlaybackSeconds,
                onProgressUpdate = { curSec, durSec ->
                    currentPlaybackSeconds = curSec
                    playbackDurationSeconds = durSec
                    onProgressUpdate(curSec, durSec, activePlayerType)
                },
                onSelectEpisode = { nextEp ->
                    currentPlaybackSeconds = 0
                    onEpisodeClick(nextEp)
                },
                onPreviousEpisode = if (!isMovie && prevEpisodeNumber != null) {
                    {
                        currentPlaybackSeconds = 0
                        onEpisodeClick(prevEpisodeNumber)
                    }
                } else null,
                onNextEpisode = if (!isMovie && nextEpisodeNumber != null) {
                    {
                        currentPlaybackSeconds = 0
                        onEpisodeClick(nextEpisodeNumber)
                    }
                } else null,
                isFullscreen = true,
                onToggleFullscreen = null,
                tmdbId = anime?.effectiveTmdbId ?: tmdbId,
                onBackClick = { handleClose() },
                onError = {
                    if (isPlay4uNativeMode) {
                        // Switch visibly to Play4u Web so user knows ExoPlayer failed on sniffed stream
                        switchServer(Play4uEmbedResolver.WEB_SERVER_ID, isAutoFallback = false)
                    }
                },
                onFallbackToWebView = {
                    // Open server picker so user can explicitly choose Direct Extractor / Play4u Native / Play4u Web
                    showServerPicker = true
                },
                onDownloadClick = {
                    showInPlayerDownloadSheet = true
                },
                modifier = Modifier.fillMaxSize()
            )

            if (showInPlayerDownloadSheet) {
                val resolvedId = anime?.id ?: animeId ?: title.hashCode()
                val resolvedTmdbId = anime?.effectiveTmdbId ?: when {
                    resolvedId >= 50_000_000 -> 0
                    resolvedId >= 10_000_000 -> resolvedId - 10_000_000
                    else -> resolvedId
                }
                val mediaTypeTag = when {
                    isMovie -> "movie"
                    isDetectedAnime -> "anime"
                    else -> "tv"
                }
                val downloadPageUrl = "tmdb://$mediaTypeTag/$resolvedTmdbId/$seasonNumber/$episodeNumber"
                com.example.ui.components.DownloadOptionsBottomSheet(
                    visible = showInPlayerDownloadSheet,
                    onDismiss = { showInPlayerDownloadSheet = false },
                    animeId = resolvedId,
                    animeTitle = anime?.displayTitle?.takeIf { it.isNotBlank() } ?: title,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    episodeTitle = if (isMovie) "Full Movie" else "Episode $episodeNumber",
                    thumbnail = thumbUrl,
                    pageUrl = downloadPageUrl,
                    currentServerName = activeDirectResult.sourceName,
                    isMovie = isMovie,
                    preExtractedResult = activeDirectResult
                )
            }
        } else if (activePlayerType.equals("DIRECT", ignoreCase = true) && directExtractResult == null && !isDirectExtracting) {
            // Direct Extractor finished with no links: compact sleek landscape card + UI-only Report Link
            var hasReportedUnavailable by remember(tmdbId, seasonNumber, episodeNumber, reloadKey) { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0B10)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF14161E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .widthIn(min = 290.dp, max = 420.dp)
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(Color(0xFFFFB74D).copy(alpha = 0.14f), CircleShape)
                                .border(1.dp, Color(0xFFFFB74D).copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = "Stream unavailable",
                                tint = Color(0xFFFFB74D),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Stream Temporarily Unavailable",
                            color = PureWhite,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = MazzardFontFamily,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Couldn't connect right now. Retry or try a backup player.",
                            color = PureWhite.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            fontFamily = MazzardFontFamily
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    haptic()
                                    hasReportedUnavailable = false
                                    reloadKey++
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PureWhite,
                                    contentColor = Color(0xFF0A0B10)
                                )
                            ) {
                                Text("Retry", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, fontFamily = MazzardFontFamily)
                            }
                            OutlinedButton(
                                onClick = {
                                    haptic()
                                    switchServer(Play4uEmbedResolver.SERVER_ID, isAutoFallback = false)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Text("Play4u", color = PureWhite, fontSize = 12.5.sp, fontFamily = MazzardFontFamily)
                            }
                            OutlinedButton(
                                onClick = {
                                    haptic()
                                    switchServer(Play4uEmbedResolver.WEB_SERVER_ID, isAutoFallback = false)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Text("Web", color = PureWhite, fontSize = 12.5.sp, fontFamily = MazzardFontFamily)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                enabled = !hasReportedUnavailable,
                                onClick = {
                                    haptic()
                                    hasReportedUnavailable = true
                                    android.widget.Toast.makeText(
                                        context,
                                        "Link reported. Thanks for the feedback!",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(
                                    text = if (hasReportedUnavailable) "✓ Link reported" else "Report Link",
                                    color = if (hasReportedUnavailable) Color(0xFF4ADE80) else PureWhite.copy(alpha = 0.60f),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (hasReportedUnavailable) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFamily = MazzardFontFamily
                                )
                            }
                            TextButton(
                                onClick = { handleClose() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(
                                    text = "Go Back",
                                    color = PureWhite.copy(alpha = 0.65f),
                                    fontSize = 11.5.sp,
                                    fontFamily = MazzardFontFamily
                                )
                            }
                        }
                    }
                }
            }
        } else if (isPlay4uNativeMode && directExtractResult == null && !isSniffingPlay4u && !isResolvingPlay4u && !resolvedPlay4uImdbId.isNullOrBlank()) {
            // Clear testing state when Play4u Native sniffer didn't find an .m3u8 URL
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PureBlack),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 28.dp)
                ) {
                    Text(
                        text = "Play4u Native (.m3u8) Not Captured",
                        color = PureWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MazzardFontFamily
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Hidden sniffer couldn't capture a direct .m3u8 from play4u.org yet. Try Play4u Web or switch to Direct Extractor.",
                        color = PureWhite.copy(alpha = 0.68f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        fontFamily = MazzardFontFamily
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                haptic()
                                switchServer(Play4uEmbedResolver.WEB_SERVER_ID, isAutoFallback = false)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandRed,
                                contentColor = LocalOnThemeColor.current
                            )
                        ) {
                            Text("🌐 Play4u Web", color = LocalOnThemeColor.current, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                haptic()
                                reloadKey++
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text("Retry Native", color = PureWhite)
                        }
                        OutlinedButton(
                            onClick = {
                                haptic()
                                switchServer("DIRECT", isAutoFallback = false)
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text("Direct", color = PureWhite)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TextButton(onClick = { handleClose() }) {
                        Text("Go Back", color = PureWhite.copy(alpha = 0.65f))
                    }
                }
            }
        }

        // Server selection dropdown popup (Top-Right clean menu)
        if (showServerPicker && !isInPipMode) {
            val themeColor = LocalThemeColor.current
            val serverList = remember(orderedCandidateServers) {
                val items = mutableListOf(
                    StreamingServerConfig(
                        id = "DIRECT",
                        name = "⚡ Direct Extractor",
                        category = "Primary ExoPlayer"
                    ),
                    StreamingServerConfig(
                        id = Play4uEmbedResolver.SERVER_ID,
                        name = "🎬 ${Play4uEmbedResolver.DISPLAY_NAME}",
                        category = "Sniff .m3u8 → ExoPlayer"
                    ),
                    StreamingServerConfig(
                        id = Play4uEmbedResolver.WEB_SERVER_ID,
                        name = "🌐 ${Play4uEmbedResolver.WEB_DISPLAY_NAME}",
                        category = "WebView Embed"
                    )
                )
                val extraWeb = orderedCandidateServers.firstOrNull {
                    !it.equals("DIRECT", ignoreCase = true) && !Play4uEmbedResolver.isPlay4uServerId(it)
                }
                if (extraWeb != null) {
                    items.add(
                        StreamingServerConfig(
                            id = extraWeb,
                            name = "🛡️ ${resolveServerDisplayName(extraWeb)}",
                            category = "Backup Embed"
                        )
                    )
                }
                items
            }

            // Click outside to dismiss
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showServerPicker = false
                    }
            )

            // Top-right dropdown box
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 58.dp, end = 16.dp)
                    .widthIn(min = 160.dp, max = 220.dp)
                    .background(Color(0xFF181818), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF333333), RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Select Server",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = MazzardFontFamily,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    serverList.forEach { srvConfig ->
                        val srvId = srvConfig.id ?: srvConfig.name ?: ""
                        val isSelected = activePlayerType.equals(srvId, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) themeColor.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable {
                                    haptic()
                                    switchServer(srvId)
                                    showServerPicker = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = srvConfig.name ?: srvId,
                                color = if (isSelected) themeColor else Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = MazzardFontFamily
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = themeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

    }
}
