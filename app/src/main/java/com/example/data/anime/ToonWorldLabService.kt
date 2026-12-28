package com.example.data.anime

import android.util.Log
import com.example.data.api.ResilientDns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Purely read-only WordPress REST explorer for `toonworld4all.me`.
 * NO external browser redirects, NO shortener scraping, NO TMDB calls.
 */
object ToonWorldLabService {
    private const val TAG = "ToonWorldLabService"
    private const val BASE_URL = "https://toonworld4all.me/wp-json/wp/v2"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    data class ToonWorldCategory(
        val id: Int,
        val name: String,
        val slug: String,
        val count: Int
    )

    data class ToonWorldCategoriesResult(
        val categories: List<ToonWorldCategory>,
        val httpCode: Int,
        val latencyMs: Long,
        val endpointUrl: String,
        val error: String? = null
    )

    data class ToonWorldPost(
        val id: Int,
        val title: String,
        val dateFormatted: String,
        val rawDate: String,
        val excerpt: String,
        val thumbnailUrl: String?,
        val badges: List<String>,
        val endpointUrl: String,
        val latencyMs: Long,
        val httpCode: Int,
        val cleanTitle: String = "",
        val seasonNumber: Int = 1,
        val isMovie: Boolean = false,
        val episodeNumbers: List<Int> = emptyList(),
        val year: Int? = null
    )

    data class ToonWorldPostsResult(
        val posts: List<ToonWorldPost>,
        val totalPosts: Int,
        val totalPages: Int,
        val httpCode: Int,
        val latencyMs: Long,
        val endpointUrl: String,
        val error: String? = null
    )

    private val BADGE_RULES: List<Pair<String, Regex>> = listOf(
        "Hindi" to Regex("\\bhindi\\b", RegexOption.IGNORE_CASE),
        "Tamil" to Regex("\\btamil\\b", RegexOption.IGNORE_CASE),
        "Telugu" to Regex("\\btelugu\\b", RegexOption.IGNORE_CASE),
        "Malayalam" to Regex("\\bmalayalam\\b", RegexOption.IGNORE_CASE),
        "Bengali" to Regex("\\bbengali\\b|\\bbangla\\b", RegexOption.IGNORE_CASE),
        "English" to Regex("\\benglish\\b|\\beng\\b", RegexOption.IGNORE_CASE),
        "Japanese" to Regex("\\bjapanese\\b|\\bjap\\b|\\bjpn\\b", RegexOption.IGNORE_CASE),
        "480p" to Regex("\\b480p\\b", RegexOption.IGNORE_CASE),
        "720p" to Regex("\\b720p\\b", RegexOption.IGNORE_CASE),
        "1080p" to Regex("\\b1080p\\b", RegexOption.IGNORE_CASE),
        "HEVC" to Regex("\\bhevc\\b|\\bx265\\b", RegexOption.IGNORE_CASE),
        "ESub" to Regex("\\besubs?\\b|\\bmsubs?\\b", RegexOption.IGNORE_CASE),
        "BluRay" to Regex("\\bblu[-\\s]?ray\\b|\\bbdrip\\b", RegexOption.IGNORE_CASE)
    )

    private val FIRST_IMG_REGEX = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val CLEAN_TITLE_CUT_REGEX = Regex(
        """\s*(?:\||\[|\bSeason\s+\d+|\bS\d{1,2}(?:E\d+|\b)|\bMulti[-\s]?Audio\b|\bDual[-\s]?Audio\b|\bBlu[-\s]?Ray\b|\bWEB[-\s]?DL\b|\bWEBRip\b|\bHDRip\b|\bBDRip\b|\bEpisodes?\b|\bFull\s+Movie\b|\b(?:480|720|1080|2160)p\b|\b4K\b|\bHEVC\b|\bx265\b|\bx264\b)""",
        RegexOption.IGNORE_CASE
    )
    private val SEASON_REGEX = Regex("""\bSeason\s*(\d{1,2})\b""", RegexOption.IGNORE_CASE)
    private val SHORT_SEASON_REGEX = Regex("""\bS(\d{1,2})(?:E\d+|\b)""", RegexOption.IGNORE_CASE)
    private val EPISODE_HREF_REGEX = Regex(
        """archive\.toonworld4all\.me/episode/[^\s"'<>]+?(\d+)x(\d+)""",
        RegexOption.IGNORE_CASE
    )
    private val YEAR_REGEX = Regex("""\((\d{4})(?:\s*[-–—]\s*(?:\d{4})?)?\)""")
    private val MOVIE_REGEX = Regex("""\b(?:movie|movies|film|films|full\s+movie|theatrical)\b""", RegexOption.IGNORE_CASE)
    private val EPISODE_KEYWORD_REGEX = Regex("""\bEpisodes?\b|\bAll\s+Episodes\b""", RegexOption.IGNORE_CASE)

