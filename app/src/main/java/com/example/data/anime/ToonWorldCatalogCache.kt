package com.example.data.anime

import android.content.Context
import android.util.Log
import com.example.data.anime.ToonWorldLabService.ToonWorldPost
import com.example.data.anime.ToonWorldLabService.ToonWorldPostsResult
import com.example.data.api.TmdbSeason
import com.example.data.model.Anime
import com.example.data.model.AnimeTitle
import com.example.data.model.CoverImage
import com.example.data.model.anime.AnimeRawEpisode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight stale-while-revalidate disk cache + ID namespace adapter for `toonworld4all.me`.
 *
 * Strict guarantees:
 * - ZERO TMDB API calls.
 * - ZERO `/redirect/`, `shrinkme.click`, or ad-shortener fetches.
 * - Non-conflicting ID namespace: `TOONWORLD_ID_OFFSET + post.id` (`>= 50_000_000`),
 *   keeping AniList (`1..9_999_999`) and TMDB Movies (`10_000_000..49_999_999`) isolated.
 */
object ToonWorldCatalogCache {
    private const val TAG = "ToonWorldCatalogCache"
    private const val CACHE_PREFIX = "toonworld_cache_"
    private const val CACHE_SUFFIX = ".json"
    const val STALE_AFTER_MS = 30L * 60L * 1000L // 30 minutes
    const val TOONWORLD_ID_OFFSET = 50_000_000

    // Verified toonworld4all.me WordPress category IDs
    const val CAT_HINDI_DUB = 101
    const val CAT_ANIMATED_MOVIE = 121
    const val CAT_COMPLETED = 100

    // Shelf titles used on AnimeScreen & See All routing
    const val SHELF_LATEST_HINDI = "Latest Hindi Releases"
    const val SHELF_SCHOOL_CAMPUS = "School & Campus Hindi"
    const val SHELF_HINDI_MOVIES = "Hindi Animated Movies"
    const val SHELF_COMPLETED_BINGE = "Completed Binge-Watch"

    // Search-backed disk-cached shelf keys
    const val KEY_SCHOOL_CAMPUS = "search_school_101"
    const val SEARCH_SCHOOL_QUERY = "School"

    data class SearchShelfSpec(
        val cacheKey: String,
        val categoryId: Int,
        val searchQuery: String,
        val shelfTitle: String
    )

    val SCHOOL_CAMPUS_SPEC = SearchShelfSpec(
        cacheKey = KEY_SCHOOL_CAMPUS,
        categoryId = CAT_HINDI_DUB,
        searchQuery = SEARCH_SCHOOL_QUERY,
        shelfTitle = SHELF_SCHOOL_CAMPUS
    )

    data class ToonWorldChannel(
        val name: String,
        val categoryId: Int,
        val monogram: String,
        val startColorHex: Long,
        val endColorHex: Long
    )

    // 7 Channels Strip — shown ONLY in the Channels Strip (never duplicated as shelves below)
    val CHANNELS: List<ToonWorldChannel> = listOf(
        ToonWorldChannel("Crunchyroll", 294, "CR", 0xFFF47521, 0xFFCC4B00),
        ToonWorldChannel("Cartoon Network", 115, "CN", 0xFF1F1F24, 0xFF0A0A0D),
        ToonWorldChannel("Hungama", 105, "HU", 0xFFFF6B00, 0xFFD9261C),
        ToonWorldChannel("Disney", 104, "D+", 0xFF113CCF, 0xFF061B66),
        ToonWorldChannel("Sony Yay", 217, "SY", 0xFF7B1FA2, 0xFF3F0F73),
        ToonWorldChannel("Hotstar", 123, "HS", 0xFF0E49B5, 0xFF051937),
        ToonWorldChannel("Anime Times", 321, "AT", 0xFFE50914, 0xFF7A040A)
    )

    data class CachedCategorySnapshot(
        val categoryId: Int,
        val posts: List<ToonWorldPost>,
        val totalPosts: Int,
        val totalPages: Int,
        val cachedAtMs: Long
    ) {
        fun isStale(nowMs: Long = System.currentTimeMillis()): Boolean {
            return (nowMs - cachedAtMs) > STALE_AFTER_MS
        }
    }

    private val memorySnapshots = ConcurrentHashMap<Int, CachedCategorySnapshot>()
    private val memorySearchSnapshots = ConcurrentHashMap<String, CachedCategorySnapshot>()
    private val animeById = ConcurrentHashMap<Int, Anime>()

