package com.example.data.anime

import android.util.Log
import com.example.data.api.ResilientDns
import com.example.data.api.TmdbSeason
import com.example.data.model.Anime
import com.example.data.model.AnimeTitle
import com.example.data.model.CoverImage
import com.example.data.model.TrailerItem
import com.example.data.model.anime.AnimeRawEpisode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Zero-TMDB Anime catalog, search, details, and episode metadata service backed by:
 * - AniList GraphQL (`POST https://graphql.anilist.co`) — zero API key
 * - api.ani.zip mappings (`https://api.ani.zip/mappings?anilist_id=...`) — tmdbId, imdbId, episodes
 * - arm.haglund.dev fallback (`https://arm.haglund.dev/api/v2/ids?source=anilist&id=...`)
 * - Kitsu fallback (`https://kitsu.io/api/edge/trending/anime?limit=20`)
 *
 * ZERO TMDB API calls.
 */
object AniListAnimeService {
    private const val TAG = "AniListAnimeService"
    private const val ANILIST_URL = "https://graphql.anilist.co"
    private const val ANI_ZIP_URL = "https://api.ani.zip/mappings?anilist_id="
    private const val ARM_URL = "https://arm.haglund.dev/api/v2/ids?source=anilist&id="
    private const val KITSU_TRENDING_URL = "https://kitsu.io/api/edge/trending/anime?limit=20"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    // In-memory recommendation & details caches (avoid refetching on back/forward)
    private val recommendationsCache = ConcurrentHashMap<Int, List<Anime>>()
    private val detailsCache = ConcurrentHashMap<Int, Anime>()

    private const val MEDIA_FIELDS = """
        id
        idMal
        title { romaji english native }
        coverImage { extraLarge large }
        bannerImage
        description(asHtml: false)
        averageScore
        episodes
        duration
        seasonYear
        genres
        format
        status
        countryOfOrigin
        isAdult
    """

    private data class ShelfSpec(
        val title: String,
        val sort: String,
        val perPage: Int,
        val genre: String? = null,
        val genreIn: List<String>? = null,
        val format: String? = null,
        val status: String? = null,
        val fallbackSortIfFew: String? = null
    )

    private val HINDI_SHELF_SPECS = listOf(
        ShelfSpec("Latest Hindi Releases", "START_DATE_DESC", 16, status = "RELEASING", fallbackSortIfFew = "UPDATED_AT_DESC"),
        ShelfSpec("Trending Hindi Anime", "TRENDING_DESC", 16),
        ShelfSpec("Top Rated Classics", "SCORE_DESC", 16),
        ShelfSpec("Action & Shonen", "POPULARITY_DESC", 16, genre = "Action"),
        ShelfSpec("Fantasy & Isekai", "POPULARITY_DESC", 16, genre = "Fantasy"),
        ShelfSpec("Romance & Comedy", "POPULARITY_DESC", 16, genreIn = listOf("Romance", "Comedy")),
        ShelfSpec("Hindi Anime Movies", "POPULARITY_DESC", 16, format = "MOVIE")
    )

    private val ALL_SHELF_SPECS = listOf(
        ShelfSpec("Latest Releases", "START_DATE_DESC", 16, status = "RELEASING", fallbackSortIfFew = "UPDATED_AT_DESC"),
        ShelfSpec("Trending Now", "TRENDING_DESC", 20),
        ShelfSpec("Top Rated Classics", "SCORE_DESC", 16),
        ShelfSpec("Action & Shonen", "POPULARITY_DESC", 16, genre = "Action"),
        ShelfSpec("Fantasy & Isekai", "POPULARITY_DESC", 16, genre = "Fantasy"),
        ShelfSpec("Romance & Comedy", "POPULARITY_DESC", 16, genreIn = listOf("Romance", "Comedy")),
        ShelfSpec("Anime Movies", "POPULARITY_DESC", 16, format = "MOVIE")
    )

    /**
     * Fetches Hindi-dubbed shelves in parallel from AniList using MyDubList verified MAL IDs.
     * Falls back to Kitsu trending if AniList returns completely empty.
     */
    suspend fun fetchHindiShelves(hindiMalIds: List<Int>): LinkedHashMap<String, List<Anime>> =
        fetchShelvesInternal(
            specs = HINDI_SHELF_SPECS,
            hindiMalIds = hindiMalIds.distinct(),
            markHindi = true
        )

