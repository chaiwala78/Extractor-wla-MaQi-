package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.api.*
import com.example.data.local.AnimeDao
import com.example.data.local.AnimeDatabase
import com.example.data.local.AnimeEntity
import com.example.data.local.ContinueWatchingEntity
import com.example.data.model.Anime
import com.example.data.model.AnimeTitle
import com.example.data.model.CoverImage
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

data class StarDetailData(
    val id: Int,
    val name: String,
    val profileUrl: String?,
    val department: String?,
    val birthday: String?,
    val placeOfBirth: String?,
    val biography: String?,
    val credits: List<Anime>
)

/**
 * Repository for Home Screen media (Movies, TV Series, Curated Collections via Cloudflare Worker TMDB Proxy)
 * and persistent local state (Room Database Watchlist & Continue Watching).
 *
 * Semantic Alias: [HomeRepository]
 * NOTE: For dedicated Anime Screen content (GitHub / Cloudflare Worker anime catalog), use [AnimeCatalogRepository].
 */
class AnimeRepository(context: Context) {

    private val animeDao: AnimeDao = AnimeDatabase.getDatabase(context).animeDao()
    private val sharedPrefs = context.getSharedPreferences("anime_vortex_prefs", Context.MODE_PRIVATE)

    fun getLocalCachedSearch(): List<Anime> {
        val cached = sharedPrefs.getString("last_searched_results", null)
        if (cached != null) {
            try {
                return animeListAdapter.fromJson(cached) ?: emptyList()
            } catch (e: Exception) {
                Log.e("AnimeRepository", "Error deserializing local cached search results", e)
            }
        }
        return emptyList()
    }

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val appContext = context.applicationContext

    // Backend API client for Dual-Account Home Cloudflare Workers (200k free req/day + 0ms automatic failover)
    private val backendOkHttpClient = OkHttpClient.Builder()
        .dns(com.example.data.api.ResilientDns)
        .cache(okhttp3.Cache(context.cacheDir.resolve("backend_http_cache"), 40L * 1024 * 1024))
        .connectionPool(okhttp3.ConnectionPool(10, 5, TimeUnit.MINUTES))
        .retryOnConnectionFailure(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val original = chain.request()
            val isHomeNode = com.example.data.security.AppSecurityUtil.isHomeWorkerHost(original.url.host)
            val preferredHost = if (isHomeNode) {
                com.example.data.security.AppSecurityUtil.getPreferredHomeWorkerHost(appContext)
            } else {
                original.url.host
            }
            val primaryUrl = if (preferredHost != original.url.host && preferredHost.isNotBlank()) {
                original.url.newBuilder().host(preferredHost).build()
            } else {
                original.url
            }

            fun buildSigned(url: okhttp3.HttpUrl): okhttp3.Request {
                val rb = original.newBuilder().url(url)
                com.example.data.security.AppSecurityUtil.attachSecureWorkerHeaders(
                    builder = rb,
                    url = url,
                    method = original.method,
                    context = appContext
                )
                return rb.build()
            }

            val failoverHost = if (isHomeNode) {
                com.example.data.security.AppSecurityUtil.getFailoverHomeWorkerHost(primaryUrl.host)
            } else null

            try {
                val resp = chain.proceed(buildSigned(primaryUrl))
                if (failoverHost != null && (resp.code == 429 || resp.code >= 500)) {
                    resp.close()
                    val backupUrl = primaryUrl.newBuilder().host(failoverHost).build()
                    return@addInterceptor chain.proceed(buildSigned(backupUrl))
                }
                resp
            } catch (e: java.io.IOException) {
                if (failoverHost != null) {
                    val backupUrl = primaryUrl.newBuilder().host(failoverHost).build()
                    chain.proceed(buildSigned(backupUrl))
                } else {
                    throw e
                }
            }
        }
        .build()

    private val backendRetrofit = Retrofit.Builder()
        .baseUrl(CloudflareConfigManager.WORKER_TMDB_BASE_URL)
        .client(backendOkHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val tmdbService: TmdbService = backendRetrofit.create(TmdbService::class.java)

    // Local Database Access
    val watchlist: Flow<List<AnimeEntity>> = animeDao.getWatchlist()
    val continueWatchingList: Flow<List<ContinueWatchingEntity>> = animeDao.getContinueWatchingList()

    suspend fun saveContinueWatching(item: ContinueWatchingEntity) = withContext(Dispatchers.IO) {
        animeDao.saveContinueWatching(item)
        com.example.data.FirestoreUserDataSyncManager.onSaveContinueWatching(item)
    }

    suspend fun getContinueWatchingById(animeId: Int): ContinueWatchingEntity? = withContext(Dispatchers.IO) {
        animeDao.getContinueWatchingById(animeId)
    }

    suspend fun deleteContinueWatchingById(animeId: Int) = withContext(Dispatchers.IO) {
        animeDao.deleteContinueWatchingById(animeId)
        com.example.data.FirestoreUserDataSyncManager.onDeleteContinueWatching(animeId)
    }

    suspend fun clearContinueWatching() = withContext(Dispatchers.IO) {
        animeDao.clearContinueWatching()
        com.example.data.FirestoreUserDataSyncManager.onClearContinueWatching()
    }

    suspend fun getAnimeFromDatabase(id: Int): AnimeEntity? = withContext(Dispatchers.IO) {
        animeDao.getAnimeById(id)
    }

    suspend fun saveToWatchlist(anime: AnimeEntity) = withContext(Dispatchers.IO) {
        animeDao.addToWatchlist(anime)
        com.example.data.FirestoreUserDataSyncManager.onSaveWatchlist(anime)
    }

    suspend fun removeFromWatchlist(anime: AnimeEntity) = withContext(Dispatchers.IO) {
        animeDao.removeFromWatchlist(anime)
        com.example.data.FirestoreUserDataSyncManager.onDeleteWatchlist(anime.id)
    }

    suspend fun updateWatchlistProgress(id: Int, progress: Int) = withContext(Dispatchers.IO) {
        animeDao.updateProgress(id, progress)
        val updated = animeDao.getAnimeById(id)
        if (updated != null) {
            com.example.data.FirestoreUserDataSyncManager.onSaveWatchlist(updated)
        }
    }

    suspend fun updateWatchlistStatus(id: Int, status: String) = withContext(Dispatchers.IO) {
        animeDao.updateStatus(id, status)
        val updated = animeDao.getAnimeById(id)
        if (updated != null) {
            com.example.data.FirestoreUserDataSyncManager.onSaveWatchlist(updated)
        }
    }

    suspend fun deleteFromWatchlistById(id: Int) = withContext(Dispatchers.IO) {
        animeDao.deleteById(id)
        com.example.data.FirestoreUserDataSyncManager.onDeleteWatchlist(id)
    }

    suspend fun clearWatchlist() = withContext(Dispatchers.IO) {
        animeDao.clearWatchlist()
        com.example.data.FirestoreUserDataSyncManager.onClearWatchlist()
    }

    private val animeListType = com.squareup.moshi.Types.newParameterizedType(List::class.java, Anime::class.java)
    private val animeListAdapter = moshi.adapter<List<Anime>>(animeListType)
    private val animeAdapter = moshi.adapter(Anime::class.java)
    private val episodeListType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.api.TmdbEpisode::class.java)
    private val episodeListAdapter = moshi.adapter<List<com.example.data.api.TmdbEpisode>>(episodeListType)

