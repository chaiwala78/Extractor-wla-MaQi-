package com.example.data.extractor

import com.example.data.api.ResilientDns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Stream URL validator using GET `Range: bytes=0-8191` probes (never HEAD, which many CDNs spoof).
 *
 * Classifies into three outcomes:
 * - VALID: media signature/headers verified (cached 90s)
 * - DEAD: unusable (401/403/404/410/5xx or HTML error page) — requires 2 agreeing failures before condemning (cached 60s)
 * - UNKNOWN: inconclusive (timeout, 429 rate-limit, transient flake) — never cached or blacklisted
 *
 * Also sniffs container format and scans MKV EBML headers for risky audio codecs (DTS/EAC3).
 */
object StreamValidator {

    private const val RANGE_PROBE_BYTES = 8191
    private const val VALID_CACHE_TTL_MS = 90_000L
    private const val DEAD_CACHE_TTL_MS = 60_000L
    private const val FAILURE_THRESHOLD = 2

    enum class ProbeOutcome { VALID, DEAD, UNKNOWN }

    enum class ContainerType { MP4, MKV, WEBM, MPEGTS, HLS, MPD, UNKNOWN }

    enum class AudioRisk { SAFE, RISKY, UNKNOWN }

    data class ValidationResult(
        val outcome: ProbeOutcome,
        val statusCode: Int? = null,
        val contentType: String? = null,
        val supportsRange: Boolean = false,
        val containerType: ContainerType = ContainerType.UNKNOWN,
        val audioRisk: AudioRisk = AudioRisk.UNKNOWN,
        val probeMs: Long = 0L,
        val error: String? = null,
        val timestampMs: Long = System.currentTimeMillis()
    ) {
        val isValid: Boolean get() = outcome == ProbeOutcome.VALID
    }

    private data class DeadCounter(val count: Int, val firstAtMs: Long)

    private val resultCache = ConcurrentHashMap<String, ValidationResult>()
    private val deadCounters = ConcurrentHashMap<String, DeadCounter>()

    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun cacheKeyOf(url: String): String = url.substringBefore("?")

    fun getCached(url: String): ValidationResult? {
        val key = cacheKeyOf(url)
        val cached = resultCache[key] ?: return null
        val age = System.currentTimeMillis() - cached.timestampMs
        val ttl = if (cached.outcome == ProbeOutcome.VALID) VALID_CACHE_TTL_MS else DEAD_CACHE_TTL_MS
        return if (age < ttl) cached else {
            resultCache.remove(key)
            null
        }
    }

    fun isKnownDead(url: String): Boolean = getCached(url)?.outcome == ProbeOutcome.DEAD

