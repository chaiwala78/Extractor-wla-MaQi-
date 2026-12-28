package com.example.data.repository

import com.example.data.api.CuratedCollection
import com.example.data.api.CuratedCollectionItem
import com.example.data.api.DynamicHomeSection
import com.example.data.model.Anime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class TmdbHomeFeedData(
    val heroItems: List<Anime>,
    val trendingHome: List<Anime>,
    val popularMovies: List<Anime>,
    val popularTvShows: List<Anime>,
    val sections: List<DynamicHomeSection>,
    val categories: Map<String, List<Anime>>,
    val movieSubTabs: Map<String, List<Anime>>,
    val seriesSubTabs: Map<String, List<Anime>>,
    val mostTrendingSeed: List<Anime>,
    val trendingStars: List<com.example.data.moviebox.MovieBoxCastMember> = emptyList()
)

data class TmdbTabFeedData(
    val heroItems: List<Anime>,
    val shelves: LinkedHashMap<String, List<Anime>>,
    val sections: List<DynamicHomeSection>,
    val combinedItems: List<Anime>
)

/**
 * Pure TMDB Home Screen catalog builder backed by the dual-node Cloudflare Worker TMDB proxy
 * (no API key stored in the APK; automatic failover across worker accounts).
 */
object TmdbHomeFeedBuilder {

    const val HOME_CACHE_VERSION = 2
    const val HERO_SLIDE_COUNT = 6
    const val TOP_10_COUNT = 10
    const val SHELF_CARD_COUNT = 12

    // Shelf title constants shared between builder, cache check, HomeScreen, and See All
    const val SHELF_TOP_10 = "Top 10 Trending in India"
    const val SHELF_NEW_ON_OTT = "New on OTT (HD Ready)"
    const val SHELF_BOLLYWOOD = "Bollywood Hits"
    const val SHELF_SOUTH_ALL = "South Blockbusters"
    const val SHELF_SOUTH_MOVIES = "South Indian Blockbusters"
    const val SHELF_HOLLYWOOD_ALL = "Hollywood Popular"
    const val SHELF_HOLLYWOOD_MOVIES = "Hollywood Blockbusters"
    const val SHELF_INDIAN_WEB = "Indian Web Series"
    const val SHELF_K_DRAMAS_ALL = "Popular K-Dramas"
    const val SHELF_K_DRAMAS_TV = "Original K-Dramas"
    const val SHELF_MIND_BENDING = "Mind-Bending & Time Travel"
    const val SHELF_CRIME_THRILLERS = "Crime & Revenge Thrillers"
    const val SHELF_TOP_RATED_INDIA = "Top Rated in India"
    const val SHELF_TOP_SERIES_NOW = "Top Series Now"
    const val SHELF_ON_THE_AIR = "On The Air"
    const val SHELF_WESTERN_HITS = "Western Hits"
    const val SHELF_C_DRAMAS = "Original C-Dramas"

    private const val EP_BOLLYWOOD =
        "discover/movie?with_origin_country=IN&with_original_language=hi&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_SOUTH =
        "discover/movie?with_origin_country=IN&with_original_language=ta|te|ml|kn&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_HOLLYWOOD =
        "discover/movie?with_origin_country=US&with_original_language=en&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_MIND_BENDING =
        "discover/movie?with_keywords=4379|9715&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_CRIME_THRILLER =
        "discover/movie?with_genres=80,53&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_TOP_RATED_IN =
        "movie/top_rated?region=IN"
    private const val EP_NOW_PLAYING_IN =
        "movie/now_playing?region=IN"
    private const val EP_ACTION_MOVIES =
        "discover/movie?with_genres=28&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_HORROR_MOVIES =
        "discover/movie?with_genres=27&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_COMEDY_MOVIES =
        "discover/movie?with_genres=35&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_POPULAR_MOVIES =
        "discover/movie?without_genres=16&sort_by=popularity.desc&include_adult=false"

