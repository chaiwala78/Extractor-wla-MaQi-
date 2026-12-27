package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Anime
import com.example.data.moviebox.HomeCategoryTab
import com.example.data.moviebox.LanguageCatalogFilter
import com.example.data.moviebox.TvCatalogFilter
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.absoluteValue

/**
 * Per-tab MovieBox "Categories" strip for Movie, TV, and Indian hubs:
 * "All" tile with filter icon + muted genre tiles (Action, Romance, Fantasy, Crime, Comedy, etc.).
 */
@Composable
fun TabCategoriesStrip(
    tabLabel: String,
    genres: List<String>,
    onGenreClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (genres.isEmpty()) return
    val triggerHaptic = rememberHapticFeedback()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("tab_categories_strip_${tabLabel.lowercase()}")
    ) {
        Text(
            text = "Categories",
            color = PureWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSansFontFamily,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(genres, key = { "${tabLabel}_cat_$it" }) { genre ->
                val isAll = genre.equals("All", ignoreCase = true)
                val tint = remember(genre) {
                    when (genre.lowercase()) {
                        "all" -> Color(0xFF1F222C)
                        "action" -> Color(0xFF1D3E5E)
                        "romance" -> Color(0xFF1A4E4C)
                        "fantasy" -> Color(0xFF3E2960)
                        "crime" -> Color(0xFF56282A)
                        "comedy" -> Color(0xFF4F3E1E)
                        "thriller" -> Color(0xFF2E2A54)
                        "horror" -> Color(0xFF4B213A)
                        "sci-fi" -> Color(0xFF1A4057)
                        else -> Color(0xFF282D3C)
                    }
                }
                val shape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .width(if (isAll) 96.dp else 112.dp)
                        .height(48.dp)
                        .clip(shape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(tint.copy(alpha = 0.88f), Color(0xFF15171F))
                            )
                        )
                        .border(0.75.dp, Color.White.copy(alpha = 0.10f), shape)
                        .bouncyClickable(pressedScale = 0.94f) {
                            triggerHaptic()
                            onGenreClick(if (isAll) "All $tabLabel" else genre)
                        }
                        .padding(horizontal = 12.dp)
                        .testTag("tab_cat_chip_${tabLabel.lowercase()}_${genre.lowercase()}"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = genre,
                            color = PureWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = MazzardFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isAll) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "All $tabLabel categories",
                                tint = Color(0xFFB5B7C2),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Exact MovieBox ShortTV centered vertical portrait hero carousel (with peeking side cards
 * and crisp green Play CTA button at bottom-right).
 */
@Composable
fun ShortTvHeroCarousel(
    items: List<Anime>,
    onAnimeClick: (Int) -> Unit,
    onPlayClick: (Anime) -> Unit,
    onActiveHeroImageChanged: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(
        initialPage = if (items.size > 1) 1 else 0,
        pageCount = { items.size }
    )
    val triggerHaptic = rememberHapticFeedback()

    LaunchedEffect(pagerState.currentPage, items) {
        val current = items.getOrNull(pagerState.currentPage)
        onActiveHeroImageChanged(current?.coverImage?.displayImage)
    }

    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 78.dp),
        pageSpacing = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(312.dp)
            .testTag("short_tv_hero_carousel")
    ) { page ->
        val media = items[page]
        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
        val scale = (1f - (pageOffset * 0.10f)).coerceIn(0.88f, 1f)
        val alpha = (1f - (pageOffset * 0.35f)).coerceIn(0.60f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF15161C))
                .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                .clickable { onAnimeClick(media.id) }
                .testTag("short_tv_hero_card_${media.id}")
        ) {
            AsyncImage(
                model = media.coverImage.displayImage,
                contentDescription = media.displayTitle,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom subtle readability scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = media.displayTitle,
                    color = PureWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSansFontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )

                Surface(
                    onClick = {
                        triggerHaptic()
                        onPlayClick(media)
                    },
                    shape = CircleShape,
                    color = Color(0xFF00C853),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("short_tv_hero_play_${media.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play ${media.displayTitle}",
                            tint = PureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact MovieBox ShortTV 3 quick chips below the vertical carousel: Latest | Hottest | All.
 */
@Composable
fun ShortTvQuickChipsBar(
    selectedSort: String,
    onSelectSort: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val triggerHaptic = rememberHapticFeedback()
    val chips = remember { listOf("Latest", "Hottest", "All") }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("short_tv_quick_chips")
    ) {
        chips.forEach { label ->
            val isSelected = selectedSort.equals(label, ignoreCase = true)
            val shape = RoundedCornerShape(10.dp)
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) Color(0xFF252836) else Color(0xFF171820),
                animationSpec = tween(160),
                label = "short_chip_bg_$label"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) Color(0xFF00C853).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.08f),
                animationSpec = tween(160),
                label = "short_chip_border_$label"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(if (label == "All") 0.65f else 1f)
                    .height(42.dp)
                    .clip(shape)
                    .background(bgColor)
                    .border(1.dp, borderColor, shape)
                    .bouncyClickable(pressedScale = 0.94f) {
                        triggerHaptic()
                        onSelectSort(label)
                    }
                    .testTag("short_tv_chip_${label.lowercase()}")
            ) {
                when (label) {
                    "Latest" -> {
                        Icon(
                            imageVector = Icons.Default.NewReleases,
                            contentDescription = null,
                            tint = Color(0xFF5C9DFF),
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    "Hottest" -> {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFF00E676),
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                }
                Text(
                    text = label,
                    color = if (isSelected) PureWhite else Color(0xFFD5D7E0),
                    fontSize = 13.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontFamily = PlusJakartaSansFontFamily,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Exact MovieBox Language Catalog filter bar for Hindi, Tamil, and Telugu tabs:
 * - Row 1: Sub-type tabs (Movie | TV/Series | Anime)
 * - Row 2: Pill dropdowns (Genre v | Country v | Year v) + Clear button when filtered
 */
@Composable
fun LanguageCatalogFilterHeader(
    tab: HomeCategoryTab,
    filter: LanguageCatalogFilter,
    onFilterChange: (LanguageCatalogFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val triggerHaptic = rememberHapticFeedback()
    val mediaTypes = remember(tab.supportsAnimeSubTab) {
        if (tab.supportsAnimeSubTab) listOf("Movie", "TV/Series", "Anime") else listOf("Movie", "TV/Series")
    }
    val genreOptions = remember {
        listOf("All", "Action", "Adventure", "Comedy", "Crime", "Drama", "Fantasy", "Horror", "Mystery", "Romance", "Sci-Fi", "Thriller", "Family")
    }
    val countryOptions = remember {
        listOf("All", "India", "United States", "Korea", "Japan", "China", "United Kingdom")
    }
    val yearOptions = remember {
        listOf("All", "2026", "2025", "2024", "2023", "2022", "2021", "2020", "2019", "2018")
    }

    val hasActiveFilter = !filter.genre.isNullOrBlank() || !filter.country.isNullOrBlank() || !filter.year.isNullOrBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PureBlack)
            .padding(bottom = 8.dp)
            .testTag("language_catalog_header_${tab.name.lowercase()}")
    ) {
        // Row 1: Movie | TV/Series | Anime
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            mediaTypes.forEach { type ->
                val isSelected = filter.mediaType == type
                Text(
                    text = type,
                    color = if (isSelected) PureWhite else Color(0xFF8A8E9B),
                    fontSize = 14.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = PlusJakartaSansFontFamily,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            if (!isSelected) {
                                triggerHaptic()
                                onFilterChange(filter.copy(mediaType = type))
                            }
                        }
                        .padding(vertical = 4.dp)
                        .testTag("lang_subtab_${tab.name.lowercase()}_${type.lowercase().replace("/", "_")}")
                )
            }
        }

        // Row 2: Genre v | Country v | Year v (+ Reset chip when active)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "filter_genre") {
                FilterDropdownPill(
                    defaultLabel = "Genre",
                    selectedValue = filter.genre,
                    options = genreOptions,
                    testTag = "lang_filter_genre",
                    onSelect = { chosen ->
                        triggerHaptic()
                        onFilterChange(filter.copy(genre = chosen))
                    }
                )
            }
            item(key = "filter_country") {
                FilterDropdownPill(
                    defaultLabel = "Country",
                    selectedValue = filter.country,
                    options = countryOptions,
                    testTag = "lang_filter_country",
                    onSelect = { chosen ->
                        triggerHaptic()
                        onFilterChange(filter.copy(country = chosen))
                    }
                )
            }
            item(key = "filter_year") {
                FilterDropdownPill(
                    defaultLabel = "Year",
                    selectedValue = filter.year,
                    options = yearOptions,
                    testTag = "lang_filter_year",
                    onSelect = { chosen ->
                        triggerHaptic()
                        onFilterChange(filter.copy(year = chosen))
                    }
                )
            }
            if (hasActiveFilter) {
                item(key = "filter_reset") {
                    Surface(
                        onClick = {
                            triggerHaptic()
                            onFilterChange(filter.copy(genre = null, country = null, year = null))
                        },
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF232530),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("lang_filter_reset")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Reset filters",
                                tint = Color(0xFFB5B7C2),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reset",
                                color = Color(0xFFD5D7E0),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = MazzardFontFamily
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterDropdownPill(
    defaultLabel: String,
    selectedValue: String?,
    options: List<String>,
    testTag: String,
    onSelect: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val isActive = !selectedValue.isNullOrBlank()
    val themeColor = LocalThemeColor.current

    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = if (isActive) themeColor.copy(alpha = 0.18f) else Color(0xFF15171F),
            border = BorderStroke(
                width = 1.dp,
                color = if (isActive) themeColor.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .height(34.dp)
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 13.dp, end = 8.dp)
            ) {
                Text(
                    text = selectedValue ?: defaultLabel,
                    color = if (isActive) PureWhite else Color(0xFFDDE0EA),
                    fontSize = 12.5.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = MazzardFontFamily,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Choose $defaultLabel",
                    tint = if (isActive) PureWhite else Color(0xFFB5B7C2),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color(0xFF1A1C26),
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            options.forEach { option ->
                val optionValue = if (option == "All") null else option
                val isSelected = selectedValue == optionValue
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            color = if (isSelected) themeColor else PureWhite,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = MazzardFontFamily
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(optionValue)
                    }
                )
            }
        }
    }
}

/**
 * Exact MovieBox Language Catalog 3-column poster card (Hindi / Tamil / Telugu):
 * - Top-right language pill ("Hindi" / "Tamil" / "Telugu")
 * - Bottom-right crisp yellow IMDb score over subtle gradient
 * - 1-line title + 1-line muted genre list underneath
 */
@Composable
fun LanguageCatalogPosterCard(
    anime: Anime,
    languageTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val genreLine = remember(anime.id, anime.genres) {
        anime.genres?.filter { it.isNotBlank() }?.take(2)?.joinToString(", ").orEmpty()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.95f) { onClick() }
            .testTag("lang_card_${anime.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF15161C))
        ) {
            AsyncImage(
                model = anime.coverImage.displayImage,
                contentDescription = anime.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Top-right Language Pill (Hindi / Tamil / Telugu)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xBA0A0B0F))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = languageTag,
                    color = PureWhite,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = MazzardFontFamily
                )
            }

            // Bottom-right IMDb Rating over subtle bottom scrim
            anime.averageScore?.takeIf { it > 0 }?.let { score ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                            )
                        )
                )
                Text(
                    text = String.format(Locale.US, "%.1f", score / 10.0),
                    color = Color(0xFFFFC107),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSansFontFamily,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = anime.displayTitle,
            color = PureWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = MazzardFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (genreLine.isNotEmpty()) {
            Text(
                text = genreLine,
                color = Color(0xFF8A8E9B),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = MazzardFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Exact MovieBox TV Series (/web/tv-series, channelId=2) interactive filter bar:
 * - Row 1: Sort quick tabs (ForYou | Hottest | Latest) + active filter count / Reset
 * - Row 2: Pill dropdowns matching MovieBox's live server options:
 *          Genre v | Country v | Language v | Year v
 */
@Composable
fun TvCatalogFilterBar(
    filter: TvCatalogFilter,
    onFilterChange: (TvCatalogFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val triggerHaptic = rememberHapticFeedback()
    val themeColor = LocalThemeColor.current

    val sortOptions = remember {
        listOf(
            "ForYou" to "For You",
            "Hottest" to "Hottest",
            "Latest" to "Latest"
        )
    }
    val genreOptions = remember {
        listOf(
            "All", "Action", "Adventure", "Animation", "Biography", "Comedy", "Crime",
            "Documentary", "Drama", "Family", "Fantasy", "History", "Horror", "Music",
            "Mystery", "Reality-TV", "Romance", "Sci-Fi", "Short", "Sport", "Talk-Show",
            "Thriller", "War", "Western"
        )
    }
    val countryOptions = remember {
        listOf(
            "All", "India", "Korea", "United States", "China", "United Kingdom", "Japan",
            "Pakistan", "Turkey", "Thailand", "Spain", "France", "Germany", "Indonesia",
            "Philippines", "Mexico", "Italy", "Russia", "Malaysia", "Egypt", "Bangladesh"
        )
    }
    val languageOptions = remember {
        listOf(
            "All", "Original Audio", "Hindi dub", "Tamil dub", "Telugu dub", "English dub",
            "Bengali dub", "Punjabi dub", "Malayalam dub", "Kannada dub", "Urdu dub",
            "Arabic dub", "Indonesian dub", "Spanish dub", "French dub", "Russian dub"
        )
    }
    val yearOptions = remember {
        listOf(
            "All", "2026", "2025", "2024", "2023", "2022", "2021", "2020",
            "2010s", "2000s", "1990s", "1980s"
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp)
            .testTag("tv_catalog_filter_bar")
    ) {
        // Row 1: Sort quick selector (For You | Hottest | Latest) + Reset pill when filtered
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                sortOptions.forEach { (apiKey, label) ->
                    val isSelected = filter.sort.equals(apiKey, ignoreCase = true)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (!isSelected) {
                                    triggerHaptic()
                                    onFilterChange(filter.copy(sort = apiKey))
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("tv_sort_${apiKey.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) PureWhite else Color(0xFF8A8E9B),
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = PlusJakartaSansFontFamily
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 20.dp else 0.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) themeColor else Color.Transparent)
                        )
                    }
                }
            }

            if (filter.hasActiveFilter) {
                Surface(
                    onClick = {
                        triggerHaptic()
                        onFilterChange(TvCatalogFilter())
                    },
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF232530),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("tv_filter_reset")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Reset TV filters",
                            tint = Color(0xFFB5B7C2),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            color = Color(0xFFD5D7E0),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = MazzardFontFamily
                        )
                    }
                }
            }
        }

        // Row 2: MovieBox TV dropdown pills (Genre | Country | Language | Year)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "tv_filter_genre") {
                FilterDropdownPill(
                    defaultLabel = "Genre",
                    selectedValue = filter.genre,
                    options = genreOptions,
                    testTag = "tv_filter_genre",
                    onSelect = { chosen ->
                        triggerHaptic()
                        onFilterChange(filter.copy(genre = chosen))
                    }
                )
            }
            item(key = "tv_filter_country") {
                FilterDropdownPill(
                    defaultLabel = "Country",
                    selectedValue = filter.country,
                    options = countryOptions,
                    testTag = "tv_filter_country",
                    onSelect = { chosen ->
                        triggerHaptic()
                        onFilterChange(filter.copy(country = chosen))
                    }
                )
            }
            item(key = "tv_filter_language") {
                FilterDropdownPill(
                    defaultLabel = "Language",
                    selectedValue = filter.classify,
                    options = languageOptions,
                    testTag = "tv_filter_language",
                    onSelect = { chosen ->
                        triggerHaptic()
                        onFilterChange(filter.copy(classify = chosen))
                    }
                )
            }
            item(key = "tv_filter_year") {
                FilterDropdownPill(
                    defaultLabel = "Year",
                    selectedValue = filter.year,
                    options = yearOptions,
                    testTag = "tv_filter_year",
                    onSelect = { chosen ->
                        triggerHaptic()
                        onFilterChange(filter.copy(year = chosen))
                    }
                )
            }
        }
    }
}