    private val tmdbGenresMap = mapOf(
        28 to "Action",
        12 to "Adventure",
        16 to "Animation",
        35 to "Comedy",
        80 to "Crime",
        99 to "Documentary",
        18 to "Drama",
        10751 to "Family",
        14 to "Fantasy",
        36 to "History",
        27 to "Horror",
        10402 to "Music",
        9648 to "Mystery",
        10749 to "Romance",
        878 to "Sci-Fi",
        10770 to "TV Movie",
        53 to "Thriller",
        10752 to "War",
        37 to "Western",
        10759 to "Action & Adventure",
        10762 to "Kids",
        10763 to "News",
        10764 to "Reality",
        10765 to "Fantasy & Sci-Fi",
        10766 to "Soap",
        10767 to "Talk",
        10768 to "War & Politics"
    )

    private fun mapTmdbItemToAnime(item: com.example.data.api.TmdbItem): Anime {
        val isMovie = item.media_type == "movie" || (item.title != null && item.name == null)
        val tmdbId = item.id
        val internalId = if (isMovie) tmdbId + 10_000_000 else tmdbId
        
        val titleText = item.title ?: item.name ?: item.original_title ?: item.original_name ?: "Unknown Title"
        val cleanTitle = com.example.data.model.AnimeTitle(
            english = item.title ?: item.name ?: titleText,
            romaji = item.original_title ?: item.original_name ?: titleText,
            native = item.original_name ?: item.original_title ?: titleText
        )
        
        val posterPath = item.poster_path?.let { "https://image.tmdb.org/t/p/w342$it" } ?: ""
        val backdropPath = item.backdrop_path?.let { "https://image.tmdb.org/t/p/w780$it" } ?: posterPath
        
        val releaseDateText = item.release_date ?: item.first_air_date
        val year = try {
            releaseDateText?.split("-")?.firstOrNull()?.toInt()
        } catch (e: Exception) {
            null
        }
        
        val score = item.vote_average?.let { (it * 10).toInt() } ?: 0
        val genreList = item.genre_ids?.mapNotNull { tmdbGenresMap[it] } ?: emptyList()
        
        return Anime(
            id = internalId,
            title = cleanTitle,
            coverImage = com.example.data.model.CoverImage(large = posterPath, extraLarge = posterPath),
            bannerImage = backdropPath,
            description = item.overview,
            seasonYear = year,
            episodes = if (isMovie) 1 else null,
            duration = null,
            averageScore = score,
            genres = genreList,
            status = if (isMovie) "movie" else "tv",
            tmdbId = tmdbId,
            originalLanguage = item.original_language,
            releaseDate = releaseDateText,
            originCountry = item.origin_country,
            isAdultContent = item.adult,
            tmdbRating = item.vote_average?.takeIf { it > 0.0 }
        )
    }

    private fun mapTmdbMovieDetailsToAnime(movie: com.example.data.api.TmdbMovieDetails): Anime {
        val internalId = movie.id + 10_000_000
        val cleanTitle = com.example.data.model.AnimeTitle(
            english = movie.title,
            romaji = movie.title,
            native = movie.title
        )
        val posterPath = movie.poster_path?.let { "https://image.tmdb.org/t/p/w342$it" } ?: ""
        val backdropPath = movie.backdrop_path?.let { "https://image.tmdb.org/t/p/w780$it" } ?: posterPath
        
        val year = try {
            movie.release_date?.split("-")?.firstOrNull()?.toInt()
        } catch (e: Exception) {
            null
        }
        
        val score = movie.vote_average?.let { (it * 10).toInt() } ?: 0
        val genreList = movie.genres?.map { it.name } ?: emptyList()

        val movieTrailers = movie.videos?.results
            ?.filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
            ?.sortedBy { v ->
                when (v.type?.lowercase()) {
                    "trailer" -> 0
                    "teaser" -> 1
                    else -> 2
                }
            }
            ?.map { v ->
                val vYear = v.published_at?.split("-")?.firstOrNull() ?: year?.toString() ?: ""
                com.example.data.model.TrailerItem(
                    id = v.id,
                    key = v.key,
                    name = v.name,
                    site = v.site ?: "YouTube",
                    type = v.type ?: "Trailer",
                    year = vYear
                )
            }
        val movieCompanies = movie.production_companies?.mapNotNull { comp ->
            comp.name?.takeIf { it.isNotBlank() }?.let { name ->
                com.example.data.model.NetworkCompany(
                    id = comp.id,
                    name = name,
                    logoPath = comp.logo_path
                )
            }
        }
        val movieNetworks = movieCompanies?.map { it.name } ?: movie.production_companies?.mapNotNull { it.name }
        val movieCert = if (genreList.any { it.contains("Animation", ignoreCase = true) }) "PG-13" else "TV-MA"
        
        val movieLogo = movie.images?.logos?.let { list ->
            list.firstOrNull { it.iso_639_1 == "en" }?.file_path
                ?: list.firstOrNull { it.iso_639_1 == null }?.file_path
                ?: list.firstOrNull()?.file_path
        }?.let { "https://image.tmdb.org/t/p/w500$it" }

        val resolvedImdbId = (movie.imdb_id ?: movie.external_ids?.imdb_id)?.takeIf { it.isNotBlank() }

        return Anime(
            id = internalId,
            title = cleanTitle,
            coverImage = com.example.data.model.CoverImage(large = posterPath, extraLarge = posterPath),
            bannerImage = backdropPath,
            description = movie.overview,
            seasonYear = year,
            episodes = 1,
            duration = movie.runtime,
            averageScore = score,
            genres = genreList,
            status = "movie",
            tmdbId = movie.id,
            originalLanguage = movie.original_language,
            releaseDate = movie.release_date,
            originCountry = movie.origin_country,
            cast = movie.credits?.cast,
            crew = movie.credits?.crew,
            trailers = movieTrailers,
            networks = movieNetworks,
            networkCompanies = movieCompanies,
            certification = movieCert,
            statusRaw = "Released",
            logoUrl = movieLogo,
            imdbId = resolvedImdbId,
            tmdbRating = movie.vote_average?.takeIf { it > 0.0 }
        )
    }