    private const val EP_TOP_SERIES =
        "tv/popular"
    private const val EP_ON_THE_AIR_IN =
        "tv/on_the_air?region=IN"
    private const val EP_INDIAN_TV =
        "discover/tv?with_origin_country=IN&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_KR_TV =
        "discover/tv?with_origin_country=KR&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_US_TV =
        "discover/tv?with_origin_country=US&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_CN_TV =
        "discover/tv?with_origin_country=CN&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_CRIME_TV =
        "discover/tv?with_genres=80&without_genres=16&sort_by=popularity.desc&include_adult=false"
    private const val EP_COMEDY_TV =
        "discover/tv?with_genres=35&without_genres=16&sort_by=popularity.desc&include_adult=false"

    private val LEGACY_SHELF_TITLES = setOf(
        "Sci-Fi & Fantasy",
        "Horror & Mystery",
        "Action Blockbusters",
        "Indian Drama",
        "New in Cinema",
        "On The Air Series",
        "Original Western TV",
        "Top Rated Movies",
        "Crime & Thriller"
    )

    // 12 flagship live-action franchise collections (TMDB /3/collection/{id})
    val ICONIC_COLLECTION_IDS: List<Pair<Int, String>> = listOf(
        86311 to "The Avengers",
        404609 to "John Wick",
        1241 to "Harry Potter",
        9485 to "Fast & Furious",
        313086 to "The Conjuring",
        558216 to "Baahubali",
        737426 to "K.G.F",
        263 to "The Dark Knight",
        119 to "Lord of the Rings",
        87359 to "Mission: Impossible",
        295 to "Pirates of the Caribbean",
        2344 to "The Matrix"
    )

    fun isLiveAction(anime: Anime): Boolean {
        val isAnimated = anime.genres?.any { it.equals("Animation", ignoreCase = true) } == true
        return !isAnimated && anime.isAdultContent != true
    }

