package com.example.data

import android.content.Context
import com.example.data.extractor.ExtractedStreamLink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single ON/OFF Data Saver preference and stream/download filter helper.
 *
 * When enabled, caps quality at 1080p (dropping 2160p/4K/UHD) and caps file sizes at
 * 2.5 GB for movies / 800 MB for episodes. Always falls back to the smallest available
 * link if filtering would leave the list empty so playback and downloads never fail.
 */
object DataSaverManager {

    private const val PREFS_NAME = "maqi_data_saver_prefs"
    private const val KEY_DATA_SAVER_ENABLED = "data_saver_enabled"

    const val MAX_HEIGHT = 1080
    const val MAX_MOVIE_BYTES = 2_500_000_000L
    const val MAX_EPISODE_BYTES = 800_000_000L

    private val FOUR_K_REGEX = Regex("""2160|(?<![a-z0-9])4k(?![a-z0-9])|uhd""", RegexOption.IGNORE_CASE)
    private val HEIGHT_REGEX = Regex("""(\d{3,4})p""", RegexOption.IGNORE_CASE)

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _isEnabled.value = prefs.getBoolean(KEY_DATA_SAVER_ENABLED, false)
            initialized = true
        } catch (_: Throwable) {
            // Keep safe default (false) if SharedPreferences is unavailable (e.g., unit tests).
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        _isEnabled.value = enabled
        initialized = true
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DATA_SAVER_ENABLED, enabled)
                .apply()
        } catch (_: Throwable) {
            // Ignore persistence errors on restricted contexts.
        }
    }

    fun isEnabled(context: Context): Boolean {
        return try {
            init(context)
            _isEnabled.value
        } catch (_: Throwable) {
            false
        }
    }

    fun maxBytesFor(isMovie: Boolean): Long = if (isMovie) MAX_MOVIE_BYTES else MAX_EPISODE_BYTES

    fun isOverHeightCap(quality: String): Boolean {
        if (quality.isBlank()) return false
        if (FOUR_K_REGEX.containsMatchIn(quality)) return true
        val height = HEIGHT_REGEX.find(quality)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return height != null && height > MAX_HEIGHT
    }

    fun isLinkAllowed(link: ExtractedStreamLink, isMovie: Boolean): Boolean {
        if (isOverHeightCap(link.quality)) return false
        val cap = maxBytesFor(isMovie)
        if (link.sizeBytes > cap) return false
        return true
    }

    /**
     * Filters [links] for Data Saver caps (max 1080p, max 2.5 GB movie / 800 MB episode).
     * If filtering would leave the list empty, returns the single smallest available link
     * (preferring non-4K if any exist, else smallest known `sizeBytes` or first).
     */
    fun filterLinksForDataSaver(
        links: List<ExtractedStreamLink>,
        isMovie: Boolean
    ): List<ExtractedStreamLink> {
        if (links.isEmpty()) return emptyList()
        val allowed = links.filter { isLinkAllowed(it, isMovie) }
        if (allowed.isNotEmpty()) return allowed

        val non4k = links.filterNot { isOverHeightCap(it.quality) }
        val pool = non4k.ifEmpty { links }
        val best = pool.minByOrNull { if (it.sizeBytes > 0L) it.sizeBytes else Long.MAX_VALUE }
            ?: pool.first()
        return listOf(best)
    }
}
