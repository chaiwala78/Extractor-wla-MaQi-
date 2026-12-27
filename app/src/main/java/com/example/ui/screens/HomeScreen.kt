package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ContinueWatchingEntity
import com.example.data.model.Anime
import com.example.ui.components.*
import com.example.ui.theme.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.luminance
import com.example.data.moviebox.CategoryFeedState
import com.example.data.moviebox.HomeCategoryTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    featuredAnime: Anime?,
    trendingList: List<Anime>,
    homeCategories: Map<String, List<Anime>>,
    homeSections: List<com.example.data.api.DynamicHomeSection> = emptyList(),
    heroItems: List<Anime> = emptyList(),
    continueWatchingList: List<ContinueWatchingEntity>,
    watchlist: List<com.example.data.local.AnimeEntity> = emptyList(),
    curatedCollections: List<com.example.data.api.CuratedCollection> = emptyList(),
    franchiseList: List<com.example.data.api.FranchiseItem> = emptyList(),
    selectedCategory: HomeCategoryTab = HomeCategoryTab.ALL,
    categoryFeed: CategoryFeedState = CategoryFeedState(),
    indianStars: List<com.example.data.moviebox.MovieBoxCastMember> = emptyList(),
    tabbedMovieShelves: Map<String, List<Anime>> = emptyMap(),
    tabbedSeriesShelves: Map<String, List<Anime>> = emptyMap(),
    mostTrendingGridItems: List<Anime> = emptyList(),
    isLoadingMoreMostTrending: Boolean = false,
    hasMoreMostTrending: Boolean = true,
    onCategorySelect: (HomeCategoryTab) -> Unit = {},
    onLoadMoreCategory: () -> Unit = {},
    onUpdateLanguageFilter: (HomeCategoryTab, com.example.data.moviebox.LanguageCatalogFilter) -> Unit = { _, _ -> },
    onUpdateTvFilter: (com.example.data.moviebox.TvCatalogFilter) -> Unit = {},
    onShortTvSortSelect: (String) -> Unit = {},
    onInlineMovieSubTabSelect: (String) -> Unit = {},
    onInlineSeriesSubTabSelect: (String) -> Unit = {},
    onLoadMoreMostTrending: () -> Unit = {},
    isLoading: Boolean,
    isRefreshing: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onAnimeClick: (Int) -> Unit,
    onPlayDemo: (Anime) -> Unit,
    onContinueWatchingPlay: (ContinueWatchingEntity) -> Unit = {},
    onDeleteContinueWatching: (ContinueWatchingEntity) -> Unit = {},
    onToggleWatchlist: ((Anime) -> Unit)? = null,
    onSearchShortcut: () -> Unit,
    onSearchShortcutWithQuery: (String) -> Unit = {},
    onSeeAllClick: (String, List<Anime>) -> Unit = { _, _ -> },
    onOttPlatformClick: ((String) -> Unit)? = null,
    onCuratedCollectionClick: (String) -> Unit = {},
    onFranchiseClick: (com.example.data.api.FranchiseItem) -> Unit = {},
    onScrollChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val triggerHaptic = rememberHapticFeedback()
    val themeColor = LocalThemeColor.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // ZONE1: Automatically sync Cloudflare Worker & KV configuration for Home Screen & Embeds
    LaunchedEffect(Unit) {
        try {
            val hasUpdates = com.example.data.api.CloudflareConfigManager.syncWorkerConfig(context)
            if (hasUpdates) {
                onRefresh()
            }
        } catch (_: Exception) {}
    }

    var peekedMedia by remember { mutableStateOf<Anime?>(null) }

    val isTvFilteredMode = selectedCategory == HomeCategoryTab.SERIES && categoryFeed.tvFilter.hasActiveFilter

    BackHandler(enabled = selectedCategory != HomeCategoryTab.ALL) {
        if (isTvFilteredMode) {
            onUpdateTvFilter(com.example.data.moviebox.TvCatalogFilter())
        } else {
            onCategorySelect(HomeCategoryTab.ALL)
        }
    }

    CompositionLocalProvider(
        LocalSeeAllClick provides onSeeAllClick,
        LocalPosterPeekCallback provides { media -> peekedMedia = media }
    ) {
        if (selectedCategory == HomeCategoryTab.ALL && isLoading && trendingList.isEmpty() && homeCategories.isEmpty()) {
            HomeScreenSkeleton(modifier = modifier)
        } else if (selectedCategory == HomeCategoryTab.ALL && errorMessage != null && trendingList.isEmpty() && homeCategories.values.all { it.isEmpty() }) {
            GlobalErrorView(
                title = "Couldn't Load Movies & Series",
                message = errorMessage ?: "Unable to fetch content. Please check your network and try again.",
                onRetry = onRetry,
                secondaryActionLabel = "Search Titles",
                onSecondaryAction = onSearchShortcut,
                modifier = modifier
            )
        } else {
            val lazyListState = rememberLazyListState()
            val watchlistIds = remember(watchlist) { watchlist.map { it.id }.toSet() }

            var previousIndex by remember { mutableIntStateOf(lazyListState.firstVisibleItemIndex) }
            var previousOffset by remember { mutableIntStateOf(lazyListState.firstVisibleItemScrollOffset) }

            LaunchedEffect(selectedCategory, isTvFilteredMode) {
                lazyListState.scrollToItem(0)
            }

            LaunchedEffect(
                lazyListState,
                selectedCategory,
                categoryFeed.items.size,
                categoryFeed.hasMore,
                categoryFeed.isLoadingMore,
                mostTrendingGridItems.size,
                hasMoreMostTrending,
                isLoadingMoreMostTrending
            ) {
                snapshotFlow {
                    val lastVisible = lazyListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    val total = lazyListState.layoutInfo.totalItemsCount
                    Triple(
                        lazyListState.firstVisibleItemIndex to lazyListState.firstVisibleItemScrollOffset,
                        lastVisible,
                        total
                    )
                }.collect { (pos, lastVisible, total) ->
                    val (currIndex, currOffset) = pos
                    if (currIndex == 0 && currOffset <= 30) {
                        AppThemeConfig.setCompactScrolled(false)
                    } else if (currIndex > previousIndex || (currIndex == previousIndex && currOffset > previousOffset + 10)) {
                        AppThemeConfig.setCompactScrolled(true)
                    } else if (currIndex < previousIndex || (currIndex == previousIndex && currOffset < previousOffset - 10)) {
                        AppThemeConfig.setCompactScrolled(false)
                    }
                    previousIndex = currIndex
                    previousOffset = currOffset

                    if (total > 0 && lastVisible >= total - 5) {
                        if (selectedCategory == HomeCategoryTab.ALL) {
                            if (hasMoreMostTrending && !isLoadingMoreMostTrending) {
                                onLoadMoreMostTrending()
                            }
                        } else if (
                            categoryFeed.hasMore &&
                            !categoryFeed.isLoading &&
                            !categoryFeed.isLoadingMore
                        ) {
                            onLoadMoreCategory()
                        }
                    }
                }
            }

            val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val floatingHeaderHeight = statusBarTopPadding + 56.dp
            val heroTabsTopInset = floatingHeaderHeight + 4.dp

            var activeHeroImageUrl by remember(selectedCategory) { mutableStateOf<String?>(null) }
            val ambientColor = rememberAmbientArtworkColor(imageUrl = activeHeroImageUrl)

            val heroScrollOffsetPx by remember {
                derivedStateOf {
                    if (lazyListState.firstVisibleItemIndex == 0) {
                        lazyListState.firstVisibleItemScrollOffset
                    } else {
                        800
                    }
                }
            }

            val pullRefreshState = rememberPullToRefreshState()
            val overscrollStretchScale = 1f + (pullRefreshState.distanceFraction * 0.16f).coerceIn(0f, 0.25f)

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(com.example.ui.theme.MaQiDesign.Background)
            ) {
                // Dynamic cinema ambient glow synced to the active Hero slide
                MaQiAmbientCanvasGlow(
                    ambientColor = ambientColor,
                    scrollOffsetPx = heroScrollOffsetPx,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        triggerHaptic()
                        onRefresh()
                    },
                    state = pullRefreshState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_pull_to_refresh"),
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = pullRefreshState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = floatingHeaderHeight),
                            containerColor = Color(0xFF1E1E24),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                ) {
                val carouselPool = remember(heroItems, trendingList) {
                    if (heroItems.isNotEmpty()) {
                        heroItems
                    } else {
                        trendingList.sortedWith(
                            compareByDescending<Anime> { it.originalLanguage?.lowercase() == "hi" }
                                .thenByDescending { it.isHindiDubbed }
                                .thenByDescending { it.genres?.any { g -> g.contains("Bollywood", ignoreCase = true) || g.contains("India", ignoreCase = true) } == true }
                                .thenByDescending { it.description?.contains("Bollywood", ignoreCase = true) == true || it.description?.contains("India", ignoreCase = true) == true }
                        ).take(6)
                    }
                }

                val sectionsToDisplay = remember(homeSections, homeCategories) {
                    val raw = if (homeSections.isNotEmpty()) {
                        homeSections
                    } else {
                        com.example.data.api.CloudflareConfigManager.currentHomeSections
                    }
                    raw.filter { it.enabled }
                }

                val collectionsToRender = remember(curatedCollections) {
                    val raw = if (curatedCollections.isNotEmpty()) curatedCollections else com.example.data.api.CloudflareConfigManager.currentCuratedCollections
                    raw.filter { it.enabled }
                }

                val activeFranchises = remember(franchiseList) {
                    val raw = if (franchiseList.isNotEmpty()) franchiseList else com.example.data.api.CloudflareConfigManager.currentFranchiseItems
                    raw.filter { it.enabled }
                }

                val onSeeAllClickLocal = LocalSeeAllClick.current

                // Precompute resolved categories outside the LazyColumn builder to prevent GC allocations on scroll
                val resolvedHomeCategories = remember(sectionsToDisplay, homeCategories) {
                    val result = mutableListOf<Triple<com.example.data.api.DynamicHomeSection, List<Anime>, CustomCardType>>()

                    sectionsToDisplay.forEach { section ->
                        val list = homeCategories[section.title] ?: homeCategories[section.id] ?: emptyList()
                        if (list.isNotEmpty()) {
                            val cardType = when (section.card_type.uppercase()) {
                                "SMALL" -> CustomCardType.SMALL
                                "REEL" -> CustomCardType.REEL
                                else -> CustomCardType.STANDARD
                            }
                            result.add(Triple(section, list, cardType))
                        }
                    }
                    result
                }

                // Exact MovieBox India Home shelf grouping matching the official app order 1:1
                fun shelfByKey(vararg needles: String): Pair<String, List<Anime>>? {
                    for (n in needles) {
                        val entry = homeCategories.entries.firstOrNull { (k, v) ->
                            v.isNotEmpty() && k.contains(n, ignoreCase = true)
                        }
                        if (entry != null) return entry.key to entry.value
                    }
                    return null
                }

                val kDramaShelf = remember(homeCategories) { shelfByKey("Original K-Dramas", "K-Drama") }
                val hotShortTvShelf = remember(homeCategories) { shelfByKey("Hot Short TV", "Short") }
                val trendingNowShelf = remember(homeCategories) { shelfByKey("Trending Now") }
                val freeNowShelf = remember(homeCategories) { shelfByKey("Free Now", "Free Hindi") }
                val comingSoonList = remember(homeCategories) {
                    shelfByKey("Coming Soon")?.second.orEmpty()
                }
                val lowerOrderedShelves = remember(homeCategories) {
                    val isAnimatedShelf: (String) -> Boolean = { key ->
                        val lower = key.lowercase()
                        lower.contains("anime") ||
                            lower.contains("animat") ||
                            lower.contains("cartoon") ||
                            lower.contains("kids") ||
                            lower.contains("family movies")
                    }
                    val orderedKeys = listOf(
                        "Original C-Dramas",
                        "Cinema",
                        "Bollywood",
                        "South Indian",
                        "Original Western TV",
                        "Hollywood",
                        "Indian Drama"
                    )
                    val picked = mutableListOf<Pair<String, List<Anime>>>()
                    val used = mutableSetOf<String>()
                    listOfNotNull(
                        kDramaShelf?.first,
                        hotShortTvShelf?.first,
                        trendingNowShelf?.first,
                        freeNowShelf?.first
                    ).forEach { used.add(it.lowercase()) }
                    used.add("coming soon")
                    used.add("top 10 trending in india")

                    orderedKeys.forEach { target ->
                        val found = homeCategories.entries.firstOrNull { (k, v) ->
                            v.isNotEmpty() && k.lowercase() !in used && !isAnimatedShelf(k) &&
                                (k.equals(target, ignoreCase = true) || k.contains(target, ignoreCase = true))
                        }
                        if (found != null) {
                            picked.add(found.key to found.value)
                            used.add(found.key.lowercase())
                        }
                    }
                    // Append any remaining authentic live-action shelves from MovieBox /home
                    homeCategories.entries.forEach { (k, v) ->
                        if (v.isNotEmpty() && k.lowercase() !in used && !isAnimatedShelf(k) && !k.contains("Top 10", ignoreCase = true)) {
                            picked.add(k to v)
                            used.add(k.lowercase())
                        }
                    }
                    picked
                }

                val popularMixItems = remember(trendingList, mostTrendingGridItems) {
                    (trendingList.take(12).ifEmpty { mostTrendingGridItems.take(12) }).distinctBy { it.id }
                }

                val movieSubTabOrder = remember {
                    listOf("Cinema", "TOP Movies", "Bollywood", "South Indian", "Hollywood", "Hindi Dub")
                }
                val seriesSubTabOrder = remember {
                    listOf("Top Series", "New Release", "Indian Drama", "K-Drama", "Western TV", "Reality-TV", "C-Drama")
                }

                val heroCategoryMap = remember(carouselPool, homeCategories, trendingList) {
                    carouselPool.associate { media ->
                        val matched = homeCategories.entries.firstOrNull { (_, list) ->
                            list.any { it.id == media.id || (it.effectiveTmdbId != null && it.effectiveTmdbId == media.effectiveTmdbId) }
                        }
                        val title = when {
                            matched != null -> matched.key
                            media.genres?.isNotEmpty() == true -> {
                                val g = media.genres.first()
                                val genreMatched = homeCategories.entries.firstOrNull { it.key.contains(g, ignoreCase = true) }
                                genreMatched?.key ?: "Top Trending Week"
                            }
                            else -> "Top Trending Week"
                        }
                        val list = matched?.value?.takeIf { it.isNotEmpty() } ?: trendingList
                        media.id to Pair(title, list)
                    }
                }

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (selectedCategory == HomeCategoryTab.ALL) {
                        // ==========================================
                        // HERO CAROUSEL (Original Full-Bleed Edge-to-Edge Banner + Ambient Glow + Parallax + Stretch)
                        // ==========================================
                        if (carouselPool.isNotEmpty()) {
                            item(key = "hero_carousel", contentType = "hero_carousel") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(410.dp + statusBarTopPadding)
                                        .graphicsLayer {
                                            if (lazyListState.firstVisibleItemIndex <= 1) {
                                                val scrollOffset = lazyListState.firstVisibleItemScrollOffset.toFloat()
                                                translationY = (scrollOffset * 0.35f).coerceAtMost(160f)
                                                alpha = (1f - (scrollOffset / 600f)).coerceIn(0.2f, 1f)
                                                val s = (1f - (scrollOffset / 3000f)).coerceIn(0.92f, 1f)
                                                scaleX = s
                                                scaleY = s
                                            }
                                        }
                                ) {
                                    HomeHeroCarousel(
                                        featuredList = carouselPool,
                                        onMediaClick = onAnimeClick,
                                        onPlayDemo = onPlayDemo,
                                        categoryMap = heroCategoryMap,
                                        onSeeAllClick = onSeeAllClickLocal,
                                        sections = sectionsToDisplay,
                                        homeCategories = homeCategories,
                                        verticalParallaxOffsetPx = heroScrollOffsetPx.toFloat(),
                                        overscrollStretchScale = overscrollStretchScale,
                                        tabsTopInsetPadding = heroTabsTopInset,
                                        watchlistIds = watchlistIds,
                                        onToggleWatchlist = onToggleWatchlist,
                                        onActiveHeroImageChanged = { activeHeroImageUrl = it },
                                        showOverlayTabs = false
                                    )

                                    HomeHeroTextTabBar(
                                        selectedCategory = selectedCategory,
                                        onSelectCategory = { tab ->
                                            triggerHaptic()
                                            onCategorySelect(tab)
                                        },
                                        isFloatingOverHero = true,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(top = heroTabsTopInset)
                                    )
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                            }
                        } else {
                            item(key = "hero_fallback_pills", contentType = "pills") {
                                Spacer(modifier = Modifier.height(heroTabsTopInset))
                                HomeHeroTextTabBar(
                                    selectedCategory = selectedCategory,
                                    onSelectCategory = { tab ->
                                        triggerHaptic()
                                        onCategorySelect(tab)
                                    },
                                    isFloatingOverHero = false
                                )
                            }
                        }

                        // ==========================================
                        // CONTINUE WATCHING
                        // ==========================================
                        if (continueWatchingList.isNotEmpty()) {
                            item(key = "continue_watching", contentType = "continue_watching") {
                                ContinueWatchingSection(
                                    continueWatchingList = continueWatchingList,
                                    onPlayClick = onContinueWatchingPlay,
                                    onDeleteClick = onDeleteContinueWatching
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                        }

                        // ==========================================
                        // OTT PLATFORMS SECTION
                        // ==========================================
                        item(key = "ott_platforms", contentType = "ott_platforms") {
                            OttPlatformsSection(
                                onPlatformClick = { platformName ->
                                    if (onOttPlatformClick != null) {
                                        onOttPlatformClick(platformName)
                                    } else {
                                        onSeeAllClickLocal(platformName, emptyList())
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // ==========================================
                        // 1. TABBED RANKED SHELF: TRENDING MOVIES
                        // ==========================================
                        if (tabbedMovieShelves.values.any { it.isNotEmpty() }) {
                            item(key = "tabbed_trending_movies", contentType = "tabbed_ranked_shelf") {
                                TabbedRankedShelfSection(
                                    sectionTitle = "Trending Movies",
                                    tabOrder = movieSubTabOrder,
                                    tabItemsMap = tabbedMovieShelves,
                                    onSubTabSelected = onInlineMovieSubTabSelect,
                                    onAnimeClick = onAnimeClick,
                                    onSeeAllClick = onSeeAllClickLocal
                                )
                            }
                        }

                        // ==========================================
                        // 2. TABBED RANKED SHELF: TRENDING TV SERIES
                        // ==========================================
                        if (tabbedSeriesShelves.values.any { it.isNotEmpty() }) {
                            item(key = "tabbed_trending_series", contentType = "tabbed_ranked_shelf") {
                                TabbedRankedShelfSection(
                                    sectionTitle = "Trending TV Series",
                                    tabOrder = seriesSubTabOrder,
                                    tabItemsMap = tabbedSeriesShelves,
                                    onSubTabSelected = onInlineSeriesSubTabSelect,
                                    onAnimeClick = onAnimeClick,
                                    onSeeAllClick = onSeeAllClickLocal
                                )
                            }
                        }

                        // ==========================================
                        // 3. ORIGINAL K-DRAMAS (Mini Landscape Shelf)
                        // ==========================================
                        if (kDramaShelf != null) {
                            item(key = "mb_kdramas", contentType = "mini_landscape_shelf") {
                                CompactMiniLandscapeShelfRow(
                                    title = kDramaShelf.first,
                                    items = kDramaShelf.second,
                                    onAnimeClick = onAnimeClick,
                                    onSeeAllClick = onSeeAllClickLocal
                                )
                            }
                        }

                        // ==========================================
                        // 4. CATEGORIES QUICK STRIP + INDIA RANKING CHARTS
                        // ==========================================
                        item(key = "home_categories_quick_strip", contentType = "categories_strip") {
                            HomeCategoriesQuickStrip(
                                onCategoryTabSelect = { tab -> onCategorySelect(tab) },
                                onQuickSeeAllClick = { label -> onSeeAllClickLocal(label, emptyList()) }
                            )
                        }
                        item(key = "home_ranking_charts_strip", contentType = "ranking_charts") {
                            IndiaRankingChartsStrip(
                                charts = remember {
                                    listOf(
                                        "Top India Today" to "india_today",
                                        "Trending Movies" to "movies",
                                        "Best Web Series" to "series",
                                        "Top Rated Global" to "top_rated",
                                        "Action Hits" to "action"
                                    )
                                },
                                onChartClick = { title, _ ->
                                    onSeeAllClickLocal(title, mostTrendingGridItems.take(30))
                                }
                            )
                        }

                        // ==========================================
                        // 5. HOT SHORT TV / TRENDING NOW / FREE NOW!
                        // ==========================================
                        if (hotShortTvShelf != null) {
                            item(key = "mb_hot_short_tv", contentType = "mini_landscape_shelf") {
                                CompactMiniLandscapeShelfRow(
                                    title = hotShortTvShelf.first,
                                    items = hotShortTvShelf.second,
                                    onAnimeClick = onAnimeClick,
                                    onSeeAllClick = onSeeAllClickLocal
                                )
                            }
                        }
                        if (trendingNowShelf != null) {
                            item(key = "mb_trending_now", contentType = "stacked_compact_shelf") {
                                StackedCompactShelfRow(
                                    title = trendingNowShelf.first,
                                    items = trendingNowShelf.second,
                                    onAnimeClick = onAnimeClick,
                                    onSeeAllClick = onSeeAllClickLocal
                                )
                            }
                        }
                        if (freeNowShelf != null) {
                            item(key = "mb_free_now", contentType = "clean_shelf") {
                                MovieBoxCleanShelfRow(
                                    title = freeNowShelf.first,
                                    items = freeNowShelf.second,
                                    onAnimeClick = onAnimeClick,
                                    onSeeAllClick = onSeeAllClickLocal
                                )
                            }
                        }

                        // ==========================================
                        // 6. COMING SOON (Calendar Date Pill + Remind Me)
                        // ==========================================
                        if (comingSoonList.isNotEmpty()) {
                            item(key = "section_coming_soon", contentType = "coming_soon") {
                                ComingSoonShelfSection(
                                    items = comingSoonList,
                                    watchlistIds = watchlistIds,
                                    onAnimeClick = onAnimeClick,
                                    onToggleRemind = onToggleWatchlist
                                )
                            }
                        }

                        // ==========================================
                        // 7. INDIAN STARS (Live MovieBox CDN Portraits)
                        // ==========================================
                        if (indianStars.isNotEmpty()) {
                            item(key = "section_indian_stars", contentType = "indian_stars") {
                                IndianStarsStripSection(
                                    stars = indianStars,
                                    onStarClick = { starName -> onSearchShortcutWithQuery(starName) }
                                )
                            }
                        }

                        // ==========================================
                        // 8. MIXED SHELVES (ALTERNATING CLEAN, STACKED & MINI-LANDSCAPE FOR RHYTHM)
                        // ==========================================
                        lowerOrderedShelves.forEachIndexed { idx, (shelfTitle, shelfItems) ->
                            item(key = "mb_lower_$shelfTitle", contentType = "clean_shelf_$idx") {
                                when {
                                    idx == 1 && shelfItems.size >= 6 -> StackedCompactShelfRow(
                                        title = shelfTitle,
                                        items = shelfItems,
                                        onAnimeClick = onAnimeClick,
                                        onSeeAllClick = onSeeAllClickLocal
                                    )
                                    idx == 3 && shelfItems.size >= 4 -> CompactMiniLandscapeShelfRow(
                                        title = shelfTitle,
                                        items = shelfItems,
                                        onAnimeClick = onAnimeClick,
                                        onSeeAllClick = onSeeAllClickLocal
                                    )
                                    else -> MovieBoxCleanShelfRow(
                                        title = shelfTitle,
                                        items = shelfItems,
                                        onAnimeClick = onAnimeClick,
                                        onSeeAllClick = onSeeAllClickLocal
                                    )
                                }
                            }
                        }

                        // ==========================================
                        // 9. POPULAR MOVIE AND TV SERIES (Square Mix Strip)
                        // ==========================================
                        if (popularMixItems.isNotEmpty()) {
                            item(key = "mb_popular_mix", contentType = "popular_mix") {
                                PopularMixSquareRow(
                                    items = popularMixItems,
                                    onAnimeClick = onAnimeClick
                                )
                            }
                        }

                        // ==========================================
                        // 10. MOST TRENDING — ENDLESS 3-COLUMN DISCOVERY GRID
                        // ==========================================
                        if (mostTrendingGridItems.isNotEmpty()) {
                            item(key = "most_trending_grid_header", contentType = "header") {
                                Text(
                                    text = "Most Trending",
                                    color = PureWhite,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }

                            val trendingRows = mostTrendingGridItems.chunked(3)
                            itemsIndexed(
                                items = trendingRows,
                                key = { rowIdx, row -> "most_trending_row_${rowIdx}_${row.firstOrNull()?.id ?: 0}" },
                                contentType = { _, _ -> "most_trending_3col_row" }
                            ) { _, rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { media ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            HomeCategoryGridCard(
                                                anime = media,
                                                onClick = { onAnimeClick(media.id) }
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            if (isLoadingMoreMostTrending) {
                                item(key = "most_trending_loading_more", contentType = "loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = themeColor,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (selectedCategory.isLanguageCatalogTab) {
                        // ==========================================
                        // LANGUAGE FILTER CATALOG TABS (Hindi / Tamil / Telugu)
                        // Exact MovieBox 1:1: No Hero -> Sub-type tabs -> Genre/Country/Year filters -> 3-col Grid
                        // ==========================================
                        item(key = "lang_tabs_${selectedCategory.name}", contentType = "pills") {
                            Spacer(modifier = Modifier.height(heroTabsTopInset))
                            HomeHeroTextTabBar(
                                selectedCategory = selectedCategory,
                                onSelectCategory = { tab ->
                                    triggerHaptic()
                                    onCategorySelect(tab)
                                },
                                isFloatingOverHero = false
                            )
                        }

                        item(key = "lang_filter_header_${selectedCategory.name}", contentType = "lang_filter") {
                            LanguageCatalogFilterHeader(
                                tab = selectedCategory,
                                filter = categoryFeed.languageFilter,
                                onFilterChange = { updated ->
                                    onUpdateLanguageFilter(selectedCategory, updated)
                                }
                            )
                        }

                        if (categoryFeed.isLoading && categoryFeed.items.isEmpty()) {
                            item(key = "lang_loading_${selectedCategory.name}", contentType = "loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = Color(0xFF00C853),
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else if (categoryFeed.items.isEmpty()) {
                            item(key = "lang_empty_${selectedCategory.name}", contentType = "error") {
                                GlobalErrorView(
                                    title = "No ${selectedCategory.label} Titles Found",
                                    message = categoryFeed.errorMessage ?: "Try clearing or changing your Genre, Country, or Year filters.",
                                    onRetry = {
                                        onUpdateLanguageFilter(
                                            selectedCategory,
                                            categoryFeed.languageFilter.copy(genre = null, country = null, year = null)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                )
                            }
                        } else {
                            val langTag = selectedCategory.languageBadgeLabel ?: selectedCategory.label
                            val gridRows = categoryFeed.items.chunked(3)
                            itemsIndexed(
                                items = gridRows,
                                key = { rowIdx, row -> "lang_row_${selectedCategory.name}_${rowIdx}_${row.firstOrNull()?.id ?: 0}" },
                                contentType = { _, _ -> "lang_3col_row" }
                            ) { _, rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { media ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            LanguageCatalogPosterCard(
                                                anime = media,
                                                languageTag = langTag,
                                                onClick = { onAnimeClick(media.id) }
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            if (categoryFeed.isLoadingMore) {
                                item(key = "lang_loading_more_${selectedCategory.name}", contentType = "loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = Color(0xFF00C853),
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (selectedCategory == HomeCategoryTab.SHORT_TV) {
                        // ==========================================
                        // SHORT TV TAB (Exact MovieBox 1:1)
                        // Centered vertical portrait carousel + Latest/Hottest/All chips + Clean shelves + Grid
                        // ==========================================
                        item(key = "short_tv_tabs", contentType = "pills") {
                            Spacer(modifier = Modifier.height(heroTabsTopInset))
                            HomeHeroTextTabBar(
                                selectedCategory = selectedCategory,
                                onSelectCategory = { tab ->
                                    triggerHaptic()
                                    onCategorySelect(tab)
                                },
                                isFloatingOverHero = false
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        val shortHeroList = categoryFeed.heroItems.ifEmpty { categoryFeed.items.take(8) }
                        if (shortHeroList.isNotEmpty()) {
                            item(key = "short_tv_hero", contentType = "short_tv_hero") {
                                ShortTvHeroCarousel(
                                    items = shortHeroList,
                                    onAnimeClick = onAnimeClick,
                                    onPlayClick = onPlayDemo,
                                    onActiveHeroImageChanged = { activeHeroImageUrl = it }
                                )
                            }
                        }

                        item(key = "short_tv_chips", contentType = "short_tv_chips") {
                            ShortTvQuickChipsBar(
                                selectedSort = categoryFeed.shortTvSort,
                                onSelectSort = { sortLabel -> onShortTvSortSelect(sortLabel) }
                            )
                        }

                        if (categoryFeed.isLoading && categoryFeed.shelves.isEmpty() && categoryFeed.items.isEmpty()) {
                            item(key = "short_tv_loading", contentType = "loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = themeColor,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else {
                            categoryFeed.shelves.entries.forEach { (shelfTitle, shelfItems) ->
                                if (shelfItems.isNotEmpty()) {
                                    item(
                                        key = "short_shelf_$shelfTitle",
                                        contentType = "clean_shelf"
                                    ) {
                                        MovieBoxCleanShelfRow(
                                            title = shelfTitle,
                                            items = shelfItems,
                                            onAnimeClick = onAnimeClick,
                                            onSeeAllClick = onSeeAllClickLocal
                                        )
                                    }
                                }
                            }

                            if (categoryFeed.items.isNotEmpty()) {
                                item(key = "short_grid_header", contentType = "header") {
                                    Text(
                                        text = when (categoryFeed.shortTvSort) {
                                            "Latest" -> "Latest ShortTV"
                                            "Hottest" -> "Hottest ShortTV"
                                            else -> "More ShortTV"
                                        },
                                        color = PureWhite,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }

                                val gridRows = categoryFeed.items.chunked(3)
                                itemsIndexed(
                                    items = gridRows,
                                    key = { rowIdx, row -> "short_row_${rowIdx}_${row.firstOrNull()?.id ?: 0}" },
                                    contentType = { _, _ -> "category_3col_row" }
                                ) { _, rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { media ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                HomeCategoryGridCard(
                                                    anime = media,
                                                    onClick = { onAnimeClick(media.id) }
                                                )
                                            }
                                        }
                                        repeat(3 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }

                                if (categoryFeed.isLoadingMore) {
                                    item(key = "short_loading_more", contentType = "loading_more") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = themeColor,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (isTvFilteredMode) {
                        // ==========================================
                        // MOVIEBOX TV SERIES FILTERED CATALOG MODE
                        // Exact /web/tv-series: Sort (ForYou/Hottest/Latest) + Genre/Country/Language/Year + 3-col Grid
                        // ==========================================
                        item(key = "tv_filtered_tabs", contentType = "pills") {
                            Spacer(modifier = Modifier.height(heroTabsTopInset))
                            HomeHeroTextTabBar(
                                selectedCategory = selectedCategory,
                                onSelectCategory = { tab ->
                                    triggerHaptic()
                                    onCategorySelect(tab)
                                },
                                isFloatingOverHero = false
                            )
                        }

                        item(key = "tv_filtered_bar", contentType = "tv_filter_bar") {
                            TvCatalogFilterBar(
                                filter = categoryFeed.tvFilter,
                                onFilterChange = onUpdateTvFilter
                            )
                        }

                        if (categoryFeed.isLoading && categoryFeed.items.isEmpty()) {
                            item(key = "tv_filtered_loading", contentType = "loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = themeColor,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else if (categoryFeed.items.isEmpty()) {
                            item(key = "tv_filtered_empty", contentType = "error") {
                                GlobalErrorView(
                                    title = "No TV Series Found",
                                    message = categoryFeed.errorMessage ?: "Try changing or resetting your Genre, Country, Language, or Year filters.",
                                    onRetry = {
                                        onUpdateTvFilter(com.example.data.moviebox.TvCatalogFilter())
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                )
                            }
                        } else {
                            val gridRows = categoryFeed.items.chunked(3)
                            itemsIndexed(
                                items = gridRows,
                                key = { rowIdx, row -> "tv_filtered_row_${rowIdx}_${row.firstOrNull()?.id ?: 0}" },
                                contentType = { _, _ -> "tv_filtered_3col_row" }
                            ) { _, rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { media ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            TvCatalogPosterCard(
                                                anime = media,
                                                activeLanguageBadge = categoryFeed.tvFilter.classify,
                                                onClick = { onAnimeClick(media.id) }
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            if (categoryFeed.isLoadingMore) {
                                item(key = "tv_filtered_loading_more", contentType = "loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = themeColor,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // ==========================================
                        // RICH CATEGORY HUBS (Movie, TV, Kids, Indian) — Exact MovieBox India 1:1
                        // ==========================================
                        val hubHeroList = if (selectedCategory.hasHeroBanner) {
                            categoryFeed.heroItems.ifEmpty { categoryFeed.items.take(6) }
                        } else {
                            emptyList()
                        }

                        if (hubHeroList.isNotEmpty()) {
                            item(key = "cat_hero_${selectedCategory.name}", contentType = "hero_carousel") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(410.dp + statusBarTopPadding)
                                        .graphicsLayer {
                                            if (lazyListState.firstVisibleItemIndex <= 1) {
                                                val scrollOffset = lazyListState.firstVisibleItemScrollOffset.toFloat()
                                                translationY = (scrollOffset * 0.35f).coerceAtMost(160f)
                                                alpha = (1f - (scrollOffset / 600f)).coerceIn(0.2f, 1f)
                                                val s = (1f - (scrollOffset / 3000f)).coerceIn(0.92f, 1f)
                                                scaleX = s
                                                scaleY = s
                                            }
                                        }
                                ) {
                                    HomeHeroCarousel(
                                        featuredList = hubHeroList,
                                        onMediaClick = onAnimeClick,
                                        onPlayDemo = onPlayDemo,
                                        onSeeAllClick = onSeeAllClickLocal,
                                        verticalParallaxOffsetPx = heroScrollOffsetPx.toFloat(),
                                        overscrollStretchScale = overscrollStretchScale,
                                        tabsTopInsetPadding = heroTabsTopInset,
                                        watchlistIds = watchlistIds,
                                        onToggleWatchlist = onToggleWatchlist,
                                        onActiveHeroImageChanged = { activeHeroImageUrl = it },
                                        showOverlayTabs = false
                                    )

                                    HomeHeroTextTabBar(
                                        selectedCategory = selectedCategory,
                                        onSelectCategory = { tab ->
                                            triggerHaptic()
                                            onCategorySelect(tab)
                                        },
                                        isFloatingOverHero = true,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(top = heroTabsTopInset)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        } else {
                            item(key = "cat_fallback_pills_${selectedCategory.name}", contentType = "pills") {
                                Spacer(modifier = Modifier.height(heroTabsTopInset))
                                HomeHeroTextTabBar(
                                    selectedCategory = selectedCategory,
                                    onSelectCategory = { tab ->
                                        triggerHaptic()
                                        onCategorySelect(tab)
                                    },
                                    isFloatingOverHero = false
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        // For TV tab: place Trending TV Series right below Hero (original MaQi flow)
                        if (selectedCategory == HomeCategoryTab.SERIES && tabbedSeriesShelves.values.any { it.isNotEmpty() }) {
                            item(key = "tv_tab_trending_series", contentType = "tabbed_ranked_shelf") {
                                TabbedRankedShelfSection(
                                    sectionTitle = "Trending TV Series",
                                    tabOrder = seriesSubTabOrder,
                                    tabItemsMap = tabbedSeriesShelves,
                                    onSubTabSelected = onInlineSeriesSubTabSelect,
                                    onAnimeClick = onAnimeClick,
                                    onSeeAllClick = onSeeAllClickLocal
                                )
                            }
                        }

                        // MovieBox TV Series interactive filter bar (Sort + Genre / Country / Language / Year)
                        if (selectedCategory == HomeCategoryTab.SERIES) {
                            item(key = "tv_hub_filter_bar", contentType = "tv_filter_bar") {
                                TvCatalogFilterBar(
                                    filter = categoryFeed.tvFilter,
                                    onFilterChange = onUpdateTvFilter
                                )
                            }
                        }

                        // Per-tab Categories Strip (Movie, TV, Indian)
                        if (selectedCategory.categoryQuickChips.isNotEmpty()) {
                            item(key = "cat_quick_strip_${selectedCategory.name}", contentType = "tab_categories") {
                                TabCategoriesStrip(
                                    tabLabel = selectedCategory.label,
                                    genres = selectedCategory.categoryQuickChips,
                                    onGenreClick = { genreQuery ->
                                        if (selectedCategory == HomeCategoryTab.SERIES) {
                                            if (genreQuery.startsWith("All", ignoreCase = true)) {
                                                onUpdateTvFilter(categoryFeed.tvFilter.copy(genre = null, sort = "Hottest"))
                                            } else {
                                                onUpdateTvFilter(categoryFeed.tvFilter.copy(genre = genreQuery))
                                            }
                                        } else {
                                            onSeeAllClickLocal(genreQuery, emptyList())
                                        }
                                    }
                                )
                            }
                        }

                        // Inline Ranked Sub-Tab Shelf inside Movie tab
                        if (selectedCategory == HomeCategoryTab.MOVIES && tabbedMovieShelves.values.any { it.isNotEmpty() }) {
                            item(key = "movie_tab_trending_movies", contentType = "tabbed_ranked_shelf") {
                                TabbedRankedShelfSection(
                                    sectionTitle = "Trending Movies",
                                    tabOrder = movieSubTabOrder,
                                    tabItemsMap = tabbedMovieShelves,
                                    onSubTabSelected = onInlineMovieSubTabSelect,
                                    onAnimeClick = onAnimeClick,
                                    onSeeAllClick = onSeeAllClickLocal
                                )
                            }
                        }

                        if (categoryFeed.isLoading && categoryFeed.shelves.isEmpty() && categoryFeed.items.isEmpty()) {
                            item(key = "cat_loading_${selectedCategory.name}", contentType = "loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = themeColor,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else if (categoryFeed.errorMessage != null && categoryFeed.shelves.isEmpty() && categoryFeed.items.isEmpty()) {
                            item(key = "cat_error_${selectedCategory.name}", contentType = "error") {
                                GlobalErrorView(
                                    title = "Couldn't Load ${selectedCategory.label}",
                                    message = categoryFeed.errorMessage,
                                    onRetry = onRefresh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                )
                            }
                        } else {
                            if (selectedCategory == HomeCategoryTab.SERIES) {
                                // Iconic Indian Originals strip (MaQi square spotlight aesthetic)
                                val iconicIndian = (tabbedSeriesShelves["Indian Drama"].orEmpty() +
                                    categoryFeed.shelves["Indian Action & Thrillers"].orEmpty() +
                                    categoryFeed.shelves["Laugh Out Loud Comedies"].orEmpty())
                                    .distinctBy { it.id }
                                if (iconicIndian.size >= 3) {
                                    item(key = "tv_iconic_indian", contentType = "iconic_strip") {
                                        MaQiIconicSeriesStrip(
                                            title = "Iconic Indian Originals",
                                            subtitle = "Must-Watch Desi Series",
                                            items = iconicIndian,
                                            onAnimeClick = onAnimeClick,
                                            onSeeAllClick = onSeeAllClickLocal
                                        )
                                    }
                                }

                                val tvShelfEntries = categoryFeed.shelves.entries
                                    .filter { it.value.isNotEmpty() }
                                    .toList()

                                // First batch of shelves (Indian Action, Comedies, On Air)
                                tvShelfEntries.take(3).forEach { (shelfTitle, shelfItems) ->
                                    item(
                                        key = "cat_shelf_SERIES_$shelfTitle",
                                        contentType = "clean_shelf"
                                    ) {
                                        MovieBoxCleanShelfRow(
                                            title = shelfTitle,
                                            items = shelfItems,
                                            onAnimeClick = onAnimeClick,
                                            onSeeAllClick = onSeeAllClickLocal
                                        )
                                    }
                                }

                                // Original MaQi Editorial Series Spotlight Card midway through feed
                                val heroFirstId = hubHeroList.firstOrNull()?.id
                                val spotlightSeries = (iconicIndian +
                                    tabbedSeriesShelves["Top Series"].orEmpty() +
                                    categoryFeed.items)
                                    .distinctBy { it.id }
                                    .firstOrNull { it.id != heroFirstId && (!it.bannerImage.isNullOrBlank() || it.coverImage.displayImage.isNotBlank()) }
                                if (spotlightSeries != null) {
                                    item(key = "tv_editorial_spotlight_${spotlightSeries.id}", contentType = "spotlight_card") {
                                        MaQiSeriesSpotlightCard(
                                            anime = spotlightSeries,
                                            onAnimeClick = onAnimeClick,
                                            onPlayClick = onPlayDemo
                                        )
                                    }
                                }

                                // Second batch of shelves (Hindi Dubbed, Fantasy & Sci-Fi, Romance)
                                tvShelfEntries.drop(3).take(3).forEach { (shelfTitle, shelfItems) ->
                                    item(
                                        key = "cat_shelf_SERIES_$shelfTitle",
                                        contentType = "clean_shelf"
                                    ) {
                                        MovieBoxCleanShelfRow(
                                            title = shelfTitle,
                                            items = shelfItems,
                                            onAnimeClick = onAnimeClick,
                                            onSeeAllClick = onSeeAllClickLocal
                                        )
                                    }
                                }

                                // Iconic Western Classics strip
                                val iconicWestern = (tabbedSeriesShelves["Western TV"].orEmpty() +
                                    categoryFeed.shelves["Dark Crime & Anti-Heroes"].orEmpty() +
                                    categoryFeed.shelves["Historical & Time Epics"].orEmpty())
                                    .distinctBy { it.id }
                                if (iconicWestern.size >= 3) {
                                    item(key = "tv_iconic_western", contentType = "iconic_strip") {
                                        MaQiIconicSeriesStrip(
                                            title = "Iconic Western Classics",
                                            subtitle = "Global Binge Picks",
                                            items = iconicWestern,
                                            onAnimeClick = onAnimeClick,
                                            onSeeAllClick = onSeeAllClickLocal
                                        )
                                    }
                                }

                                // Remaining TV shelves (Crime, History, Superheroes, K-Drama, Trending TV Now)
                                tvShelfEntries.drop(6).forEach { (shelfTitle, shelfItems) ->
                                    item(
                                        key = "cat_shelf_SERIES_$shelfTitle",
                                        contentType = "clean_shelf"
                                    ) {
                                        MovieBoxCleanShelfRow(
                                            title = shelfTitle,
                                            items = shelfItems,
                                            onAnimeClick = onAnimeClick,
                                            onSeeAllClick = onSeeAllClickLocal
                                        )
                                    }
                                }
                            } else {
                                // Clean MovieBox Horizontal Shelves (Movie / Kids / Indian)
                                categoryFeed.shelves.entries.forEach { (shelfTitle, shelfItems) ->
                                    if (shelfItems.isNotEmpty()) {
                                        item(
                                            key = "cat_shelf_${selectedCategory.name}_$shelfTitle",
                                            contentType = "clean_shelf"
                                        ) {
                                            MovieBoxCleanShelfRow(
                                                title = shelfTitle,
                                                items = shelfItems,
                                                onAnimeClick = onAnimeClick,
                                                onSeeAllClick = onSeeAllClickLocal
                                            )
                                        }
                                    }
                                }
                            }

                            // Endless 3-Column Discovery Grid
                            if (categoryFeed.items.isNotEmpty()) {
                                item(key = "cat_grid_header_${selectedCategory.name}", contentType = "header") {
                                    Text(
                                        text = "More ${selectedCategory.label}",
                                        color = PureWhite,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }

                                val gridRows = categoryFeed.items.chunked(3)
                                itemsIndexed(
                                    items = gridRows,
                                    key = { rowIdx, row -> "cat_row_${selectedCategory.name}_${rowIdx}_${row.firstOrNull()?.id ?: 0}" },
                                    contentType = { _, _ -> "category_3col_row" }
                                ) { _, rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { media ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                HomeCategoryGridCard(
                                                    anime = media,
                                                    onClick = { onAnimeClick(media.id) }
                                                )
                                            }
                                        }
                                        repeat(3 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }

                                if (categoryFeed.isLoadingMore) {
                                    item(key = "cat_loading_more_${selectedCategory.name}", contentType = "loading_more") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = themeColor,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bottom_padding", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }
                }

                // Floating Translucent Search Header over Hero (solid dark scrim automatically on non-hero / filtered tabs)
                val headerScrollOffset = if (!selectedCategory.hasHeroBanner || selectedCategory == HomeCategoryTab.SHORT_TV || isTvFilteredMode) {
                    600
                } else {
                    heroScrollOffsetPx
                }
                PersistentSearchBar(
                    query = "",
                    onQueryChange = { q -> onSearchShortcutWithQuery(q) },
                    isLoading = false,
                    onClearQuery = {},
                    showLogo = true,
                    currentRoute = "home",
                    scrollOffset = headerScrollOffset,
                    onSearch = onSearchShortcut,
                    onSearchBarClick = onSearchShortcut,
                    isFloatingOverHero = true,
                    ambientColor = ambientColor,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        // Section-Aware Long-Press 3D Poster Peek & Shuffle Preview Modal (Home Movies & Series)
        MaQiPosterPeekDialog(
            anime = peekedMedia,
            isAnimeSection = false,
            onDismiss = { peekedMedia = null },
            onPlayNow = { media -> onPlayDemo(media) },
            onOpenDetails = { media -> onAnimeClick(media.id) }
        )
    }
}

/**
 * High-performance scroll-triggered fluid entrance wrapper.
 * Hardware-accelerated slide-up + fade-in spring transition.
 */
@Composable
fun ScrollAnimatedSection(
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    content: @Composable () -> Unit
) {
    // 60/120 FPS buttery smooth rendering for 4GB RAM budget processors
    Box(modifier = modifier) {
        content()
    }
}




@Composable
fun CuratedCollectionsSliderSection(
    collections: List<com.example.data.api.CuratedCollection>,
    onCollectionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = rememberHapticFeedback()
    val validCollections = remember(collections) {
        if (collections.isNotEmpty()) collections else com.example.data.api.CloudflareConfigManager.currentCuratedCollections
    }

    if (validCollections.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Curated Collections",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MazzardFontFamily
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val curatedCarouselState = rememberLazyListState()
        LazyRow(
            state = curatedCarouselState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(validCollections, key = { it.id }, contentType = { "curated_collection_card" }) { item ->
                val themeColor = remember(item.theme_color) {
                    try {
                        Color(android.graphics.Color.parseColor(item.theme_color ?: "#E50914"))
                    } catch (e: Exception) {
                        BrandRed
                    }
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepGrey),
                    border = BorderStroke(1.dp, themeColor.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .width(220.dp)
                        .height(126.dp)
                        .bouncyClickable(pressedScale = 0.95f) {
                            onCollectionClick(item.id)
                        }
                        .testTag("curated_collection_${item.id}")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Background fallback gradient
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            themeColor.copy(alpha = 0.4f),
                                            DeepGrey,
                                            Color.Black
                                        )
                                    )
                                )
                        )

                        if (!item.banner_image.isNullOrBlank()) {
                            AsyncImage(
                                model = item.banner_image,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Gradient Scrim for crisp text legibility
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.2f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.9f)
                                        )
                                    )
                                )
                        )

                        // Bottom Title & Subtitle with Badge
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (!item.badge.isNullOrBlank()) {
                                CardBadgeOverlay(
                                    badgeText = item.badge,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val subtitleText = item.subtitle?.takeIf { !it.contains(Regex("\\d+")) } ?: "Curated Spotlight"
                            Text(
                                text = subtitleText,
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryPillBar(
    selectedCategory: HomeCategoryTab,
    onSelectCategory: (HomeCategoryTab) -> Unit,
    isFloatingOverHero: Boolean = false,
    modifier: Modifier = Modifier
) {
    val themeColor = LocalThemeColor.current
    val onTheme = if (themeColor.luminance() > 0.55f) Color.Black else Color.White
    val rowState = rememberLazyListState()
    val tabs = remember { HomeCategoryTab.entries }

    LaunchedEffect(selectedCategory) {
        val idx = tabs.indexOf(selectedCategory)
        if (idx >= 0) {
            rowState.animateScrollToItem((idx - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(if (isFloatingOverHero) Color.Transparent else PureBlack)
            .testTag("home_category_pill_bar")
    ) {
        items(tabs, key = { it.name }) { tab ->
            val isSelected = tab == selectedCategory
            val bgColor by animateColorAsState(
                targetValue = when {
                    isSelected -> themeColor
                    isFloatingOverHero -> Color(0xFF0D0F16).copy(alpha = 0.54f)
                    else -> Color(0xFF17171D)
                },
                animationSpec = tween(200),
                label = "home_pill_bg_${tab.name}"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) onTheme else Color.White.copy(alpha = if (isFloatingOverHero) 0.92f else 0.82f),
                animationSpec = tween(200),
                label = "home_pill_text_${tab.name}"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isSelected -> themeColor
                    isFloatingOverHero -> Color.White.copy(alpha = 0.24f)
                    else -> Color.White.copy(alpha = 0.12f)
                },
                animationSpec = tween(200),
                label = "home_pill_border_${tab.name}"
            )

            Surface(
                onClick = { onSelectCategory(tab) },
                shape = RoundedCornerShape(50),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("home_category_pill_${tab.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = textColor,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontFamily = MazzardFontFamily,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryGridCard(
    anime: Anime,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.95f) { onClick() }
            .testTag("home_cat_card_${anime.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF17171D))
                .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
        ) {
            AsyncImage(
                model = anime.coverImage.displayImage,
                contentDescription = anime.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            anime.averageScore?.takeIf { it > 0 }?.let { score ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                ) {
                    Text(
                        text = "★ ${String.format(java.util.Locale.US, "%.1f", score / 10.0)}",
                        color = Color(0xFFFFD54F),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = anime.displayTitle,
            color = PureWhite,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = MazzardFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