    /**
     * Fetches general ("Sub / All") shelves in parallel from AniList without MAL ID filtering.
     * Falls back to Kitsu trending if AniList returns completely empty.
     */
    suspend fun fetchAllShelves(): LinkedHashMap<String, List<Anime>> =
        fetchShelvesInternal(
            specs = ALL_SHELF_SPECS,
            hindiMalIds = null,
            markHindi = false
        )

    private suspend fun fetchShelvesInternal(
        specs: List<ShelfSpec>,
        hindiMalIds: List<Int>?,
        markHindi: Boolean
    ): LinkedHashMap<String, List<Anime>> = withContext(Dispatchers.IO) {
        val result = LinkedHashMap<String, List<Anime>>()
        val hindiSet = hindiMalIds?.toSet().orEmpty()

        val fetchedPairs = coroutineScope {
            specs.map { spec ->
                async {
                    val items = fetchShelf(
                        spec = spec,
                        hindiMalIds = hindiMalIds,
                        markHindi = markHindi,
                        hindiMalSet = hindiSet
                    )
                    spec.title to items
                }
            }.awaitAll()
        }

        for ((title, items) in fetchedPairs) {
            if (items.isNotEmpty()) {
                result[title] = items
            }
        }

        if (result.isEmpty()) {
            val kitsuFallback = fetchKitsuTrendingFallback()
            if (kitsuFallback.isNotEmpty()) {
                val fallbackTitle = if (markHindi) "Trending Hindi Anime" else "Trending Now"
                result[fallbackTitle] = kitsuFallback
            }
        }

        result
    }

    private fun fetchShelf(
        spec: ShelfSpec,
        hindiMalIds: List<Int>?,
        markHindi: Boolean,
        hindiMalSet: Set<Int>
    ): List<Anime> {
        val primary = executeShelfQuery(
            sort = spec.sort,
            perPage = spec.perPage,
            genre = spec.genre,
            genreIn = spec.genreIn,
            format = spec.format,
            status = spec.status,
            hindiMalIds = hindiMalIds,
            markHindi = markHindi,
            hindiMalSet = hindiMalSet
        )
        if (primary.size >= 6 || spec.fallbackSortIfFew.isNullOrBlank()) {
            return primary
        }
        val mergedFallback = executeShelfQuery(
            sort = spec.fallbackSortIfFew,
            perPage = spec.perPage,
            genre = spec.genre,
            genreIn = spec.genreIn,
            format = spec.format,
            status = null,
            hindiMalIds = hindiMalIds,
            markHindi = markHindi,
            hindiMalSet = hindiMalSet
        )
        return (primary + mergedFallback).distinctBy { it.id }.take(spec.perPage)
    }

    private fun executeShelfQuery(
        sort: String,
        perPage: Int,
        genre: String? = null,
        genreIn: List<String>? = null,
        format: String? = null,
        status: String? = null,
        hindiMalIds: List<Int>?,
        markHindi: Boolean,
        hindiMalSet: Set<Int>
    ): List<Anime> {
        val varDefs = mutableListOf<String>()
        val argList = mutableListOf("type: ANIME", "isAdult: false", "sort: [$sort]")
        val variables = JSONObject()

        varDefs.add("\$perPage: Int")
        variables.put("perPage", perPage)

        if (!hindiMalIds.isNullOrEmpty()) {
            varDefs.add("\$ids: [Int]")
            argList.add("idMal_in: \$ids")
            variables.put("ids", JSONArray(hindiMalIds))
        }
        if (!genre.isNullOrBlank()) {
            varDefs.add("\$genre: String")
            argList.add("genre: \$genre")
            variables.put("genre", genre)
        }
        if (!genreIn.isNullOrEmpty()) {
            varDefs.add("\$genreIn: [String]")
            argList.add("genre_in: \$genreIn")
            variables.put("genreIn", JSONArray(genreIn))
        }
        if (!format.isNullOrBlank()) {
            varDefs.add("\$format: MediaFormat")
            argList.add("format: \$format")
            variables.put("format", format)
        }
        if (!status.isNullOrBlank()) {
            varDefs.add("\$status: MediaStatus")
            argList.add("status: \$status")
            variables.put("status", status)
        }

        val query = """
            query (${varDefs.joinToString(", ")}) {
                Page(page: 1, perPage: ${'$'}perPage) {
                    media(${argList.joinToString(", ")}) {
                        $MEDIA_FIELDS
                    }
                }
            }
        """.trimIndent()

        val root = executeGraphQl(query, variables) ?: return emptyList()
        val mediaArr = root.optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
            ?: return emptyList()
        return parseMediaArray(mediaArr, markHindi = markHindi, hindiMalSet = hindiMalSet)
    }