    suspend fun probe(
        url: String,
        headers: Map<String, String> = emptyMap(),
        forceRefresh: Boolean = false
    ): ValidationResult = withContext(Dispatchers.IO) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return@withContext ValidationResult(
                outcome = ProbeOutcome.DEAD,
                error = "Invalid URL scheme"
            )
        }

        val key = cacheKeyOf(url)
        if (!forceRefresh) {
            getCached(url)?.let { return@withContext it }
        }

        val startedAt = System.currentTimeMillis()
        try {
            val reqBuilder = Request.Builder()
                .url(url)
                .get()
                .header("Range", "bytes=0-$RANGE_PROBE_BYTES")
            headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", ignoreCase = true)) {
                    reqBuilder.header(k, v)
                }
            }

            probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - startedAt
                val code = resp.code
                val contentType = resp.header("Content-Type")?.lowercase().orEmpty()
                val acceptRanges = resp.header("Accept-Ranges")?.lowercase().orEmpty()
                val supportsRange = code == 206 || acceptRanges.contains("bytes")

                if (code == 429 || code == 408) {
                    return@withContext ValidationResult(
                        outcome = ProbeOutcome.UNKNOWN,
                        statusCode = code,
                        contentType = contentType,
                        probeMs = elapsed,
                        error = "HTTP $code (inconclusive)"
                    )
                }

                if (code == 401 || code == 403 || code == 404 || code == 410 || code == 451 || code >= 500) {
                    return@withContext recordFailure(
                        key = key,
                        statusCode = code,
                        contentType = contentType,
                        probeMs = elapsed,
                        error = "HTTP $code"
                    )
                }

                val body = resp.body
                val bytes = ByteArray(RANGE_PROBE_BYTES + 1)
                var readTotal = 0
                body?.byteStream()?.use { input ->
                    while (readTotal < bytes.size) {
                        val n = input.read(bytes, readTotal, bytes.size - readTotal)
                        if (n <= 0) break
                        readTotal += n
                    }
                }
                val slice = if (readTotal == bytes.size) bytes else bytes.copyOf(readTotal)

                if (contentType.contains("text/html") || looksLikeHtml(slice)) {
                    return@withContext recordFailure(
                        key = key,
                        statusCode = code,
                        contentType = contentType,
                        probeMs = elapsed,
                        error = "HTML error page"
                    )
                }

                val container = detectContainer(url, contentType, slice)
                val audioRisk = if (container == ContainerType.MKV || container == ContainerType.WEBM) {
                    sniffMkvAudioRisk(slice)
                } else {
                    AudioRisk.SAFE
                }

                deadCounters.remove(key)
                val validResult = ValidationResult(
                    outcome = ProbeOutcome.VALID,
                    statusCode = code,
                    contentType = contentType,
                    supportsRange = supportsRange,
                    containerType = container,
                    audioRisk = audioRisk,
                    probeMs = elapsed
                )
                resultCache[key] = validResult
                validResult
            }
        } catch (e: Exception) {
            val elapsed = System.currentTimeMillis() - startedAt
            // Network timeouts/resets stay UNKNOWN — never blacklist a slow CDN!
            ValidationResult(
                outcome = ProbeOutcome.UNKNOWN,
                probeMs = elapsed,
                error = e.message ?: "Probe timeout"
            )
        }
    }

    private fun recordFailure(
        key: String,
        statusCode: Int,
        contentType: String,
        probeMs: Long,
        error: String
    ): ValidationResult {
        val now = System.currentTimeMillis()
        val prev = deadCounters[key]
        val nextCount = if (prev != null && now - prev.firstAtMs < DEAD_CACHE_TTL_MS) prev.count + 1 else 1
        deadCounters[key] = DeadCounter(nextCount, prev?.firstAtMs ?: now)

        val outcome = if (nextCount >= FAILURE_THRESHOLD) ProbeOutcome.DEAD else ProbeOutcome.UNKNOWN
        val res = ValidationResult(
            outcome = outcome,
            statusCode = statusCode,
            contentType = contentType,
            probeMs = probeMs,
            error = error,
            timestampMs = now
        )
        if (outcome == ProbeOutcome.DEAD) {
            resultCache[key] = res
        }
        return res
    }

    private fun looksLikeHtml(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        val head = String(bytes, 0, minOf(bytes.size, 256), Charsets.UTF_8).trimStart().lowercase()
        return head.startsWith("<!doctype html") || head.startsWith("<html") || head.startsWith("<head")
    }

    fun detectContainer(url: String, contentType: String, head: ByteArray): ContainerType {
        val headText = if (head.isNotEmpty()) String(head, 0, minOf(head.size, 64), Charsets.UTF_8) else ""
        if (headText.trimStart().startsWith("#EXTM3U") || contentType.contains("mpegurl") || url.contains(".m3u8", true)) {
            return ContainerType.HLS
        }
        if (headText.contains("<MPD", ignoreCase = true) || contentType.contains("dash+xml") || url.contains(".mpd", true)) {
            return ContainerType.MPD
        }
        // EBML magic: 1A 45 DF A3 (MKV / WebM)
        if (head.size >= 4 &&
            head[0] == 0x1A.toByte() &&
            head[1] == 0x45.toByte() &&
            head[2] == 0xDF.toByte() &&
            head[3] == 0xA3.toByte()
        ) {
            val headerAscii = String(head, 0, minOf(head.size, 64), Charsets.ISO_8859_1).lowercase()
            return if (headerAscii.contains("webm")) ContainerType.WEBM else ContainerType.MKV
        }
        // MP4/MOV 'ftyp' box at bytes 4..7
        if (head.size >= 8 &&
            head[4] == 'f'.code.toByte() &&
            head[5] == 't'.code.toByte() &&
            head[6] == 'y'.code.toByte() &&
            head[7] == 'p'.code.toByte()
        ) {
            return ContainerType.MP4
        }
        // MPEG-TS sync byte 0x47
        if (head.isNotEmpty() && head[0] == 0x47.toByte() && (head.size < 189 || head[188] == 0x47.toByte())) {
            return ContainerType.MPEGTS
        }
        return when {
            contentType.contains("matroska") || url.contains(".mkv", true) -> ContainerType.MKV
            contentType.contains("webm") || url.contains(".webm", true) -> ContainerType.WEBM
            contentType.contains("mp4") || url.contains(".mp4", true) -> ContainerType.MP4
            contentType.contains("mp2t") -> ContainerType.MPEGTS
            else -> ContainerType.UNKNOWN
        }
    }

    /**
     * Scans the first 8 KB of an EBML (MKV/WebM) header for codec ID strings that commonly
     * fail silently on stock Android hardware decoders (DTS / TrueHD / EAC3).
     */
    private fun sniffMkvAudioRisk(head: ByteArray): AudioRisk {
        if (head.size < 32) return AudioRisk.UNKNOWN
        val ascii = String(head, Charsets.ISO_8859_1)
        val risky = ascii.contains("A_DTS") ||
            ascii.contains("A_TRUEHD") ||
            ascii.contains("A_EAC3") ||
            ascii.contains("A_MLP")
        return if (risky) AudioRisk.RISKY else AudioRisk.SAFE
    }
}