    private fun mapTmdbTvDetailsToAnime(tv: com.example.data.api.TmdbTvDetails): Anime {
        val internalId = tv.id
        val cleanTitle = com.example.data.model.AnimeTitle(
            english = tv.name,
            romaji = tv.name,
            native = tv.name
        )
        val posterPath = tv.poster_path?.let { "https://image.tmdb.org/t/p/w342$it" } ?: ""
        val backdropPath = tv.backdrop_path?.let { "https://image.tmdb.org/t/p/w780$it" } ?: posterPath
        
        val year = try {
            tv.first_air_date?.split("-")?.firstOrNull()?.toInt()
        } catch (e: Exception) {
            null
        }
        
        val score = tv.vote_average?.let { (it * 10).toInt() } ?: 0
        val genreList = tv.genres?.map { it.name } ?: emptyList()
        val totalEps = tv.seasons?.sumOf { it.episode_count } ?: 0

        val tvTrailers = tv.videos?.results
            ?.filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
            ?.sortedBy { v ->
                when (v.type?.lowercase()) {
                    "trailer" -> 0
                    "teaser" -> 1
                    else -> 2
                }
            }
            ?.map { v ->
                val vYear = v.published_at?.split("-")?.firstOrNull() ?: year?.toString() ?: ""
                com.example.data.model.TrailerItem(
                    id = v.id,
                    key = v.key,
                    name = v.name,
                    site = v.site ?: "YouTube",
                    type = v.type ?: "Trailer",
                    year = vYear
                )
            }
        val tvCompanies = (tv.networks?.mapNotNull { net ->
            net.name?.takeIf { it.isNotBlank() }?.let { name ->
                com.example.data.model.NetworkCompany(
                    id = net.id,
                    name = name,
                    logoPath = net.logo_path
                )
            }
        }?.takeIf { it.isNotEmpty() }) ?: tv.production_companies?.mapNotNull { comp ->
            comp.name?.takeIf { it.isNotBlank() }?.let { name ->
                com.example.data.model.NetworkCompany(
                    id = comp.id,
                    name = name,
                    logoPath = comp.logo_path
                )
            }
        }
        val tvNetworks = tvCompanies?.map { it.name } ?: (tv.networks?.mapNotNull { it.name }?.takeIf { it.isNotEmpty() } ?: tv.production_companies?.mapNotNull { it.name })
        val tvCert = if (genreList.any { it.contains("Kids", ignoreCase = true) || it.contains("Family", ignoreCase = true) }) "TV-PG" else "TV-MA"
        val statusVal = tv.status?.takeIf { it.isNotBlank() } ?: "Returning Series"
        
        val tvLogo = tv.images?.logos?.let { list ->
            list.firstOrNull { it.iso_639_1 == "en" }?.file_path
                ?: list.firstOrNull { it.iso_639_1 == null }?.file_path
                ?: list.firstOrNull()?.file_path
        }?.let { "https://image.tmdb.org/t/p/w500$it" }

        val tvCreators = tv.created_by?.map {
            com.example.data.api.TmdbCrew(
                id = it.id,
                name = it.name,
                job = "Director",
                profile_path = it.profile_path
            )
        } ?: emptyList()
        val allCrew = tvCreators + (tv.credits?.crew ?: emptyList())
        val tvDuration = tv.episode_run_time?.firstOrNull()

        val resolvedTvImdbId = tv.external_ids?.imdb_id?.takeIf { it.isNotBlank() }

        return Anime(
            id = internalId,
            title = cleanTitle,
            coverImage = com.example.data.model.CoverImage(large = posterPath, extraLarge = posterPath),
            bannerImage = backdropPath,
            description = tv.overview,
            seasonYear = year,
            episodes = totalEps,
            duration = tvDuration,
            averageScore = score,
            genres = genreList,
            status = "tv",
            seasons = tv.seasons,
            tmdbId = tv.id,
            originalLanguage = tv.original_language,
            releaseDate = tv.first_air_date,
            originCountry = tv.origin_country,
            cast = tv.credits?.cast,
            crew = allCrew,
            trailers = tvTrailers,
            networks = tvNetworks,
            networkCompanies = tvCompanies,
            certification = tvCert,
            statusRaw = statusVal,
            logoUrl = tvLogo,
            imdbId = resolvedTvImdbId,
            tmdbRating = tv.vote_average?.takeIf { it > 0.0 }
        )
    }

    suspend fun getTrendingAnime(page: Int = 1, perPage: Int = 15): List<Anime> = withContext(Dispatchers.IO) {
        getTmdbAnimeSlide(page).ifEmpty { getPopularTvShows(page) }
    }

    suspend fun getPopularAnime(page: Int = 1, perPage: Int = 15): List<Anime> = withContext(Dispatchers.IO) {
        getTmdbAnimeSlide(page).ifEmpty { getPopularMovies(page) }
    }

    /**
     * Fetches any relative TMDB v3 endpoint (e.g. "discover/movie?with_origin_country=IN")
     * via the dual-node Cloudflare Worker TMDB proxy and maps results to [Anime].
     */
    suspend fun fetchTmdbEndpoint(
        relativeUrl: String,
        forceMediaType: String? = null
    ): List<Anime> = withContext(Dispatchers.IO) {
        try {
            val clean = relativeUrl.trim().removePrefix("/3/").removePrefix("3/").removePrefix("/")
            val response = tmdbService.getDynamicEndpoint(clean)
            response.results
                .orEmpty()
                .filter { it.media_type != "person" && (!it.poster_path.isNullOrBlank() || !it.backdrop_path.isNullOrBlank()) }
                .map { item ->
                    val resolvedType = forceMediaType ?: item.media_type ?: if (item.title != null && item.name == null) "movie" else "tv"
                    mapTmdbItemToAnime(item.copy(media_type = resolvedType))
                }
        } catch (e: Exception) {
            Log.w("AnimeRepository", "TMDB endpoint failed ($relativeUrl): ${e.message}")
            emptyList()
        }
    }

    suspend fun getTrendingAllDay(page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        try {
            tmdbService.getTrendingAllDay(page = page).results
                .orEmpty()
                .filter { it.media_type != "person" && (!it.poster_path.isNullOrBlank() || !it.backdrop_path.isNullOrBlank()) }
                .map { mapTmdbItemToAnime(it) }
        } catch (e: Exception) {
            Log.w("AnimeRepository", "Error fetching TMDB trending day p$page: ${e.message}")
            emptyList()
        }
    }