    /**
     * Fetches global trending anime without `idMal_in` for "Sub / All" mode toggle.
     * Falls back to Kitsu trending if AniList fails.
     */
    suspend fun fetchAllTrendingAnime(page: Int = 1, perPage: Int = 20): List<Anime> =
        withContext(Dispatchers.IO) {
            val query = """
                query (${'$'}page: Int, ${'$'}perPage: Int) {
                    Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                        media(type: ANIME, isAdult: false, sort: [TRENDING_DESC]) {
                            $MEDIA_FIELDS
                        }
                    }
                }
            """.trimIndent()
            val vars = JSONObject().put("page", page).put("perPage", perPage)
            val root = executeGraphQl(query, vars)
            val arr = root?.optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
            val parsed = if (arr != null) parseMediaArray(arr, markHindi = false, hindiMalSet = emptySet()) else emptyList()
            if (parsed.isNotEmpty()) parsed else if (page == 1) fetchKitsuTrendingFallback() else emptyList()
        }

    /**
     * Paginated AniList query for filter chips (Action, Isekai, Dark Fantasy, Movies, etc.) and endless grid.
     */
    suspend fun fetchFilteredAnime(
        genre: String? = null,
        format: String? = null,
        sort: String = "POPULARITY_DESC",
        page: Int = 1,
        perPage: Int = 24,
        hindiMalIds: List<Int>? = null,
        markHindi: Boolean = !hindiMalIds.isNullOrEmpty()
    ): List<Anime> = withContext(Dispatchers.IO) {
        val varDefs = mutableListOf("\$page: Int", "\$perPage: Int")
        val args = mutableListOf("type: ANIME", "isAdult: false", "sort: [$sort]")
        val vars = JSONObject().put("page", page).put("perPage", perPage)

        if (!hindiMalIds.isNullOrEmpty()) {
            varDefs.add("\$ids: [Int]")
            args.add("idMal_in: \$ids")
            vars.put("ids", JSONArray(hindiMalIds))
        }
        if (!genre.isNullOrBlank()) {
            varDefs.add("\$genre: String")
            args.add("genre: \$genre")
            vars.put("genre", genre)
        }
        if (!format.isNullOrBlank()) {
            varDefs.add("\$format: MediaFormat")
            args.add("format: \$format")
            vars.put("format", format)
        }

        val query = """
            query (${varDefs.joinToString(", ")}) {
                Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                    media(${args.joinToString(", ")}) {
                        $MEDIA_FIELDS
                    }
                }
            }
        """.trimIndent()

        val root = executeGraphQl(query, vars) ?: return@withContext emptyList()
        val arr = root.optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
            ?: return@withContext emptyList()
        parseMediaArray(
            arr = arr,
            markHindi = markHindi,
            hindiMalSet = hindiMalIds?.toSet().orEmpty()
        )
    }

    /**
     * Anime search via AniList GraphQL.
     * Optionally restricted to verified Hindi MAL IDs.
     */
    suspend fun fetchSearchAnime(
        query: String,
        hindiMalIds: List<Int>? = null,
        genre: String? = null,
        perPage: Int = 24
    ): List<Anime> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val cleanGenre = genre?.trim()?.takeIf { it.isNotEmpty() && !it.equals("All", ignoreCase = true) }
        if (cleanQuery.isEmpty() && cleanGenre == null) return@withContext emptyList()

        val varDefs = mutableListOf("\$perPage: Int")
        val args = mutableListOf("type: ANIME", "isAdult: false")
        val vars = JSONObject().put("perPage", perPage)

