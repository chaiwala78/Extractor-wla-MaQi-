package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AnimeEntity
import com.example.data.local.ContinueWatchingEntity
import com.example.data.model.Anime
import com.example.data.model.AnimeTitle
import com.example.data.model.CoverImage
import com.example.data.model.MovieGenreCard
import com.example.data.model.MovieGenreCardDefaults
import com.example.data.repository.AnimeCatalogRepository
import com.example.data.repository.AnimeRepository
import com.example.data.repository.SearchHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers

class AnimeViewModel(application: Application) : AndroidViewModel(application) {

    // 1. Home Screen Data Source: Movies, Series & TMDB Proxy
    private val homeRepository = com.example.data.repository.HomeRepository(application)
    private val repository get() = homeRepository

    // 2. Anime Screen Data Source: Dedicated GitHub / Cloudflare Anime Catalog
    private val animeCatalogRepository = AnimeCatalogRepository.getInstance(application)
    private val searchHistoryRepository = SearchHistoryRepository(application)
    private val homeContentCache = com.example.data.local.HomeContentCache.getInstance(application)
    private val genreWebseriesCache = java.util.concurrent.ConcurrentHashMap<String, List<Anime>>()

    // Local Search History reactive StateFlow (persisted in DataStore Preferences)
    val searchHistory: StateFlow<List<String>> = searchHistoryRepository.searchHistoryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            searchHistoryRepository.addSearchQuery(trimmed)
        }
    }

    fun removeSearchQuery(query: String) {
        viewModelScope.launch {
            searchHistoryRepository.removeSearchQuery(query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            searchHistoryRepository.clearHistory()
        }
    }

    // Device connection state
    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    // Watchlist Flow (Database reactive state)
    val watchlist: StateFlow<List<AnimeEntity>> = repository.watchlist
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val continueWatchingList: StateFlow<List<ContinueWatchingEntity>> = repository.continueWatchingList
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val continueWatchingHome: StateFlow<List<ContinueWatchingEntity>> = repository.continueWatchingList
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val continueWatchingAnime: StateFlow<List<ContinueWatchingEntity>> = repository.continueWatchingList
        .map { list -> list.filter { it.isAnime } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Home screen states
    private val _trendingAnime = MutableStateFlow<List<Anime>>(emptyList())
    val trendingAnime: StateFlow<List<Anime>> = _trendingAnime.asStateFlow()

    private val _popularAnime = MutableStateFlow<List<Anime>>(emptyList())
    val popularAnime: StateFlow<List<Anime>> = _popularAnime.asStateFlow()

    private val _tmdbAnimeList = MutableStateFlow<List<Anime>>(emptyList())
    val tmdbAnimeList: StateFlow<List<Anime>> = _tmdbAnimeList.asStateFlow()

    private val _popularMovies = MutableStateFlow<List<Anime>>(emptyList())
    val popularMovies: StateFlow<List<Anime>> = _popularMovies.asStateFlow()

    private val _popularTvShows = MutableStateFlow<List<Anime>>(emptyList())
    val popularTvShows: StateFlow<List<Anime>> = _popularTvShows.asStateFlow()

    private val _isLoadingHome = MutableStateFlow(true)
    val isLoadingHome: StateFlow<Boolean> = _isLoadingHome.asStateFlow()

    private val _isLoadingAnime = MutableStateFlow(true)
    val isLoadingAnime: StateFlow<Boolean> = _isLoadingAnime.asStateFlow()

    private val _isRefreshingHome = MutableStateFlow(false)
    val isRefreshingHome: StateFlow<Boolean> = _isRefreshingHome.asStateFlow()

    private val _isRefreshingAnime = MutableStateFlow(false)
    val isRefreshingAnime: StateFlow<Boolean> = _isRefreshingAnime.asStateFlow()

    private val _featuredAnime = MutableStateFlow<Anime?>(null)
    val featuredAnime: StateFlow<Anime?> = _featuredAnime.asStateFlow()

    // Search screen states
    private val _searchResults = MutableStateFlow<List<Anime>>(emptyList())
    val searchResults: StateFlow<List<Anime>> = _searchResults.asStateFlow()

    private val _isLoadingSearch = MutableStateFlow(false)
    val isLoadingSearch: StateFlow<Boolean> = _isLoadingSearch.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchSubmitted = MutableStateFlow(false)
    val isSearchSubmitted: StateFlow<Boolean> = _isSearchSubmitted.asStateFlow()

    fun setSearchSubmitted(submitted: Boolean) {
        _isSearchSubmitted.value = submitted
        if (submitted) {
            val query = _searchQuery.value.trim()
            if (query.isNotEmpty()) {
                addSearchQuery(query)
            }
        }
    }

    private val _selectedGenre = MutableStateFlow<String?>("Action")
    val selectedGenre: StateFlow<String?> = _selectedGenre.asStateFlow()

    private val _selectedContentType = MutableStateFlow("All")
    val selectedContentType: StateFlow<String> = _selectedContentType.asStateFlow()

    fun setContentType(contentType: String) {
        _selectedContentType.value = contentType
    }

    private val _trendingHome = MutableStateFlow<List<Anime>>(emptyList())
    val trendingHome: StateFlow<List<Anime>> = _trendingHome.asStateFlow()

    private val _heroItems = MutableStateFlow<List<Anime>>(emptyList())
    val heroItems: StateFlow<List<Anime>> = _heroItems.asStateFlow()

    private val _homeCategories = MutableStateFlow<Map<String, List<Anime>>>(emptyMap())
    val homeCategories: StateFlow<Map<String, List<Anime>>> = _homeCategories.asStateFlow()

    private val _homeSections = MutableStateFlow<List<com.example.data.api.DynamicHomeSection>>(
        emptyList()
    )
    val homeSections: StateFlow<List<com.example.data.api.DynamicHomeSection>> = _homeSections.asStateFlow()

    // Home upgraded interactive sections: Indian Stars, inline Tabbed Movies/Series shelves, Endless Most Trending Grid
    private val _indianStars = MutableStateFlow<List<com.example.data.moviebox.MovieBoxCastMember>>(emptyList())
    val indianStars: StateFlow<List<com.example.data.moviebox.MovieBoxCastMember>> = _indianStars.asStateFlow()

    private val _tabbedMovieShelves = MutableStateFlow<Map<String, List<Anime>>>(emptyMap())
    val tabbedMovieShelves: StateFlow<Map<String, List<Anime>>> = _tabbedMovieShelves.asStateFlow()

    private val _tabbedSeriesShelves = MutableStateFlow<Map<String, List<Anime>>>(emptyMap())
    val tabbedSeriesShelves: StateFlow<Map<String, List<Anime>>> = _tabbedSeriesShelves.asStateFlow()

    private val _mostTrendingGridItems = MutableStateFlow<List<Anime>>(emptyList())
    val mostTrendingGridItems: StateFlow<List<Anime>> = _mostTrendingGridItems.asStateFlow()

    private val _isLoadingMoreMostTrending = MutableStateFlow(false)
    val isLoadingMoreMostTrending: StateFlow<Boolean> = _isLoadingMoreMostTrending.asStateFlow()

    private val _hasMoreMostTrending = MutableStateFlow(true)
    val hasMoreMostTrending: StateFlow<Boolean> = _hasMoreMostTrending.asStateFlow()

    private val _iconicCollections = MutableStateFlow<List<com.example.data.api.CuratedCollection>>(emptyList())
    val iconicCollections: StateFlow<List<com.example.data.api.CuratedCollection>> = _iconicCollections.asStateFlow()

    private val _becauseYouWatched = MutableStateFlow<Pair<String, List<Anime>>?>(null)
    val becauseYouWatched: StateFlow<Pair<String, List<Anime>>?> = _becauseYouWatched.asStateFlow()

    private val becauseYouWatchedCache = java.util.concurrent.ConcurrentHashMap<String, List<Anime>>()
    private var lastBecauseYouWatchedKey: String? = null
    private var becauseYouWatchedJob: kotlinx.coroutines.Job? = null
    private var iconicCollectionsJob: kotlinx.coroutines.Job? = null

    private var mostTrendingPage = 0
    private var indianStarsJob: kotlinx.coroutines.Job? = null

    // Star Detail screen states
    private val _selectedStarDetail = MutableStateFlow<com.example.data.repository.StarDetailData?>(null)
    val selectedStarDetail: StateFlow<com.example.data.repository.StarDetailData?> = _selectedStarDetail.asStateFlow()

    private val _isLoadingStarDetail = MutableStateFlow(false)
    val isLoadingStarDetail: StateFlow<Boolean> = _isLoadingStarDetail.asStateFlow()

    private val _starDetailError = MutableStateFlow<String?>(null)
    val starDetailError: StateFlow<String?> = _starDetailError.asStateFlow()

    private var starDetailJob: kotlinx.coroutines.Job? = null

    fun loadStarDetail(personId: Int) {
        if (personId <= 0) {
            _selectedStarDetail.value = null
            _isLoadingStarDetail.value = false
            _starDetailError.value = "Invalid star ID."
            return
        }
        if (_selectedStarDetail.value?.id == personId && !_isLoadingStarDetail.value && _starDetailError.value == null) {
            return
        }
        starDetailJob?.cancel()
        starDetailJob = viewModelScope.launch {
            _selectedStarDetail.value = null
            _isLoadingStarDetail.value = true
            _starDetailError.value = null
            try {
                val result = repository.getPersonDetails(personId)
                if (result != null) {
                    _selectedStarDetail.value = result
                } else {
                    _starDetailError.value = "Couldn't load details for this star. Please try again."
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.w("AnimeViewModel", "Error loading star detail ($personId): ${e.message}")
                _starDetailError.value = "Couldn't load details for this star. Please try again."
            } finally {
                _isLoadingStarDetail.value = false
            }
        }
    }

    // Details screen states
    private val _selectedAnimeDetails = MutableStateFlow<Anime?>(null)
    val selectedAnimeDetails: StateFlow<Anime?> = _selectedAnimeDetails.asStateFlow()

    private val _isLoadingDetails = MutableStateFlow(false)
    val isLoadingDetails: StateFlow<Boolean> = _isLoadingDetails.asStateFlow()

    private val _localWatchlistItem = MutableStateFlow<AnimeEntity?>(null)
    val localWatchlistItem: StateFlow<AnimeEntity?> = _localWatchlistItem.asStateFlow()

    private val _seasonEpisodes = MutableStateFlow<List<com.example.data.api.TmdbEpisode>>(emptyList())
    val seasonEpisodes: StateFlow<List<com.example.data.api.TmdbEpisode>> = _seasonEpisodes.asStateFlow()

    private val _isLoadingEpisodes = MutableStateFlow(false)
    val isLoadingEpisodes: StateFlow<Boolean> = _isLoadingEpisodes.asStateFlow()

    // TMDB / MovieBox Similar & More Like This for Details screen
    private val _detailsSimilarAnime = MutableStateFlow<List<Anime>>(emptyList())
    val detailsSimilarAnime: StateFlow<List<Anime>> = _detailsSimilarAnime.asStateFlow()

    private val _isLoadingSimilar = MutableStateFlow(false)
    val isLoadingSimilar: StateFlow<Boolean> = _isLoadingSimilar.asStateFlow()

    private val _movieBoxDubs = MutableStateFlow<List<com.example.data.moviebox.MovieBoxDubVariant>>(emptyList())
    val movieBoxDubs: StateFlow<List<com.example.data.moviebox.MovieBoxDubVariant>> = _movieBoxDubs.asStateFlow()

    // Home top category filter bar states (All, Movies, Series, Bollywood, South, K-Drama, C-Drama, Short TV)
    private val _selectedHomeCategory = MutableStateFlow(com.example.data.moviebox.HomeCategoryTab.ALL)
    val selectedHomeCategory: StateFlow<com.example.data.moviebox.HomeCategoryTab> = _selectedHomeCategory.asStateFlow()

    private val _homeCategoryFeeds = MutableStateFlow<Map<com.example.data.moviebox.HomeCategoryTab, com.example.data.moviebox.CategoryFeedState>>(emptyMap())
    val homeCategoryFeeds: StateFlow<Map<com.example.data.moviebox.HomeCategoryTab, com.example.data.moviebox.CategoryFeedState>> = _homeCategoryFeeds.asStateFlow()

    // Live Search discovery states (MovieBox everyone-search + search-rank charts)
    private val _everyoneSearchTerms = MutableStateFlow<List<String>>(emptyList())
    val everyoneSearchTerms: StateFlow<List<String>> = _everyoneSearchTerms.asStateFlow()

    private val _topSearchedMovies = MutableStateFlow<List<Anime>>(emptyList())
    val topSearchedMovies: StateFlow<List<Anime>> = _topSearchedMovies.asStateFlow()

    private val _topSearchedSeries = MutableStateFlow<List<Anime>>(emptyList())
    val topSearchedSeries: StateFlow<List<Anime>> = _topSearchedSeries.asStateFlow()

    // Anime screen categories (100% MovieBox India Animation/Anime)
    private val _selectedAnimeFilter = MutableStateFlow(com.example.data.moviebox.AnimeFilterTab.ALL)
    val selectedAnimeFilter: StateFlow<com.example.data.moviebox.AnimeFilterTab> = _selectedAnimeFilter.asStateFlow()

    private val _animeFilterFeeds = MutableStateFlow<Map<com.example.data.moviebox.AnimeFilterTab, com.example.data.moviebox.CategoryFeedState>>(emptyMap())
    val animeFilterFeeds: StateFlow<Map<com.example.data.moviebox.AnimeFilterTab, com.example.data.moviebox.CategoryFeedState>> = _animeFilterFeeds.asStateFlow()

    private val _animeCategories = MutableStateFlow<Map<String, List<Anime>>>(emptyMap())
    val animeCategories: StateFlow<Map<String, List<Anime>>> = _animeCategories.asStateFlow()

    // Zero-TMDB Hindi-First toggle: true = Verified Hindi Dub (MyDubList), false = All / Sub (AniList)
    private val _animeHindiOnly = MutableStateFlow(true)
    val animeHindiOnly: StateFlow<Boolean> = _animeHindiOnly.asStateFlow()

    fun setAnimeHindiOnly(hindiOnly: Boolean) {
        if (_animeHindiOnly.value == hindiOnly) return
        _animeHindiOnly.value = hindiOnly
        _animeFilterFeeds.value = emptyMap()
        _selectedAnimeFilter.value = com.example.data.moviebox.AnimeFilterTab.ALL
        loadAnimeCatalogData(forceRefresh = false)
    }

    // All Animation / Anime grid for endless scroll (100% MovieBox paginated)
    private val _allAnimationAnime = MutableStateFlow<List<Anime>>(emptyList())
    val allAnimationAnime: StateFlow<List<Anime>> = _allAnimationAnime.asStateFlow()

    private val _isLoadingMoreAnimeGrid = MutableStateFlow(false)
    val isLoadingMoreAnimeGrid: StateFlow<Boolean> = _isLoadingMoreAnimeGrid.asStateFlow()

    private var animeAllGridPage = 1
    private var animeAllGridHasMore = true
    @Volatile private var homeSeededTopAnime: List<Anime> = emptyList()
    @Volatile private var homeSeededEngAnime: List<Anime> = emptyList()
    @Volatile private var homeSeededAdultAnim: List<Anime> = emptyList()

    // Global Error and UI State flows
    private val _homeError = MutableStateFlow<String?>(null)
    val homeError: StateFlow<String?> = _homeError.asStateFlow()

    // Curated Collections states (Backend-driven via Cloudflare Worker)
    private val _curatedCollections = MutableStateFlow<List<com.example.data.api.CuratedCollection>>(
        com.example.data.api.CloudflareConfigManager.currentCuratedCollections
    )
    val curatedCollections: StateFlow<List<com.example.data.api.CuratedCollection>> = _curatedCollections.asStateFlow()

    // Franchise & Universe Spotlights (Backend-driven via Cloudflare Worker)
    private val _franchiseItems = MutableStateFlow<List<com.example.data.api.FranchiseItem>>(
        com.example.data.api.CloudflareConfigManager.currentFranchiseItems
    )
    val franchiseItems: StateFlow<List<com.example.data.api.FranchiseItem>> = _franchiseItems.asStateFlow()

    private val _selectedCuratedCollection = MutableStateFlow<com.example.data.api.CuratedCollection?>(null)
    val selectedCuratedCollection: StateFlow<com.example.data.api.CuratedCollection?> = _selectedCuratedCollection.asStateFlow()

    private val _curatedCollectionItems = MutableStateFlow<List<Anime>>(emptyList())
    val curatedCollectionItems: StateFlow<List<Anime>> = _curatedCollectionItems.asStateFlow()

    private val _isLoadingCuratedCollection = MutableStateFlow(false)
    val isLoadingCuratedCollection: StateFlow<Boolean> = _isLoadingCuratedCollection.asStateFlow()

    private val _isLoadingMoreCuratedCollection = MutableStateFlow(false)
    val isLoadingMoreCuratedCollection: StateFlow<Boolean> = _isLoadingMoreCuratedCollection.asStateFlow()

    private val _hasMoreCuratedItems = MutableStateFlow(true)
    val hasMoreCuratedItems: StateFlow<Boolean> = _hasMoreCuratedItems.asStateFlow()

    private var currentCuratedPageIndex = 0
    private var currentCuratedCollectionId: String = ""
    private val CURATED_PAGE_SIZE = 10

    fun loadCuratedCollection(collectionId: String) {
        currentCuratedCollectionId = collectionId
        currentCuratedPageIndex = 0
        _hasMoreCuratedItems.value = true
        _isLoadingMoreCuratedCollection.value = false

        viewModelScope.launch {
            _isLoadingCuratedCollection.value = true
            val initial = com.example.data.api.CloudflareConfigManager.getCuratedCollectionById(collectionId)
            _selectedCuratedCollection.value = initial
            _curatedCollectionItems.value = emptyList()
            try {
                val (collection, firstPageItems) = repository.getCuratedCollectionPage(
                    collectionId,
                    pageIndex = 0,
                    pageSize = CURATED_PAGE_SIZE
                )
                if (collection != null) {
                    _selectedCuratedCollection.value = collection
                }
                _curatedCollectionItems.value = firstPageItems
                currentCuratedPageIndex = 1
                val totalInCollection = collection?.items?.size ?: 0
                _hasMoreCuratedItems.value = firstPageItems.size < totalInCollection
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading curated collection: $collectionId", e)
            } finally {
                _isLoadingCuratedCollection.value = false
            }
        }
    }

    fun loadMoreCuratedItems() {
        val collectionId = currentCuratedCollectionId
        if (collectionId.isBlank()) return
        if (_isLoadingCuratedCollection.value || _isLoadingMoreCuratedCollection.value || !_hasMoreCuratedItems.value) return

        val totalAvailable = _selectedCuratedCollection.value?.items?.size ?: 0
        if (_curatedCollectionItems.value.size >= totalAvailable) {
            _hasMoreCuratedItems.value = false
            return
        }

        viewModelScope.launch {
            _isLoadingMoreCuratedCollection.value = true
            try {
                val (collection, nextPageItems) = repository.getCuratedCollectionPage(
                    collectionId,
                    pageIndex = currentCuratedPageIndex,
                    pageSize = CURATED_PAGE_SIZE
                )
                if (collection != null) {
                    _selectedCuratedCollection.value = collection
                }
                if (nextPageItems.isNotEmpty()) {
                    val existingIds = _curatedCollectionItems.value.map { it.id }.toSet()
                    val distinctNewItems = nextPageItems.filter { !existingIds.contains(it.id) }
                    _curatedCollectionItems.value = _curatedCollectionItems.value + distinctNewItems
                    currentCuratedPageIndex++
                }
                val currentCount = _curatedCollectionItems.value.size
                val totalCount = collection?.items?.size ?: totalAvailable
                _hasMoreCuratedItems.value = currentCount < totalCount
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading more curated items for: $collectionId", e)
            } finally {
                _isLoadingMoreCuratedCollection.value = false
            }
        }
    }

    // Ranked Genre Movies States (100% offline-first catalog ranking)
    private val _rankedGenreCard = MutableStateFlow<MovieGenreCard?>(null)
    val rankedGenreCard: StateFlow<MovieGenreCard?> = _rankedGenreCard.asStateFlow()

    private val _rankedGenreTitle = MutableStateFlow("")
    val rankedGenreTitle: StateFlow<String> = _rankedGenreTitle.asStateFlow()

    private val _rankedGenrePoster = MutableStateFlow("")
    val rankedGenrePoster: StateFlow<String> = _rankedGenrePoster.asStateFlow()

    private val _rankedGenreItems = MutableStateFlow<List<Anime>>(emptyList())
    val rankedGenreItems: StateFlow<List<Anime>> = _rankedGenreItems.asStateFlow()

    private val _isLoadingRankedGenre = MutableStateFlow(false)
    val isLoadingRankedGenre: StateFlow<Boolean> = _isLoadingRankedGenre.asStateFlow()

    fun loadRankedGenreMovies(genreId: String, title: String = "", posterUrl: String = "", genreKeyword: String = "") {
        viewModelScope.launch {
            _isLoadingRankedGenre.value = true
            val card = MovieGenreCardDefaults.sweetLoveCards.find { it.id == genreId }
                ?: MovieGenreCardDefaults.otherworldCards.find { it.id == genreId }
                ?: MovieGenreCardDefaults.defaultCards.find { it.id == genreId }
            _rankedGenreCard.value = card
            _rankedGenreTitle.value = if (title.isNotBlank()) title else card?.title ?: "Ranked Titles"
            _rankedGenrePoster.value = if (posterUrl.isNotBlank()) posterUrl else card?.posterUrl ?: ""

            val searchKey = (if (genreKeyword.isNotBlank()) genreKeyword else card?.genreKeyword ?: genreId).trim()
            val isAnimeSeriesCollection = genreId.startsWith("sweet_love_") || genreId.startsWith("otherworld_")

            try {
                // Map friendly collection keywords to live MovieBox India genre params
                val mappedGenre = when (searchKey.lowercase()) {
                    "harem", "romance", "love", "school" -> "Romance"
                    "science fiction", "sci-fi" -> "Sci-Fi"
                    "fantasy", "adventure", "isekai" -> "Adventure"
                    "action" -> "Action"
                    "horror", "dark" -> "Horror"
                    "drama" -> "Drama"
                    "music" -> "Music"
                    "comedy" -> "Comedy"
                    "mystery", "thriller" -> "Mystery"
                    else -> if (isAnimeSeriesCollection) "Adventure" else "Animation"
                }

                // Use Zero-TMDB AniList catalog for Anime collections
                val liveMapped = if (isAnimeSeriesCollection) {
                    animeCatalogRepository.searchAnimeRemote(
                        query = "",
                        genre = mappedGenre,
                        hindiOnly = _animeHindiOnly.value
                    ).ifEmpty { animeCatalogRepository.searchAnime(query = "", genre = mappedGenre) }
                } else {
                    repository.getRankedMoviesByGenre(mappedGenre, page = 1)
                        .ifEmpty { animeCatalogRepository.getRankedAnimeMoviesByGenre(searchKey) }
                }.distinctBy { it.id }

                if (liveMapped.isNotEmpty()) {
                    _rankedGenreItems.value = liveMapped.sortedByDescending { it.averageScore ?: 0 }
                } else {
                    // Fallback to pre-loaded in-memory Anime pool filtered by keyword
                    val pool = (_allAnimationAnime.value + _animeCategories.value.values.flatten()).distinctBy { it.id }
                    val filtered = pool.filter { item ->
                        (item.genres?.any { it.contains(mappedGenre, ignoreCase = true) || it.contains(searchKey, ignoreCase = true) } == true) ||
                            item.displayTitle.contains(searchKey, ignoreCase = true)
                    }
                    _rankedGenreItems.value = (filtered.ifEmpty { pool.take(20) })
                        .sortedByDescending { it.averageScore ?: 0 }
                }
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading ranked genre collection for $genreId", e)
                val fallbackPool = (_allAnimationAnime.value + _trendingAnime.value).distinctBy { it.id }.take(20)
                _rankedGenreItems.value = fallbackPool
            } finally {
                _isLoadingRankedGenre.value = false
            }
        }
    }

    private val _animeError = MutableStateFlow<String?>(null)
    val animeError: StateFlow<String?> = _animeError.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private val _detailsError = MutableStateFlow<String?>(null)
    val detailsError: StateFlow<String?> = _detailsError.asStateFlow()

    private val _seeAllError = MutableStateFlow<String?>(null)
    val seeAllError: StateFlow<String?> = _seeAllError.asStateFlow()

    private val _globalErrorMessage = MutableStateFlow<String?>(null)
    val globalErrorMessage: StateFlow<String?> = _globalErrorMessage.asStateFlow()

    // Dedicated Worker Anime Details states
    private val _selectedWorkerAnime = MutableStateFlow<Anime?>(null)
    val selectedWorkerAnime: StateFlow<Anime?> = _selectedWorkerAnime.asStateFlow()

    private val _isLoadingWorkerDetails = MutableStateFlow(false)
    val isLoadingWorkerDetails: StateFlow<Boolean> = _isLoadingWorkerDetails.asStateFlow()

    private val _workerDetailsError = MutableStateFlow<String?>(null)
    val workerDetailsError: StateFlow<String?> = _workerDetailsError.asStateFlow()

    private val _workerSimilarAnime = MutableStateFlow<List<Anime>>(emptyList())
    val workerSimilarAnime: StateFlow<List<Anime>> = _workerSimilarAnime.asStateFlow()

    fun loadWorkerAnimeDetails(id: Int) {
        viewModelScope.launch {
            if (com.example.data.anime.ToonWorldCatalogCache.isToonWorldId(id)) {
                val twAnime = animeCatalogRepository.getToonWorldAnimeById(id)
                _selectedWorkerAnime.value = twAnime
                _workerDetailsError.value = if (twAnime == null) "Anime details could not be found." else null
                _isLoadingWorkerDetails.value = false
                _localWatchlistItem.value = null
                if (twAnime != null) {
                    checkLocalWatchlistStatus(id)
                    val localSimilar = (_trendingAnime.value + _popularAnime.value + _animeCategories.value.values.flatten())
                        .distinctBy { it.id }
                        .filter { it.id != id }
                        .take(18)
                    _workerSimilarAnime.value = localSimilar
                }
                return@launch
            }
            _isLoadingWorkerDetails.value = true
            _workerDetailsError.value = null
            _selectedWorkerAnime.value = null
            _localWatchlistItem.value = null
            try {
                // 1. Primary Zero-TMDB source: AniList GraphQL + api.ani.zip mappings (tmdbId, imdbId, episodes)
                val aniDetails = animeCatalogRepository.getAnimeDetailsWithMappings(id)

                // 2. Fallback strictly to local Ani catalog cache (zero TMDB calls)
                val finalAnime: Anime? = aniDetails
                    ?: animeCatalogRepository.getAnimeDetails(id)
                    ?: _allAnimationAnime.value.find { it.id == id }
                    ?: _trendingAnime.value.find { it.id == id }

                _selectedWorkerAnime.value = finalAnime
                if (finalAnime == null) {
                    _workerDetailsError.value = "Anime details could not be found."
                } else {
                    checkLocalWatchlistStatus(id)
                    // Recommendations from AniList GraphQL / local pool (zero TMDB calls)
                    val workerSimilar = animeCatalogRepository.getSimilarAnime(finalAnime, limit = 18)
                    _workerSimilarAnime.value = if (workerSimilar.isNotEmpty()) {
                        workerSimilar
                    } else {
                        animeCatalogRepository.getTrendingAnime(18).filter { it.id != id }
                    }
                }
            } catch (e: Exception) {
                _workerDetailsError.value = "Unable to load anime details. Please retry."
            } finally {
                _isLoadingWorkerDetails.value = false
            }
        }
    }

    // Dedicated Anime-Only Search states (Zero TMDB calls)
    enum class AnimeSortOption(val displayName: String, val icon: String) {
        RELEVANCE("Best Match", "🎯"),
        RATING("Top Rated", "⭐"),
        NEWEST("Latest", "📅"),
        EPISODES("Most Episodes", "📺")
    }

    private val _animeSearchQuery = MutableStateFlow("")
    val animeSearchQuery: StateFlow<String> = _animeSearchQuery.asStateFlow()

    private val _animeSearchSelectedGenre = MutableStateFlow<String?>("All")
    val animeSearchSelectedGenre: StateFlow<String?> = _animeSearchSelectedGenre.asStateFlow()

    private val _animeSearchSortOption = MutableStateFlow(AnimeSortOption.RELEVANCE)
    val animeSearchSortOption: StateFlow<AnimeSortOption> = _animeSearchSortOption.asStateFlow()

    private val _animeSearchResults = MutableStateFlow<List<Anime>>(emptyList())
    val animeSearchResults: StateFlow<List<Anime>> = _animeSearchResults.asStateFlow()

    private val _isLoadingAnimeSearch = MutableStateFlow(false)
    val isLoadingAnimeSearch: StateFlow<Boolean> = _isLoadingAnimeSearch.asStateFlow()

    private val _animeSearchSuggestions = MutableStateFlow<List<Anime>>(emptyList())
    val animeSearchSuggestions: StateFlow<List<Anime>> = _animeSearchSuggestions.asStateFlow()

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun setupAnimeSearchDebounce() {
        viewModelScope.launch {
            combine(_animeSearchQuery, _animeSearchSelectedGenre, _animeSearchSortOption) { query, genre, sort ->
                Triple(query, genre, sort)
            }
            .debounce { (query, genre, _) ->
                val hasFilter = genre != null && genre != "All" && genre.isNotBlank()
                if (query.isBlank() && !hasFilter) 0L else 300L
            }
            .distinctUntilChanged()
            .collectLatest { (query, genre, sort) ->
                executeWorkerAnimeSearch(query, genre, sort)
            }
        }
    }

    fun setAnimeSearchSort(sortOption: AnimeSortOption) {
        _animeSearchSortOption.value = sortOption
    }

    fun onAnimeSearchQueryChanged(query: String) {
        _animeSearchQuery.value = query
        if (query.isNotBlank() && query.length >= 2) {
            viewModelScope.launch {
                try {
                    val localPool = (_trendingAnime.value + _popularAnime.value + _allAnimationAnime.value + _animeCategories.value.values.flatten())
                        .distinctBy { it.id }
                    val localMatches = localPool.filter { item ->
                        item.displayTitle.contains(query.trim(), ignoreCase = true)
                    }.take(6)
                    if (localMatches.size >= 4) {
                        _animeSearchSuggestions.value = localMatches
                    } else {
                        val workerMatches = animeCatalogRepository.searchAnime(query = query.trim())
                        val aniListMatches = if (workerMatches.size < 4) {
                            animeCatalogRepository.searchAnimeRemote(
                                query = query.trim(),
                                hindiOnly = _animeHindiOnly.value
                            )
                        } else emptyList()
                        _animeSearchSuggestions.value = (localMatches + workerMatches + aniListMatches).distinctBy { it.id }.take(6)
                    }
                } catch (e: Exception) {
                    _animeSearchSuggestions.value = emptyList()
                }
            }
        } else {
            _animeSearchSuggestions.value = emptyList()
        }
    }

    fun searchWorkerAnime(query: String, genre: String? = null) {
        _animeSearchQuery.value = query
        if (genre != null) {
            _animeSearchSelectedGenre.value = genre
        }
        onAnimeSearchQueryChanged(query)
    }

    fun submitWorkerAnimeSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            addSearchQuery(trimmed)
        }
        _animeSearchQuery.value = query
        _animeSearchSuggestions.value = emptyList()
        viewModelScope.launch {
            executeWorkerAnimeSearch(query, _animeSearchSelectedGenre.value, _animeSearchSortOption.value)
        }
    }

    private suspend fun executeWorkerAnimeSearch(query: String, genre: String?, sort: AnimeSortOption) {
        val effectiveGenre = if (genre == "All" || genre.isNullOrBlank()) null else genre
        if (query.isBlank() && effectiveGenre == null) {
            _animeSearchResults.value = emptyList()
            _isLoadingAnimeSearch.value = false
            return
        }
        _isLoadingAnimeSearch.value = true
        try {
            val rawResults = if (query.isBlank() && effectiveGenre != null) {
                animeCatalogRepository.searchAnimeRemote(
                    query = "",
                    genre = effectiveGenre,
                    hindiOnly = _animeHindiOnly.value
                ).ifEmpty {
                    animeCatalogRepository.searchAnime(query = "", genre = effectiveGenre)
                }.ifEmpty {
                    (_trendingAnime.value + _popularAnime.value + _allAnimationAnime.value)
                        .distinctBy { it.id }
                        .filter { it.genres?.any { g -> g.contains(effectiveGenre, ignoreCase = true) } == true }
                }
            } else {
                val localPool = (_trendingAnime.value + _popularAnime.value + _allAnimationAnime.value + _animeCategories.value.values.flatten())
                    .distinctBy { it.id }
                val localHits = localPool.filter { item ->
                    val matchesQuery = query.isBlank() || item.displayTitle.contains(query.trim(), ignoreCase = true)
                    val matchesGenre = effectiveGenre == null || item.genres?.any { it.contains(effectiveGenre, ignoreCase = true) } == true
                    matchesQuery && matchesGenre
                }
                val workerHits = animeCatalogRepository.searchAnime(query = query.trim(), genre = effectiveGenre)
                val aniListHits = if (query.isNotBlank()) {
                    animeCatalogRepository.searchAnimeRemote(
                        query = query.trim(),
                        genre = effectiveGenre,
                        hindiOnly = false // Search full AniList catalog when user explicitly types a query
                    )
                } else emptyList()
                (aniListHits + localHits + workerHits).distinctBy { it.id }
            }

            val sortedResults = when (sort) {
                AnimeSortOption.RELEVANCE -> rawResults
                AnimeSortOption.RATING -> rawResults.sortedWith(
                    compareByDescending<Anime> { it.averageScore ?: 0 }
                        .thenByDescending { it.seasonYear ?: 0 }
                )
                AnimeSortOption.NEWEST -> rawResults.sortedWith(
                    compareByDescending<Anime> { it.seasonYear ?: 0 }
                        .thenByDescending { it.averageScore ?: 0 }
                )
                AnimeSortOption.EPISODES -> rawResults.sortedWith(
                    compareByDescending<Anime> { it.episodes ?: 0 }
                        .thenByDescending { it.averageScore ?: 0 }
                )
            }
            _animeSearchResults.value = sortedResults
        } catch (e: Exception) {
            _animeSearchResults.value = emptyList()
        } finally {
            _isLoadingAnimeSearch.value = false
        }
    }

    fun clearWorkerAnimeSearch() {
        _animeSearchQuery.value = ""
        _animeSearchSelectedGenre.value = "All"
        _animeSearchSortOption.value = AnimeSortOption.RELEVANCE
        _animeSearchResults.value = emptyList()
        _animeSearchSuggestions.value = emptyList()
        _isLoadingAnimeSearch.value = false
    }

    fun isWorkerAnime(id: Int): Boolean {
        return animeCatalogRepository.isWorkerAnime(id)
    }

    fun dismissGlobalError() {
        _globalErrorMessage.value = null
    }

    fun setGlobalError(message: String) {
        _globalErrorMessage.value = message
    }

    // "See All" screen feature states
    private val _seeAllTitle = MutableStateFlow("")
    val seeAllTitle: StateFlow<String> = _seeAllTitle.asStateFlow()

    private val _seeAllItems = MutableStateFlow<List<Anime>>(emptyList())
    val seeAllItems: StateFlow<List<Anime>> = _seeAllItems.asStateFlow()

    private val _seeAllCurrentPage = MutableStateFlow(1)
    val seeAllCurrentPage: StateFlow<Int> = _seeAllCurrentPage.asStateFlow()

    private val _isSeeAllLoadingNextPage = MutableStateFlow(false)
    val isSeeAllLoadingNextPage: StateFlow<Boolean> = _isSeeAllLoadingNextPage.asStateFlow()

    private val _isSeeAllAnime = MutableStateFlow(false)
    val isSeeAllAnime: StateFlow<Boolean> = _isSeeAllAnime.asStateFlow()

    private val _seeAllEndpoint = MutableStateFlow<String?>(null)
    val seeAllEndpoint: StateFlow<String?> = _seeAllEndpoint.asStateFlow()

    fun setIsSeeAllAnime(isAnime: Boolean) {
        _isSeeAllAnime.value = isAnime
    }

    private var seeAllJob: kotlinx.coroutines.Job? = null

    fun selectSeeAllList(
        title: String,
        list: List<Anime>,
        isAnime: Boolean = false,
        endpoint: String? = null
    ) {
        val isSameActiveOtt = !isAnime &&
            list.isEmpty() &&
            _seeAllTitle.value.equals(title, ignoreCase = true) &&
            (_isSeeAllLoadingNextPage.value || _seeAllItems.value.isNotEmpty())
        if (isSameActiveOtt) return

        seeAllJob?.cancel()
        _seeAllTitle.value = title
        _isSeeAllAnime.value = isAnime
        val matchedSection = if (!isAnime) {
            _homeSections.value.firstOrNull {
                it.title.equals(title, ignoreCase = true) || it.id.equals(title, ignoreCase = true) ||
                title.contains(it.title, ignoreCase = true) || it.title.contains(title, ignoreCase = true)
            }
        } else null
        val targetEndpoint = endpoint ?: matchedSection?.endpoint
        _seeAllEndpoint.value = targetEndpoint

        if (isAnime) {
            // 100% MovieBox Anime See All with live pagination
            val resolvedInitial = when {
                list.isNotEmpty() -> list
                !_animeCategories.value[title].isNullOrEmpty() -> _animeCategories.value[title].orEmpty()
                else -> _animeCategories.value.entries.firstOrNull {
                    it.key.equals(title, ignoreCase = true) || it.key.contains(title, ignoreCase = true)
                }?.value.orEmpty()
            }
            _seeAllItems.value = resolvedInitial
            _seeAllCurrentPage.value = 1
            _seeAllError.value = null
            if (resolvedInitial.size < 18) {
                refreshSeeAllList()
            }
        } else {
            // Home categories & OTT screens: 100% MovieBox (Zero TMDB calls)
            val isOttScreen = isOfficialMovieBoxOttPlatform(title) || isMappedCustomOttPlatform(title)
            val resolvedInitial = if (isOttScreen && list.isEmpty()) {
                emptyList()
            } else {
                when {
                    list.isNotEmpty() -> list
                    !_homeCategories.value[title].isNullOrEmpty() -> _homeCategories.value[title].orEmpty()
                    else -> _homeCategories.value.entries.firstOrNull {
                        it.key.equals(title, ignoreCase = true) || it.key.contains(title, ignoreCase = true)
                    }?.value.orEmpty()
                }
            }
            _seeAllItems.value = resolvedInitial.take(120)
            _seeAllCurrentPage.value = 1
            _seeAllError.value = null

            if (isOttScreen || resolvedInitial.size < 12) {
                refreshSeeAllList()
            }
        }
    }

    private suspend fun fetchSeeAllHomeAnime(
        title: String,
        page: Int
    ): List<Anime> {
        val lower = title.trim().lowercase()
        if (lower.startsWith("because you watched")) {
            return if (page == 1) _becauseYouWatched.value?.second.orEmpty() else emptyList()
        }

        val activeEp = _seeAllEndpoint.value?.trim()
            ?.takeIf { it.isNotBlank() && !it.startsWith("tmdb://", ignoreCase = true) }
        val resolvedFromBuilder = com.example.data.repository.TmdbHomeFeedBuilder.resolveEndpointForTitle(
            title = title,
            isTvContext = _selectedHomeCategory.value == com.example.data.moviebox.HomeCategoryTab.SERIES
        )

        val targetEp = activeEp ?: resolvedFromBuilder?.first
        val forceType = resolvedFromBuilder?.second ?: when {
            targetEp?.startsWith("discover/tv") == true || targetEp?.startsWith("tv/") == true -> "tv"
            targetEp?.startsWith("discover/movie") == true || targetEp?.startsWith("movie/") == true -> "movie"
            else -> null
        }

        if (!targetEp.isNullOrBlank()) {
            val cleaned = targetEp
                .removePrefix("/api/tmdb/")
                .removePrefix("api/tmdb/")
                .removePrefix("/3/")
                .removePrefix("3/")
                .removePrefix("/")
                .replace(Regex("([?&])page=\\d+"), "")
                .trimEnd('?', '&')
            val sep = if (cleaned.contains('?')) '&' else '?'
            val paged = "$cleaned${sep}page=$page"
            val result = repository.fetchTmdbEndpoint(paged, forceMediaType = forceType)
                .filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            if (result.isNotEmpty() || page > 1) {
                return result
            }
        }

        return when {
            lower.contains("popular movie") || lower.contains("top movie") || lower == "movies" || lower.contains("cinema") ->
                repository.getPopularMovies(page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("popular series") || lower.contains("top series") || lower.contains("trending tv") || lower == "series" ->
                repository.getPopularTvShows(page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("action") -> repository.getRankedMoviesByGenre("Action", page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("horror") -> repository.getRankedMoviesByGenre("Horror", page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("romance") -> repository.getRankedMoviesByGenre("Romance", page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("comedy") -> repository.getRankedMoviesByGenre("Comedy", page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("fantasy") -> repository.getRankedMoviesByGenre("Fantasy", page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("sci-fi") || lower.contains("scifi") -> repository.getRankedMoviesByGenre("Sci-Fi", page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("thriller") || lower.contains("crime") -> repository.getRankedMoviesByGenre("Thriller", page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            lower.contains("anime") || lower.contains("crunchyroll") -> repository.getTmdbAnimeSlide(page = page)
            lower.contains("top 10") || lower.contains("trending") -> repository.getTrendingAllDay(page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            else -> {
                val fromCat = repository.getHomeCategory(title, page = page)
                if (fromCat.isNotEmpty()) fromCat else repository.getTrendingAllDay(page = page).filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
            }
        }
    }

    // ToonWorld 7-Channel Grid states (disk-cached + WP REST pagination, ZERO TMDB)
    private val _channelTitle = MutableStateFlow("")
    val channelTitle: StateFlow<String> = _channelTitle.asStateFlow()

    private val _channelItems = MutableStateFlow<List<Anime>>(emptyList())
    val channelItems: StateFlow<List<Anime>> = _channelItems.asStateFlow()

    private val _channelIsLoading = MutableStateFlow(false)
    val channelIsLoading: StateFlow<Boolean> = _channelIsLoading.asStateFlow()

    private val _channelIsLoadingMore = MutableStateFlow(false)
    val channelIsLoadingMore: StateFlow<Boolean> = _channelIsLoadingMore.asStateFlow()

    private val _channelHasMore = MutableStateFlow(true)
    val channelHasMore: StateFlow<Boolean> = _channelHasMore.asStateFlow()

    private val _channelError = MutableStateFlow<String?>(null)
    val channelError: StateFlow<String?> = _channelError.asStateFlow()

    private var activeChannelCategoryId: Int = -1
    private var activeChannelPage: Int = 1
    private var activeChannelTotalPages: Int = 1
    private var channelJob: kotlinx.coroutines.Job? = null

    fun loadToonWorldChannel(categoryId: Int, title: String, forceRefresh: Boolean = false) {
        if (categoryId <= 0) return

        val isSameChannel = activeChannelCategoryId == categoryId && _channelItems.value.isNotEmpty()
        activeChannelCategoryId = categoryId
        _channelTitle.value = title
        _channelError.value = null
        channelJob?.cancel()

        // Legacy fallback for any old ToonWorld category ID
        val cachedSnap = animeCatalogRepository.peekToonWorldCategorySnapshot(categoryId)
        if (cachedSnap != null && cachedSnap.posts.isNotEmpty()) {
            val cachedAnime = with(com.example.data.anime.ToonWorldCatalogCache) {
                cachedSnap.posts.map { it.toAnime() }.distinctBy { it.id }
            }
            _channelItems.value = cachedAnime
            activeChannelPage = 1
            activeChannelTotalPages = cachedSnap.totalPages.coerceAtLeast(1)
            _channelHasMore.value = activeChannelPage < activeChannelTotalPages
            _channelIsLoading.value = false
            if (!forceRefresh && !cachedSnap.isStale()) {
                return
            }
        } else if (!isSameChannel) {
            _channelItems.value = emptyList()
            _channelIsLoading.value = true
            activeChannelPage = 1
            activeChannelTotalPages = 1
            _channelHasMore.value = true
        }

        channelJob = viewModelScope.launch {
            try {
                if (cachedSnap == null || cachedSnap.posts.isEmpty()) {
                    _channelIsLoading.value = true
                }
                val res = animeCatalogRepository.fetchToonWorldCategoryPage(
                    categoryId = categoryId,
                    page = 1,
                    forceRefresh = forceRefresh || cachedSnap?.isStale() == true
                )
                if (activeChannelCategoryId != categoryId) return@launch
                if (res.posts.isNotEmpty()) {
                    val freshAnime = with(com.example.data.anime.ToonWorldCatalogCache) {
                        res.posts.map { it.toAnime() }.distinctBy { it.id }
                    }
                    _channelItems.value = freshAnime
                    activeChannelPage = 1
                    activeChannelTotalPages = res.totalPages.coerceAtLeast(1)
                    _channelHasMore.value = activeChannelPage < activeChannelTotalPages
                    _channelError.value = null
                } else if (_channelItems.value.isEmpty()) {
                    _channelError.value = res.error ?: "No Hindi titles found for $title right now."
                    _channelHasMore.value = false
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading channel $title ($categoryId)", e)
                if (_channelItems.value.isEmpty()) {
                    _channelError.value = "Unable to load $title. Check your connection and retry."
                }
            } finally {
                if (activeChannelCategoryId == categoryId) {
                    _channelIsLoading.value = false
                }
            }
        }
    }

    fun loadMoreToonWorldChannel() {
        val catId = activeChannelCategoryId
        if (catId <= 0 || _channelIsLoading.value || _channelIsLoadingMore.value || !_channelHasMore.value) return
        val nextPage = activeChannelPage + 1
        _channelIsLoadingMore.value = true
        _channelError.value = null
        channelJob = viewModelScope.launch {
            try {
                val res = animeCatalogRepository.fetchToonWorldCategoryPage(
                    categoryId = catId,
                    page = nextPage,
                    forceRefresh = false
                )
                if (activeChannelCategoryId != catId) return@launch
                if (res.posts.isNotEmpty()) {
                    val newAnime = with(com.example.data.anime.ToonWorldCatalogCache) {
                        res.posts.map { it.toAnime() }
                    }
                    _channelItems.value = (_channelItems.value + newAnime).distinctBy { it.id }
                    activeChannelPage = nextPage
                    activeChannelTotalPages = res.totalPages.coerceAtLeast(nextPage)
                    _channelHasMore.value = nextPage < activeChannelTotalPages
                } else {
                    _channelHasMore.value = false
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading more for channel $catId", e)
                _channelError.value = "Failed to load more titles. Tap Retry."
            } finally {
                if (activeChannelCategoryId == catId) {
                    _channelIsLoadingMore.value = false
                }
            }
        }
    }

    private suspend fun fetchSeeAllAnimeZeroTmdb(title: String, page: Int): List<Anime> {
        val twSearchSpec = com.example.data.anime.ToonWorldCatalogCache.searchSpecForShelfTitle(title)
        if (twSearchSpec != null) {
            val res = animeCatalogRepository.fetchToonWorldSearchPage(
                cacheKey = twSearchSpec.cacheKey,
                categoryId = twSearchSpec.categoryId,
                searchQuery = twSearchSpec.searchQuery,
                page = page,
                forceRefresh = false
            )
            return with(com.example.data.anime.ToonWorldCatalogCache) {
                res.posts.map { it.toAnime() }.distinctBy { it.id }
            }
        }
        val twCatId = com.example.data.anime.ToonWorldCatalogCache.categoryIdForShelfTitle(title)
        if (twCatId != null) {
            val res = animeCatalogRepository.fetchToonWorldCategoryPage(
                categoryId = twCatId,
                page = page,
                forceRefresh = false
            )
            return with(com.example.data.anime.ToonWorldCatalogCache) {
                res.posts.map { it.toAnime() }.distinctBy { it.id }
            }
        }
        val t = title.lowercase()
        if (t.contains("masterpieces")) {
            return if (page == 1) {
                val localPool = (_trendingAnime.value + _popularAnime.value + _animeCategories.value.values.flatten() + _allAnimationAnime.value)
                    .distinctBy { it.id }
                val studioClean = title.replace("Masterpieces", "", ignoreCase = true).trim()
                val matches = com.example.data.model.anime.AnimeCuratedSections.getStudioAnime(studioClean, localPool)
                matches.ifEmpty { animeCatalogRepository.getAllAnimeByCategory(title) }
            } else {
                emptyList()
            }
        }
        val hindiOnly = _animeHindiOnly.value
        val isMovieShelf = t.contains("movie")
        val (genre, sort) = when {
            t.contains("latest") || t.contains("releasing") || t.contains("new") -> null to "START_DATE_DESC"
            t.contains("trending") -> null to "TRENDING_DESC"
            t.contains("top rated") || t.contains("classic") -> null to "SCORE_DESC"
            t.contains("action") || t.contains("shonen") -> "Action" to "POPULARITY_DESC"
            t.contains("fantasy") || t.contains("isekai") -> "Fantasy" to "POPULARITY_DESC"
            t.contains("romance") || t.contains("comedy") -> "Romance" to "POPULARITY_DESC"
            else -> null to "POPULARITY_DESC"
        }
        return animeCatalogRepository.fetchFilteredAnimeRemote(
            genre = genre,
            format = if (isMovieShelf) "MOVIE" else null,
            sort = sort,
            page = page,
            perPage = 24,
            hindiOnly = hindiOnly
        ).ifEmpty {
            animeCatalogRepository.getAnimeByCategory(title, page = page)
        }
    }

    fun loadSeeAllNextPage() {
        val title = _seeAllTitle.value
        val isAnime = _isSeeAllAnime.value
        if (_isSeeAllLoadingNextPage.value) return
        if (!isAnime && _seeAllItems.value.size >= 120) return
        _isSeeAllLoadingNextPage.value = true
        _seeAllError.value = null
        seeAllJob = viewModelScope.launch {
            try {
                val nextPage = _seeAllCurrentPage.value + 1
                val nextItems = if (isAnime) {
                    fetchSeeAllAnimeZeroTmdb(title = title, page = nextPage)
                } else {
                    fetchSeeAllHomeAnime(title = title, page = nextPage)
                }
                if (nextItems.isNotEmpty()) {
                    val currentList = _seeAllItems.value
                    val mergedList = (currentList + nextItems).distinctBy { it.id }
                    val finalList = if (!isAnime && mergedList.size > 120) mergedList.take(120) else mergedList
                    _seeAllItems.value = finalList
                    _seeAllCurrentPage.value = nextPage
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading next page for $title", e)
                _seeAllError.value = "Failed to load more titles. Check your connection."
            } finally {
                _isSeeAllLoadingNextPage.value = false
            }
        }
    }

    fun refreshSeeAllList() {
        val title = _seeAllTitle.value
        val isAnime = _isSeeAllAnime.value
        seeAllJob?.cancel()
        _isSeeAllLoadingNextPage.value = true
        _seeAllError.value = null
        seeAllJob = viewModelScope.launch {
            try {
                val refreshedItems = if (isAnime) {
                    val existing = _animeCategories.value[title].orEmpty()
                    val remote = fetchSeeAllAnimeZeroTmdb(title = title, page = 1)
                    (remote + existing).distinctBy { it.id }.ifEmpty { _trendingAnime.value }
                } else {
                    val isOttScreen = isOfficialMovieBoxOttPlatform(title) || isMappedCustomOttPlatform(title)
                    val existingShelf = if (isOttScreen) emptyList() else _homeCategories.value[title].orEmpty()
                    val remote = fetchSeeAllHomeAnime(title = title, page = 1)
                    val combined = (existingShelf + remote).distinctBy { it.id }
                    if (combined.isNotEmpty()) {
                        combined
                    } else if (!isOttScreen) {
                        _trendingHome.value
                    } else {
                        emptyList()
                    }
                }
                if (refreshedItems.isNotEmpty()) {
                    val finalList = if (!isAnime && refreshedItems.size > 120) refreshedItems.take(120) else refreshedItems
                    _seeAllItems.value = finalList
                    _seeAllCurrentPage.value = 1
                } else if (_seeAllItems.value.isEmpty()) {
                    _seeAllError.value = "No titles available for $title right now. Tap Retry to refresh."
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error refreshing see all list for $title", e)
                if (_seeAllItems.value.isEmpty()) {
                    _seeAllError.value = "Unable to load '$title'. Check your internet connection and try again."
                }
            } finally {
                _isSeeAllLoadingNextPage.value = false
            }
        }
    }

    fun retrySeeAll() {
        refreshSeeAllList()
    }

    private fun isOfficialMovieBoxOttPlatform(title: String): Boolean {
        val t = title.lowercase().trim()
        return t.contains("netflix") || t.contains("prime") || t.contains("disney") ||
            t.contains("hotstar") || t.contains("zee") || t.contains("apple") ||
            t.contains("hoichoi") || t.contains("hulu") || t.contains("viu") || t.contains("showmax")
    }

    private fun isMappedCustomOttPlatform(title: String): Boolean {
        val t = title.lowercase().trim()
        return t.contains("crunchyroll") || t.contains("sony") || t.contains("mx") ||
            t.contains("minitv") || t.contains("jiocinema")
    }

    fun loadSearchDiscoveryData() {
        viewModelScope.launch {
            try {
                val moviesDef = async { repository.getPopularMovies(page = 1) }
                val seriesDef = async { repository.getPopularTvShows(page = 1) }
                val trendingDef = async { repository.getTrendingAllDay(page = 1) }

                val movies = moviesDef.await()
                val series = seriesDef.await()
                val trending = trendingDef.await()

                val terms = trending.map { it.displayTitle }.filter { it.isNotBlank() }.distinct().take(12)
                if (terms.isNotEmpty()) {
                    _everyoneSearchTerms.value = terms
                }
                if (movies.isNotEmpty()) {
                    _topSearchedMovies.value = movies.take(15)
                }
                if (series.isNotEmpty()) {
                    _topSearchedSeries.value = series.take(15)
                }
            } catch (_: Exception) {
                // Silent graceful fallback to defaults
            }
        }
    }

    // =========================================================================
    // HOME CATEGORY TAB BAR (Trending | Movie | TV | ShortTV | Kids | Indian | Hindi | Tamil | Telugu)
    // Rich Curated Hub per Tab + MovieBox-Style Language Filter Catalogs (Hindi / Tamil / Telugu)
    // =========================================================================

    fun selectHomeCategory(tab: com.example.data.moviebox.HomeCategoryTab) {
        _selectedHomeCategory.value = tab
        if (tab == com.example.data.moviebox.HomeCategoryTab.ALL) return

        val existing = _homeCategoryFeeds.value[tab]
        if (existing != null && (existing.shelves.isNotEmpty() || existing.items.isNotEmpty()) && existing.currentPage >= 1) {
            return
        }

        // Movies and TV Series tabs lazy-load their exact curated shelves only when opened
        if (!tab.isLanguageCatalogTab &&
            tab != com.example.data.moviebox.HomeCategoryTab.MOVIES &&
            tab != com.example.data.moviebox.HomeCategoryTab.SERIES
        ) {
            val preseeded = findPreseededHomeItems(tab)
            if (preseeded.isNotEmpty() && existing == null) {
                val seedShelves = linkedMapOf<String, List<Anime>>()
                if (tab.homeShelfMatch != null) {
                    seedShelves["Trending Now"] = preseeded
                }
                updateHomeCategoryFeed(tab) {
                    it.copy(
                        heroItems = if (tab.hasHeroBanner) preseeded.take(6) else emptyList(),
                        shelves = seedShelves,
                        items = preseeded,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            }
        }
        fetchHomeCategoryPage(tab, page = 1, replace = false)
    }

    fun updateLanguageCatalogFilter(
        tab: com.example.data.moviebox.HomeCategoryTab,
        newFilter: com.example.data.moviebox.LanguageCatalogFilter
    ) {
        if (!tab.isLanguageCatalogTab) return
        val normalized = if (!tab.supportsAnimeSubTab && newFilter.mediaType == "Anime") {
            newFilter.copy(mediaType = "Movie")
        } else {
            newFilter
        }
        updateHomeCategoryFeed(tab) {
            it.copy(
                languageFilter = normalized,
                items = emptyList(),
                currentPage = 0,
                hasMore = true,
                isLoading = true,
                isLoadingMore = false,
                errorMessage = null
            )
        }
        fetchHomeCategoryPage(tab, page = 1, replace = true, forceReload = true)
    }

    fun updateTvCatalogFilter(newFilter: com.example.data.moviebox.TvCatalogFilter) {
        val tab = com.example.data.moviebox.HomeCategoryTab.SERIES
        val existing = _homeCategoryFeeds.value[tab] ?: com.example.data.moviebox.CategoryFeedState()
        if (existing.tvFilter == newFilter && existing.items.isNotEmpty()) return

        updateHomeCategoryFeed(tab) {
            it.copy(
                tvFilter = newFilter,
                items = emptyList(),
                currentPage = 0,
                hasMore = true,
                isLoading = true,
                isLoadingMore = false,
                errorMessage = null
            )
        }
        fetchHomeCategoryPage(tab, page = 1, replace = true, forceReload = true)
    }

    fun selectShortTvQuickSort(sortLabel: String) {
        val tab = com.example.data.moviebox.HomeCategoryTab.SHORT_TV
        val normalized = when (sortLabel) {
            "Latest", "Hottest", "All" -> sortLabel
            else -> "All"
        }
        updateHomeCategoryFeed(tab) {
            it.copy(shortTvSort = normalized, isLoadingMore = true, errorMessage = null)
        }
        val apiSort = when (normalized) {
            "Latest" -> "Latest"
            "Hottest" -> "Hottest"
            else -> "ForYou"
        }
        viewModelScope.launch {
            try {
                val base = repository.getPopularTvShows(page = 1)
                val mapped = when (normalized) {
                    "Latest" -> base.sortedByDescending { it.seasonYear ?: 0 }
                    "Hottest" -> base.sortedByDescending { it.averageScore ?: 0 }
                    else -> base
                }
                updateHomeCategoryFeed(tab) { state ->
                    state.copy(
                        heroItems = if (mapped.isNotEmpty()) mapped.take(8) else state.heroItems,
                        items = mapped.ifEmpty { state.items },
                        currentPage = 1,
                        hasMore = false,
                        isLoading = false,
                        isLoadingMore = false
                    )
                }
            } catch (_: Exception) {
                updateHomeCategoryFeed(tab) { it.copy(isLoading = false, isLoadingMore = false) }
            }
        }
    }

    fun loadMoreHomeCategory() {
        val tab = _selectedHomeCategory.value
        if (tab == com.example.data.moviebox.HomeCategoryTab.ALL) return
        val current = _homeCategoryFeeds.value[tab] ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        fetchHomeCategoryPage(tab, page = (current.currentPage + 1).coerceAtLeast(1), replace = false)
    }

    fun refreshActiveHomeCategory() {
        val tab = _selectedHomeCategory.value
        if (tab == com.example.data.moviebox.HomeCategoryTab.ALL) {
            refreshHomeScreenData()
            return
        }
        fetchHomeCategoryPage(tab, page = 1, replace = true, forceReload = true)
    }

    private fun findPreseededHomeItems(tab: com.example.data.moviebox.HomeCategoryTab): List<Anime> {
        val cats = _homeCategories.value
        val matchKey = tab.homeShelfMatch
        if (!matchKey.isNullOrBlank()) {
            val direct = cats.entries.firstOrNull { it.key.contains(matchKey, ignoreCase = true) }?.value.orEmpty()
            if (direct.isNotEmpty()) return direct
        }
        return when (tab) {
            com.example.data.moviebox.HomeCategoryTab.MOVIES -> _popularMovies.value
            com.example.data.moviebox.HomeCategoryTab.SERIES -> _popularTvShows.value
            com.example.data.moviebox.HomeCategoryTab.INDIAN -> cats.entries.firstOrNull {
                it.key.contains("Indian", ignoreCase = true) || it.key.contains("Bollywood", ignoreCase = true)
            }?.value.orEmpty()
            else -> emptyList()
        }
    }

    private fun updateHomeCategoryFeed(
        tab: com.example.data.moviebox.HomeCategoryTab,
        transform: (com.example.data.moviebox.CategoryFeedState) -> com.example.data.moviebox.CategoryFeedState
    ) {
        val currentMap = _homeCategoryFeeds.value.toMutableMap()
        val existing = currentMap[tab] ?: com.example.data.moviebox.CategoryFeedState()
        currentMap[tab] = transform(existing)
        _homeCategoryFeeds.value = currentMap
    }

    private fun fetchHomeCategoryPage(
        tab: com.example.data.moviebox.HomeCategoryTab,
        page: Int,
        replace: Boolean,
        forceReload: Boolean = false
    ) {
        if (tab == com.example.data.moviebox.HomeCategoryTab.ALL) return
        val current = _homeCategoryFeeds.value[tab] ?: com.example.data.moviebox.CategoryFeedState()
        if (!forceReload && page == 1 && current.isLoading) return
        if (!forceReload && page > 1 && current.isLoadingMore) return

        updateHomeCategoryFeed(tab) {
            if (page == 1) {
                it.copy(isLoading = (it.items.isEmpty() && it.shelves.isEmpty()) || replace, errorMessage = null)
            } else {
                it.copy(isLoadingMore = true, errorMessage = null)
            }
        }

        viewModelScope.launch {
            try {
                if (tab == com.example.data.moviebox.HomeCategoryTab.MOVIES && page == 1) {
                    val tabFeed = com.example.data.repository.TmdbHomeFeedBuilder.fetchMoviesTab(repository)
                    updateHomeCategoryFeed(tab) { state ->
                        state.copy(
                            heroItems = tabFeed.heroItems,
                            shelves = tabFeed.shelves,
                            items = tabFeed.combinedItems,
                            currentPage = 1,
                            hasMore = false,
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = if (tabFeed.shelves.isEmpty()) "No Movies available right now." else null
                        )
                    }
                    return@launch
                }

                if (tab == com.example.data.moviebox.HomeCategoryTab.SERIES && page == 1 && !current.tvFilter.hasActiveFilter) {
                    val tabFeed = com.example.data.repository.TmdbHomeFeedBuilder.fetchSeriesTab(repository)
                    updateHomeCategoryFeed(tab) { state ->
                        state.copy(
                            heroItems = tabFeed.heroItems,
                            shelves = tabFeed.shelves,
                            items = tabFeed.combinedItems,
                            currentPage = 1,
                            hasMore = false,
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = if (tabFeed.shelves.isEmpty()) "No TV Series available right now." else null
                        )
                    }
                    return@launch
                }

                // Backed by TMDB / AnimeCatalogRepository (MovieBox API removed)
                val pool = when (tab) {
                    com.example.data.moviebox.HomeCategoryTab.MOVIES -> repository.getPopularMovies(page = page)
                    com.example.data.moviebox.HomeCategoryTab.SERIES -> repository.getPopularTvShows(page = page)
                    com.example.data.moviebox.HomeCategoryTab.HINDI -> repository.getHomeCategory("Bollywood", page = page)
                        .ifEmpty { repository.getPopularMovies(page = page) }
                    com.example.data.moviebox.HomeCategoryTab.TAMIL,
                    com.example.data.moviebox.HomeCategoryTab.TELUGU -> repository.getHomeCategory("South Indian", page = page)
                        .ifEmpty { repository.getPopularMovies(page = page) }
                    com.example.data.moviebox.HomeCategoryTab.INDIAN -> repository.getHomeCategory("Bollywood", page = page)
                        .ifEmpty { repository.getPopularMovies(page = page) }
                    else -> repository.getTrendingAllWeek(page = page)
                }

                val filtered = if (tab == com.example.data.moviebox.HomeCategoryTab.SERIES) {
                    val activeTvFilter = (_homeCategoryFeeds.value[tab] ?: com.example.data.moviebox.CategoryFeedState()).tvFilter
                    val g = activeTvFilter.genre
                    if (!g.isNullOrBlank()) {
                        repository.getWebseriesByGenre(g, page = page).ifEmpty { pool }
                    } else pool
                } else if (tab.isLanguageCatalogTab) {
                    val activeLangFilter = (_homeCategoryFeeds.value[tab] ?: com.example.data.moviebox.CategoryFeedState()).languageFilter
                    when (activeLangFilter.mediaType) {
                        "TV/Series" -> repository.getPopularTvShows(page = page)
                        "Anime" -> repository.getTmdbAnimeSlide(page = page)
                        else -> if (!activeLangFilter.genre.isNullOrBlank()) {
                            repository.getRankedMoviesByGenre(activeLangFilter.genre, page = page).ifEmpty { pool }
                        } else pool
                    }
                } else pool

                val preseeded = if (page == 1 && !tab.isLanguageCatalogTab) findPreseededHomeItems(tab) else emptyList()
                val mergedItems = if (page == 1 || replace) {
                    (filtered + preseeded).distinctBy { it.id }
                } else {
                    (current.items + filtered).distinctBy { it.id }
                }
                val shelvesMap = if (page == 1 && !tab.isLanguageCatalogTab && mergedItems.isNotEmpty()) {
                    linkedMapOf(tab.label to mergedItems.take(12))
                } else current.shelves
                val heroList = if (page == 1 && tab.hasHeroBanner && mergedItems.isNotEmpty()) {
                    mergedItems.take(6)
                } else current.heroItems

                updateHomeCategoryFeed(tab) { state ->
                    state.copy(
                        heroItems = heroList,
                        shelves = shelvesMap,
                        items = mergedItems,
                        currentPage = page,
                        hasMore = filtered.size >= 15,
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = if (mergedItems.isEmpty()) "No ${tab.label} titles available right now." else null
                    )
                }
            } catch (e: Exception) {
                updateHomeCategoryFeed(tab) { state ->
                    state.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = if (state.items.isEmpty() && state.shelves.isEmpty()) "Unable to load ${tab.label}. Tap Retry." else null
                    )
                }
            }
        }
    }

    // =========================================================================
    // 100% MOVIEBOX ANIME TAB (ZERO GITHUB JSON / ZERO DEAD CLOUDFLARE WORKER)
    // =========================================================================

    fun selectAnimeFilter(tab: com.example.data.moviebox.AnimeFilterTab) {
        _selectedAnimeFilter.value = tab
        if (tab == com.example.data.moviebox.AnimeFilterTab.ALL) return

        val existing = _animeFilterFeeds.value[tab]
        if (existing != null && existing.items.isNotEmpty() && existing.currentPage >= 1) return

        val preseeded = tab.shelfKey?.let { _animeCategories.value[it] }.orEmpty()
        if (preseeded.isNotEmpty() && existing == null) {
            updateAnimeFilterFeed(tab) {
                it.copy(items = preseeded, currentPage = 1, isLoading = false, errorMessage = null)
            }
        }
        fetchAnimeFilterPage(tab, page = 1, replace = false)
    }

    fun loadMoreAnimeFilter() {
        val tab = _selectedAnimeFilter.value
        if (tab == com.example.data.moviebox.AnimeFilterTab.ALL) {
            loadMoreAllAnimeGrid()
            return
        }
        val current = _animeFilterFeeds.value[tab] ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        fetchAnimeFilterPage(tab, page = (current.currentPage + 1).coerceAtLeast(1), replace = false)
    }

    fun loadMoreAllAnimeGrid() {
        if (_isLoadingMoreAnimeGrid.value || !animeAllGridHasMore) return
        _isLoadingMoreAnimeGrid.value = true
        viewModelScope.launch {
            try {
                val nextPage = animeAllGridPage + 1
                val mapped = animeCatalogRepository.fetchFilteredAnimeRemote(
                    genre = null,
                    format = null,
                    sort = "POPULARITY_DESC",
                    page = nextPage,
                    perPage = 24,
                    hindiOnly = _animeHindiOnly.value
                )
                if (mapped.isNotEmpty()) {
                    _allAnimationAnime.value = (_allAnimationAnime.value + mapped).distinctBy { it.id }
                    animeAllGridPage = nextPage
                }
                animeAllGridHasMore = mapped.size >= 15
            } catch (_: Exception) {
                // Keep existing items smoothly
            } finally {
                _isLoadingMoreAnimeGrid.value = false
            }
        }
    }

    private fun updateAnimeFilterFeed(
        tab: com.example.data.moviebox.AnimeFilterTab,
        transform: (com.example.data.moviebox.CategoryFeedState) -> com.example.data.moviebox.CategoryFeedState
    ) {
        val currentMap = _animeFilterFeeds.value.toMutableMap()
        val existing = currentMap[tab] ?: com.example.data.moviebox.CategoryFeedState()
        currentMap[tab] = transform(existing)
        _animeFilterFeeds.value = currentMap
    }

    private fun fetchAnimeFilterPage(
        tab: com.example.data.moviebox.AnimeFilterTab,
        page: Int,
        replace: Boolean
    ) {
        if (tab == com.example.data.moviebox.AnimeFilterTab.ALL) return
        val current = _animeFilterFeeds.value[tab] ?: com.example.data.moviebox.CategoryFeedState()
        if (page == 1 && current.isLoading) return
        if (page > 1 && current.isLoadingMore) return

        updateAnimeFilterFeed(tab) {
            if (page == 1) {
                it.copy(isLoading = it.items.isEmpty() || replace, errorMessage = null)
            } else {
                it.copy(isLoadingMore = true, errorMessage = null)
            }
        }

        viewModelScope.launch {
            try {
                val mappedSort = when (tab) {
                    com.example.data.moviebox.AnimeFilterTab.TOP_ANIME -> "TRENDING_DESC"
                    com.example.data.moviebox.AnimeFilterTab.LATEST -> "START_DATE_DESC"
                    else -> "POPULARITY_DESC"
                }
                val isMovieTab = tab.classify?.contains("Movie", ignoreCase = true) == true ||
                    tab.label.contains("Movie", ignoreCase = true)
                val mapped = animeCatalogRepository.fetchFilteredAnimeRemote(
                    genre = tab.genre,
                    format = if (isMovieTab) "MOVIE" else null,
                    sort = mappedSort,
                    page = page,
                    perPage = 24,
                    hindiOnly = _animeHindiOnly.value
                ).ifEmpty {
                    if (!tab.genre.isNullOrBlank()) {
                        animeCatalogRepository.searchAnime(query = "", genre = tab.genre)
                    } else {
                        animeCatalogRepository.getTrendingAnime(30)
                    }
                }
                updateAnimeFilterFeed(tab) { state ->
                    val seed = if (replace) tab.shelfKey?.let { _animeCategories.value[it] }.orEmpty() else state.items
                    val merged = (seed + mapped).distinctBy { it.id }
                    state.copy(
                        items = merged,
                        currentPage = page,
                        hasMore = mapped.size >= 15,
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = if (merged.isEmpty()) "No ${tab.label} anime available." else null
                    )
                }
            } catch (e: Exception) {
                updateAnimeFilterFeed(tab) { state ->
                    state.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = if (state.items.isEmpty()) "Unable to load ${tab.label}. Tap Retry." else null
                    )
                }
            }
        }
    }

    fun retryHome() {
        if (_selectedHomeCategory.value == com.example.data.moviebox.HomeCategoryTab.ALL) {
            loadHomeScreenData()
        } else {
            refreshActiveHomeCategory()
        }
    }

    fun retryAnime() {
        val activeTab = _selectedAnimeFilter.value
        if (activeTab == com.example.data.moviebox.AnimeFilterTab.ALL) {
            loadAnimeCatalogData(forceRefresh = true)
        } else {
            fetchAnimeFilterPage(activeTab, page = 1, replace = true)
        }
    }

    fun loadAnimeCatalogData(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (_trendingAnime.value.isEmpty() || forceRefresh) {
                _isLoadingAnime.value = true
            }
            _animeError.value = null
            try {
                if (isOffline.value && _trendingAnime.value.isNotEmpty()) {
                    _isLoadingAnime.value = false
                    return@launch
                }

                val hindiOnly = _animeHindiOnly.value

                // Pure Zero-TMDB, zero-scraping catalog: MyDubList + AniList GraphQL (Kitsu fallback)
                val shelves = if (hindiOnly) {
                    animeCatalogRepository.loadHindiShelves(forceRefresh = forceRefresh)
                } else {
                    animeCatalogRepository.loadAllShelves(forceRefresh = forceRefresh)
                }

                val trendingKey = if (hindiOnly) "Trending Hindi Anime" else "Trending Now"
                val latestKey = if (hindiOnly) "Latest Hindi Releases" else "Latest Releases"
                val shelfTrending = shelves[trendingKey].orEmpty()
                val shelfLatest = shelves[latestKey].orEmpty()
                val flattened = shelves.values.flatten().distinctBy { it.id }

                val fallbackPool = if (flattened.isEmpty()) {
                    animeCatalogRepository.getAllAnimationAnime()
                } else {
                    emptyList()
                }
                val allPool = flattened.ifEmpty { fallbackPool }

                if (allPool.isNotEmpty()) {
                    // Hero Carousel strictly uses crisp HD banners from MyDubList + AniList
                    val heroCandidates = shelfTrending.ifEmpty { shelfLatest }.ifEmpty { allPool }
                    _trendingAnime.value = heroCandidates.take(6)
                    _popularAnime.value = shelfLatest.ifEmpty { heroCandidates.drop(4).take(12).ifEmpty { heroCandidates.take(12) } }
                    _featuredAnime.value = heroCandidates.firstOrNull()
                    _animeCategories.value = shelves
                    _allAnimationAnime.value = allPool
                    _tmdbAnimeList.value = emptyList() // Strict Zero-TMDB for Anime tab
                    animeAllGridPage = 1
                    animeAllGridHasMore = true
                    _animeError.value = null
                } else if (_trendingAnime.value.isEmpty()) {
                    _animeError.value = "Unable to load Anime catalog. Check your connection and tap Retry."
                }
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading anime catalog", e)
                if (_trendingAnime.value.isEmpty()) {
                    _animeError.value = "Unable to load Anime catalog. Tap to retry."
                }
            } finally {
                _isLoadingAnime.value = false
            }
        }
    }

    fun refreshAnimeScreenData() {
        val activeTab = _selectedAnimeFilter.value
        if (activeTab != com.example.data.moviebox.AnimeFilterTab.ALL) {
            fetchAnimeFilterPage(activeTab, page = 1, replace = true)
            return
        }
        if (_isRefreshingAnime.value) return
        _isRefreshingAnime.value = true
        _animeError.value = null
        viewModelScope.launch {
            try {
                loadAnimeCatalogData(forceRefresh = true)
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error refreshing anime catalog", e)
            } finally {
                _isRefreshingAnime.value = false
            }
        }
    }

    fun retrySearch() {
        viewModelScope.launch {
            performSearch(_searchQuery.value, _selectedGenre.value, _selectedContentType.value)
        }
    }

    fun retryDetails(id: Int) {
        loadAnimeDetails(id)
    }

    init {
        // Step 1: Immediate local persistent cache hydration (0ms instant startup)
        hydrateFromLocalCache()

        monitorNetworkStatus()
        loadHomeScreenData()
        observeBecauseYouWatched()
        loadAnimeCatalogData()
        loadSearchDiscoveryData()
        listenToCustomConfigs()
        cleanupSeededContinueWatching()
        setupSearchDebounce()
        setupAnimeSearchDebounce()

        // Handle offline cached search load automatically on signal loss
        viewModelScope.launch {
            isOffline.collect { offline ->
                if (offline) {
                    if (_searchResults.value.isEmpty() && _trendingHome.value.isNotEmpty()) {
                        _searchResults.value = _trendingHome.value
                    }
                }
            }
        }
    }

    /**
     * Observes Continue Watching and loads personalized TMDB recommendations strictly
     * once per last-watched TMDB ID (cached in ViewModel RAM; hides cleanly if empty).
     */
    private fun observeBecauseYouWatched() {
        viewModelScope.launch {
            repository.continueWatchingList.collectLatest { list ->
                val lastValid = list
                    .filter { !it.isAnime && it.animeId > 0 }
                    .maxByOrNull { it.lastWatchedAt }

                if (lastValid == null) {
                    lastBecauseYouWatchedKey = null
                    _becauseYouWatched.value = null
                    return@collectLatest
                }

                val isMovie = lastValid.animeId >= 10_000_000
                val tmdbId = if (isMovie) lastValid.animeId - 10_000_000 else lastValid.animeId
                if (tmdbId <= 0) {
                    lastBecauseYouWatchedKey = null
                    _becauseYouWatched.value = null
                    return@collectLatest
                }

                val cacheKey = "${if (isMovie) "movie" else "tv"}_$tmdbId"
                val title = "Because You Watched ${lastValid.title}"

                val cached = becauseYouWatchedCache[cacheKey]
                if (cached != null) {
                    lastBecauseYouWatchedKey = cacheKey
                    _becauseYouWatched.value = if (cached.isNotEmpty()) title to cached else null
                    return@collectLatest
                }

                if (cacheKey == lastBecauseYouWatchedKey && becauseYouWatchedJob?.isActive == true) {
                    return@collectLatest
                }
                lastBecauseYouWatchedKey = cacheKey
                becauseYouWatchedJob?.cancel()
                becauseYouWatchedJob = viewModelScope.launch {
                    val recs = if (isOffline.value) {
                        emptyList()
                    } else {
                        repository.getTmdbRecommendations(tmdbId = tmdbId, isMovie = isMovie)
                            .filter(com.example.data.repository.TmdbHomeFeedBuilder::isLiveAction)
                            .distinctBy { it.id }
                    }
                    becauseYouWatchedCache[cacheKey] = recs
                    if (lastBecauseYouWatchedKey == cacheKey) {
                        _becauseYouWatched.value = if (recs.isNotEmpty()) title to recs else null
                    }
                }
            }
        }
    }

    /**
     * Instantly hydrates Home from persistent TMDB v2 disk cache (rejects legacy 16-shelf caches).
     */
    private fun hydrateFromLocalCache() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cachedHome = homeContentCache.loadFromDisk()
                val isTmdbCache = cachedHome != null &&
                    com.example.data.repository.TmdbHomeFeedBuilder.isTmdbHomeCache(
                        items = cachedHome.trendingHome + cachedHome.heroItems,
                        categories = cachedHome.homeCategories,
                        cacheVersion = cachedHome.cacheVersion
                    )
                if (isTmdbCache && cachedHome != null) {
                    val rebuiltSections = cachedHome.homeCategories.keys.mapIndexed { idx, title ->
                        val resolvedEp = com.example.data.repository.TmdbHomeFeedBuilder.resolveEndpointForTitle(title)?.first
                            ?: "tmdb://cached/$idx"
                        com.example.data.api.DynamicHomeSection(
                            id = "tmdb_cached_$idx",
                            title = title,
                            endpoint = resolvedEp,
                            badge = if (title.contains("Top 10", ignoreCase = true)) "TOP 10" else null,
                            show_crown = title.contains("Top 10", ignoreCase = true) || title.contains("Top Rated", ignoreCase = true),
                            card_type = "STANDARD",
                            enabled = true,
                            tab_name = title.split(" ").take(2).joinToString(" ").take(14),
                            show_in_tabs = true
                        )
                    }
                    val cachedTv = cachedHome.trendingHome.filter { !it.isMovie }
                    _trendingHome.value = cachedHome.trendingHome
                    _popularMovies.value = cachedHome.popularMovies
                    _popularTvShows.value = cachedTv
                    _homeCategories.value = cachedHome.homeCategories
                    _homeSections.value = rebuiltSections
                    _indianStars.value = emptyList()
                    if (cachedHome.iconicCollections.isNotEmpty()) {
                        _iconicCollections.value = cachedHome.iconicCollections
                    }
                    if (cachedHome.heroItems.isNotEmpty()) {
                        _heroItems.value = cachedHome.heroItems
                    }
                    _isLoadingHome.value = false
                }
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error hydrating TMDB home cache", e)
            }
        }
    }

    private fun monitorNetworkStatus() {
        val connectivityManager = getApplication<Application>().getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        
        // Initial check
        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
        val isConnected = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        _isOffline.value = !isConnected

        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isOffline.value = false
                    viewModelScope.launch {
                        if (_searchQuery.value.isNotEmpty() || _selectedGenre.value != null) {
                            performSearch(_searchQuery.value, _selectedGenre.value)
                        } else {
                            loadHomeScreenData()
                        }
                    }
                }

                override fun onLost(network: Network) {
                    val activeNet = connectivityManager.activeNetwork
                    val caps = connectivityManager.getNetworkCapabilities(activeNet)
                    val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    _isOffline.value = !hasInternet
                }
            })
        } catch (e: Exception) {
            android.util.Log.e("AnimeViewModel", "Error registering network observer", e)
        }
    }

    private var immediateSearchJob: kotlinx.coroutines.Job? = null

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun setupSearchDebounce() {
        viewModelScope.launch {
            combine(_searchQuery, _selectedGenre, _selectedContentType) { query, genre, contentType ->
                Triple(query, genre, contentType)
            }
            .debounce { (query, genre, _) ->
                if (query.isBlank() && genre.isNullOrBlank()) 0L else 380L
            }
            .distinctUntilChanged()
            .collectLatest { (query, genre, contentType) ->
                immediateSearchJob?.cancel()
                performSearch(query, genre, contentType)
            }
        }
    }

    fun triggerImmediateSearch(overrideQuery: String? = null) {
        if (overrideQuery != null) {
            _searchQuery.value = overrideQuery
        }
        _isSearchSubmitted.value = true
        val query = _searchQuery.value.trim()
        if (query.isNotEmpty()) {
            addSearchQuery(query)
        }
        immediateSearchJob?.cancel()
        immediateSearchJob = viewModelScope.launch {
            performSearch(_searchQuery.value, _selectedGenre.value, _selectedContentType.value)
        }
    }

    private suspend fun performSearch(query: String, genre: String?, contentType: String = "All") {
        if (query.isBlank() && genre.isNullOrBlank()) {
            _searchResults.value = if (isOffline.value) _trendingHome.value else emptyList()
            _isLoadingSearch.value = false
            _searchError.value = null
            return
        }
        _isLoadingSearch.value = true
        _searchError.value = null

        // Browsing by genre chip on Search Screen (100% TMDB discover)
        if (query.isBlank() && !genre.isNullOrBlank()) {
            try {
                val cachedGenreItems = genreWebseriesCache[genre]
                if (!cachedGenreItems.isNullOrEmpty()) {
                    _searchResults.value = cachedGenreItems
                    _isLoadingSearch.value = false
                    return
                }

                val isMoviesOnly = contentType.equals("Movies", ignoreCase = true) || contentType.equals("Movie", ignoreCase = true)
                val remoteGenre = if (isMoviesOnly) {
                    repository.getRankedMoviesByGenre(genre, page = 1)
                } else {
                    val tvItems = repository.getWebseriesByGenre(genre, page = 1)
                    val movieItems = repository.getRankedMoviesByGenre(genre, page = 1)
                    (tvItems + movieItems).distinctBy { it.id }
                }

                if (remoteGenre.isNotEmpty()) {
                    genreWebseriesCache[genre] = remoteGenre
                    _searchResults.value = remoteGenre
                } else {
                    _searchResults.value = _trendingHome.value
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error searching TMDB genre $genre", e)
                _searchResults.value = _trendingHome.value
            } finally {
                _isLoadingSearch.value = false
            }
            return
        }

        try {
            // 100% TMDB Multi-Search (Movies & TV Shows)
            if (isOffline.value) {
                val localPool = (_trendingHome.value + _homeCategories.value.values.flatten()).distinctBy { it.id }
                _searchResults.value = localPool.filter { item ->
                    item.displayTitle.contains(query, ignoreCase = true) ||
                        item.genres?.any { it.contains(query, ignoreCase = true) } == true
                }
            } else {
                val results = repository.searchAnime(
                    searchQueryText = query,
                    genre = genre,
                    contentType = contentType
                )
                _searchResults.value = results
                _searchError.value = null
            }
        } catch (e: Exception) {
            Loge("AnimeViewModel", "Error searching TMDB for '$query'", e)
            _searchError.value = "Failed to search for '$query'. Check your connection."
        } finally {
            _isLoadingSearch.value = false
        }
    }

    fun loadHomeScreenData() {
        viewModelScope.launch {
            val hasValidTmdbHome = _trendingHome.value.isNotEmpty() &&
                _homeCategories.value.isNotEmpty()

            if (!hasValidTmdbHome) {
                _isLoadingHome.value = true
            } else {
                _isLoadingHome.value = false
            }

            _homeError.value = null

            try {
                if (isOffline.value) {
                    _isLoadingHome.value = false
                    return@launch
                }

                // Fetch fast All Tab TMDB catalog (~8 parallel calls; Movies & TV lazy-load on tab open)
                val feed = com.example.data.repository.TmdbHomeFeedBuilder.fetchHomeFeed(repository)

                if (feed.trendingHome.isNotEmpty() || feed.categories.isNotEmpty()) {
                    _heroItems.value = feed.heroItems
                    _trendingHome.value = feed.trendingHome
                    _popularMovies.value = feed.popularMovies
                    _popularTvShows.value = feed.popularTvShows
                    _homeSections.value = feed.sections
                    _homeCategories.value = feed.categories
                    _tabbedMovieShelves.value = feed.movieSubTabs
                    _tabbedSeriesShelves.value = feed.seriesSubTabs
                    _indianStars.value = feed.trendingStars
                    _homeError.value = null

                    homeContentCache.saveToDisk(
                        com.example.data.local.HomeCachedData(
                            trendingHome = feed.trendingHome,
                            popularMovies = feed.popularMovies,
                            homeCategories = feed.categories,
                            heroItems = feed.heroItems,
                            iconicCollections = _iconicCollections.value,
                            cacheVersion = com.example.data.repository.TmdbHomeFeedBuilder.HOME_CACHE_VERSION,
                            timestamp = System.currentTimeMillis()
                        )
                    )

                    if (_iconicCollections.value.isEmpty()) {
                        loadIconicCollectionsAsync(forceReload = false)
                    }
                } else if (_trendingHome.value.isEmpty() && _homeCategories.value.isEmpty()) {
                    _homeError.value = "Unable to load TMDB catalog. Tap to retry."
                }
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading TMDB home screen data", e)
                if (_trendingHome.value.isEmpty() && _homeCategories.value.isEmpty()) {
                    _homeError.value = "Network error: Unable to load movies and shows. Tap to retry."
                }
            } finally {
                _isLoadingHome.value = false
            }
        }
    }

    private fun loadIconicCollectionsAsync(forceReload: Boolean) {
        if (!forceReload && (_iconicCollections.value.isNotEmpty() || iconicCollectionsJob?.isActive == true)) {
            return
        }
        iconicCollectionsJob?.cancel()
        iconicCollectionsJob = viewModelScope.launch {
            try {
                val collections = com.example.data.repository.TmdbHomeFeedBuilder.fetchIconicCollections(repository)
                if (collections.isNotEmpty()) {
                    _iconicCollections.value = collections
                    homeContentCache.saveToDisk(
                        com.example.data.local.HomeCachedData(
                            trendingHome = _trendingHome.value,
                            popularMovies = _popularMovies.value,
                            homeCategories = _homeCategories.value,
                            heroItems = _heroItems.value,
                            iconicCollections = collections,
                            cacheVersion = com.example.data.repository.TmdbHomeFeedBuilder.HOME_CACHE_VERSION,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            } catch (e: Exception) {
                Log.w("AnimeViewModel", "Iconic collections fetch failed: ${e.message}")
            }
        }
    }

    fun refreshHomeScreenData() {
        if (_isRefreshingHome.value) return
        _isRefreshingHome.value = true
        _homeError.value = null
        viewModelScope.launch {
            try {
                android.util.Log.d("AnimeViewModel", "Manual pull-to-refresh triggered on HomeScreen: fetching fresh TMDB catalog")
                val feed = com.example.data.repository.TmdbHomeFeedBuilder.fetchHomeFeed(repository)
                if (feed.trendingHome.isNotEmpty() || feed.categories.isNotEmpty()) {
                    _heroItems.value = feed.heroItems
                    _trendingHome.value = feed.trendingHome
                    _popularMovies.value = feed.popularMovies
                    _popularTvShows.value = feed.popularTvShows
                    _homeSections.value = feed.sections
                    _homeCategories.value = feed.categories
                    _tabbedMovieShelves.value = feed.movieSubTabs
                    _tabbedSeriesShelves.value = feed.seriesSubTabs
                    _indianStars.value = feed.trendingStars
                    _homeError.value = null
                    genreWebseriesCache.clear()
                    becauseYouWatchedCache.clear()

                    homeContentCache.saveToDisk(
                        com.example.data.local.HomeCachedData(
                            trendingHome = feed.trendingHome,
                            popularMovies = feed.popularMovies,
                            homeCategories = feed.categories,
                            heroItems = feed.heroItems,
                            iconicCollections = _iconicCollections.value,
                            cacheVersion = com.example.data.repository.TmdbHomeFeedBuilder.HOME_CACHE_VERSION,
                            timestamp = System.currentTimeMillis()
                        )
                    )

                    loadIconicCollectionsAsync(forceReload = true)
                } else if (_trendingHome.value.isEmpty() && _homeCategories.value.isEmpty()) {
                    _homeError.value = "Failed to refresh TMDB catalog. Check your connection."
                }
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error during manual TMDB home refresh", e)
                if (_trendingHome.value.isEmpty() && _homeCategories.value.isEmpty()) {
                    _homeError.value = "Failed to refresh content. Check your network connection."
                }
            } finally {
                _isRefreshingHome.value = false
            }
        }
    }

    private fun applyTmdbInteractiveShelves(
        categories: Map<String, List<Anime>>,
        heroItems: List<Anime>,
        trendingHome: List<Anime>,
        popularMovies: List<Anime>,
        popularTvShows: List<Anime>
    ) {
        fun findCat(vararg needles: String): List<Anime> {
            for (needle in needles) {
                val match = categories.entries.firstOrNull { it.key.contains(needle, ignoreCase = true) }?.value
                if (!match.isNullOrEmpty()) return match
            }
            return emptyList()
        }

        val movieTabs = LinkedHashMap<String, List<Anime>>()
        movieTabs["Cinema"] = findCat("New in Cinema", "Cinema").ifEmpty { popularMovies.take(12) }
        movieTabs["TOP Movies"] = popularMovies.ifEmpty { trendingHome.filter { it.isMovie } }.take(15)
        movieTabs["Bollywood"] = findCat("Bollywood").ifEmpty { popularMovies.take(12) }
        movieTabs["South Indian"] = findCat("South Indian", "South")
        movieTabs["Hollywood"] = findCat("Hollywood")
        movieTabs["Hindi Dub"] = (findCat("Bollywood") + findCat("South Indian")).distinctBy { it.id }
        _tabbedMovieShelves.value = movieTabs

        val seriesTabs = LinkedHashMap<String, List<Anime>>()
        seriesTabs["Top Series"] = popularTvShows.ifEmpty { trendingHome.filter { !it.isMovie } }.take(15)
        seriesTabs["New Release"] = findCat("On The Air")
        seriesTabs["Indian Drama"] = findCat("Indian Drama")
        seriesTabs["K-Drama"] = findCat("Original K-Dramas", "K-Drama")
        seriesTabs["Western TV"] = findCat("Original Western TV", "Western")
        seriesTabs["Reality-TV"] = emptyList()
        seriesTabs["C-Drama"] = findCat("Original C-Dramas", "C-Drama")
        _tabbedSeriesShelves.value = seriesTabs

        val topDisplayedIds = (
            heroItems.map { it.id } +
                categories["Top 10 Trending in India"].orEmpty().map { it.id } +
                movieTabs["Cinema"].orEmpty().take(8).map { it.id }
            ).toSet()
        val unseenSeed = (trendingHome.drop(10) + popularMovies + popularTvShows)
            .distinctBy { it.id }
            .filterNot { it.id in topDisplayedIds }
            .ifEmpty { (trendingHome + popularMovies).distinctBy { it.id } }

        if (unseenSeed.isNotEmpty()) {
            _mostTrendingGridItems.value = unseenSeed
            mostTrendingPage = 1
            _hasMoreMostTrending.value = true
        }
    }

    fun loadInlineMovieSubTab(subTab: String) {
        val current = _tabbedMovieShelves.value[subTab].orEmpty()
        if (current.size >= 8) return
        viewModelScope.launch {
            try {
                val fetched = com.example.data.repository.TmdbHomeFeedBuilder.fetchMovieSubTab(repository, subTab)
                if (fetched.isNotEmpty()) {
                    val updated = _tabbedMovieShelves.value.toMutableMap()
                    updated[subTab] = (current + fetched).distinctBy { it.id }
                    _tabbedMovieShelves.value = updated
                }
            } catch (_: Exception) {}
        }
    }

    fun loadInlineSeriesSubTab(subTab: String) {
        val current = _tabbedSeriesShelves.value[subTab].orEmpty()
        if (current.size >= 8) return
        viewModelScope.launch {
            try {
                val fetched = com.example.data.repository.TmdbHomeFeedBuilder.fetchSeriesSubTab(repository, subTab)
                if (fetched.isNotEmpty()) {
                    val updated = _tabbedSeriesShelves.value.toMutableMap()
                    updated[subTab] = (current + fetched).distinctBy { it.id }
                    _tabbedSeriesShelves.value = updated
                }
            } catch (_: Exception) {}
        }
    }

    fun loadMoreMostTrendingHome() {
        if (_isLoadingMoreMostTrending.value || !_hasMoreMostTrending.value) return
        if (_mostTrendingGridItems.value.size >= 120) {
            _hasMoreMostTrending.value = false
            return
        }
        _isLoadingMoreMostTrending.value = true
        viewModelScope.launch {
            try {
                val nextPage = mostTrendingPage + 1
                val fetched = repository.getTrendingAllWeek(page = nextPage)
                if (fetched.isEmpty()) {
                    _hasMoreMostTrending.value = false
                } else {
                    val merged = (_mostTrendingGridItems.value + fetched).distinctBy { it.id }
                    if (merged.size == _mostTrendingGridItems.value.size) {
                        _hasMoreMostTrending.value = false
                    } else {
                        _mostTrendingGridItems.value = merged
                        mostTrendingPage = nextPage
                    }
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingMoreMostTrending.value = false
            }
        }
    }

    fun searchAnime(query: String, genre: String? = null) {
        _searchQuery.value = query
        _selectedGenre.value = genre
        if (query.isBlank() && genre.isNullOrBlank()) {
            _searchResults.value = emptyList()
            _isLoadingSearch.value = false
            _isSearchSubmitted.value = false
            _searchError.value = null
        } else {
            // Instantly show loading spinner for active searches
            _isLoadingSearch.value = true
        }
    }

    fun selectGenre(genre: String?) {
        _selectedGenre.value = genre
        searchAnime(_searchQuery.value, genre)
    }

    fun switchMovieBoxDub(dub: com.example.data.moviebox.MovieBoxDubVariant): Int {
        return _selectedAnimeDetails.value?.id ?: 0
    }

    fun loadAnimeDetails(id: Int, source: String = "auto") {
        viewModelScope.launch {
            _isLoadingDetails.value = true
            _selectedAnimeDetails.value = null
            _localWatchlistItem.value = null
            _seasonEpisodes.value = emptyList()
            _detailsSimilarAnime.value = emptyList()
            _movieBoxDubs.value = emptyList()
            _detailsError.value = null

            try {
                val details = when (source.lowercase()) {
                    "home" -> repository.getAnimeDetails(id)
                    "anime" -> animeCatalogRepository.getAnimeDetails(id)
                    else -> {
                        if (animeCatalogRepository.isWorkerAnime(id)) {
                            animeCatalogRepository.getAnimeDetails(id) ?: repository.getAnimeDetails(id)
                        } else {
                            repository.getAnimeDetails(id) ?: animeCatalogRepository.getAnimeDetails(id)
                        }
                    }
                }
                _selectedAnimeDetails.value = details
                if (details == null) {
                    _detailsError.value = "Could not load title details. Please try again."
                }
                
                // If it is a TV/anime series, pre-fetch/cache standard Season 1 episodes list so it loads faster
                if (details != null && !details.isMovie) {
                    val seasonNum = details.seasons?.firstOrNull { it.season_number > 0 }?.season_number
                        ?: details.seasonsData?.keys?.mapNotNull { it.toIntOrNull() }?.minOrNull()
                        ?: 1
                    loadSeasonEpisodes(details.id, seasonNum)
                }

                // Sync with local database watchlist
                checkLocalWatchlistStatus(id)

                // Load More Like This (strictly for legacy TMDB items or when available)
                if (details != null && !animeCatalogRepository.isWorkerAnime(details.id)) {
                    loadTmdbSimilar(details)
                }
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error loading details: $id", e)
                _detailsError.value = "Failed to load title details. Check your internet connection."
            } finally {
                _isLoadingDetails.value = false
            }
        }
    }

    private fun loadTmdbSimilar(anime: Anime) {
        viewModelScope.launch {
            _isLoadingSimilar.value = true
            try {
                val similar = repository.getTmdbSimilar(anime.id, anime.isMovie, anime.displayTitle)
                _detailsSimilarAnime.value = similar
            } catch (e: Exception) {
                Log.e("AnimeViewModel", "Error fetching TMDB similar", e)
            } finally {
                _isLoadingSimilar.value = false
            }
        }
    }

    fun loadSeasonEpisodes(tvId: Int, seasonNumber: Int) {
        viewModelScope.launch {
            _isLoadingEpisodes.value = true
            try {

                // If it's an anime title, fetch from local cached seasonsData with zero network call
                val animeItem = animeCatalogRepository.getAnimeDetails(tvId)
                val episodes = if (animeItem != null) {
                    animeCatalogRepository.getSeasonEpisodes(tvId, seasonNumber)
                } else {
                    val cleanSeriesId = if (tvId >= 10_000_000) tvId - 10_000_000 else tvId
                    repository.getSeasonEpisodes(cleanSeriesId, seasonNumber)
                }
                _seasonEpisodes.value = episodes
            } catch (e: Exception) {
                Loge("AnimeViewModel", "Error fetching season episodes: Series $tvId Season $seasonNumber", e)
            } finally {
                _isLoadingEpisodes.value = false
            }
        }
    }

    fun checkLocalWatchlistStatus(id: Int) {
        viewModelScope.launch {
            val localItem = repository.getAnimeFromDatabase(id)
            _localWatchlistItem.value = localItem
        }
    }

    // Local Watchlist Actions
    fun adjustWatchlist(anime: Anime, status: String, forceType: String? = null) {
        viewModelScope.launch {
            val resolvedType = when {
                !forceType.isNullOrBlank() -> forceType
                animeCatalogRepository.isWorkerAnime(anime.id) ||
                !anime.rawId.isNullOrBlank() ||
                anime.seasonsData != null ||
                (anime.id < 10_000_000 && anime.status?.lowercase() != "tv" && anime.status?.lowercase() != "movie") -> "anime"
                anime.id >= 10_000_000 || anime.status?.lowercase() == "movie" -> "movie"
                anime.status?.lowercase() == "tv" -> "tv"
                else -> "anime"
            }

            val existing = repository.getAnimeFromDatabase(anime.id)
            if (existing != null) {
                // Update status of existing item
                repository.updateWatchlistStatus(anime.id, status)
                if (existing.type != resolvedType) {
                    val updated = existing.copy(type = resolvedType, status = status)
                    repository.saveToWatchlist(updated)
                }
            } else {
                // Insert new item
                val entity = AnimeEntity(
                    id = anime.id,
                    title = anime.displayTitle,
                    coverImage = anime.coverImage.displayImage,
                    bannerImage = anime.bannerImage,
                    type = resolvedType,
                    status = status,
                    episodeProgress = 0,
                    totalEpisodes = anime.episodes,
                    score = (anime.averageScore ?: 0) / 10.0
                )
                repository.saveToWatchlist(entity)
            }
            checkLocalWatchlistStatus(anime.id)
        }
    }

    fun updateEpisodeProgress(id: Int, progress: Int) {
        viewModelScope.launch {
            val current = repository.getAnimeFromDatabase(id)
            if (current != null) {
                val safeProgress = if (current.totalEpisodes != null) {
                    progress.coerceIn(0, current.totalEpisodes)
                } else {
                    progress.coerceAtLeast(0)
                }
                repository.updateWatchlistProgress(id, safeProgress)
                checkLocalWatchlistStatus(id)
            }
        }
    }

    fun updateWatchlistStatus(id: Int, status: String) {
        viewModelScope.launch {
            repository.updateWatchlistStatus(id, status)
            checkLocalWatchlistStatus(id)
        }
    }

    fun removeFromWatchlist(id: Int) {
        viewModelScope.launch {
            repository.deleteFromWatchlistById(id)
            _localWatchlistItem.value = null
        }
    }

    fun clearWatchlist() {
        viewModelScope.launch {
            repository.clearWatchlist()
            _localWatchlistItem.value = null
        }
    }

    fun savePlaybackProgress(
        animeId: Int,
        title: String,
        coverImage: String,
        bannerImage: String?,
        episodeNumber: Int,
        episodeTitle: String,
        progressSeconds: Int,
        totalSeconds: Int,
        playerType: String? = null
    ) {
        viewModelScope.launch {
            val detail = animeCatalogRepository.getAnimeDetails(animeId) ?: repository.getAnimeDetails(animeId)

            val isAnim = detail?.genres?.any { it.equals("Animation", ignoreCase = true) } == true
                || detail?.isHindiDubbed == true
                || animeCatalogRepository.getAnimeDetails(animeId) != null
                || (animeId == 21 || animeId == 11061)

            val existing = repository.getContinueWatchingById(animeId)
            // Prevent zeroing out existing progress if user just briefly started playback
            if (existing != null && existing.episodeNumber == episodeNumber && progressSeconds <= 2 && existing.progressSeconds > 15) {
                return@launch
            }

            val prefs = getApplication<Application>().getSharedPreferences("aniflux_profile_prefs", android.content.Context.MODE_PRIVATE)
            val effectivePlayerType = when {
                !playerType.isNullOrBlank() -> playerType
                !existing?.playerType.isNullOrBlank() -> existing!!.playerType
                else -> prefs.getString("anime_provider_$animeId", null)
                    ?: prefs.getString("preferred_player_type", null)
                    ?: (com.example.data.api.CloudflareConfigManager.serversFlow.value.keys.firstOrNull() ?: "")
            }
            try {
                prefs.edit()
                    .putString("anime_provider_$animeId", effectivePlayerType)
                    .putString("preferred_player_type", effectivePlayerType)
                    .apply()
            } catch (_: Exception) {}

            val effectiveCover = if (coverImage.isNotBlank()) coverImage else (detail?.coverImage?.displayImage ?: "")
            val effectiveBanner = if (!bannerImage.isNullOrBlank()) bannerImage else detail?.bannerImage
            val effectiveTitle = if (title.isNotBlank()) title else (detail?.displayTitle ?: "Title #$animeId")
            val effectiveTotal = if (totalSeconds > 0) totalSeconds else (existing?.totalSeconds ?: 1440)

            val entity = ContinueWatchingEntity(
                animeId = animeId,
                title = effectiveTitle,
                coverImage = effectiveCover,
                bannerImage = effectiveBanner,
                episodeNumber = episodeNumber,
                episodeTitle = episodeTitle,
                progressSeconds = progressSeconds,
                totalSeconds = effectiveTotal,
                isAnime = isAnim,
                lastWatchedAt = System.currentTimeMillis(),
                playerType = effectivePlayerType
            )
            repository.saveContinueWatching(entity)

            // Automatically transition to COMPLETED in local watchlist if watched >= 90%
            if (effectiveTotal > 0 && progressSeconds >= effectiveTotal * 0.9) {
                val existingAnime = repository.getAnimeFromDatabase(animeId)
                if (existingAnime != null) {
                    repository.updateWatchlistStatus(animeId, "COMPLETED")
                    if (existingAnime.episodeProgress < episodeNumber) {
                        repository.updateWatchlistProgress(animeId, episodeNumber)
                    }
                } else {
                    val completedType = when {
                        animeCatalogRepository.isWorkerAnime(animeId) || animeId < 10_000_000 -> "anime"
                        effectiveTotal > 5000 -> "movie"
                        else -> "tv"
                    }
                    val completedWatchlistEntity = com.example.data.local.AnimeEntity(
                        id = animeId,
                        title = effectiveTitle,
                        coverImage = effectiveCover,
                        bannerImage = effectiveBanner,
                        type = completedType,
                        status = "COMPLETED",
                        episodeProgress = episodeNumber,
                        totalEpisodes = episodeNumber,
                        score = 7.5
                    )
                    repository.saveToWatchlist(completedWatchlistEntity)
                }
                checkLocalWatchlistStatus(animeId)
            }
        }
    }

    fun deleteContinueWatching(animeId: Int) {
        viewModelScope.launch {
            repository.deleteContinueWatchingById(animeId)
        }
    }

    fun clearContinueWatching() {
        viewModelScope.launch {
            try {
                val prefs = getApplication<Application>().getSharedPreferences("aniflux_profile_prefs", android.content.Context.MODE_PRIVATE)
                prefs.edit().putBoolean("has_cleared_continue_watching", true).apply()
            } catch (_: Exception) {}
            repository.clearContinueWatching()
        }
    }

    private fun cleanupSeededContinueWatching() {
        viewModelScope.launch {
            try {
                val currentList = repository.continueWatchingList.first()
                for (item in currentList) {
                    val isOnePieceSeed = item.animeId == 21 && (item.episodeNumber == 1015 || item.title.contains("One Piece", ignoreCase = true))
                    val isHxhSeed = item.animeId == 11061 && (item.episodeNumber == 131 || item.title.contains("Hunter", ignoreCase = true))
                    val isDummySunrise = item.animeId == 11109999 || item.title.contains("The Last Sunrise", ignoreCase = true)
                    val isDummyAot = item.animeId == 16498 && item.episodeNumber == 15 && item.progressSeconds == 720
                    if (isOnePieceSeed || isHxhSeed || isDummySunrise || isDummyAot) {
                        repository.deleteContinueWatchingById(item.animeId)
                        try {
                            val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                            if (uid != null) {
                                com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                    .collection("users").document(uid)
                                    .collection("continue_watching").document(item.animeId.toString())
                                    .delete()
                            }
                        } catch (_: Exception) {}
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("AnimeViewModel", "Error cleaning up seeded Continue Watching", e)
            }
        }
    }

    private fun listenToCustomConfigs() {
        val database = com.example.data.ProfileSyncManager.getFirebaseDatabaseInstance() ?: return
        try {
            database.getReference("configs/heroCarousel").addValueEventListener(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                    if (snapshot.exists()) {
                        val customList = mutableListOf<Anime>()
                        for (child in snapshot.children) {
                            try {
                                val id = child.child("id").getValue(Long::class.java)?.toInt() ?: continue
                                val engTitle = child.child("title/english").getValue(String::class.java)
                                val romTitle = child.child("title/romaji").getValue(String::class.java) ?: engTitle
                                val natTitle = child.child("title/native").getValue(String::class.java) ?: engTitle
                                val titleObj = AnimeTitle(romaji = romTitle, english = engTitle, native = natTitle)

                                val coverLarge = child.child("coverImage/large").getValue(String::class.java)
                                val coverExtraLarge = child.child("coverImage/extraLarge").getValue(String::class.java) ?: coverLarge
                                val coverObj = CoverImage(large = coverLarge, extraLarge = coverExtraLarge)

                                val bannerImage = child.child("bannerImage").getValue(String::class.java)
                                val desc = child.child("description").getValue(String::class.java)
                                val score = child.child("averageScore").getValue(Long::class.java)?.toInt() ?: 80
                                
                                val genresList = mutableListOf<String>()
                                child.child("genres").children.forEach { gSnap ->
                                    gSnap.getValue(String::class.java)?.let { genresList.add(it) }
                                }
                                val statusStr = child.child("status").getValue(String::class.java) ?: "FINISHED"

                                val anime = Anime(
                                    id = id,
                                    title = titleObj,
                                    coverImage = coverObj,
                                    bannerImage = bannerImage,
                                    description = desc,
                                    seasonYear = 2026,
                                    episodes = 12,
                                    duration = 24,
                                    averageScore = score,
                                    genres = if (genresList.isNotEmpty()) genresList else listOf("Action"),
                                    status = statusStr
                                )
                                customList.add(anime)
                            } catch (e: Exception) {
                                android.util.Log.e("AnimeViewModel", "Error parsing custom firebase anime", e)
                            }
                        }
                        if (customList.isNotEmpty()) {
                            _trendingAnime.value = customList
                            _featuredAnime.value = customList.firstOrNull()
                        }
                    }
                }

                override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                    android.util.Log.w("AnimeViewModel", "Failed to listen to heroCarousel: ${error.message}")
                }
            })
        } catch (e: Exception) {
            android.util.Log.e("AnimeViewModel", "Error setting up custom hero config listener", e)
        }
    }

    private fun Loge(tag: String, message: String, throwable: Throwable) {
        android.util.Log.e(tag, message, throwable)
    }
}