    @Volatile
    private var diskHydratedAll = false

    fun isToonWorldId(id: Int): Boolean = id >= TOONWORLD_ID_OFFSET

    fun toOriginalPostId(internalId: Int): Int? =
        if (isToonWorldId(internalId)) internalId - TOONWORLD_ID_OFFSET else null

    fun searchSpecForShelfTitle(title: String): SearchShelfSpec? {
        val t = title.trim().lowercase()
        return when {
            t == SHELF_SCHOOL_CAMPUS.lowercase() ||
                t.contains("school & campus") ||
                (t.contains("school") && t.contains("campus")) -> SCHOOL_CAMPUS_SPEC
            else -> null
        }
    }

    fun categoryIdForShelfTitle(title: String): Int? {
        val t = title.trim().lowercase()
        return when {
            t == SHELF_LATEST_HINDI.lowercase() || t.contains("latest hindi") -> CAT_HINDI_DUB
            t == SHELF_HINDI_MOVIES.lowercase() || t.contains("hindi animated movie") -> CAT_ANIMATED_MOVIE
            t == SHELF_COMPLETED_BINGE.lowercase() || t.contains("completed binge") -> CAT_COMPLETED
            else -> CHANNELS.firstOrNull { it.name.equals(title.trim(), ignoreCase = true) }?.categoryId
        }
    }

    fun isToonWorldShelfTitle(title: String): Boolean =
        searchSpecForShelfTitle(title) != null || categoryIdForShelfTitle(title) != null

    /**
     * Converts a `ToonWorldPost` into an `Anime` using the non-conflicting
     * `TOONWORLD_ID_OFFSET + post.id` namespace so tapping opens `AnimeWorkerDetailsScreen`
     * straight into `CoreBeta S31` playback with zero network wait.
     */
    fun ToonWorldPost.toAnime(): Anime {
        val resolvedTitle = cleanTitle.ifBlank { title }
        val internalId = TOONWORLD_ID_OFFSET + id
        val thumb = thumbnailUrl.orEmpty()
        val hasHindi = badges.any { it.equals("Hindi", ignoreCase = true) }
        val bestQuality = badges.firstOrNull { it == "1080p" || it == "720p" || it == "480p" }
        val epNums = if (isMovie) {
            emptyList()
        } else {
            episodeNumbers.distinct().sorted().ifEmpty { (1..12).toList() }
        }
        val maxEp = if (isMovie) 1 else (epNums.maxOrNull() ?: 12)
        val seasonsDataMap = if (isMovie) {
            null
        } else {
            mapOf(
                seasonNumber.toString() to epNums.map { epNum ->
                    AnimeRawEpisode(
                        epNum = epNum,
                        title = "Episode $epNum",
                        thumbnail = thumbnailUrl
                    )
                }
            )
        }
        val seasonsList = if (isMovie) {
            null
        } else {
            listOf(
                TmdbSeason(
                    id = seasonNumber,
                    name = "Season $seasonNumber",
                    season_number = seasonNumber,
                    episode_count = epNums.size,
                    poster_path = null
                )
            )
        }

        val anime = Anime(
            id = internalId,
            title = AnimeTitle(
                english = resolvedTitle,
                romaji = resolvedTitle,
                native = resolvedTitle
            ),
            coverImage = CoverImage(
                large = thumb,
                extraLarge = thumb
            ),
            bannerImage = thumbnailUrl,
            description = excerpt.takeIf { it.isNotBlank() && !it.startsWith("No excerpt provided") },
            seasonYear = year,
            episodes = maxEp,
            duration = null,
            averageScore = null,
            genres = if (isMovie) listOf("Animation", "Movie") else listOf("Anime"),
            status = if (isMovie) "movie" else "tv",
            type = "Anime",
            seasons = seasonsList,
            originalLanguage = if (hasHindi) "hi" else null,
            tmdbId = 0,
            rawId = "toonworld_$id",
            rawQuality = bestQuality,
            rawDubbedBy = if (hasHindi) "Hindi" else null,
            seasonsData = seasonsDataMap,
            badge = if (hasHindi) "HINDI" else null
        )
        animeById[internalId] = anime
        return anime
    }

