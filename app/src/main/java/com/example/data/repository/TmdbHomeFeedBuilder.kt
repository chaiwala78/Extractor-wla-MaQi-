package com.example.data.repository

import com.example.data.api.DynamicHomeSection
import com.example.data.model.Anime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class TmdbHomeFeedData(
    val heroItems: List<Anime>,
    val trendingHome: List<Anime>,
    val popularMovies: List<Anime>,
    val popularTvShows: List<Anime>,
    val sections: List<DynamicHomeSection>,
    val categories: Map<String, List<Anime>>,
    val movieSubTabs: Map<String, List<Anime>>,
    val seriesSubTabs: Map<String, List<Anime>>,
    val mostTrendingSeed: List<Anime>
)

/**
 * Pure TMDB Home Screen catalog builder backed by the dual-node Cloudflare Worker TMDB proxy
 * (no API key stored in the APK; automatic failover across worker accounts).
 */
object TmdbHomeFeedBuilder {

    private fun isLiveAction(anime: Anime): Boolean {
        return anime.genres?.none { it.equals("Animation", ignoreCase = true) } != false
    }

    fun isTmdbHomeCache(items: List<Anime>, categories: Map<String, List<Anime>>): Boolean {
        val pool = (items + categories.values.flatten()).take(40)
        if (pool.isEmpty()) return false
        return pool.any { (it.tmdbId ?: 0) > 0 || it.id > 0 }
    }