    suspend fun fetchCategories(): ToonWorldCategoriesResult = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/categories?per_page=40&orderby=count&order=desc"
        val startMs = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) MaQiLab/1.0")
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val code = resp.code
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || !body.trim().startsWith("[")) {
                    return@withContext ToonWorldCategoriesResult(
                        categories = emptyList(),
                        httpCode = code,
                        latencyMs = latency,
                        endpointUrl = url,
                        error = "HTTP $code from WP categories endpoint"
                    )
                }

                val arr = JSONArray(body)
                val list = mutableListOf<ToonWorldCategory>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optInt("id", -1)
                    val name = decodeHtml(obj.optString("name", ""))
                    val slug = obj.optString("slug", "")
                    val count = obj.optInt("count", 0)
                    if (id > 0 && name.isNotBlank()) {
                        list.add(ToonWorldCategory(id = id, name = name, slug = slug, count = count))
                    }
                }
                ToonWorldCategoriesResult(
                    categories = list,
                    httpCode = code,
                    latencyMs = latency,
                    endpointUrl = url
                )
            }
        } catch (e: Exception) {
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            Log.w(TAG, "fetchCategories failed: ${e.message}")
            ToonWorldCategoriesResult(
                categories = emptyList(),
                httpCode = 0,
                latencyMs = latency,
                endpointUrl = url,
                error = e.message ?: "Network error"
            )
        }
    }

    suspend fun fetchPosts(
        categoryId: Int? = null,
        searchQuery: String? = null,
        page: Int = 1
    ): ToonWorldPostsResult = withContext(Dispatchers.IO) {
        val urlBuilder = StringBuilder("$BASE_URL/posts?per_page=20&page=${page.coerceAtLeast(1)}&_embed=1")
        if (categoryId != null && categoryId > 0) {
            urlBuilder.append("&categories=").append(categoryId)
        }
        val cleanSearch = searchQuery?.trim().orEmpty()
        if (cleanSearch.isNotEmpty()) {
            urlBuilder.append("&search=").append(URLEncoder.encode(cleanSearch, "UTF-8"))
        }
        val url = urlBuilder.toString()
        val startMs = System.currentTimeMillis()

        try {
            val req = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) MaQiLab/1.0")
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val code = resp.code
                val totalPosts = resp.header("X-WP-Total")?.toIntOrNull() ?: 0
                val totalPages = resp.header("X-WP-TotalPages")?.toIntOrNull() ?: 1
                val body = resp.body?.string().orEmpty()

                if (!resp.isSuccessful || !body.trim().startsWith("[")) {
                    return@withContext ToonWorldPostsResult(
                        posts = emptyList(),
                        totalPosts = 0,
                        totalPages = 0,
                        httpCode = code,
                        latencyMs = latency,
                        endpointUrl = url,
                        error = "HTTP $code from WP posts endpoint"
                    )
                }

                val arr = JSONArray(body)
                val posts = mutableListOf<ToonWorldPost>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optInt("id", -1)
                    if (id <= 0) continue

                    val rawTitle = obj.optJSONObject("title")?.optString("rendered", "").orEmpty()
                    val decodedTitle = decodeHtml(rawTitle)

                    val rawDate = obj.optString("date", "")
                    val formattedDate = formatIsoDate(rawDate)

                    val rawExcerpt = obj.optJSONObject("excerpt")?.optString("rendered", "").orEmpty()
                    val cleanExcerpt = decodeHtml(rawExcerpt)

                    val rawContent = obj.optJSONObject("content")?.optString("rendered", "").orEmpty()
                    val thumbnailUrl = extractThumbnail(obj, rawContent)
                    val embeddedCategories = extractEmbeddedCategoryNames(obj)

                    val resolvedTitle = decodedTitle.ifBlank { "Post #$id" }
                    val cleanTitle = extractCleanTitle(resolvedTitle)
                    val seasonNumber = extractSeasonNumber(resolvedTitle)
                    val episodeNumbers = extractEpisodeNumbers(rawContent, seasonNumber)
                    val year = extractYear(resolvedTitle, cleanExcerpt)
                    val isMovie = detectIsMovie(resolvedTitle, embeddedCategories, episodeNumbers)

                    val badgeSource = "$decodedTitle $cleanExcerpt"
                    val badges = extractBadges(badgeSource)

                    posts.add(
                        ToonWorldPost(
                            id = id,
                            title = resolvedTitle,
                            dateFormatted = formattedDate,
                            rawDate = rawDate,
                            excerpt = cleanExcerpt.ifBlank { "No excerpt provided by WP REST API." },
                            thumbnailUrl = thumbnailUrl,
                            badges = badges,
                            endpointUrl = url,
                            latencyMs = latency,
                            httpCode = code,
                            cleanTitle = cleanTitle,
                            seasonNumber = seasonNumber,
                            isMovie = isMovie,
                            episodeNumbers = episodeNumbers,
                            year = year
                        )
                    )
                }

                ToonWorldPostsResult(
                    posts = posts,
                    totalPosts = if (totalPosts > 0) totalPosts else posts.size,
                    totalPages = totalPages.coerceAtLeast(1),
                    httpCode = code,
                    latencyMs = latency,
                    endpointUrl = url
                )
            }
        } catch (e: Exception) {
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            Log.w(TAG, "fetchPosts failed: ${e.message}")
            ToonWorldPostsResult(
                posts = emptyList(),
                totalPosts = 0,
                totalPages = 0,
                httpCode = 0,
                latencyMs = latency,
                endpointUrl = url,
                error = e.message ?: "Network error"
            )
        }
    }

    private fun extractThumbnail(postObj: JSONObject, rawContent: String): String? {
        val mediaArr = postObj.optJSONObject("_embedded")?.optJSONArray("wp:featuredmedia")
        if (mediaArr != null && mediaArr.length() > 0) {
            val first = mediaArr.optJSONObject(0)
            val sizes = first?.optJSONObject("media_details")?.optJSONObject("sizes")
            val candidate = sizes?.optJSONObject("medium_large")?.optString("source_url", "")?.takeIf { it.startsWith("http") }
                ?: sizes?.optJSONObject("large")?.optString("source_url", "")?.takeIf { it.startsWith("http") }
                ?: sizes?.optJSONObject("medium")?.optString("source_url", "")?.takeIf { it.startsWith("http") }
                ?: first?.optString("source_url", "")?.takeIf { it.startsWith("http") }
            if (candidate != null) return candidate
        }
        val imgMatch = FIRST_IMG_REGEX.find(rawContent)?.groupValues?.getOrNull(1)?.trim()
        return imgMatch?.takeIf { it.startsWith("http") }
    }

    private fun extractEmbeddedCategoryNames(postObj: JSONObject): List<String> {
        val result = mutableListOf<String>()
        val termsOuter = postObj.optJSONObject("_embedded")?.optJSONArray("wp:term") ?: return result
        for (i in 0 until termsOuter.length()) {
            val group = termsOuter.optJSONArray(i) ?: continue
            for (j in 0 until group.length()) {
                val term = group.optJSONObject(j) ?: continue
                val tax = term.optString("taxonomy", "")
                if (tax == "category" || tax.isBlank()) {
                    val name = decodeHtml(term.optString("name", ""))
                    if (name.isNotBlank()) result.add(name)
                }
            }
        }
        return result
    }

    internal fun extractCleanTitle(rawTitle: String): String {
        var t = rawTitle.trim()
        t = t.replace(Regex("""^(\[[^\]]*\]\s*)+"""), "")
        val cutMatch = CLEAN_TITLE_CUT_REGEX.find(t)
        if (cutMatch != null && cutMatch.range.first > 0) {
            t = t.substring(0, cutMatch.range.first)
        }
        t = t.replace(Regex("""\[[^\]]*\]"""), " ")
        t = t.replace(Regex("""\((?:19|20)\d{2}(?:\s*[-–—]\s*(?:\d{4})?)?\)\s*$"""), "")
        t = t.replace(Regex("""\s+"""), " ")
        t = t.trimEnd(' ', '-', '–', '—', ':', ',', '|', '/', '(', '.')
        return t.ifBlank { rawTitle.trim() }
    }

    internal fun extractSeasonNumber(title: String): Int {
        SEASON_REGEX.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            if (it in 1..99) return it
        }
        SHORT_SEASON_REGEX.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            if (it in 1..99) return it
        }
        return 1
    }

    internal fun extractEpisodeNumbers(rawContent: String, seasonNumber: Int): List<Int> {
        // Read-only parsing of episode href slugs in WP post HTML; never fetches /redirect/ links.
        val seasonMatched = EPISODE_HREF_REGEX.findAll(rawContent)
            .mapNotNull { m ->
                val s = m.groupValues[1].toIntOrNull()
                val ep = m.groupValues[2].toIntOrNull()
                if (ep != null && ep in 1..2000 && (s == null || s == seasonNumber || seasonNumber <= 0)) ep else null
            }
            .distinct()
            .sorted()
            .toList()
        if (seasonMatched.isNotEmpty()) return seasonMatched
        return EPISODE_HREF_REGEX.findAll(rawContent)
            .mapNotNull { it.groupValues[2].toIntOrNull()?.takeIf { ep -> ep in 1..2000 } }
            .distinct()
            .sorted()
            .toList()
    }

    internal fun extractYear(title: String, excerpt: String): Int? {
        val match = YEAR_REGEX.find(title) ?: YEAR_REGEX.find(excerpt)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1920..2035 }
    }

    internal fun detectIsMovie(
        title: String,
        categoryNames: List<String>,
        episodeNumbers: List<Int>
    ): Boolean {
        if (episodeNumbers.isNotEmpty()) return false
        val hasSeasonOrEp = SEASON_REGEX.containsMatchIn(title) ||
            SHORT_SEASON_REGEX.containsMatchIn(title) ||
            EPISODE_KEYWORD_REGEX.containsMatchIn(title)
        if (hasSeasonOrEp) return false
        return MOVIE_REGEX.containsMatchIn(title) || categoryNames.any { MOVIE_REGEX.containsMatchIn(it) }
    }

    internal fun extractBadges(text: String): List<String> {
        return BADGE_RULES.mapNotNull { (label, regex) ->
            if (regex.containsMatchIn(text)) label else null
        }
    }

    private fun formatIsoDate(raw: String): String {
        val datePart = raw.substringBefore("T").trim()
        return if (datePart.length == 10) datePart else raw.take(10)
    }

    internal fun decodeHtml(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val withoutTags = raw.replace(Regex("<[^>]*>"), " ")
        val numericDecoded = Regex("&#(\\d+);").replace(withoutTags) { match ->
            val code = match.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0xFFFF) code.toChar().toString() else match.value
        }
        val hexDecoded = Regex("&#x([0-9a-fA-F]+);").replace(numericDecoded) { match ->
            val code = match.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0xFFFF) code.toChar().toString() else match.value
        }
        return hexDecoded
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&rsquo;", "'")
            .replace("&lsquo;", "'")
            .replace("&rdquo;", "\"")
            .replace("&ldquo;", "\"")
            .replace("&ndash;", "-")
            .replace("&mdash;", "—")
            .replace("&hellip;", "...")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