    /**
     * Immediate (0ms) read from memory or disk cache for a category snapshot.
     */
    fun peekCategory(context: Context, categoryId: Int): CachedCategorySnapshot? {
        memorySnapshots[categoryId]?.let { return it }
        val loaded = readSnapshotFromDisk(context, categoryId.toString(), fallbackCategoryId = categoryId)
        if (loaded != null) {
            memorySnapshots[categoryId] = loaded
            loaded.posts.forEach { it.toAnime() }
        }
        return loaded
    }

    fun peekCategoryAnime(context: Context, categoryId: Int, limit: Int = 12): List<Anime> {
        val snap = peekCategory(context, categoryId) ?: return emptyList()
        return snap.posts.map { it.toAnime() }.distinctBy { it.id }.take(limit)
    }

    fun isCategoryStale(context: Context, categoryId: Int): Boolean {
        val snap = peekCategory(context, categoryId) ?: return true
        return snap.isStale()
    }

    /**
     * Immediate (0ms) read from memory or disk cache for a search-backed snapshot.
     */
    fun peekSearch(context: Context, cacheKey: String): CachedCategorySnapshot? {
        memorySearchSnapshots[cacheKey]?.let { return it }
        val loaded = readSnapshotFromDisk(context, cacheKey, fallbackCategoryId = CAT_HINDI_DUB)
        if (loaded != null) {
            memorySearchSnapshots[cacheKey] = loaded
            loaded.posts.forEach { it.toAnime() }
        }
        return loaded
    }

    fun peekSearchAnime(context: Context, cacheKey: String, limit: Int = 12): List<Anime> {
        val snap = peekSearch(context, cacheKey) ?: return emptyList()
        return snap.posts.map { it.toAnime() }.distinctBy { it.id }.take(limit)
    }

    fun isSearchStale(context: Context, cacheKey: String): Boolean {
        val snap = peekSearch(context, cacheKey) ?: return true
        return snap.isStale()
    }

    /**
     * Returns a cached ToonWorld `Anime` immediately from memory, re-hydrating from
     * disk cache files on miss (e.g. after process death).
     */
    fun getAnimeById(context: Context, id: Int): Anime? {
        if (!isToonWorldId(id)) return null
        animeById[id]?.let { return it }
        rehydrateAllFromDisk(context)
        return animeById[id]
    }

    fun getAllCachedAnime(context: Context): List<Anime> {
        if (!diskHydratedAll) {
            rehydrateAllFromDisk(context)
        }
        return animeById.values.toList()
    }

    /**
     * Fetches a category page from `toonworld4all.me` WP REST API, caches page 1 to disk,
     * and hydrates all returned items into `animeById` for instant details opening.
     *
     * On network failure for page 1, returns existing cached data without deleting it.
     */
    suspend fun fetchCategoryPage(
        context: Context,
        categoryId: Int,
        page: Int = 1,
        forceRefresh: Boolean = false
    ): ToonWorldPostsResult = withContext(Dispatchers.IO) {
        val safePage = page.coerceAtLeast(1)
        if (safePage == 1 && !forceRefresh) {
            val cached = peekCategory(context, categoryId)
            if (cached != null && !cached.isStale() && cached.posts.isNotEmpty()) {
                return@withContext ToonWorldPostsResult(
                    posts = cached.posts,
                    totalPosts = cached.totalPosts,
                    totalPages = cached.totalPages,
                    httpCode = 200,
                    latencyMs = 0L,
                    endpointUrl = "cache://toonworld/$categoryId"
                )
            }
        }

        val fresh = ToonWorldLabService.fetchPosts(categoryId = categoryId, page = safePage)
        if (fresh.error == null && fresh.posts.isNotEmpty()) {
            // Register all posts into in-memory Anime map immediately
            fresh.posts.forEach { it.toAnime() }
            if (safePage == 1) {
                val snapshot = CachedCategorySnapshot(
                    categoryId = categoryId,
                    posts = fresh.posts,
                    totalPosts = fresh.totalPosts,
                    totalPages = fresh.totalPages,
                    cachedAtMs = System.currentTimeMillis()
                )
                memorySnapshots[categoryId] = snapshot
                writeSnapshotToDisk(context, snapshot.categoryId.toString(), snapshot)
            }
            return@withContext fresh
        }

        // Preserve existing disk/memory cache on failure
        if (safePage == 1) {
            val fallback = peekCategory(context, categoryId)
            if (fallback != null && fallback.posts.isNotEmpty()) {
                return@withContext ToonWorldPostsResult(
                    posts = fallback.posts,
                    totalPosts = fallback.totalPosts,
                    totalPages = fallback.totalPages,
                    httpCode = fresh.httpCode,
                    latencyMs = fresh.latencyMs,
                    endpointUrl = fresh.endpointUrl,
                    error = fresh.error
                )
            }
        }

        fresh
    }

