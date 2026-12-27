package com.example.ui.player

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.MaQiApplication
import com.example.data.extractor.ExtractResult
import com.example.data.extractor.ExtractedStreamLink
import com.example.data.extractor.ExtractedSubtitleTrack
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/**
 * Headless hidden WebView sniffer that extracts the real HLS (.m3u8) / MP4 stream URL,
 * subtitle tracks (.vtt/.srt), and required HTTP headers from play4u.org so playback
 * runs natively inside ExoPlayer ([NativePlayerScreen]).
 *
 * Returns null on timeout/failure so the caller can seamlessly fall back to the
 * live Play4u WebView embed player.
 */
object Play4uNativeSniffer {

    private const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    private const val DEFAULT_TIMEOUT_MS = 12_500L
    private const val SETTLE_WINDOW_MS = 500L
    private const val CACHE_TTL_MS = 10L * 60L * 1000L // 10 minutes

    private data class CachedEntry(val timestampMs: Long, val result: ExtractResult)

    private val streamCache = ConcurrentHashMap<String, CachedEntry>()

    private val BLOCKED_SUBSTRINGS = listOf(
        "doubleclick", "googlesyndication", "googleads", "cloudflareinsights",
        "analytics", "beacon", "adsterra", "popads", "exoclick", "propeller",
        "thumbs", "sprite", "preview", "trailer", "favicon", "fonts.",
        "jwpsrv", "imasdk", "adsystem", "tracker", "pixel"
    )

    private val NON_MEDIA_EXTENSIONS = listOf(
        ".js", ".css", ".png", ".jpg", ".jpeg", ".webp", ".gif", ".svg",
        ".woff", ".woff2", ".ttf", ".ico", ".json", ".html", ".htm"
    )

    private fun isCandidateStreamUrl(rawUrl: String): Boolean {
        val lower = rawUrl.lowercase(Locale.US)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        if (BLOCKED_SUBSTRINGS.any { lower.contains(it) }) return false
        val pathPart = lower.substringBefore('?').substringBefore('#')
        if (NON_MEDIA_EXTENSIONS.any { pathPart.endsWith(it) }) return false
        if (pathPart.endsWith(".ts") || pathPart.endsWith(".m4s")) return false
        return pathPart.endsWith(".m3u8") ||
            pathPart.endsWith(".mpd") ||
            pathPart.endsWith(".mp4") ||
            lower.contains(".m3u8?") ||
            lower.contains(".m3u8&") ||
            lower.contains(".mp4?") ||
            lower.contains("master.txt") ||
            lower.contains("/hls/") && (lower.contains("master") || lower.contains("playlist") || lower.contains("index"))
    }

    private fun isMasterPlaylist(url: String): Boolean {
        val lower = url.lowercase(Locale.US)
        return lower.contains("master") ||
            lower.contains("index.m3u8") ||
            lower.contains("playlist.m3u8") ||
            (!lower.contains("_720") && !lower.contains("_480") && !lower.contains("_360") && !lower.contains("_1080") && lower.contains(".m3u8"))
    }

    private fun isCandidateSubtitleUrl(rawUrl: String): Boolean {
        val lower = rawUrl.lowercase(Locale.US)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        if (lower.contains("thumb") || lower.contains("sprite") || lower.contains("preview") || lower.contains("storyboard")) {
            return false
        }
        val pathPart = lower.substringBefore('?').substringBefore('#')
        return pathPart.endsWith(".vtt") || pathPart.endsWith(".srt")
    }

    private fun buildHeaders(streamUrl: String, capturedReferer: String?, capturedOrigin: String?): Map<String, String> {
        val headers = linkedMapOf<String, String>()
        headers["User-Agent"] = MOBILE_USER_AGENT
        headers["Referer"] = capturedReferer?.takeIf { it.isNotBlank() } ?: Play4uEmbedResolver.REFERER
        headers["Origin"] = capturedOrigin?.takeIf { it.isNotBlank() } ?: Play4uEmbedResolver.BASE_URL
        val cookies = try {
            val c1 = CookieManager.getInstance().getCookie(streamUrl)
            val c2 = CookieManager.getInstance().getCookie(Play4uEmbedResolver.BASE_URL)
            listOfNotNull(c1, c2).filter { it.isNotBlank() }.distinct().joinToString("; ")
        } catch (_: Exception) {
            ""
        }
        if (cookies.isNotBlank()) {
            headers["Cookie"] = cookies
        }
        return headers
    }