    fun buildNewOnOttEndpoint(page: Int = 1): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance(Locale.US)
        val today = sdf.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -30)
        val thirtyDaysAgo = sdf.format(cal.time)
        return "discover/movie?with_release_type=4|5&primary_release_date.gte=$thirtyDaysAgo&primary_release_date.lte=$today&without_genres=16&sort_by=popularity.desc&include_adult=false&page=$page"
    }

    private fun withPage(baseEndpoint: String, page: Int): String {
        val cleaned = baseEndpoint
            .replace(Regex("([?&])page=\\d+"), "")
            .trimEnd('?', '&')
        val sep = if (cleaned.contains('?')) '&' else '?'
        return "$cleaned${sep}page=$page"
    }

    fun isTmdbHomeCache(
        items: List<Anime>,
        categories: Map<String, List<Anime>>,
        cacheVersion: Int = 0
    ): Boolean {
        if (cacheVersion < HOME_CACHE_VERSION) return false
        val pool = (items + categories.values.flatten()).take(40)
        if (pool.isEmpty()) return false
        val hasTmdbIds = pool.any { (it.tmdbId ?: 0) > 0 || it.id > 0 }
        if (!hasTmdbIds) return false
        if (categories.keys.any { it in LEGACY_SHELF_TITLES }) return false
        return categories.containsKey(SHELF_TOP_10) || categories.containsKey(SHELF_NEW_ON_OTT)
    }

    private fun buildSection(idx: Int, prefix: String, title: String, endpoint: String): DynamicHomeSection {
        return DynamicHomeSection(
            id = "${prefix}_$idx",
            title = title,
            endpoint = endpoint,
            badge = if (title.contains("Top 10", ignoreCase = true)) "TOP 10" else null,
            show_crown = title.contains("Top 10", ignoreCase = true) || title.contains("Top Rated", ignoreCase = true),
            card_type = "STANDARD",
            enabled = true,
            tab_name = title.split(" ").take(2).joinToString(" ").take(14),
            show_in_tabs = true
        )
    }

    private suspend fun fetchNewOnOttWithFallback(repository: AnimeRepository, page: Int = 1): List<Anime> {
        val ott = repository.fetchTmdbEndpoint(
            buildNewOnOttEndpoint(page),
            forceMediaType = "movie"
        ).filter(::isLiveAction)
        if (ott.isNotEmpty()) return ott
        return repository.fetchTmdbEndpoint(
            withPage(EP_NOW_PLAYING_IN, page),
            forceMediaType = "movie"
        ).filter(::isLiveAction)
    }

    /**
     * Fast startup All Tab loader (~8 parallel TMDB calls, +1 fallback only if New on OTT is empty).
     * Movies and TV Series tabs are strictly lazy-loaded via [fetchMoviesTab] and [fetchSeriesTab].
     */
    suspend fun fetchHomeFeed(repository: AnimeRepository): TmdbHomeFeedData = withContext(Dispatchers.IO) {
        coroutineScope {
            val trendingDayDef = async { repository.getTrendingAllDay(1) }
            val trendingWeekDef = async { repository.getTrendingAllWeek(1) }
            val newOnOttDef = async { fetchNewOnOttWithFallback(repository, 1) }
            val bollywoodDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_BOLLYWOOD, 1), forceMediaType = "movie").filter(::isLiveAction)
            }
            val southDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_SOUTH, 1), forceMediaType = "movie").filter(::isLiveAction)
            }
            val hollywoodDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_HOLLYWOOD, 1), forceMediaType = "movie").filter(::isLiveAction)
            }
            val indianWebDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_INDIAN_TV, 1), forceMediaType = "tv").filter(::isLiveAction)
            }
            val kDramaDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_KR_TV, 1), forceMediaType = "tv").filter(::isLiveAction)
            }
            val trendingStarsDef = async {
                repository.getTrendingStarsWeek(SHELF_CARD_COUNT)
            }

            val trendingDay = trendingDayDef.await().filter(::isLiveAction)
            val trendingWeek = trendingWeekDef.await().filter(::isLiveAction)
            val newOnOtt = newOnOttDef.await()
            val bollywood = bollywoodDef.await()
            val south = southDef.await()
            val hollywood = hollywoodDef.await()
            val indianWeb = indianWebDef.await()
            val kDrama = kDramaDef.await()
            val trendingStars = trendingStarsDef.await()

            val trendingHome = (trendingDay + trendingWeek).distinctBy { it.id }
            val heroItems = trendingHome
                .filter { !it.bannerImage.isNullOrBlank() }
                .take(HERO_SLIDE_COUNT)
                .ifEmpty { (newOnOtt + bollywood + hollywood).filter { !it.bannerImage.isNullOrBlank() }.take(HERO_SLIDE_COUNT) }

            val categories = LinkedHashMap<String, List<Anime>>()
            val endpointByTitle = LinkedHashMap<String, String>()
            fun putIfNotEmpty(title: String, items: List<Anime>, endpoint: String) {
                val cleaned = items.distinctBy { it.id }
                if (cleaned.isNotEmpty()) {
                    categories[title] = cleaned
                    endpointByTitle[title] = endpoint
                }
            }

            putIfNotEmpty(
                SHELF_TOP_10,
                trendingDay.ifEmpty { trendingHome }.take(TOP_10_COUNT),
                "trending/all/day"
            )
            putIfNotEmpty(SHELF_NEW_ON_OTT, newOnOtt, buildNewOnOttEndpoint(1))
            putIfNotEmpty(SHELF_BOLLYWOOD, bollywood, EP_BOLLYWOOD)
            putIfNotEmpty(SHELF_SOUTH_ALL, south, EP_SOUTH)
            putIfNotEmpty(SHELF_HOLLYWOOD_ALL, hollywood, EP_HOLLYWOOD)
            putIfNotEmpty(SHELF_INDIAN_WEB, indianWeb, EP_INDIAN_TV)
            putIfNotEmpty(SHELF_K_DRAMAS_ALL, kDrama, EP_KR_TV)

            val sections = categories.keys.mapIndexed { idx, title ->
                buildSection(idx, "tmdb_home", title, endpointByTitle[title] ?: "trending/all/day")
            }

            val popularMovies = (newOnOtt + bollywood + hollywood).distinctBy { it.id }
            val popularTv = (indianWeb + kDrama).distinctBy { it.id }

            TmdbHomeFeedData(
                heroItems = heroItems,
                trendingHome = trendingHome,
                popularMovies = popularMovies,
                popularTvShows = popularTv,
                sections = sections,
                categories = categories,
                movieSubTabs = emptyMap(),
                seriesSubTabs = emptyMap(),
                mostTrendingSeed = emptyList(),
                trendingStars = trendingStars
            )
        }
    }

    /**
     * Fetches flagship TMDB franchise collections in parallel, guarding every 404/empty gracefully.
     */
    suspend fun fetchIconicCollections(repository: AnimeRepository): List<CuratedCollection> = withContext(Dispatchers.IO) {
        coroutineScope {
            ICONIC_COLLECTION_IDS.map { (colId, fallbackName) ->
                async {
                    val col = repository.getTmdbCollection(colId) ?: return@async null
                    val artwork = col.backdrop_path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w780$it" }
                        ?: col.poster_path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }
                        ?: return@async null
                    val parts = col.parts.orEmpty()
                    if (parts.isEmpty()) return@async null
                    val cleanTitle = (col.name?.takeIf { it.isNotBlank() } ?: fallbackName)
                        .replace(Regex("\\s+Collection$", RegexOption.IGNORE_CASE), "")
                        .trim()
                    CuratedCollection(
                        id = "tmdb_collection_${col.id}",
                        title = cleanTitle.ifBlank { fallbackName },
                        subtitle = "Iconic Franchise Collection",
                        badge = "COLLECTION",
                        banner_image = artwork,
                        enabled = true,
                        items = parts.map { part ->
                            CuratedCollectionItem(
                                tmdb_id = part.id,
                                media_type = "movie",
                                type = "movie",
                                title = part.title ?: part.original_title
                            )
                        }
                    )
                }
            }.awaitAll().filterNotNull().take(SHELF_CARD_COUNT)
        }
    }

    /**
     * Lazy-loaded Movies Tab (7 rows × 12 cards in UI, full pages on See All).
     */
    suspend fun fetchMoviesTab(repository: AnimeRepository): TmdbTabFeedData = withContext(Dispatchers.IO) {
        coroutineScope {
            val newOnOttDef = async { fetchNewOnOttWithFallback(repository, 1) }
            val bollywoodDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_BOLLYWOOD, 1), forceMediaType = "movie").filter(::isLiveAction)
            }
            val southDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_SOUTH, 1), forceMediaType = "movie").filter(::isLiveAction)
            }
            val hollywoodDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_HOLLYWOOD, 1), forceMediaType = "movie").filter(::isLiveAction)
            }
            val mindBendingDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_MIND_BENDING, 1), forceMediaType = "movie").filter(::isLiveAction)
            }
            val crimeThrillerDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_CRIME_THRILLER, 1), forceMediaType = "movie").filter(::isLiveAction)
            }
            val topRatedDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_TOP_RATED_IN, 1), forceMediaType = "movie").filter(::isLiveAction)
            }

            val newOnOtt = newOnOttDef.await()
            val bollywood = bollywoodDef.await()
            val south = southDef.await()
            val hollywood = hollywoodDef.await()
            val mindBending = mindBendingDef.await()
            val crimeThriller = crimeThrillerDef.await()
            val topRated = topRatedDef.await()

            val shelves = LinkedHashMap<String, List<Anime>>()
            val endpoints = LinkedHashMap<String, String>()
            fun put(title: String, items: List<Anime>, endpoint: String) {
                val cleaned = items.distinctBy { it.id }
                if (cleaned.isNotEmpty()) {
                    shelves[title] = cleaned
                    endpoints[title] = endpoint
                }
            }

            put(SHELF_NEW_ON_OTT, newOnOtt, buildNewOnOttEndpoint(1))
            put(SHELF_BOLLYWOOD, bollywood, EP_BOLLYWOOD)
            put(SHELF_SOUTH_MOVIES, south, EP_SOUTH)
            put(SHELF_HOLLYWOOD_MOVIES, hollywood, EP_HOLLYWOOD)
            put(SHELF_MIND_BENDING, mindBending, EP_MIND_BENDING)
            put(SHELF_CRIME_THRILLERS, crimeThriller, EP_CRIME_THRILLER)
            put(SHELF_TOP_RATED_INDIA, topRated, EP_TOP_RATED_IN)

            val combined = (newOnOtt + bollywood + south + hollywood + topRated).distinctBy { it.id }
            val heroItems = (newOnOtt.take(3) + bollywood.take(3) + hollywood.take(3) + combined)
                .distinctBy { it.id }
                .filter { !it.bannerImage.isNullOrBlank() }
                .take(HERO_SLIDE_COUNT)

            val sections = shelves.keys.mapIndexed { idx, title ->
                buildSection(idx, "tmdb_movies", title, endpoints[title] ?: EP_POPULAR_MOVIES)
            }

            TmdbTabFeedData(
                heroItems = heroItems,
                shelves = shelves,
                sections = sections,
                combinedItems = combined
            )
        }
    }

    /**
     * Lazy-loaded TV Series Tab (6 rows × 12 cards in UI, full pages on See All).
     */
    suspend fun fetchSeriesTab(repository: AnimeRepository): TmdbTabFeedData = withContext(Dispatchers.IO) {
        coroutineScope {
            val topSeriesDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_TOP_SERIES, 1), forceMediaType = "tv").filter(::isLiveAction)
            }
            val onTheAirDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_ON_THE_AIR_IN, 1), forceMediaType = "tv").filter(::isLiveAction)
            }
            val indianWebDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_INDIAN_TV, 1), forceMediaType = "tv").filter(::isLiveAction)
            }
            val kDramaDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_KR_TV, 1), forceMediaType = "tv").filter(::isLiveAction)
            }
            val westernDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_US_TV, 1), forceMediaType = "tv").filter(::isLiveAction)
            }
            val cDramaDef = async {
                repository.fetchTmdbEndpoint(withPage(EP_CN_TV, 1), forceMediaType = "tv").filter(::isLiveAction)
            }

            val topSeries = topSeriesDef.await()
            val onTheAir = onTheAirDef.await()
            val indianWeb = indianWebDef.await()
            val kDrama = kDramaDef.await()
            val western = westernDef.await()
            val cDrama = cDramaDef.await()

            val shelves = LinkedHashMap<String, List<Anime>>()
            val endpoints = LinkedHashMap<String, String>()
            fun put(title: String, items: List<Anime>, endpoint: String) {
                val cleaned = items.distinctBy { it.id }
                if (cleaned.isNotEmpty()) {
                    shelves[title] = cleaned
                    endpoints[title] = endpoint
                }
            }

            put(SHELF_TOP_SERIES_NOW, topSeries, EP_TOP_SERIES)
            put(SHELF_ON_THE_AIR, onTheAir, EP_ON_THE_AIR_IN)
            put(SHELF_INDIAN_WEB, indianWeb, EP_INDIAN_TV)
            put(SHELF_K_DRAMAS_TV, kDrama, EP_KR_TV)
            put(SHELF_WESTERN_HITS, western, EP_US_TV)
            put(SHELF_C_DRAMAS, cDrama, EP_CN_TV)

            val combined = (topSeries + onTheAir + indianWeb + kDrama + western + cDrama).distinctBy { it.id }
            val heroItems = (topSeries.take(3) + indianWeb.take(3) + kDrama.take(3) + combined)
                .distinctBy { it.id }
                .filter { !it.bannerImage.isNullOrBlank() }
                .take(HERO_SLIDE_COUNT)

            val sections = shelves.keys.mapIndexed { idx, title ->
                buildSection(idx, "tmdb_tv", title, endpoints[title] ?: EP_TOP_SERIES)
            }

            TmdbTabFeedData(
                heroItems = heroItems,
                shelves = shelves,
                sections = sections,
                combinedItems = combined
            )
        }
    }

    /**
     * Resolves any Home shelf title or Movies / TV Series chip label to its exact
     * TMDB relative endpoint + optional forceMediaType for full paginated See All.
     */
    fun resolveEndpointForTitle(title: String, isTvContext: Boolean = false): Pair<String, String?>? {
        val lower = title.trim().lowercase(Locale.US)
        if (lower.startsWith("because you watched")) return null
        return when {
            lower == "top 10 trending in india" -> "trending/all/day" to null
            lower.contains("new on ott") -> buildNewOnOttEndpoint(1) to "movie"
            lower.contains("bollywood") -> EP_BOLLYWOOD to "movie"
            lower.contains("south") -> EP_SOUTH to "movie"
            lower.contains("hollywood") -> EP_HOLLYWOOD to "movie"
            lower.contains("mind-bending") || lower.contains("time travel") -> EP_MIND_BENDING to "movie"
            lower.contains("revenge thriller") || lower.contains("crime & thriller") -> EP_CRIME_THRILLER to "movie"
            lower.contains("top rated in india") || lower == "top rated movies" -> EP_TOP_RATED_IN to "movie"
            lower.contains("top series") || lower == "all tv series" || lower == "all tv" -> EP_TOP_SERIES to "tv"
            lower.contains("on the air") -> EP_ON_THE_AIR_IN to "tv"
            lower.contains("indian web") || (isTvContext && lower == "indian") -> EP_INDIAN_TV to "tv"
            lower.contains("k-drama") || lower.contains("kdrama") -> EP_KR_TV to "tv"
            lower.contains("western") -> EP_US_TV to "tv"
            lower.contains("c-drama") || lower.contains("cdrama") -> EP_CN_TV to "tv"
            lower.contains("crime") && (isTvContext || lower.contains("series") || lower.contains("tv")) -> EP_CRIME_TV to "tv"
            lower.contains("comedy") && (isTvContext || lower.contains("series") || lower.contains("tv")) -> EP_COMEDY_TV to "tv"
            lower == "action" || lower == "action movies" -> EP_ACTION_MOVIES to "movie"
            lower == "thriller" || lower == "thriller movies" -> EP_CRIME_THRILLER to "movie"
            lower == "horror" || lower == "horror movies" -> EP_HORROR_MOVIES to "movie"
            lower == "comedy" || lower == "comedy movies" -> EP_COMEDY_MOVIES to "movie"
            lower == "all movies" || lower == "movies" -> EP_POPULAR_MOVIES to "movie"
            else -> null
        }
    }

    suspend fun fetchMovieSubTab(repository: AnimeRepository, subTab: String): List<Anime> {
        val url = when (subTab) {
            "Cinema" -> EP_NOW_PLAYING_IN
            "TOP Movies", "Top Movies" -> EP_POPULAR_MOVIES
            "Bollywood" -> EP_BOLLYWOOD
            "South Indian", "South" -> EP_SOUTH
            "Hollywood" -> EP_HOLLYWOOD
            "Hindi Dub" -> "discover/movie?with_origin_country=IN&with_original_language=hi|ta|te&without_genres=16&sort_by=popularity.desc&include_adult=false"
            else -> EP_POPULAR_MOVIES
        }
        return repository.fetchTmdbEndpoint(withPage(url, 1), forceMediaType = "movie").filter(::isLiveAction)
    }

    suspend fun fetchSeriesSubTab(repository: AnimeRepository, subTab: String): List<Anime> {
        val url = when (subTab) {
            "Top Series" -> EP_TOP_SERIES
            "New Release", "On The Air" -> EP_ON_THE_AIR_IN
            "Indian Drama", "Indian" -> EP_INDIAN_TV
            "K-Drama" -> EP_KR_TV
            "Western TV", "Western" -> EP_US_TV
            "C-Drama" -> EP_CN_TV
            else -> EP_TOP_SERIES
        }
        return repository.fetchTmdbEndpoint(withPage(url, 1), forceMediaType = "tv").filter(::isLiveAction)
    }
}