    suspend fun getTrendingStarsWeek(limit: Int = 12): List<com.example.data.moviebox.MovieBoxCastMember> = withContext(Dispatchers.IO) {
        try {
            tmdbService.getTrendingPeopleWeek(page = 1).results
                .orEmpty()
                .filter {
                    it.adult != true &&
                        !it.name.isNullOrBlank() &&
                        !it.profile_path.isNullOrBlank() &&
                        (it.known_for_department.isNullOrBlank() || it.known_for_department.equals("Acting", ignoreCase = true))
                }
                .distinctBy { it.id }
                .take(limit)
                .map { person ->
                    com.example.data.moviebox.MovieBoxCastMember(
                        name = person.name!!.trim(),
                        character = "Trending",
                        avatarUrl = "https://image.tmdb.org/t/p/w342${person.profile_path}",
                        personId = person.id
                    )
                }
        } catch (e: Exception) {
            Log.w("AnimeRepository", "Error fetching TMDB trending stars: ${e.message}")
            emptyList()
        }
    }

    suspend fun getPersonDetails(personId: Int): StarDetailData? = withContext(Dispatchers.IO) {
        if (personId <= 0) return@withContext null
        try {
            val details = tmdbService.getPersonDetails(personId)
            val credits = details.combined_credits?.cast
                .orEmpty()
                .filter { item ->
                    item.adult != true &&
                        !item.poster_path.isNullOrBlank() &&
                        (item.media_type == null || item.media_type == "movie" || item.media_type == "tv")
                }
                .sortedByDescending { it.popularity ?: 0.0 }
                .distinctBy { item ->
                    val resolvedType = item.media_type ?: if (item.title != null && item.name == null) "movie" else "tv"
                    "${resolvedType}_${item.id}"
                }
                .take(60)
                .map { item ->
                    val resolvedType = item.media_type ?: if (item.title != null && item.name == null) "movie" else "tv"
                    mapTmdbItemToAnime(
                        com.example.data.api.TmdbItem(
                            id = item.id,
                            title = item.title,
                            name = item.name,
                            poster_path = item.poster_path,
                            backdrop_path = item.backdrop_path,
                            release_date = item.release_date,
                            first_air_date = item.first_air_date,
                            vote_average = item.vote_average,
                            media_type = resolvedType,
                            genre_ids = item.genre_ids,
                            adult = item.adult
                        )
                    )
                }

            StarDetailData(
                id = details.id,
                name = details.name?.trim().orEmpty(),
                profileUrl = details.profile_path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" },
                department = details.known_for_department?.takeIf { it.isNotBlank() },
                birthday = details.birthday?.takeIf { it.isNotBlank() },
                placeOfBirth = details.place_of_birth?.takeIf { it.isNotBlank() },
                biography = details.biography?.takeIf { it.isNotBlank() },
                credits = credits
            )
        } catch (e: Exception) {
            Log.w("AnimeRepository", "Error fetching TMDB person details ($personId): ${e.message}")
            null
        }
    }

    suspend fun getTrendingAllWeek(page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        try {
            tmdbService.getTrending(page = page).results
                .orEmpty()
                .filter { it.media_type != "person" && (!it.poster_path.isNullOrBlank() || !it.backdrop_path.isNullOrBlank()) }
                .map { mapTmdbItemToAnime(it) }
        } catch (e: Exception) {
            Log.w("AnimeRepository", "Error fetching TMDB trending week p$page: ${e.message}")
            emptyList()
        }
    }

    suspend fun getNowPlayingMovies(page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        try {
            tmdbService.getNowPlayingMovies(page = page).results
                .orEmpty()
                .filter { !it.poster_path.isNullOrBlank() || !it.backdrop_path.isNullOrBlank() }
                .map { mapTmdbItemToAnime(it.copy(media_type = "movie")) }
        } catch (e: Exception) {
            Log.w("AnimeRepository", "Error fetching TMDB now playing p$page: ${e.message}")
            emptyList()
        }
    }

    suspend fun getOnTheAirTv(page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        try {
            tmdbService.getOnTheAirTv(page = page).results
                .orEmpty()
                .filter { !it.poster_path.isNullOrBlank() || !it.backdrop_path.isNullOrBlank() }
                .map { mapTmdbItemToAnime(it.copy(media_type = "tv")) }
        } catch (e: Exception) {
            Log.w("AnimeRepository", "Error fetching TMDB on-the-air TV p$page: ${e.message}")
            emptyList()
        }
    }

    suspend fun getPopularMovies(page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        try {
            val response = tmdbService.getPopularMovies(page = page)
            response.results?.map { 
                mapTmdbItemToAnime(it.copy(media_type = "movie")) 
            } ?: emptyList()
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching popular movies from backend", e)
            emptyList()
        }
    }

    suspend fun getRankedMoviesByGenre(genreKeyword: String, page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        try {
            val tmdbGenreId = when {
                genreKeyword.contains("action", true) -> "28"
                genreKeyword.contains("adventure", true) -> "12,28"
                genreKeyword.contains("scifi", true) || genreKeyword.contains("sci-fi", true) -> "878"
                genreKeyword.contains("fantasy", true) -> "14,878"
                genreKeyword.contains("comedy", true) -> "35"
                genreKeyword.contains("family", true) -> "10751,35"
                genreKeyword.contains("drama", true) -> "18"
                genreKeyword.contains("romance", true) -> "10749,18"
                genreKeyword.contains("mystery", true) -> "9648,53"
                genreKeyword.contains("thriller", true) -> "53,9648"
                genreKeyword.contains("supernatural", true) || genreKeyword.contains("magic", true) || genreKeyword.contains("horror", true) -> "27,14"
                else -> "28"
            }
            val response = tmdbService.discoverMovies(page = page, withGenres = tmdbGenreId, sortBy = "popularity.desc")
            response.results?.map { 
                mapTmdbItemToAnime(it.copy(media_type = "movie")) 
            } ?: emptyList()
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching ranked movies for genre $genreKeyword", e)
            emptyList()
        }
    }

    suspend fun getPopularTvShows(page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        try {
            val response = tmdbService.getPopularTv(page = page)
            response.results?.map { 
                mapTmdbItemToAnime(it.copy(media_type = "tv")) 
            } ?: emptyList()
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching popular tv shows from backend", e)
            emptyList()
        }
    }

