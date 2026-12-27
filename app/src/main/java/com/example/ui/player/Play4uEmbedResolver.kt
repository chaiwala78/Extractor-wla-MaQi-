package com.example.ui.player

import android.content.Context
import android.net.Uri
import com.example.data.extractor.CoreAlphaExtractor
import com.example.data.model.Anime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves IMDb IDs and constructs play4u.org embed URLs:
 * - Movie:     https://play4u.org/{imdbId}
 * - TV Series: https://play4u.org/series/{imdbId}/s-{02d}/ep-{02d}
 */
object Play4uEmbedResolver {
    const val SERVER_ID = "PLAY4U"
    const val WEB_SERVER_ID = "PLAY4U_WEB"
    const val DISPLAY_NAME = "Play4u Native"
    const val WEB_DISPLAY_NAME = "Play4u Web"
    const val BASE_URL = "https://play4u.org"
    const val REFERER = "https://play4u.org/"
    const val TIMEOUT_MS = 14_000L

    fun isPlay4uServerId(serverId: String?): Boolean {
        return serverId.equals(SERVER_ID, ignoreCase = true) ||
            serverId.equals(WEB_SERVER_ID, ignoreCase = true)
    }

    private val IMDB_REGEX = Regex("^tt\\d{5,12}$", RegexOption.IGNORE_CASE)
    private val BRACKET_TAG_REGEX = Regex("\\[[^\\]]*]")
    private val PAREN_YEAR_REGEX = Regex("\\(\\s*(19|20)\\d{2}\\s*\\)")
    private val PAREN_TAG_REGEX = Regex("\\([^)]*(?:hindi|english|tamil|telugu|dub|sub|cam|hdrip|web|dual|audio|uncut|extended|remastered|4k|1080p|720p)[^)]*\\)", RegexOption.IGNORE_CASE)
    private val SEASON_SUFFIX_REGEX = Regex("\\s+(?:season|s)\\s*\\d{1,2}\\b.*$", RegexOption.IGNORE_CASE)
    private val YEAR_EXTRACT_REGEX = Regex("(19|20)\\d{2}")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    private val imdbCache = ConcurrentHashMap<String, String>()

    fun isPlay4uUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val host = try {
            Uri.parse(url).host?.lowercase(Locale.US)
        } catch (_: Exception) {
            null
        } ?: return false
        return host == "play4u.org" || host.endsWith(".play4u.org")
    }

    fun normalizeImdbId(raw: String?): String? {
        val cleaned = raw?.trim()?.lowercase(Locale.US).orEmpty()
        return cleaned.takeIf { IMDB_REGEX.matches(it) }
    }

    /**
     * Builds the exact play4u.org embed URL:
     * - Movie:     https://play4u.org/tt15354916
     * - TV Series: https://play4u.org/series/tt6473300/s-01/ep-01
     */
    fun buildEmbedUrl(
        imdbId: String?,
        isMovie: Boolean,
        seasonNumber: Int,
        episodeNumber: Int
    ): String {
        val cleanId = normalizeImdbId(imdbId) ?: return ""
        return if (isMovie) {
            "$BASE_URL/$cleanId"
        } else {
            val s = seasonNumber.coerceAtLeast(1)
            val e = episodeNumber.coerceAtLeast(1)
            val sPadded = String.format(Locale.US, "%02d", s)
            val ePadded = String.format(Locale.US, "%02d", e)
            "$BASE_URL/series/$cleanId/s-$sPadded/ep-$ePadded"
        }
    }

    /**
     * Strips MovieBox dub/quality/year tags from titles so IMDb/Cinemeta lookup hits cleanly.
     * Example: "Mirzapur [Hindi] (2018)" -> "Mirzapur"
     */
    fun cleanSearchTitle(rawTitle: String?): String {
        if (rawTitle.isNullOrBlank()) return ""
        var cleaned = rawTitle
            .replace(BRACKET_TAG_REGEX, " ")
            .replace(PAREN_TAG_REGEX, " ")
            .replace(PAREN_YEAR_REGEX, " ")
            .replace(SEASON_SUFFIX_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        // Drop trailing dashes or colons left over from stripped tags
        cleaned = cleaned.trimEnd('-', ':', '|', ' ')
        return cleaned.ifBlank { rawTitle.trim() }
    }

    fun extractYear(vararg candidates: String?): String {
        for (c in candidates) {
            if (c.isNullOrBlank()) continue
            val match = YEAR_EXTRACT_REGEX.find(c)?.value
            if (match != null) return match
        }
        return ""
    }

    /**
     * Resolves an IMDb ID (`tt...`) for MovieBox, TMDB, or Anime items using:
     * 1. Pre-existing `anime.imdbId`
     * 2. In-memory cache
     * 3. `CoreAlphaExtractor.resolveImdbId` (Cinemeta + TMDB External IDs)
     */
    suspend fun resolveImdbId(
        context: Context,
        anime: Anime?,
        fallbackTitle: String,
        movieBoxTitle: String? = null,
        movieBoxYear: String? = null,
        tmdbId: Int,
        isMovie: Boolean,
        isMovieBoxTarget: Boolean
    ): String? = withContext(Dispatchers.IO) {
        normalizeImdbId(anime?.imdbId)?.let { return@withContext it }

        val rawTitle = movieBoxTitle?.takeIf { it.isNotBlank() }
            ?: anime?.displayTitle?.takeIf { it.isNotBlank() }
            ?: fallbackTitle
        val cleanedTitle = cleanSearchTitle(rawTitle)
        val year = extractYear(movieBoxYear, anime?.seasonYear?.toString(), rawTitle)
        val safeTmdbId = if (!isMovieBoxTarget && tmdbId > 0) tmdbId else 0

        val cacheKey = "${if (isMovie) "m" else "t"}|$safeTmdbId|${cleanedTitle.lowercase(Locale.US)}|$year"
        imdbCache[cacheKey]?.let { return@withContext it }

        val resolved = try {
            CoreAlphaExtractor.resolveImdbId(
                context = context,
                tmdbId = safeTmdbId,
                isMovie = isMovie,
                knownImdbId = anime?.imdbId.orEmpty(),
                title = cleanedTitle,
                year = year
            )
        } catch (_: Exception) {
            null
        }?.let { normalizeImdbId(it) }

        if (resolved != null) {
            imdbCache[cacheKey] = resolved
            return@withContext resolved
        }

        // Retry once without year constraint if year-filtered search returned nothing
        if (year.isNotBlank() && cleanedTitle.isNotBlank()) {
            val fallbackNoYear = try {
                CoreAlphaExtractor.resolveImdbId(
                    context = context,
                    tmdbId = 0,
                    isMovie = isMovie,
                    knownImdbId = "",
                    title = cleanedTitle,
                    year = ""
                )
            } catch (_: Exception) {
                null
            }?.let { normalizeImdbId(it) }

            if (fallbackNoYear != null) {
                imdbCache[cacheKey] = fallbackNoYear
                return@withContext fallbackNoYear
            }
        }

        null
    }
}