    /**
     * Fetches a search-backed page (e.g. `search=School&categories=101`) from `toonworld4all.me`
     * WP REST API, caches page 1 to disk under `toonworld_cache_<cacheKey>.json`, and hydrates
     * all returned items into `animeById` for instant 0ms details opening.
     */
    suspend fun fetchSearchPage(
        context: Context,
        cacheKey: String,
        categoryId: Int,
        searchQuery: String,
        page: Int = 1,
        forceRefresh: Boolean = false
    ): ToonWorldPostsResult = withContext(Dispatchers.IO) {
        val safePage = page.coerceAtLeast(1)
        if (safePage == 1 && !forceRefresh) {
            val cached = peekSearch(context, cacheKey)
            if (cached != null && !cached.isStale() && cached.posts.isNotEmpty()) {
                return@withContext ToonWorldPostsResult(
                    posts = cached.posts,
                    totalPosts = cached.totalPosts,
                    totalPages = cached.totalPages,
                    httpCode = 200,
                    latencyMs = 0L,
                    endpointUrl = "cache://toonworld/$cacheKey"
                )
            }
        }

        val fresh = ToonWorldLabService.fetchPosts(
            categoryId = categoryId,
            searchQuery = searchQuery,
            page = safePage
        )
        if (fresh.error == null && fresh.posts.isNotEmpty()) {
            fresh.posts.forEach { it.toAnime() }
            if (safePage == 1) {
                val snapshot = CachedCategorySnapshot(
                    categoryId = categoryId,
                    posts = fresh.posts,
                    totalPosts = fresh.totalPosts,
                    totalPages = fresh.totalPages,
                    cachedAtMs = System.currentTimeMillis()
                )
                memorySearchSnapshots[cacheKey] = snapshot
                writeSnapshotToDisk(context, cacheKey, snapshot)
            }
            return@withContext fresh
        }

        if (safePage == 1) {
            val fallback = peekSearch(context, cacheKey)
            if (fallback != null && fallback.posts.isNotEmpty()) {
                return@withContext ToonWorldPostsResult(
                    posts = fallback.posts,
                    totalPosts = fallback.totalPosts,
                    totalPages = fallback.totalPages,
                    httpCode = fresh.httpCode,
                    latencyMs = fresh.latencyMs,
                    endpointUrl = fresh.endpointUrl,
                    error = fresh.error
                )
            }
        }

        fresh
    }

    private fun cacheFile(context: Context, key: String): File {
        val safeKey = key.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(context.applicationContext.filesDir, "$CACHE_PREFIX$safeKey$CACHE_SUFFIX")
    }

    private fun rehydrateAllFromDisk(context: Context) {
        try {
            val dir = context.applicationContext.filesDir ?: return
            val files = dir.listFiles { _, name ->
                name.startsWith(CACHE_PREFIX) && name.endsWith(CACHE_SUFFIX)
            } ?: return
            for (file in files) {
                val key = file.name.removePrefix(CACHE_PREFIX).removeSuffix(CACHE_SUFFIX)
                val catId = key.toIntOrNull()
                if (catId != null) {
                    if (!memorySnapshots.containsKey(catId)) {
                        readSnapshotFromDisk(context, key, fallbackCategoryId = catId)?.let { snap ->
                            memorySnapshots[catId] = snap
                            snap.posts.forEach { it.toAnime() }
                        }
                    }
                } else if (key.isNotBlank()) {
                    if (!memorySearchSnapshots.containsKey(key)) {
                        readSnapshotFromDisk(context, key, fallbackCategoryId = CAT_HINDI_DUB)?.let { snap ->
                            memorySearchSnapshots[key] = snap
                            snap.posts.forEach { it.toAnime() }
                        }
                    }
                }
            }
            diskHydratedAll = true
        } catch (e: Exception) {
            Log.w(TAG, "rehydrateAllFromDisk failed: ${e.message}")
        }
    }