    suspend fun fetchHomeFeed(repository: AnimeRepository): TmdbHomeFeedData = withContext(Dispatchers.IO) {
        coroutineScope {
            val trendingDayDef = async { repository.getTrendingAllDay(1) }
            val trendingWeekDef = async { repository.getTrendingAllWeek(1) }
            val nowPlayingDef = async { repository.getNowPlayingMovies(1) }
            val popularMoviesDef = async { repository.getPopularMovies(1) }
            val popularTvDef = async { repository.getPopularTvShows(1) }
            val onTheAirDef = async { repository.getOnTheAirTv(1) }

            val bollywoodDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/movie?with_origin_country=IN&with_original_language=hi&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "movie"
                )
            }
            val southIndianDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/movie?with_origin_country=IN&with_original_language=ta|te|ml|kn&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "movie"
                )
            }
            val hollywoodDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/movie?with_origin_country=US&with_original_language=en&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "movie"
                )
            }
            val indianDramaDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/tv?with_origin_country=IN&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "tv"
                )
            }
            val kDramaDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/tv?with_origin_country=KR&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "tv"
                )
            }
            val westernTvDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/tv?with_origin_country=US&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "tv"
                )
            }
            val cDramaDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/tv?with_origin_country=CN&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "tv"
                )
            }
            val actionDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/movie?with_genres=28&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "movie"
                )
            }
            val crimeThrillerDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/movie?with_genres=80,53&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "movie"
                )
            }
            val sciFiDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/movie?with_genres=878,14&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "movie"
                )
            }
            val horrorMysteryDef = async {
                repository.fetchTmdbEndpoint(
                    "discover/movie?with_genres=27,9648&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1",
                    forceMediaType = "movie"
                )
            }
            val topRatedMoviesDef = async {
                repository.fetchTmdbEndpoint(
                    "movie/top_rated?region=IN&page=1",
                    forceMediaType = "movie"
                )
            }

            val trendingDay = trendingDayDef.await().filter(::isLiveAction)
            val trendingWeek = trendingWeekDef.await().filter(::isLiveAction)
            val nowPlaying = nowPlayingDef.await().filter(::isLiveAction)
            val popularMovies = popularMoviesDef.await().filter(::isLiveAction)
            val popularTv = popularTvDef.await().filter(::isLiveAction)
            val onTheAir = onTheAirDef.await().filter(::isLiveAction)

            val bollywood = bollywoodDef.await()
            val southIndian = southIndianDef.await()
            val hollywood = hollywoodDef.await()
            val indianDrama = indianDramaDef.await()
            val kDrama = kDramaDef.await()
            val westernTv = westernTvDef.await()
            val cDrama = cDramaDef.await()
            val action = actionDef.await()
            val crimeThriller = crimeThrillerDef.await()
            val sciFi = sciFiDef.await()
            val horrorMystery = horrorMysteryDef.await()
            val topRatedMovies = topRatedMoviesDef.await().filter(::isLiveAction)

            val trendingHome = (trendingDay + trendingWeek).distinctBy { it.id }
            val heroItems = trendingHome
                .filter { !it.bannerImage.isNullOrBlank() }
                .take(8)
                .ifEmpty { popularMovies.take(8) }

            val categories = LinkedHashMap<String, List<Anime>>()
            fun putIfNotEmpty(title: String, items: List<Anime>) {
                val cleaned = items.distinctBy { it.id }
                if (cleaned.isNotEmpty()) categories[title] = cleaned
            }

            putIfNotEmpty("Top 10 Trending in India", trendingDay.take(10).ifEmpty { trendingHome.take(10) })
            putIfNotEmpty("Trending Now", trendingWeek.ifEmpty { trendingHome })
            putIfNotEmpty("New in Cinema", nowPlaying)
            putIfNotEmpty("Bollywood Hits", bollywood)
            putIfNotEmpty("South Indian Blockbusters", southIndian)
            putIfNotEmpty("Hollywood Popular", hollywood)
            putIfNotEmpty("Indian Drama", indianDrama)
            putIfNotEmpty("Original K-Dramas", kDrama)
            putIfNotEmpty("Original Western TV", westernTv)
            putIfNotEmpty("Original C-Dramas", cDrama)
            putIfNotEmpty("On The Air Series", onTheAir)
            putIfNotEmpty("Action Blockbusters", action)
            putIfNotEmpty("Crime & Thriller", crimeThriller)
            putIfNotEmpty("Sci-Fi & Fantasy", sciFi)
            putIfNotEmpty("Horror & Mystery", horrorMystery)
            putIfNotEmpty("Top Rated Movies", topRatedMovies)

            val sections = categories.keys.mapIndexed { idx, title ->
                DynamicHomeSection(
                    id = "tmdb_home_$idx",
                    title = title,
                    endpoint = "tmdb://home/$idx",
                    badge = if (title.contains("Top 10", ignoreCase = true)) "TOP 10" else null,
                    show_crown = title.contains("Top 10", ignoreCase = true) || title.contains("Top Rated", ignoreCase = true),
                    card_type = "STANDARD",
                    enabled = true,
                    tab_name = title.split(" ").take(2).joinToString(" ").take(14),
                    show_in_tabs = true
                )
            }

            val movieSubTabs = LinkedHashMap<String, List<Anime>>()
            movieSubTabs["Cinema"] = nowPlaying.ifEmpty { popularMovies.take(12) }
            movieSubTabs["TOP Movies"] = popularMovies.take(15)
            movieSubTabs["Bollywood"] = bollywood
            movieSubTabs["South Indian"] = southIndian
            movieSubTabs["Hollywood"] = hollywood
            movieSubTabs["Hindi Dub"] = (bollywood + southIndian).distinctBy { it.id }

            val seriesSubTabs = LinkedHashMap<String, List<Anime>>()
            seriesSubTabs["Top Series"] = popularTv.take(15)
            seriesSubTabs["New Release"] = onTheAir
            seriesSubTabs["Indian Drama"] = indianDrama
            seriesSubTabs["K-Drama"] = kDrama
            seriesSubTabs["Western TV"] = westernTv
            seriesSubTabs["Reality-TV"] = emptyList()
            seriesSubTabs["C-Drama"] = cDrama

            val topDisplayedIds = (
                heroItems.map { it.id } +
                    trendingDay.take(10).map { it.id } +
                    nowPlaying.take(8).map { it.id }
                ).toSet()
            val mostTrendingSeed = (trendingWeek + popularMovies + popularTv + action)
                .distinctBy { it.id }
                .filterNot { it.id in topDisplayedIds }
                .ifEmpty { trendingHome }

            TmdbHomeFeedData(
                heroItems = heroItems,
                trendingHome = trendingHome,
                popularMovies = popularMovies,
                popularTvShows = popularTv,
                sections = sections,
                categories = categories,
                movieSubTabs = movieSubTabs,
                seriesSubTabs = seriesSubTabs,
                mostTrendingSeed = mostTrendingSeed
            )
        }
    }

    suspend fun fetchMovieSubTab(repository: AnimeRepository, subTab: String): List<Anime> {
        val url = when (subTab) {
            "Cinema" -> "movie/now_playing?region=IN&page=1"
            "TOP Movies", "Top Movies" -> "movie/popular?page=1"
            "Bollywood" -> "discover/movie?with_origin_country=IN&with_original_language=hi&sort_by=popularity.desc&include_adult=false&page=1"
            "South Indian" -> "discover/movie?with_origin_country=IN&with_original_language=ta|te|ml|kn&sort_by=popularity.desc&include_adult=false&page=1"
            "Hollywood" -> "discover/movie?with_origin_country=US&with_original_language=en&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1"
            "Hindi Dub" -> "discover/movie?with_origin_country=IN&with_original_language=hi|ta|te&sort_by=popularity.desc&include_adult=false&page=1"
            else -> "movie/popular?page=1"
        }
        return repository.fetchTmdbEndpoint(url, forceMediaType = "movie").filter(::isLiveAction)
    }

    suspend fun fetchSeriesSubTab(repository: AnimeRepository, subTab: String): List<Anime> {
        val url = when (subTab) {
            "Top Series" -> "tv/popular?page=1"
            "New Release" -> "tv/on_the_air?region=IN&page=1"
            "Indian Drama" -> "discover/tv?with_origin_country=IN&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1"
            "K-Drama" -> "discover/tv?with_origin_country=KR&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1"
            "Western TV" -> "discover/tv?with_origin_country=US&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1"
            "Reality-TV" -> "discover/tv?with_genres=10764&sort_by=popularity.desc&include_adult=false&page=1"
            "C-Drama" -> "discover/tv?with_origin_country=CN&without_genres=16&sort_by=popularity.desc&include_adult=false&page=1"
            "Anime" -> "discover/tv?with_genres=16&with_original_language=ja&sort_by=popularity.desc&include_adult=false&page=1"
            else -> "tv/popular?page=1"
        }
        return repository.fetchTmdbEndpoint(url, forceMediaType = "tv")
    }
}