    suspend fun getTmdbAnimeSlide(page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        try {
            val tvResponse = tmdbService.discoverTv(
                page = page,
                withGenres = "16",
                withOriginalLanguage = "ja",
                sortBy = "popularity.desc"
            )
            val tvList = tvResponse.results?.map { mapTmdbItemToAnime(it.copy(media_type = "tv")) } ?: emptyList()

            val movieResponse = tmdbService.discoverMovies(
                page = page,
                withGenres = "16",
                withOriginalLanguage = "ja",
                sortBy = "popularity.desc"
            )
            val movieList = movieResponse.results?.map { mapTmdbItemToAnime(it.copy(media_type = "movie")) } ?: emptyList()

            val combined = mutableListOf<Anime>()
            val maxLen = maxOf(tvList.size, movieList.size)
            for (i in 0 until maxLen) {
                if (i < tvList.size) combined.add(tvList[i])
                if (i < movieList.size) combined.add(movieList[i])
            }
            if (combined.isNotEmpty()) combined else tvList
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching TMDB anime slide", e)
            emptyList()
        }
    }

    suspend fun searchTmdbAnime(query: String): List<Anime> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val cleanQuery = query
                .replace(Regex("\\(.*\\)"), "")
                .replace(Regex("\\[.*\\]"), "")
                .replace("Hindi Dubbed", "", ignoreCase = true)
                .replace("Hindi Dub", "", ignoreCase = true)
                .replace("Season 1", "", ignoreCase = true)
                .replace("Season 2", "", ignoreCase = true)
                .replace("Season 3", "", ignoreCase = true)
                .trim()
            val response = tmdbService.searchMulti(query = cleanQuery, page = 1)
            response.results?.map { mapTmdbItemToAnime(it) } ?: emptyList()
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error searching TMDB anime for $query", e)
            emptyList()
        }
    }

    suspend fun getWebseriesByGenre(genre: String, page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        val tvGenreId = when (genre.lowercase().trim()) {
            "action" -> "10759" // Action & Adventure for TV
            "drama" -> "18"
            "comedy" -> "35"
            "fantasy" -> "10765" // Sci-Fi & Fantasy
            "sci-fi", "sci fi", "scifi" -> "10765"
            "romance" -> "18" // Romance web series under Drama
            "supernatural" -> "10765,9648"
            "thriller" -> "9648,80" // Mystery & Crime
            "sports", "sport" -> null
            "animation" -> "16"
            "crime" -> "80"
            "mystery" -> "9648"
            else -> null
        }

        try {
            val response = tmdbService.discoverTv(
                page = page,
                withGenres = tvGenreId,
                withoutGenres = if (genre.equals("Animation", ignoreCase = true)) null else "16", // Strictly exclude anime/animation for genuine Web Series
                sortBy = "popularity.desc"
            )
            response.results?.map {
                mapTmdbItemToAnime(it.copy(media_type = "tv"))
            } ?: emptyList()
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error discovering webseries for genre $genre", e)
            emptyList()
        }
    }

    suspend fun getAnimeByCategory(category: String, page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        val matchedCurated = CloudflareConfigManager.currentCuratedCollections.firstOrNull {
            it.title.equals(category, ignoreCase = true) || it.id.equals(category, ignoreCase = true)
        }
        if (matchedCurated != null) {
            val (_, curatedItems) = getCuratedCollection(matchedCurated.id)
            if (curatedItems.isNotEmpty()) {
                return@withContext curatedItems
            }
        }

        getHomeCategory(category, page)
    }

    suspend fun getDynamicHomeSection(section: DynamicHomeSection, page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        val endpoint = section.endpoint?.trim()
        if (!endpoint.isNullOrBlank()) {
            try {
                val cleanUrl = when {
                    endpoint.startsWith("http://") || endpoint.startsWith("https://") -> endpoint
                    else -> endpoint
                        .removePrefix("/api/tmdb/")
                        .removePrefix("api/tmdb/")
                        .removePrefix("/3/")
                        .removePrefix("3/")
                        .removePrefix("/")
                }
                
                val separator = if (cleanUrl.contains("?")) "&" else "?"
                val pageUrl = if (!cleanUrl.contains("page=")) "${cleanUrl}${separator}page=$page" else cleanUrl
                
                val response = tmdbService.getDynamicEndpoint(pageUrl)
                val items = response.results ?: emptyList()
                if (items.isNotEmpty()) {
                    return@withContext items.map { mapTmdbItemToAnime(it) }
                }
            } catch (e: Exception) {
                Log.w("AnimeRepository", "Error fetching dynamic endpoint: $endpoint for ${section.title}", e)
            }
        }
        getHomeCategory(section.title, page)
    }

    suspend fun getHomeCategory(category: String, page: Int = 1): List<Anime> = withContext(Dispatchers.IO) {
        val matchedCurated = CloudflareConfigManager.currentCuratedCollections.firstOrNull {
            it.title.equals(category, ignoreCase = true) || it.id.equals(category, ignoreCase = true)
        }
        if (matchedCurated != null) {
            val (_, curatedItems) = getCuratedCollection(matchedCurated.id)
            if (curatedItems.isNotEmpty()) {
                return@withContext curatedItems
            }
        }

        // Resolve 100% dynamically from Home Worker sections
        val matchedSection = CloudflareConfigManager.currentHomeSections.firstOrNull {
            it.enabled && (
                it.title.equals(category, ignoreCase = true) ||
                it.id.equals(category, ignoreCase = true) ||
                it.displayTabName.equals(category, ignoreCase = true)
            )
        }
        if (matchedSection != null && !matchedSection.endpoint.isNullOrBlank()) {
            try {
                val rawEndpoint = matchedSection.endpoint.trim()
                val cleanUrl = when {
                    rawEndpoint.startsWith("http://") || rawEndpoint.startsWith("https://") -> rawEndpoint
                    else -> rawEndpoint
                        .removePrefix("/api/tmdb/")
                        .removePrefix("api/tmdb/")
                        .removePrefix("/3/")
                        .removePrefix("3/")
                        .removePrefix("/")
                }
                
                val separator = if (cleanUrl.contains("?")) "&" else "?"
                val pageUrl = if (!cleanUrl.contains("page=")) "${cleanUrl}${separator}page=$page" else cleanUrl
                
                val response = tmdbService.getDynamicEndpoint(pageUrl)
                val items = response.results ?: emptyList()
                if (items.isNotEmpty()) {
                    return@withContext items.map { mapTmdbItemToAnime(it) }
                }
            } catch (e: Exception) {
                Log.w("AnimeRepository", "Error fetching dynamic endpoint for $category", e)
            }
        }

        try {
            val resultsList = mutableListOf<com.example.data.api.TmdbItem>()
            // OTT Watch Provider lookup (if category is an OTT provider ID/name)
            val providerId = when (category.trim()) {
                "Netflix" -> "8"
                "Prime Video" -> "119"
                "Crunchyroll" -> "283"
                "Jio Hotstar", "Disney+ Hotstar", "Hotstar" -> "2336|122"
                "Sony LIV", "SonyLiv" -> "237"
                "MX Player" -> "515|1898"
                "Zee 5", "Zee5", "ZEE5" -> "232"
                else -> null
            }

            if (providerId != null) {
                val moviesDeferred = async { tmdbService.discoverMovies(page = page, withWatchProviders = providerId, watchRegion = "IN", sortBy = "popularity.desc") }
                val tvDeferred = async { tmdbService.discoverTv(page = page, withWatchProviders = providerId, watchRegion = "IN", sortBy = "popularity.desc") }
                val movies = moviesDeferred.await().results?.map { it.copy(media_type = "movie") } ?: emptyList()
                val tv = tvDeferred.await().results?.map { it.copy(media_type = "tv") } ?: emptyList()
                resultsList.addAll((movies + tv).distinctBy { it.id })
            } else {
                val response = tmdbService.getTrending(page = page)
                response.results?.let { items -> resultsList.addAll(items) }
            }

            resultsList.map { mapTmdbItemToAnime(it) }
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching category list for $category", e)
            emptyList()
        }
    }

    suspend fun searchAnime(searchQueryText: String?, genre: String? = null, contentType: String = "All"): List<Anime> = withContext(Dispatchers.IO) {
        val query = searchQueryText?.trim() ?: ""
        if (query.isEmpty() && genre.isNullOrEmpty()) {
            return@withContext emptyList()
        }

        // If browsing by genre without text query, fetch Web Series (excluding animation)
        if (query.isEmpty() && !genre.isNullOrEmpty() && !contentType.equals("Anime", ignoreCase = true)) {
            val webseries = getWebseriesByGenre(genre)
            if (webseries.isNotEmpty()) {
                return@withContext webseries
            }
        }

        try {
            val results = mutableListOf<Anime>()

            // 1. Search Anime if anime is requested
            if (contentType.equals("Anime", ignoreCase = true)) {
                try {
                    val animeRes = searchTmdbAnime(query)
                    results.addAll(animeRes)
                } catch (e: Exception) {
                    Log.w("AnimeRepository", "Anime search failed: ${e.message}")
                }
            }

            // 2. Search Backend Multi-Search for Movies & TV Shows
            if (query.isNotEmpty() && (contentType == "All" || contentType.equals("Movies", ignoreCase = true) || contentType.equals("Movie", ignoreCase = true) || contentType.equals("TV", ignoreCase = true) || contentType.equals("TV Shows", ignoreCase = true) || contentType.equals("Web Series", ignoreCase = true) || contentType.equals("Series", ignoreCase = true))) {
                try {
                    val backendRes = tmdbService.searchMulti(query = query, page = 1)
                    val wantMoviesOnly = contentType.equals("Movies", ignoreCase = true) || contentType.equals("Movie", ignoreCase = true)
                    val wantSeriesOnly = contentType.equals("TV", ignoreCase = true) || contentType.equals("TV Shows", ignoreCase = true) || contentType.equals("Web Series", ignoreCase = true) || contentType.equals("Series", ignoreCase = true)
                    backendRes.results?.let { items ->
                        val mapped = items
                            .filter { it.media_type != "person" }
                            .filter {
                                when {
                                    wantMoviesOnly -> it.media_type == "movie" || (it.title != null && it.name == null)
                                    wantSeriesOnly -> it.media_type == "tv" || (it.name != null && it.title == null)
                                    else -> true
                                }
                            }
                            .map { mapTmdbItemToAnime(it) }
                        results.addAll(mapped)
                    }
                } catch (e: Exception) {
                    Log.w("AnimeRepository", "Backend multi search failed: ${e.message}")
                }
            }

            results.distinctBy { it.id }
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error performing search", e)
            emptyList()
        }
    }

    suspend fun getAnimeDetails(id: Int): Anime? = withContext(Dispatchers.IO) {
        try {
            val baseAnime = if (id >= 10_000_000) {
                val realMovieId = id - 10_000_000
                try {
                    val movieDetails = tmdbService.getMovieDetails(realMovieId)
                    mapTmdbMovieDetailsToAnime(movieDetails)
                } catch (eMovie: Exception) {
                    try {
                        val tvDetails = tmdbService.getTvDetails(realMovieId)
                        mapTmdbTvDetailsToAnime(tvDetails)
                    } catch (eTv: Exception) {
                        null
                    }
                }
            } else {
                // Try TMDB TV details first, then TMDB movie details, with TMDB fallback
                try {
                    val tvDetails = tmdbService.getTvDetails(id)
                    mapTmdbTvDetailsToAnime(tvDetails)
                } catch (eTv: Exception) {
                    try {
                        val movieDetails = tmdbService.getMovieDetails(id)
                        mapTmdbMovieDetailsToAnime(movieDetails)
                    } catch (eMovie: Exception) {
                        fetchTmdbDetailsFallback(id)
                    }
                }
            }
            baseAnime?.let { enrichWithRealRatings(it) }
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error loading details for id $id", e)
            null
        }
    }

    private val externalRatingsHttpClient = OkHttpClient.Builder()
        .dns(com.example.data.api.ResilientDns)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    /**
     * Fetches 100% real external ratings (IMDb via official Cinemeta API using TMDB's external_ids.imdb_id,
     * and MyAnimeList via official Jikan v4 API when the title is Animation/Anime).
     * Never uses static or mock values.
     */
    private suspend fun enrichWithRealRatings(anime: Anime): Anime = coroutineScope {
        val imdbDeferred = async(Dispatchers.IO) {
            fetchRealImdbRating(anime.imdbId, anime.displayTitle, anime.isMovie)
        }
        val isAnimationOrAnime = anime.genres?.any {
            it.contains("Animation", ignoreCase = true) || it.contains("Anime", ignoreCase = true)
        } == true || anime.originalLanguage?.equals("ja", ignoreCase = true) == true
        val malDeferred = async(Dispatchers.IO) {
            if (isAnimationOrAnime) fetchRealMalRating(anime.displayTitle) else null
        }
        val realImdb = imdbDeferred.await()
        val realMal = malDeferred.await()
        anime.copy(
            imdbRating = realImdb ?: anime.imdbRating,
            tmdbRating = anime.tmdbRating ?: anime.averageScore?.takeIf { it > 0 }?.let { it / 10.0 },
            malRating = realMal ?: anime.malRating
        )
    }

    private fun resolveImdbIdByTitle(title: String): String? {
        val clean = title.trim().takeIf { it.isNotBlank() } ?: return null
        val encoded = java.net.URLEncoder.encode(clean, "UTF-8")
        val url = "https://v3.sg.media-imdb.com/suggestion/x/$encoded.json"
        return try {
            val request = okhttp3.Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            externalRatingsHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                Regex("\"id\"\\s*:\\s*\"(tt\\d+)\"").find(body)?.groupValues?.getOrNull(1)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun fetchRealImdbRating(imdbId: String?, title: String, isMovie: Boolean): Double? {
        val cleanId = imdbId?.trim()?.takeIf { it.startsWith("tt") }
            ?: resolveImdbIdByTitle(title)
            ?: return null
        val typeSegment = if (isMovie) "movie" else "series"
        val url = "https://v3-cinemeta.strem.io/meta/$typeSegment/$cleanId.json"
        return try {
            val request = okhttp3.Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            externalRatingsHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val match = Regex("\"imdbRating\"\\s*:\\s*\"?([0-9]+(?:\\.[0-9]+)?)\"?").find(body)
                match?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.takeIf { it > 0.0 }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun fetchRealMalRating(title: String): Double? {
        val cleanTitle = title.trim().takeIf { it.isNotBlank() } ?: return null
        val encoded = java.net.URLEncoder.encode(cleanTitle, "UTF-8")
        val url = "https://api.jikan.moe/v4/anime?q=$encoded&limit=1"
        return try {
            val request = okhttp3.Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            externalRatingsHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val match = Regex("\"score\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)").find(body)
                match?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.takeIf { it > 0.0 }
            }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun fetchTmdbDetailsFallback(id: Int): Anime? {
        return try {
            val tvDetails = tmdbService.getTvDetails(id)
            mapTmdbTvDetailsToAnime(tvDetails)
        } catch (e1: Exception) {
            try {
                val movieDetails = tmdbService.getMovieDetails(id)
                mapTmdbMovieDetailsToAnime(movieDetails)
            } catch (e2: Exception) {
                null
            }
        }
    }

    suspend fun getTmdbSimilar(id: Int, isMovie: Boolean, title: String? = null): List<Anime> = withContext(Dispatchers.IO) {
        try {
            val tmdbId = if (id >= 10_000_000) id - 10_000_000 else id
            var results: List<com.example.data.api.TmdbItem>? = null

            if (isMovie) {
                try {
                    val rec = tmdbService.getMovieRecommendations(tmdbId).results
                    if (!rec.isNullOrEmpty()) results = rec
                } catch (e: Exception) { }

                if (results.isNullOrEmpty()) {
                    try {
                        val sim = tmdbService.getMovieSimilar(tmdbId).results
                        if (!sim.isNullOrEmpty()) results = sim
                    } catch (e: Exception) { }
                }
            } else {
                try {
                    val rec = tmdbService.getTvRecommendations(tmdbId).results
                    if (!rec.isNullOrEmpty()) results = rec
                } catch (e: Exception) { }

                if (results.isNullOrEmpty()) {
                    try {
                        val sim = tmdbService.getTvSimilar(tmdbId).results
                        if (!sim.isNullOrEmpty()) results = sim
                    } catch (e: Exception) { }
                }
            }

            // Fallback: If no results found by direct ID (e.g. ID was from worker or AniList), search TMDB with title
            if (results.isNullOrEmpty() && !title.isNullOrBlank()) {
                try {
                    val searchRes = tmdbService.searchMulti(title).results
                    val match = searchRes?.firstOrNull { it.poster_path != null }
                    if (match != null) {
                        val isFoundMovie = match.media_type == "movie"
                        val recs = if (isFoundMovie) {
                            try { tmdbService.getMovieRecommendations(match.id).results } catch (e: Exception) { null }
                                ?: try { tmdbService.getMovieSimilar(match.id).results } catch (e: Exception) { null }
                        } else {
                            try { tmdbService.getTvRecommendations(match.id).results } catch (e: Exception) { null }
                                ?: try { tmdbService.getTvSimilar(match.id).results } catch (e: Exception) { null }
                        }
                        if (!recs.isNullOrEmpty()) {
                            results = recs
                        }
                    }
                } catch (e: Exception) {
                    Log.e("AnimeRepository", "Error searching TMDB fallback for similar: $title", e)
                }
            }

            results?.filter { !it.poster_path.isNullOrBlank() }
                ?.map { mapTmdbItemToAnime(it) }
                ?.take(18)
                ?: emptyList()
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching TMDB similar for $id", e)
            emptyList()
        }
    }

    suspend fun getTmdbRecommendations(tmdbId: Int, isMovie: Boolean): List<Anime> = withContext(Dispatchers.IO) {
        if (tmdbId <= 0) return@withContext emptyList()
        try {
            val cleanId = if (tmdbId >= 10_000_000) tmdbId - 10_000_000 else tmdbId
            val raw = if (isMovie) {
                tmdbService.getMovieRecommendations(cleanId).results
            } else {
                tmdbService.getTvRecommendations(cleanId).results
            }
            raw.orEmpty()
                .filter { it.media_type != "person" && (!it.poster_path.isNullOrBlank() || !it.backdrop_path.isNullOrBlank()) }
                .map { item ->
                    val resolvedType = item.media_type ?: if (isMovie) "movie" else "tv"
                    mapTmdbItemToAnime(item.copy(media_type = resolvedType))
                }
                .distinctBy { it.id }
        } catch (e: Exception) {
            Log.w("AnimeRepository", "TMDB recommendations unavailable for ${if (isMovie) "movie" else "tv"}/$tmdbId: ${e.message}")
            emptyList()
        }
    }

    suspend fun getTmdbCollection(collectionId: Int): com.example.data.api.TmdbCollectionResponse? = withContext(Dispatchers.IO) {
        if (collectionId <= 0) return@withContext null
        try {
            val response = tmdbService.getCollection(collectionId)
            val validParts = response.parts.orEmpty().filter {
                !it.poster_path.isNullOrBlank() || !it.backdrop_path.isNullOrBlank()
            }
            if (validParts.isEmpty() && response.poster_path.isNullOrBlank() && response.backdrop_path.isNullOrBlank()) {
                null
            } else {
                response.copy(parts = validParts)
            }
        } catch (e: Exception) {
            Log.w("AnimeRepository", "TMDB collection $collectionId unavailable: ${e.message}")
            null
        }
    }

    suspend fun getAnimeByIds(ids: List<Int>): List<Anime> = withContext(Dispatchers.IO) {
        try {
            ids.mapNotNull { id -> getAnimeDetails(id) }
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error loading list of IDs", e)
            emptyList()
        }
    }

    suspend fun getSeasonEpisodes(tvId: Int, seasonNumber: Int): List<com.example.data.api.TmdbEpisode> = withContext(Dispatchers.IO) {
        try {
            val response = tmdbService.getSeasonDetails(tvId, seasonNumber)
            response.episodes ?: emptyList()
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching season $seasonNumber episodes of $tvId from backend", e)
            emptyList()
        }
    }

    suspend fun getCuratedCollection(collectionId: String): Pair<com.example.data.api.CuratedCollection?, List<Anime>> = withContext(Dispatchers.IO) {
        getCuratedCollectionPage(collectionId, pageIndex = 0, pageSize = 50)
    }

    suspend fun getCuratedCollectionPage(
        collectionId: String,
        pageIndex: Int,
        pageSize: Int = 10
    ): Pair<com.example.data.api.CuratedCollection?, List<Anime>> = withContext(Dispatchers.IO) {
        if (collectionId.startsWith("tmdb_collection_")) {
            val tmdbColId = collectionId.removePrefix("tmdb_collection_").toIntOrNull()
                ?: return@withContext Pair(null, emptyList())
            val col = getTmdbCollection(tmdbColId) ?: return@withContext Pair(null, emptyList())
            val sortedParts = col.parts.orEmpty()
                .sortedWith(compareBy<com.example.data.api.TmdbItem> { it.release_date?.ifBlank { null } ?: "9999-99-99" })
            val bannerUrl = col.backdrop_path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w780$it" }
                ?: col.poster_path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }
            val meta = com.example.data.api.CuratedCollection(
                id = collectionId,
                title = col.name?.takeIf { it.isNotBlank() } ?: "Franchise Collection",
                subtitle = "Iconic Franchise Collection",
                badge = "COLLECTION",
                banner_image = bannerUrl,
                items = sortedParts.map { part ->
                    com.example.data.api.CuratedCollectionItem(
                        tmdb_id = part.id,
                        media_type = "movie",
                        type = "movie",
                        title = part.title ?: part.original_title
                    )
                }
            )
            if (pageIndex > 0) return@withContext Pair(meta, emptyList())
            val mappedParts = sortedParts.map { mapTmdbItemToAnime(it.copy(media_type = "movie")) }
            return@withContext Pair(meta, mappedParts)
        }

        val collection = CloudflareConfigManager.getCuratedCollectionById(collectionId)
            ?: return@withContext Pair(null, emptyList())

        val totalItems = collection.items
        val startIndex = pageIndex * pageSize
        if (startIndex >= totalItems.size) {
            return@withContext Pair(collection, emptyList())
        }
        val endIndex = (startIndex + pageSize).coerceAtMost(totalItems.size)
        val slice = totalItems.subList(startIndex, endIndex)

        try {
            val resolvedSlice: List<Anime> = coroutineScope {
                val deferredList = slice.map { item ->
                    async<Anime?>(Dispatchers.IO) {
                        try {
                            val isMovie = item.media_type.equals("movie", ignoreCase = true) || item.type.equals("movie", ignoreCase = true)
                            val internalId = if (isMovie) item.tmdb_id + 10_000_000 else item.tmdb_id

                            val existingDetails = getAnimeDetails(internalId)
                            if (existingDetails != null) {
                                return@async existingDetails
                            }

                            if (isMovie) {
                                val movieDetails = tmdbService.getMovieDetails(item.tmdb_id)
                                mapTmdbMovieDetailsToAnime(movieDetails)
                            } else if (item.media_type.equals("tv", ignoreCase = true)) {
                                val tvDetails = tmdbService.getTvDetails(item.tmdb_id)
                                mapTmdbTvDetailsToAnime(tvDetails)
                            } else {
                                try {
                                    val tvDetails = tmdbService.getTvDetails(item.tmdb_id)
                                    mapTmdbTvDetailsToAnime(tvDetails)
                                } catch (e: Exception) {
                                    val movieDetails = tmdbService.getMovieDetails(item.tmdb_id)
                                    mapTmdbMovieDetailsToAnime(movieDetails)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("AnimeRepository", "Error fetching item ${item.tmdb_id} for collection ${collection.id}", e)
                            null
                        }
                    }
                }
                deferredList.mapNotNull { it.await() }
            }

            Pair(collection, resolvedSlice)
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error loading curated collection page $pageIndex for ${collection.id}", e)
            Pair(collection, emptyList())
        }
    }

    /**
     * Resolves backend-configured hero items (both TMDB titles and Promo cards) into Anime objects
     * suitable for the Home Hero Banner Carousel.
     */
    suspend fun resolveHeroItems(items: List<com.example.data.api.WorkerHeroItem>): List<Anime> = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext emptyList()
        try {
            val activeSorted = items.filter { it.is_active }
                .sortedWith(compareBy { it.order ?: Int.MAX_VALUE })

            val deferreds = activeSorted.mapIndexed { index, item ->
                async {
                    try {
                        if (item.type.equals("promo", ignoreCase = true)) {
                            val imageUrl = item.image_url?.trim()
                            if (!imageUrl.isNullOrBlank()) {
                                val promoTitle = item.title?.trim() ?: ""
                                val promoSubtitle = item.subtitle?.trim()
                                Anime(
                                    id = -(20000 + index),
                                    title = com.example.data.model.AnimeTitle(english = promoTitle, romaji = null, native = null),
                                    coverImage = com.example.data.model.CoverImage(large = imageUrl, extraLarge = imageUrl),
                                    bannerImage = imageUrl,
                                    description = promoSubtitle,
                                    seasonYear = null,
                                    episodes = null,
                                    duration = null,
                                    averageScore = null,
                                    genres = null,
                                    status = null,
                                    isPromo = true,
                                    promoClickUrl = item.click_url?.trim()
                                )
                            } else {
                                null
                            }
                        } else if (item.type.equals("tmdb", ignoreCase = true) || item.tmdb_id != null) {
                            val tmdbId = item.tmdb_id ?: return@async null
                            if (tmdbId <= 0) return@async null
                            val isMovie = item.media_type.equals("movie", ignoreCase = true)
                            val internalId = if (isMovie) tmdbId + 10_000_000 else tmdbId
                            getAnimeDetails(internalId)
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        Log.e("AnimeRepository", "Error resolving hero item: $item", e)
                        null
                    }
                }
            }
            deferreds.mapNotNull { it.await() }
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error resolving hero items", e)
            emptyList()
        }
    }
}