    private fun writeSnapshotToDisk(context: Context, fileKey: String, snapshot: CachedCategorySnapshot) {
        try {
            val root = JSONObject()
            root.put("categoryId", snapshot.categoryId)
            root.put("totalPosts", snapshot.totalPosts)
            root.put("totalPages", snapshot.totalPages)
            root.put("cachedAtMs", snapshot.cachedAtMs)

            val arr = JSONArray()
            for (post in snapshot.posts) {
                val obj = JSONObject()
                obj.put("id", post.id)
                obj.put("title", post.title)
                obj.put("dateFormatted", post.dateFormatted)
                obj.put("rawDate", post.rawDate)
                obj.put("excerpt", post.excerpt)
                if (post.thumbnailUrl != null) obj.put("thumbnailUrl", post.thumbnailUrl)
                obj.put("badges", JSONArray(post.badges))
                obj.put("endpointUrl", post.endpointUrl)
                obj.put("latencyMs", post.latencyMs)
                obj.put("httpCode", post.httpCode)
                obj.put("cleanTitle", post.cleanTitle)
                obj.put("seasonNumber", post.seasonNumber)
                obj.put("isMovie", post.isMovie)
                obj.put("episodeNumbers", JSONArray(post.episodeNumbers))
                if (post.year != null) obj.put("year", post.year)
                arr.put(obj)
            }
            root.put("posts", arr)

            val file = cacheFile(context, fileKey)
            file.writeText(root.toString())
        } catch (e: Exception) {
            Log.w(TAG, "writeSnapshotToDisk($fileKey) failed: ${e.message}")
        }
    }

    private fun readSnapshotFromDisk(
        context: Context,
        fileKey: String,
        fallbackCategoryId: Int
    ): CachedCategorySnapshot? {
        return try {
            val file = cacheFile(context, fileKey)
            if (!file.exists() || file.length() <= 2L) return null
            val root = JSONObject(file.readText())
            val resolvedCategoryId = root.optInt("categoryId", fallbackCategoryId)
            val totalPosts = root.optInt("totalPosts", 0)
            val totalPages = root.optInt("totalPages", 1).coerceAtLeast(1)
            val cachedAtMs = root.optLong("cachedAtMs", 0L)
            val arr = root.optJSONArray("posts") ?: return null

            val posts = mutableListOf<ToonWorldPost>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("id", -1)
                if (id <= 0) continue

                val badgesArr = obj.optJSONArray("badges")
                val badges = buildList {
                    if (badgesArr != null) {
                        for (j in 0 until badgesArr.length()) {
                            val b = badgesArr.optString(j, "")
                            if (b.isNotBlank()) add(b)
                        }
                    }
                }

                val epArr = obj.optJSONArray("episodeNumbers")
                val epNums = buildList {
                    if (epArr != null) {
                        for (j in 0 until epArr.length()) {
                            val ep = epArr.optInt(j, -1)
                            if (ep > 0) add(ep)
                        }
                    }
                }

                val yearVal = if (obj.has("year") && !obj.isNull("year")) obj.optInt("year") else null
                val thumbVal = obj.optString("thumbnailUrl", "").takeIf { it.startsWith("http") }

                posts.add(
                    ToonWorldPost(
                        id = id,
                        title = obj.optString("title", "Post #$id"),
                        dateFormatted = obj.optString("dateFormatted", ""),
                        rawDate = obj.optString("rawDate", ""),
                        excerpt = obj.optString("excerpt", ""),
                        thumbnailUrl = thumbVal,
                        badges = badges,
                        endpointUrl = obj.optString("endpointUrl", ""),
                        latencyMs = obj.optLong("latencyMs", 0L),
                        httpCode = obj.optInt("httpCode", 200),
                        cleanTitle = obj.optString("cleanTitle", ""),
                        seasonNumber = obj.optInt("seasonNumber", 1).coerceAtLeast(1),
                        isMovie = obj.optBoolean("isMovie", false),
                        episodeNumbers = epNums,
                        year = yearVal
                    )
                )
            }
            if (posts.isEmpty()) return null
            CachedCategorySnapshot(
                categoryId = resolvedCategoryId,
                posts = posts,
                totalPosts = if (totalPosts > 0) totalPosts else posts.size,
                totalPages = totalPages,
                cachedAtMs = cachedAtMs
            )
        } catch (e: Exception) {
            Log.w(TAG, "readSnapshotFromDisk($fileKey) failed: ${e.message}")
            null
        }
    }
}