/**
 * MovieBox-style 3-column TV Series poster card used in filtered TV catalog view:
 * - Optional top-right badge (active Dub language or "Hindi" badge when Hindi-dubbed)
 * - Bottom-right IMDb yellow score over subtle gradient scrim
 * - Crisp 1-line title + 1-line muted genres underneath
 */
@Composable
fun TvCatalogPosterCard(
    anime: Anime,
    activeLanguageBadge: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val genreLine = remember(anime.id, anime.genres) {
        anime.genres?.filter { it.isNotBlank() }?.take(2)?.joinToString(", ").orEmpty()
    }
    val topBadge = remember(anime.id, activeLanguageBadge, anime.isHindiDubbed) {
        when {
            !activeLanguageBadge.isNullOrBlank() -> activeLanguageBadge.removeSuffix(" dub").trim()
            anime.isHindiDubbed -> "Hindi"
            else -> null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.95f) { onClick() }
            .testTag("tv_catalog_card_${anime.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF15161C))
        ) {
            AsyncImage(
                model = anime.coverImage.displayImage,
                contentDescription = anime.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            if (!topBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xBA0A0B0F))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = topBadge,
                        color = PureWhite,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = MazzardFontFamily,
                        maxLines = 1
                    )
                }
            }

            anime.averageScore?.takeIf { it > 0 }?.let { score ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                            )
                        )
                )
                Text(
                    text = String.format(Locale.US, "%.1f", score / 10.0),
                    color = Color(0xFFFFC107),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSansFontFamily,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = anime.displayTitle,
            color = PureWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = MazzardFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (genreLine.isNotEmpty()) {
            Text(
                text = genreLine,
                color = Color(0xFF8A8E9B),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = MazzardFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Original MaQi dark-glass horizontal spotlight strip for iconic TV franchises/series
 * (e.g., "Iconic Indian Originals" and "Iconic Western Classics").
 */
@Composable
fun MaQiIconicSeriesStrip(
    title: String,
    subtitle: String,
    items: List<Anime>,
    onAnimeClick: (Int) -> Unit,
    onSeeAllClick: (String, List<Anime>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val triggerHaptic = rememberHapticFeedback()
    val themeColor = LocalThemeColor.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .testTag("maqi_iconic_strip_${title.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subtitle.uppercase(Locale.US),
                    color = themeColor.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    fontFamily = PlusJakartaSansFontFamily,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    color = PureWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSansFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bouncyClickable(pressedScale = 0.92f) {
                        triggerHaptic()
                        onSeeAllClick(title, items)
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "See all",
                    color = Color(0xFFB5B7C2),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = MazzardFontFamily
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "See all $title",
                    tint = Color(0xFFB5B7C2),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = items.take(12),
                key = { "${title}_iconic_${it.id}" }
            ) { media ->
                val cardShape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .size(width = 124.dp, height = 106.dp)
                        .clip(cardShape)
                        .background(Color(0xFF14151C))
                        .border(0.75.dp, Color.White.copy(alpha = 0.12f), cardShape)
                        .bouncyClickable(pressedScale = 0.94f) {
                            triggerHaptic()
                            onAnimeClick(media.id)
                        }
                        .testTag("maqi_iconic_card_${media.id}")
                ) {
                    AsyncImage(
                        model = media.bannerImage?.takeIf { it.isNotBlank() } ?: media.coverImage.displayImage,
                        contentDescription = media.displayTitle,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )

                    media.averageScore?.takeIf { it > 0 }?.let { score ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xB80A0B0F))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", score / 10.0),
                                color = PureWhite,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSansFontFamily
                            )
                        }
                    }

                    Text(
                        text = media.displayTitle,
                        color = PureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSansFontFamily,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.5.sp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

/**
 * Original MaQi Editorial Series Spotlight Card for the TV tab:
 * Widescreen cinematic backdrop + inset portrait poster + rating/genre metadata +
 * dynamic MaQi-themed Watch CTA (distinct dark glass styling matching MaQi's identity).
 */
@Composable
fun MaQiSeriesSpotlightCard(
    anime: Anime,
    onAnimeClick: (Int) -> Unit,
    onPlayClick: (Anime) -> Unit,
    modifier: Modifier = Modifier
) {
    val triggerHaptic = rememberHapticFeedback()
    val themeColor = LocalThemeColor.current
    val onThemeColor = LocalOnThemeColor.current
    val cardShape = RoundedCornerShape(18.dp)

    val metaLine = remember(anime.id, anime.seasonYear, anime.genres) {
        buildList {
            anime.seasonYear?.takeIf { it > 1900 }?.let { add(it.toString()) }
            anime.genres?.filter { it.isNotBlank() }?.take(2)?.forEach { add(it) }
        }.joinToString(" • ")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(cardShape)
            .background(Color(0xFF101118))
            .border(1.dp, Color.White.copy(alpha = 0.10f), cardShape)
            .clickable {
                triggerHaptic()
                onAnimeClick(anime.id)
            }
            .testTag("maqi_series_spotlight_${anime.id}")
    ) {
        // Widescreen scene preview with inset poster + MaQi badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .background(Color(0xFF171822))
        ) {
            AsyncImage(
                model = anime.bannerImage?.takeIf { it.isNotBlank() } ?: anime.coverImage.displayImage,
                contentDescription = anime.displayTitle,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.20f),
                                Color.Black.copy(alpha = 0.35f),
                                Color(0xFF101118)
                            )
                        )
                    )
            )

            // Top-left MaQi Editorial Badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC0D0E14))
                    .border(0.75.dp, themeColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "SERIES SPOTLIGHT",
                    color = themeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    fontFamily = PlusJakartaSansFontFamily
                )
            }

            // Bottom-left crisp portrait thumbnail + Title overlay
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(80.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                        .background(Color(0xFF1B1C24))
                ) {
                    AsyncImage(
                        model = anime.coverImage.displayImage,
                        contentDescription = "${anime.displayTitle} poster",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = anime.displayTitle,
                        color = PureWhite,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSansFontFamily,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 20.sp
                    )
                    if (metaLine.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = metaLine,
                            color = Color(0xFFB7BBC9),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = MazzardFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Bottom bar: rating pill + MaQi Watch Now CTA
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                anime.averageScore?.takeIf { it > 0 }?.let { score ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1B1D27))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", score / 10.0),
                            color = PureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSansFontFamily
                        )
                    }
                }

                if (anime.isHindiDubbed || anime.originalLanguage.equals("hi", ignoreCase = true)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1B1D27))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Hindi",
                            color = Color(0xFFD5D7E0),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = MazzardFontFamily
                        )
                    }
                }
            }

            Surface(
                onClick = {
                    triggerHaptic()
                    onPlayClick(anime)
                },
                shape = RoundedCornerShape(12.dp),
                color = themeColor,
                modifier = Modifier
                    .height(38.dp)
                    .testTag("maqi_spotlight_play_${anime.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Watch ${anime.displayTitle}",
                        tint = onThemeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Watch Now",
                        color = onThemeColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                }
            }
        }
    }
}


