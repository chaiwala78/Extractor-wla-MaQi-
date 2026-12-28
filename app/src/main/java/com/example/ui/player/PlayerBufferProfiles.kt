package com.example.ui.player

import androidx.media3.exoplayer.DefaultLoadControl

/**
 * Container- and codec-specific ExoPlayer buffer profiles balancing fast time-to-first-frame
 * with steady decode and seek headroom across MP4, MKV, WebM, MPEG-TS, HLS, H.264, HEVC, and VP9.
 */
object PlayerBufferProfiles {

    data class BufferProfile(
        val id: String,
        val minBufferMs: Int,
        val maxBufferMs: Int,
        val bufferForPlaybackMs: Int,
        val bufferForPlaybackAfterRebufferMs: Int,
        val prioritizeTimeOverSizeThresholds: Boolean = true
    )

    private val PROFILES: Map<String, BufferProfile> = mapOf(
        "mp4-h264" to BufferProfile("mp4-h264", 15_000, 45_000, 1_000, 2_200, true),
        "mp4-hevc" to BufferProfile("mp4-hevc", 18_000, 45_000, 1_200, 2_800, true),
        "mkv-hevc" to BufferProfile("mkv-hevc", 20_000, 50_000, 1_500, 3_000, true),
        "mkv-h264" to BufferProfile("mkv-h264", 15_000, 45_000, 1_200, 2_500, true),
        "mpegts" to BufferProfile("mpegts", 15_000, 45_000, 1_200, 2_500, true),
        "webm-vp9" to BufferProfile("webm-vp9", 15_000, 45_000, 1_200, 2_500, true),
        "webm-vp8" to BufferProfile("webm-vp8", 12_000, 40_000, 1_000, 2_000, true),
        "hls" to BufferProfile("hls", 12_000, 45_000, 800, 1_500, true)
    )

    private const val DATA_SAVER_MIN_BUFFER_MS = 10_000
    private const val DATA_SAVER_MAX_BUFFER_MS = 25_000

    private val HEVC_REGEX = Regex("""x265|h\.?265|hevc|10bit""", RegexOption.IGNORE_CASE)

    fun isHevcUrl(url: String): Boolean = HEVC_REGEX.containsMatchIn(url)

    fun resolveProfile(
        url: String,
        streamType: String? = null,
        dataSaver: Boolean = false
    ): BufferProfile {
        val lower = url.lowercase()
        val isHevc = isHevcUrl(lower)
        val type = streamType?.lowercase().orEmpty()

        val key = when {
            type == "hls" || lower.contains(".m3u8") -> "hls"
            type == "dash" || lower.contains(".mpd") -> "hls"
            lower.contains(".mkv") -> if (isHevc) "mkv-hevc" else "mkv-h264"
            lower.contains(".webm") -> if (lower.contains("vp8")) "webm-vp8" else "webm-vp9"
            lower.contains(".ts") || lower.contains("mpegts") -> "mpegts"
            lower.contains(".mp4") || lower.contains(".m4v") -> if (isHevc) "mp4-hevc" else "mp4-h264"
            isHevc -> "mp4-hevc"
            else -> "hls"
        }
        val base = PROFILES[key] ?: PROFILES.getValue("hls")
        return if (dataSaver) {
            base.copy(
                id = "${base.id}-saver",
                minBufferMs = minOf(base.minBufferMs, DATA_SAVER_MIN_BUFFER_MS),
                maxBufferMs = minOf(base.maxBufferMs, DATA_SAVER_MAX_BUFFER_MS)
            )
        } else {
            base
        }
    }

    fun buildLoadControl(
        url: String,
        streamType: String? = null,
        dataSaver: Boolean = false
    ): DefaultLoadControl {
        val profile = resolveProfile(url, streamType, dataSaver)
        return DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                profile.minBufferMs,
                profile.maxBufferMs,
                profile.bufferForPlaybackMs,
                profile.bufferForPlaybackAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(profile.prioritizeTimeOverSizeThresholds)
            .build()
    }
}