        if (cleanQuery.isNotEmpty()) {
            varDefs.add("\$search: String")
            args.add("search: \$search")
            vars.put("search", cleanQuery)
            args.add("sort: [SEARCH_MATCH, POPULARITY_DESC]")
        } else {
            args.add("sort: [POPULARITY_DESC]")
        }

        if (!hindiMalIds.isNullOrEmpty()) {
            varDefs.add("\$ids: [Int]")
            args.add("idMal_in: \$ids")
            vars.put("ids", JSONArray(hindiMalIds))
        }

        if (cleanGenre != null) {
            varDefs.add("\$genre: String")
            args.add("genre: \$genre")
            vars.put("genre", cleanGenre)
        }

        val gql = """
            query (${varDefs.joinToString(", ")}) {
                Page(page: 1, perPage: ${'$'}perPage) {
                    media(${args.joinToString(", ")}) {
                        $MEDIA_FIELDS
                    }
                }
            }
        """.trimIndent()

        val root = executeGraphQl(gql, vars) ?: return@withContext emptyList()
        val arr = root.optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
            ?: return@withContext emptyList()
        parseMediaArray(
            arr = arr,
            markHindi = !hindiMalIds.isNullOrEmpty(),
            hindiMalSet = hindiMalIds?.toSet().orEmpty()
        )
    }

    /**
     * Fetches full AniList media details + parallel `api.ani.zip` mapping (fallback `arm.haglund.dev`)
     * to populate `tmdbId`, `imdbId`, and episode list (`seasonsData`) with titles/thumbnails/numbers.
     * ZERO TMDB calls.
     */
    suspend fun fetchAnimeDetailsWithMappings(
        anilistId: Int,
        hindiMalIds: Set<Int> = emptySet()
    ): Anime? = withContext(Dispatchers.IO) {
        if (anilistId <= 0) return@withContext null

        coroutineScope {
            val detailsDeferred = async { fetchAniListDetailsRaw(anilistId) }
            val mappingDeferred = async { fetchAniZipMapping(anilistId) }

            val mediaObj = detailsDeferred.await() ?: return@coroutineScope detailsCache[anilistId]
            val aniZipMapping = mappingDeferred.await()
            val finalMapping = if (aniZipMapping == null || (aniZipMapping.tmdbId == null && aniZipMapping.imdbId.isNullOrBlank())) {
                val armMapping = fetchArmMapping(anilistId)
                if (aniZipMapping != null) {
                    AniZipMapping(
                        tmdbId = aniZipMapping.tmdbId ?: armMapping?.tmdbId,
                        imdbId = aniZipMapping.imdbId?.takeIf { it.isNotBlank() } ?: armMapping?.imdbId,
                        episodes = aniZipMapping.episodes
                    )
                } else {
                    armMapping
                }
            } else {
                aniZipMapping
            }

            val idMal = mediaObj.optInt("idMal", -1)
            val isHindi = idMal > 0 && hindiMalIds.contains(idMal)
            val baseAnime = parseMediaObject(mediaObj, markHindi = isHindi, hindiMalSet = hindiMalIds)
                ?: return@coroutineScope null

            // Trailer
            val trailers = mutableListOf<TrailerItem>()
            mediaObj.optJSONObject("trailer")?.let { tr ->
                val trId = tr.optString("id", "").trim()
                val site = tr.optString("site", "").trim()
                if (trId.isNotEmpty() && site.equals("youtube", ignoreCase = true)) {
                    trailers.add(
                        TrailerItem(
                            id = trId,
                            key = trId,
                            name = "Official Trailer",
                            site = "YouTube",
                            type = "Trailer"
                        )
                    )
                }
            }

            // Recommendations cache
            val recsArr = mediaObj.optJSONObject("recommendations")?.optJSONArray("nodes")
            if (recsArr != null && recsArr.length() > 0) {
                val recs = mutableListOf<Anime>()
                for (i in 0 until recsArr.length()) {
                    val nodeMedia = recsArr.optJSONObject(i)?.optJSONObject("mediaRecommendation") ?: continue
                    parseMediaObject(nodeMedia, markHindi = false, hindiMalSet = hindiMalIds)?.let { recs.add(it) }
                }
                if (recs.isNotEmpty()) {
                    recommendationsCache[anilistId] = recs.distinctBy { it.id }
                }
            }

            val isMovie = baseAnime.status.equals("movie", ignoreCase = true)
            val epList = finalMapping?.episodes.orEmpty()
            val mappedSeasonsData: Map<String, List<AnimeRawEpisode>>? = when {
                isMovie -> null
                epList.isNotEmpty() -> mapOf("1" to epList)
                else -> {
                    val count = (baseAnime.episodes ?: 12).coerceIn(1, 2000)
                    mapOf("1" to (1..count).map { num -> AnimeRawEpisode(epNum = num, title = "Episode $num") })
                }
            }

            val seasonsList = if (isMovie) {
                listOf(
                    TmdbSeason(
                        id = 1,
                        name = "Movie",
                        season_number = 1,
                        episode_count = 1,
                        poster_path = baseAnime.coverImage.displayImage
                    )
                )
            } else {
                listOf(
                    TmdbSeason(
                        id = 1,
                        name = "Season 1",
                        season_number = 1,
                        episode_count = mappedSeasonsData?.get("1")?.size ?: baseAnime.episodes ?: 12,
                        poster_path = baseAnime.coverImage.displayImage
                    )
                )
            }

            val enriched = baseAnime.copy(
                tmdbId = finalMapping?.tmdbId,
                imdbId = finalMapping?.imdbId?.takeIf { it.isNotBlank() },
                episodes = if (isMovie) 1 else (epList.size.takeIf { it > 0 } ?: baseAnime.episodes),
                seasonsData = mappedSeasonsData,
                seasons = seasonsList,
                trailers = trailers.ifEmpty { baseAnime.trailers }
            )
            detailsCache[anilistId] = enriched
            enriched
        }
    }

    fun getCachedRecommendations(anilistId: Int): List<Anime> = recommendationsCache[anilistId].orEmpty()

    private fun fetchAniListDetailsRaw(anilistId: Int): JSONObject? {
        val query = """
            query (${'$'}id: Int) {
                Media(id: ${'$'}id, type: ANIME) {
                    $MEDIA_FIELDS
                    trailer { id site thumbnail }
                    recommendations(page: 1, perPage: 16, sort: [RATING_DESC]) {
                        nodes {
                            mediaRecommendation {
                                $MEDIA_FIELDS
                            }
                        }
                    }
                }
            }
        """.trimIndent()
        val vars = JSONObject().put("id", anilistId)
        val root = executeGraphQl(query, vars) ?: return null
        return root.optJSONObject("data")?.optJSONObject("Media")
    }

    private data class AniZipMapping(
        val tmdbId: Int?,
        val imdbId: String?,
        val episodes: List<AnimeRawEpisode>
    )

    private fun fetchAniZipMapping(anilistId: Int): AniZipMapping? {
        return try {
            val req = Request.Builder()
                .url("$ANI_ZIP_URL$anilistId")
                .get()
                .header("User-Agent", "MaQi-Android/1.0")
                .header("Accept", "application/json")
                .build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            } ?: return null

            val root = JSONObject(body)
            val mappings = root.optJSONObject("mappings")
            val tmdbId = mappings?.optInt("themoviedb_id", -1)?.takeIf { it > 0 }
                ?: mappings?.optInt("tmdb_id", -1)?.takeIf { it > 0 }
            val imdbId = mappings?.optString("imdb_id", "")?.trim()?.takeIf { it.startsWith("tt") }

            val episodesOut = mutableListOf<AnimeRawEpisode>()
            val epsObj = root.optJSONObject("episodes")
            if (epsObj != null) {
                val keys = epsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val epNum = k.toIntOrNull() ?: continue // Skip specials like "S1"
                    if (epNum <= 0) continue
                    val epObj = epsObj.optJSONObject(k) ?: continue
                    val titleObj = epObj.optJSONObject("title")
                    val epTitle = titleObj?.optString("en", "")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: titleObj?.optString("x-jat", "")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: titleObj?.optString("ja", "")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: "Episode $epNum"
                    val thumb = epObj.optString("image", "").trim().takeIf { it.startsWith("http") }
                    episodesOut.add(
                        AnimeRawEpisode(
                            epNum = epNum,
                            title = epTitle,
                            thumbnail = thumb
                        )
                    )
                }
                episodesOut.sortBy { it.epNum }
            }

            AniZipMapping(tmdbId = tmdbId, imdbId = imdbId, episodes = episodesOut)
        } catch (e: Exception) {
            Log.w(TAG, "api.ani.zip mapping lookup failed for $anilistId: ${e.message}")
            null
        }
    }

    private fun fetchArmMapping(anilistId: Int): AniZipMapping? {
        return try {
            val req = Request.Builder()
                .url("$ARM_URL$anilistId")
                .get()
                .header("User-Agent", "MaQi-Android/1.0")
                .header("Accept", "application/json")
                .build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            } ?: return null

            val root = JSONObject(body)
            val tmdbId = root.optInt("themoviedb", -1).takeIf { it > 0 }
            val imdbId = root.optString("imdb", "").trim().takeIf { it.startsWith("tt") }
            AniZipMapping(tmdbId = tmdbId, imdbId = imdbId, episodes = emptyList())
        } catch (e: Exception) {
            Log.w(TAG, "arm.haglund.dev mapping lookup failed for $anilistId: ${e.message}")
            null
        }
    }

    private fun fetchKitsuTrendingFallback(): List<Anime> {
        return try {
            val req = Request.Builder()
                .url(KITSU_TRENDING_URL)
                .get()
                .header("User-Agent", "MaQi-Android/1.0")
                .header("Accept", "application/vnd.api+json")
                .build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            } ?: return emptyList()

            val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
            val list = mutableListOf<Anime>()
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id", "").toIntOrNull() ?: continue
                val attrs = item.optJSONObject("attributes") ?: continue
                val titles = attrs.optJSONObject("titles")
                val enTitle = titles?.optString("en", "")?.takeIf { it.isNotBlank() && it != "null" }
                    ?: titles?.optString("en_jp", "")?.takeIf { it.isNotBlank() && it != "null" }
                    ?: attrs.optString("canonicalTitle", "Unknown Anime")
                val romajiTitle = titles?.optString("en_jp", "")?.takeIf { it.isNotBlank() && it != "null" } ?: enTitle
                val nativeTitle = titles?.optString("ja_jp", "")?.takeIf { it.isNotBlank() && it != "null" }

                val poster = attrs.optJSONObject("posterImage")
                val large = poster?.optString("large", "")?.takeIf { it.startsWith("http") }
                val orig = poster?.optString("original", "")?.takeIf { it.startsWith("http") } ?: large
                val cover = attrs.optJSONObject("coverImage")
                val banner = cover?.optString("large", "")?.takeIf { it.startsWith("http") }
                    ?: cover?.optString("original", "")?.takeIf { it.startsWith("http") }

                val avgRating = attrs.optString("averageRating", "").toDoubleOrNull()?.toInt()
                val epCount = attrs.optInt("episodeCount", -1).takeIf { it > 0 }
                val startDate = attrs.optString("startDate", "")
                val year = startDate.take(4).toIntOrNull()
                val subtype = attrs.optString("subtype", "TV").uppercase()
                val isMovie = subtype == "MOVIE"

                list.add(
                    Anime(
                        id = 900_000 + id, // Offset to avoid collisions with AniList IDs
                        title = AnimeTitle(romaji = romajiTitle, english = enTitle, native = nativeTitle),
                        coverImage = CoverImage(large = large ?: orig, extraLarge = orig ?: large),
                        bannerImage = banner ?: orig,
                        description = stripHtml(attrs.optString("synopsis", "")),
                        seasonYear = year,
                        episodes = if (isMovie) 1 else epCount,
                        duration = if (isMovie) 105 else 24,
                        averageScore = avgRating,
                        genres = listOf("Animation", "Anime"),
                        status = if (isMovie) "movie" else "tv",
                        type = "Anime",
                        originalLanguage = "ja",
                        originCountry = listOf("JP")
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.w(TAG, "Kitsu fallback failed: ${e.message}")
            emptyList()
        }
    }

    private fun executeGraphQl(query: String, variables: JSONObject): JSONObject? {
        return try {
            val payload = JSONObject()
                .put("query", query)
                .put("variables", variables)
                .toString()
            val req = Request.Builder()
                .url(ANILIST_URL)
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .header("User-Agent", "MaQi-Android/1.0")
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "AniList GraphQL HTTP ${resp.code}")
                    return null
                }
                val text = resp.body?.string().orEmpty()
                if (!text.trim().startsWith("{")) return null
                JSONObject(text)
            }
        } catch (e: Exception) {
            Log.w(TAG, "AniList GraphQL error: ${e.message}")
            null
        }
    }

    private fun parseMediaArray(
        arr: JSONArray,
        markHindi: Boolean,
        hindiMalSet: Set<Int>
    ): List<Anime> {
        val list = ArrayList<Anime>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseMediaObject(obj, markHindi = markHindi, hindiMalSet = hindiMalSet)?.let { list.add(it) }
        }
        return list
    }

    private fun parseMediaObject(
        media: JSONObject,
        markHindi: Boolean,
        hindiMalSet: Set<Int>
    ): Anime? {
        val id = media.optInt("id", -1)
        if (id <= 0) return null
        val idMal = media.optInt("idMal", -1)

        val titleObj = media.optJSONObject("title")
        val english = titleObj?.optString("english", "")?.takeIf { it.isNotBlank() && it != "null" }
        val romaji = titleObj?.optString("romaji", "")?.takeIf { it.isNotBlank() && it != "null" }
        val native = titleObj?.optString("native", "")?.takeIf { it.isNotBlank() && it != "null" }

        val coverObj = media.optJSONObject("coverImage")
        val large = coverObj?.optString("large", "")?.takeIf { it.startsWith("http") }
        val extraLarge = coverObj?.optString("extraLarge", "")?.takeIf { it.startsWith("http") } ?: large
        val banner = media.optString("bannerImage", "").takeIf { it.startsWith("http") }

        val rawDesc = media.optString("description", "").takeIf { it.isNotBlank() && it != "null" }
        val cleanDesc = stripHtml(rawDesc)

        val averageScore = media.optInt("averageScore", -1).takeIf { it > 0 }
        val episodes = media.optInt("episodes", -1).takeIf { it > 0 }
        val duration = media.optInt("duration", -1).takeIf { it > 0 }
        val seasonYear = media.optInt("seasonYear", -1).takeIf { it > 0 }
        val format = media.optString("format", "").uppercase()
        val isMovie = format == "MOVIE"

        val genresArr = media.optJSONArray("genres")
        val genres = mutableListOf<String>()
        if (genresArr != null) {
            for (i in 0 until genresArr.length()) {
                val g = genresArr.optString(i, "").trim()
                if (g.isNotEmpty() && g != "null") genres.add(g)
            }
        }
        if (genres.none { it.equals("Animation", ignoreCase = true) }) {
            genres.add("Animation")
        }

        val origin = media.optString("countryOfOrigin", "JP").takeIf { it.isNotBlank() && it != "null" } ?: "JP"
        val isAdult = media.optBoolean("isAdult", false)
        val isHindi = markHindi || (idMal > 0 && hindiMalSet.contains(idMal))

        return Anime(
            id = id,
            title = AnimeTitle(
                english = english,
                romaji = romaji,
                native = native
            ),
            coverImage = CoverImage(
                large = large ?: extraLarge,
                extraLarge = extraLarge ?: large
            ),
            bannerImage = banner ?: extraLarge ?: large,
            description = cleanDesc,
            seasonYear = seasonYear,
            episodes = if (isMovie) 1 else episodes,
            duration = duration ?: if (isMovie) 105 else 24,
            averageScore = averageScore,
            genres = genres,
            status = if (isMovie) "movie" else "tv",
            type = "Anime",
            originalLanguage = if (isHindi) "hi" else "ja",
            originCountry = listOf(origin),
            isAdultContent = isAdult,
            malRating = averageScore?.let { it / 10.0 }
        )
    }

    internal fun stripHtml(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]*>"), "")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&rsquo;", "'")
            .replace("&lsquo;", "'")
            .replace("&rdquo;", "\"")
            .replace("&ldquo;", "\"")
            .replace("&ndash;", "-")
            .replace("&mdash;", "—")
            .replace("&hellip;", "...")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("[ \t]{2,}"), " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}