    fun getCached(play4uUrl: String): ExtractResult? {
        val entry = streamCache[play4uUrl] ?: return null
        return if (System.currentTimeMillis() - entry.timestampMs < CACHE_TTL_MS) {
            entry.result
        } else {
            streamCache.remove(play4uUrl)
            null
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    suspend fun extract(
        context: Context,
        play4uUrl: String,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        onStatusUpdate: (String) -> Unit = {}
    ): ExtractResult? {
        if (play4uUrl.isBlank() || !Play4uEmbedResolver.isPlay4uUrl(play4uUrl)) return null

        getCached(play4uUrl)?.let {
            return it
        }

        val appContext = context.applicationContext
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                val mainHandler = Handler(Looper.getMainLooper())
                var completed = false
                var webView: WebView? = null
                var settleScheduled = false
                var detectedLanguage = "Hindi"
                var detectedLabel = "Play4u Native"
                val candidateUrls = mutableListOf<String>()
                val candidateHeaders = ConcurrentHashMap<String, Pair<String?, String?>>()
                val subtitleUrls = linkedSetOf<String>()

                fun cleanup() {
                    mainHandler.removeCallbacksAndMessages(null)
                    try {
                        webView?.let { wv ->
                            wv.stopLoading()
                            wv.loadUrl("about:blank")
                            wv.onPause()
                            wv.removeJavascriptInterface("Play4uSnifferBridge")
                            wv.webChromeClient = null
                            wv.webViewClient = WebViewClient()
                            wv.destroy()
                        }
                    } catch (_: Exception) {}
                    webView = null
                }

                fun finish(result: ExtractResult?) {
                    if (completed) return
                    completed = true
                    cleanup()
                    if (result != null) {
                        streamCache[play4uUrl] = CachedEntry(System.currentTimeMillis(), result)
                    }
                    if (continuation.isActive) {
                        continuation.resume(result)
                    }
                }

                fun buildResultAndFinish() {
                    if (completed) return
                    val bestUrl = synchronized(candidateUrls) {
                        candidateUrls.firstOrNull { isMasterPlaylist(it) } ?: candidateUrls.firstOrNull()
                    }
                    if (bestUrl.isNullOrBlank()) {
                        finish(null)
                        return
                    }
                    val (capRef, capOrig) = candidateHeaders[bestUrl] ?: (null to null)
                    val headers = buildHeaders(bestUrl, capRef, capOrig)
                    val streamType = when {
                        bestUrl.lowercase(Locale.US).contains(".mp4") -> "mp4"
                        bestUrl.lowercase(Locale.US).contains(".mpd") -> "dash"
                        else -> "hls"
                    }
                    val subTracks = subtitleUrls.mapIndexed { idx, subUrl ->
                        val lower = subUrl.lowercase(Locale.US)
                        val lang = when {
                            lower.contains("hi") || lower.contains("hindi") -> "Hindi"
                            lower.contains("en") || lower.contains("eng") -> "English"
                            lower.contains("ta") || lower.contains("tamil") -> "Tamil"
                            lower.contains("te") || lower.contains("telugu") -> "Telugu"
                            else -> "Subtitle ${idx + 1}"
                        }
                        ExtractedSubtitleTrack(lang = lang, url = subUrl, isDefault = idx == 0)
                    }

                    val links = synchronized(candidateUrls) { candidateUrls.distinct() }.mapIndexed { idx, url ->
                        val (r, o) = candidateHeaders[url] ?: (null to null)
                        val type = if (url.lowercase(Locale.US).contains(".mp4")) "mp4" else "hls"
                        val qLabel = when {
                            url.contains("2160") || url.contains("4k", ignoreCase = true) -> "4K"
                            url.contains("1080") -> "1080p"
                            url.contains("720") -> "720p"
                            url.contains("480") -> "480p"
                            else -> "Auto HD"
                        }
                        val name = if (idx == 0) "$detectedLabel (.m3u8 $qLabel)" else "Play4u Native Stream ${idx + 1} ($qLabel)"
                        ExtractedStreamLink(
                            id = "play4u_$idx",
                            name = name,
                            quality = qLabel,
                            url = url,
                            type = type,
                            audio = detectedLanguage,
                            headers = buildHeaders(url, r, o),
                            subtitles = subTracks
                        )
                    }

                    finish(
                        ExtractResult(
                            url = bestUrl,
                            headers = headers,
                            subtitles = subTracks.map { it.url },
                            subtitleTracks = subTracks,
                            streamLinks = links,
                            sourceName = detectedLabel
                        )
                    )
                }

                fun recordStreamCandidate(url: String, referer: String? = null, origin: String? = null) {
                    if (completed) return
                    val clean = url.trim()
                    if (!isCandidateStreamUrl(clean)) return
                    if (!referer.isNullOrBlank() || !origin.isNullOrBlank()) {
                        candidateHeaders[clean] = referer to origin
                    }
                    val added = synchronized(candidateUrls) {
                        if (candidateUrls.none { it == clean }) {
                            // Insert master playlists at front so ExoPlayer picks adaptive quality
                            if (isMasterPlaylist(clean)) {
                                candidateUrls.add(0, clean)
                            } else {
                                candidateUrls.add(clean)
                            }
                            true
                        } else {
                            false
                        }
                    }
                    if (added && !settleScheduled) {
                        settleScheduled = true
                        mainHandler.post {
                            onStatusUpdate("⚡ Play4u stream locked • Launching Native Player...")
                        }
                        mainHandler.postDelayed({ buildResultAndFinish() }, SETTLE_WINDOW_MS)
                    }
                }

                fun recordSubtitle(url: String) {
                    if (completed) return
                    val clean = url.trim()
                    if (isCandidateSubtitleUrl(clean)) {
                        subtitleUrls.add(clean)
                    }
                }

                val jsBridge = object {
                    @JavascriptInterface
                    fun onStreamFound(url: String?) {
                        if (!url.isNullOrBlank()) {
                            mainHandler.post { recordStreamCandidate(url) }
                        }
                    }

                    @JavascriptInterface
                    fun onSubtitleFound(url: String?) {
                        if (!url.isNullOrBlank()) {
                            mainHandler.post { recordSubtitle(url) }
                        }
                    }

                    @JavascriptInterface
                    fun onMeta(lang: String?, label: String?) {
                        if (!lang.isNullOrBlank()) detectedLanguage = lang.trim().take(24)
                        if (!label.isNullOrBlank()) detectedLabel = label.trim().take(36)
                    }
                }

                val hookScript = """
                    (function() {
                        if (window.__maqiPlay4uHooked) return;
                        window.__maqiPlay4uHooked = true;
                        function report(u) {
                            try {
                                if (typeof u === 'string' && u.length > 8 && window.Play4uSnifferBridge) {
                                    var low = u.toLowerCase();
                                    if (low.indexOf('.m3u8') !== -1 || low.indexOf('.mp4') !== -1 || low.indexOf('.mpd') !== -1) {
                                        window.Play4uSnifferBridge.onStreamFound(u);
                                    } else if (low.indexOf('.vtt') !== -1 || low.indexOf('.srt') !== -1) {
                                        window.Play4uSnifferBridge.onSubtitleFound(u);
                                    }
                                }
                            } catch(_) {}
                        }
                        function readMeta() {
                            try {
                                var p = window.__PA_PLAY__;
                                if (p && p.streams && p.streams.length > 0 && window.Play4uSnifferBridge) {
                                    var s = p.streams[0];
                                    var lang = (s.languages && s.languages[0] && s.languages[0].name) ? s.languages[0].name : '';
                                    var lbl = (s.label && s.label.length > 0) ? ('Play4u Native ' + s.label) : 'Play4u Native';
                                    window.Play4uSnifferBridge.onMeta(lang, lbl);
                                }
                            } catch(_) {}
                        }
                        try {
                            var origFetch = window.fetch;
                            if (typeof origFetch === 'function') {
                                window.fetch = function(input) {
                                    try {
                                        var u = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
                                        report(u);
                                    } catch(_) {}
                                    return origFetch.apply(this, arguments);
                                };
                            }
                        } catch(_) {}
                        try {
                            var origOpen = XMLHttpRequest.prototype.open;
                            XMLHttpRequest.prototype.open = function(method, url) {
                                try { report(url); } catch(_) {}
                                return origOpen.apply(this, arguments);
                            };
                        } catch(_) {}
                        try {
                            var desc = Object.getOwnPropertyDescriptor(HTMLMediaElement.prototype, 'src');
                            if (desc && desc.set) {
                                var origSet = desc.set;
                                Object.defineProperty(HTMLMediaElement.prototype, 'src', {
                                    configurable: true,
                                    get: desc.get,
                                    set: function(v) { report(v); return origSet.call(this, v); }
                                });
                            }
                        } catch(_) {}
                        try {
                            function hookHls() {
                                if (window.Hls && window.Hls.prototype && !window.Hls.prototype.__maqiHooked) {
                                    window.Hls.prototype.__maqiHooked = true;
                                    var origLoad = window.Hls.prototype.loadSource;
                                    window.Hls.prototype.loadSource = function(src) {
                                        report(src);
                                        return origLoad.apply(this, arguments);
                                    };
                                }
                            }
                            hookHls();
                            setInterval(hookHls, 250);
                        } catch(_) {}
                        function scanDomAndAutoPlay() {
                            try {
                                readMeta();
                                var vids = document.querySelectorAll('video');
                                for (var i = 0; i < vids.length; i++) {
                                    var v = vids[i];
                                    if (v.currentSrc) report(v.currentSrc);
                                    if (v.src) report(v.src);
                                    var srcs = v.querySelectorAll('source');
                                    for (var j = 0; j < srcs.length; j++) {
                                        if (srcs[j].src) report(srcs[j].src);
                                    }
                                    var tracks = v.querySelectorAll('track');
                                    for (var k = 0; k < tracks.length; k++) {
                                        if (tracks[k].src) report(tracks[k].src);
                                    }
                                    try { v.muted = true; v.play && v.play().catch(function(){}); } catch(_) {}
                                }
                                var btn = document.querySelector('button[aria-label*="Play" i], .play-btn, .vjs-big-play-button, [data-action="play"]');
                                if (btn) { try { btn.click(); } catch(_) {} }
                            } catch(_) {}
                        }
                        scanDomAndAutoPlay();
                        setInterval(scanDomAndAutoPlay, 450);
                    })();
                """.trimIndent()

                continuation.invokeOnCancellation {
                    mainHandler.post { cleanup() }
                }

                // Hard timeout -> return null so caller falls back to WebView Embed
                mainHandler.postDelayed({
                    if (!completed) {
                        if (candidateUrls.isNotEmpty()) {
                            buildResultAndFinish()
                        } else {
                            finish(null)
                        }
                    }
                }, timeoutMs)

                try {
                    MaQiApplication.ensureWebViewDirectories(appContext)
                    val wv = WebView(appContext)
                    webView = wv

                    try {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)
                    } catch (_: Exception) {}

                    wv.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        allowContentAccess = false
                        allowFileAccess = false
                        userAgentString = MOBILE_USER_AGENT
                        cacheMode = WebSettings.LOAD_DEFAULT
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        // Skip loading heavy images in the hidden sniffer
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                    }

                    wv.addJavascriptInterface(jsBridge, "Play4uSnifferBridge")
                    wv.webChromeClient = object : WebChromeClient() {
                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: android.os.Message?
                        ): Boolean = false
                    }
                    wv.webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            view?.evaluateJavascript(hookScript, null)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript(hookScript, null)
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val reqUrl = request?.url?.toString().orEmpty()
                            if (reqUrl.isNotBlank()) {
                                if (isCandidateStreamUrl(reqUrl)) {
                                    val reqHeaders = request?.requestHeaders
                                    val ref = reqHeaders?.entries?.firstOrNull { it.key.equals("Referer", true) }?.value
                                    val orig = reqHeaders?.entries?.firstOrNull { it.key.equals("Origin", true) }?.value
                                    mainHandler.post { recordStreamCandidate(reqUrl, ref, orig) }
                                } else if (isCandidateSubtitleUrl(reqUrl)) {
                                    mainHandler.post { recordSubtitle(reqUrl) }
                                }
                            }
                            return MaQiWebViewShield.shouldInterceptRequest(request)
                                ?: super.shouldInterceptRequest(view, request)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            val scheme = request?.url?.scheme?.lowercase(Locale.US).orEmpty()
                            if (scheme != "http" && scheme != "https") return true
                            return !Play4uEmbedResolver.isPlay4uUrl(url) && request?.isForMainFrame == true
                        }
                    }

                    onStatusUpdate("⚡ Extracting Play4u HD stream for Native Player...")
                    wv.loadUrl(
                        play4uUrl,
                        mapOf(
                            "Referer" to Play4uEmbedResolver.REFERER,
                            "User-Agent" to MOBILE_USER_AGENT
                        )
                    )
                } catch (_: Exception) {
                    finish(null)
                }
            }
        }
    }
}
