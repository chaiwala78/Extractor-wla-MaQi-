package com.example.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.Anime
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AnimeViewModel

enum class SearchLayoutMode {
    GRID,
    LIST
}

/**
 * Dedicated, High-Fidelity Anime Search Screen powered 100% by AniWorkers Catalog.
 * Features:
 * - Reactive search debounce (300ms) with instant UI typing
 * - Autocomplete live suggestions dropdown
 * - Search history with individual remove and clear confirmation
 * - Grid / Detailed List view toggle
 * - Multiple sorting options (Best Match, Top Rated, Latest, Episodes)
 * - Hindi dub highlight badges and filter chips
 * - Shimmer skeleton loading state
 * - Intelligent spell checking / "Did You Mean"
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeSearchScreen(
    searchQuery: String,
    selectedGenre: String?,
    searchResults: List<Anime>,
    trendingAnimeList: List<Anime>,
    popularAnimeList: List<Anime> = emptyList(),
    searchHistory: List<String> = emptyList(),
    searchSuggestions: List<Anime> = emptyList(),
    sortOption: AnimeViewModel.AnimeSortOption = AnimeViewModel.AnimeSortOption.RELEVANCE,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit = {},
    onGenreSelect: (String?) -> Unit,
    onSortChange: (AnimeViewModel.AnimeSortOption) -> Unit = {},
    onRemoveSearchHistoryItem: (String) -> Unit = {},
    onClearSearchHistory: () -> Unit = {},
    onAnimeClick: (Int) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val triggerHaptic = rememberHapticFeedback()
    val themeColor = LocalThemeColor.current
    val onThemeColor = LocalOnThemeColor.current
    val shimmerBrush = rememberAnimeShimmerBrush()

    var layoutMode by remember { mutableStateOf(SearchLayoutMode.GRID) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var showSuggestionsOverlay by remember { mutableStateOf(true) }

    // Intercept back button to clear search before exiting
    BackHandler {
        if (searchQuery.isNotEmpty() || (selectedGenre != null && selectedGenre != "All")) {
            onQueryChange("")
            onGenreSelect(null)
        } else {
            onBackClick()
        }
    }

    // Track Guest & User Anime Search Queries on Edge Telemetry Engine
    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.length >= 3) {
            kotlinx.coroutines.delay(1500L)
            com.example.data.analytics.DeviceTelemetryManager.trackSearch(context, trimmed, "Anime")
        }
    }

    // Voice Search Launcher
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                triggerHaptic()
                onQueryChange(spokenText)
                onSearchSubmit(spokenText)
                showSuggestionsOverlay = false
            }
        }
    }

    // Curated Filter Chips
    val filterChips = remember {
        listOf(
            "All" to null,
            "Hindi Dub" to "Hindi Dubbed",
            "Action & Shonen" to "Action",
            "Isekai & Fantasy" to "Fantasy",
            "Rom-Com" to "Rom-Com",
            "Movies" to "Movies",
            "Top Rated" to "Highest Rated",
            "Supernatural" to "Supernatural",
            "Comedy" to "Comedy",
            "Slice of Life" to "Slice of Life"
        )
    }

    // Curated Trending Anime Queries
    val trendingSearches = remember {
        listOf(
            "Solo Leveling",
            "Demon Slayer",
            "Jujutsu Kaisen",
            "Naruto Shippuden",
            "One Piece",
            "Attack on Titan",
            "Chainsaw Man",
            "Bleach: TYBW",
            "Dragon Ball Daima",
            "Death Note",
            "Dandadan",
            "Blue Lock",
            "Wind Breaker",
            "Spy x Family",
            "Kaiju No. 8"
        )
    }

    // Spell Correction / Did You Mean check
    val catalogTitles = remember(trendingAnimeList, popularAnimeList) {
        (trendingAnimeList + popularAnimeList).map { it.displayTitle }.distinct()
    }
    val spellSuggestion = remember(searchQuery, searchResults.size, isLoading) {
        if (searchQuery.length >= 3 && searchResults.isEmpty() && !isLoading) {
            SearchSuggestionEngine.findBestSuggestion(searchQuery, catalogTitles)
        } else null
    }

    // Clear History Dialog
    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = {
                Text(
                    text = "Clear Search History?",
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MazzardFontFamily
                )
            },
            text = {
                Text(
                    text = "This will remove all recent searches from your history.",
                    color = LightGreyText,
                    fontSize = 13.5.sp,
                    fontFamily = MazzardFontFamily
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        triggerHaptic()
                        onClearSearchHistory()
                        showClearHistoryDialog = false
                    }
                ) {
                    Text("Clear All", color = BrandRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel", color = PureWhite)
                }
            },
            containerColor = Color(0xFF1E1E26),
            shape = RoundedCornerShape(16.dp)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        // ==========================================
        // TOP SEARCH BAR
        // ==========================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back Button
            IconButton(
                onClick = {
                    triggerHaptic()
                    onBackClick()
                },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("anime_search_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PureWhite,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Search Text Input Container with Dynamic Focus Glow
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF181820))
                    .border(
                        width = 1.dp,
                        color = if (isSearchFocused) themeColor.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = if (isSearchFocused) themeColor else Color(0xFF8E8E98),
                        modifier = Modifier.size(19.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search anime, Hindi dub, movies...",
                                color = Color(0xFF8E8E98),
                                fontSize = 14.sp,
                                fontFamily = MazzardFontFamily,
                                maxLines = 1
                            )
                        }

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                onQueryChange(it)
                                showSuggestionsOverlay = true
                            },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                color = PureWhite,
                                fontSize = 14.5.sp,
                                fontFamily = MazzardFontFamily
                            ),
                            cursorBrush = SolidColor(themeColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    triggerHaptic()
                                    keyboardController?.hide()
                                    showSuggestionsOverlay = false
                                    onSearchSubmit(searchQuery)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isSearchFocused = it.isFocused }
                                .testTag("anime_search_input_field")
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                triggerHaptic()
                                onQueryChange("")
                                showSuggestionsOverlay = false
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear",
                                tint = LightGreyText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Voice Search Mic Button
            IconButton(
                onClick = {
                    triggerHaptic()
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak anime title...")
                    }
                    try {
                        voiceSearchLauncher.launch(intent)
                    } catch (e: Exception) {
                        com.example.ui.components.MaQiToaster.warning("Voice search is not available on this device")
                    }
                },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF181820))
                    .border(0.5.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .testTag("anime_search_mic_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Voice Search",
                    tint = themeColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // ==========================================
        // QUICK FILTER CHIPS
        // ==========================================
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterChips, key = { it.first }) { (chipLabel, genreValue) ->
                val isSelected = if (genreValue == null) {
                    selectedGenre.isNullOrBlank() || selectedGenre == "All"
                } else {
                    selectedGenre.equals(genreValue, ignoreCase = true)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) themeColor else Color(0xFF181820))
                        .border(
                            width = 1.dp,
                            color = if (isSelected) themeColor else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            triggerHaptic()
                            onGenreSelect(genreValue)
                        }
                        .padding(horizontal = 13.dp, vertical = 6.5.dp)
                ) {
                    Text(
                        text = chipLabel,
                        color = if (isSelected) onThemeColor else PureWhite,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = MazzardFontFamily
                    )
                }
            }
        }

        // ==========================================
        // AUTOCOMPLETE LIVE SUGGESTIONS POPUP
        // ==========================================
        AnimatedVisibility(
            visible = showSuggestionsOverlay && searchQuery.trim().length >= 2 && searchSuggestions.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .zIndex(10f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C26)),
                border = BorderStroke(1.dp, themeColor.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "INSTANT MATCHES",
                            color = Color(0xFFAAAAAF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontFamily = MazzardFontFamily
                        )
                        Text(
                            text = "Dismiss",
                            color = themeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
                                    triggerHaptic()
                                    showSuggestionsOverlay = false
                                }
                                .padding(2.dp)
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    searchSuggestions.forEach { anime ->
                        AnimeLiveSuggestionItem(
                            anime = anime,
                            onClick = {
                                triggerHaptic()
                                showSuggestionsOverlay = false
                                onAnimeClick(anime.id)
                            }
                        )
                    }
                }
            }
        }

        // ==========================================
        // CONTROL / STATUS BAR (Result Count, Sort & View Toggle)
        // ==========================================
        val isSearchingOrFiltered = searchQuery.isNotBlank() || (!selectedGenre.isNullOrBlank() && selectedGenre != "All")

        if (isSearchingOrFiltered && (searchResults.isNotEmpty() || isLoading)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Result count badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isLoading) "Searching..." else "${searchResults.size} Titles Found",
                        color = PureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MazzardFontFamily
                    )

                    if (!selectedGenre.isNullOrBlank() && selectedGenre != "All") {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(themeColor.copy(alpha = 0.15f))
                                .border(0.5.dp, themeColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                .clickable {
                                    triggerHaptic()
                                    onGenreSelect(null)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = selectedGenre,
                                    color = themeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove filter",
                                    tint = themeColor,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                }

                // Controls: Sort & Layout Mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Sort Dropdown Box
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF181820))
                                .border(0.5.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .clickable {
                                    triggerHaptic()
                                    showSortMenu = true
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sortOption.icon} ${sortOption.displayName}",
                                color = PureWhite,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = MazzardFontFamily
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Sort Options",
                                tint = LightGreyText,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            modifier = Modifier.background(Color(0xFF1E1E26))
                        ) {
                            AnimeViewModel.AnimeSortOption.values().forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${option.icon} ${option.displayName}",
                                            color = if (sortOption == option) themeColor else PureWhite,
                                            fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 13.sp,
                                            fontFamily = MazzardFontFamily
                                        )
                                    },
                                    onClick = {
                                        triggerHaptic()
                                        onSortChange(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Layout Toggle (Grid vs List)
                    IconButton(
                        onClick = {
                            triggerHaptic()
                            layoutMode = if (layoutMode == SearchLayoutMode.GRID) SearchLayoutMode.LIST else SearchLayoutMode.GRID
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF181820))
                            .border(0.5.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = if (layoutMode == SearchLayoutMode.GRID) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                            contentDescription = "Toggle Layout Mode",
                            tint = PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // ==========================================
        // CONTENT / RESULTS SECTION
        // ==========================================
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            when {
                // 1. Shimmer Loading State
                isLoading -> {
                    if (layoutMode == SearchLayoutMode.GRID) {
                        AnimeSearchGridSkeleton(shimmerBrush = shimmerBrush)
                    } else {
                        AnimeSearchListSkeleton(shimmerBrush = shimmerBrush)
                    }
                }

                // 2. Search Results Found
                searchResults.isNotEmpty() -> {
                    if (layoutMode == SearchLayoutMode.GRID) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 80.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(searchResults, key = { it.id }) { anime ->
                                AnimeSearchGridItem(
                                    anime = anime,
                                    onClick = { onAnimeClick(anime.id) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 80.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(searchResults, key = { it.id }) { anime ->
                                AnimeSearchListItem(
                                    anime = anime,
                                    onClick = { onAnimeClick(anime.id) }
                                )
                            }
                        }
                    }
                }

                // 3. User entered query or filter but NO results found
                isSearchingOrFiltered -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Optional Did You Mean banner
                        if (spellSuggestion != null) {
                            DidYouMeanBanner(
                                originalQuery = spellSuggestion.originalQuery,
                                suggestedTitle = spellSuggestion.suggestedTitle,
                                onApplySuggestion = { suggested ->
                                    triggerHaptic()
                                    onQueryChange(suggested)
                                    onSearchSubmit(suggested)
                                },
                                onDismiss = { /* auto handles */ },
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = Color(0xFF6E6E78),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No Anime Found",
                            color = PureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = MazzardFontFamily
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "We couldn't find any anime matching '$searchQuery'. Try checking spelling, or try English / Japanese names."
                            } else {
                                "No anime found in this category right now."
                            },
                            color = LightGreyText,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            fontFamily = MazzardFontFamily,
                            lineHeight = 18.sp
                        )

                        if (!selectedGenre.isNullOrBlank() && selectedGenre != "All") {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    triggerHaptic()
                                    onGenreSelect(null)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = "Clear Filter (${selectedGenre})",
                                    color = onThemeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(26.dp))

                        // Recommendations Pills
                        Text(
                            text = "POPULAR ALTERNATIVES",
                            color = PureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = MazzardFontFamily,
                            letterSpacing = 0.5.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            trendingSearches.take(8).forEach { term ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF181820))
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            triggerHaptic()
                                            onQueryChange(term)
                                            onSearchSubmit(term)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = term,
                                        color = PureWhite,
                                        fontSize = 12.sp,
                                        fontFamily = MazzardFontFamily
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Default Idle View: Search History & Trending Suggestions & Showcase
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 90.dp)
                    ) {
                        // 4A. Recent Searches Section
                        if (searchHistory.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = themeColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "RECENT SEARCHES",
                                        color = PureWhite,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                        fontFamily = MazzardFontFamily
                                    )
                                }

                                Text(
                                    text = "Clear All",
                                    color = BrandRed,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = MazzardFontFamily,
                                    modifier = Modifier
                                        .clickable {
                                            triggerHaptic()
                                            showClearHistoryDialog = true
                                        }
                                        .padding(4.dp)
                                )
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(searchHistory, key = { it }) { query ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF181820))
                                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                triggerHaptic()
                                                onQueryChange(query)
                                                onSearchSubmit(query)
                                            }
                                            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = query,
                                            color = PureWhite,
                                            fontSize = 12.sp,
                                            fontFamily = MazzardFontFamily
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(
                                            onClick = {
                                                triggerHaptic()
                                                onRemoveSearchHistoryItem(query)
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove search",
                                                tint = LightGreyText,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                        }

                        // 4B. Trending Anime Searches
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = themeColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "TRENDING SEARCHES",
                                color = PureWhite,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                fontFamily = MazzardFontFamily
                            )
                        }

                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            trendingSearches.forEach { term ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF181820))
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            triggerHaptic()
                                            onQueryChange(term)
                                            onSearchSubmit(term)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = term,
                                            color = PureWhite,
                                            fontSize = 12.sp,
                                            fontFamily = MazzardFontFamily
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // 4C. Popular Anime Horizontal Rail
                        if (trendingAnimeList.isNotEmpty()) {
                            Text(
                                text = "🔥 POPULAR ANIME",
                                color = PureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MazzardFontFamily,
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(trendingAnimeList.take(15), key = { it.id }) { anime ->
                                    AnimeCard(
                                        anime = anime,
                                        index = 0,
                                        onAnimeClick = { onAnimeClick(anime.id) },
                                        showNewBadge = false,
                                        modifier = Modifier.width(115.dp)
                                    )
                                }
                            }
                        }

                        // 4D. Hindi Dub Favorites Horizontal Rail
                        val hindiList = remember(trendingAnimeList, popularAnimeList) {
                            (trendingAnimeList + popularAnimeList).filter { it.isHindiDubbed }.distinctBy { it.id }
                        }
                        if (hindiList.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = "🎙️ FAN-FAVORITE HINDI DUBS",
                                color = PureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MazzardFontFamily,
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(hindiList.take(15), key = { it.id }) { anime ->
                                    AnimeCard(
                                        anime = anime,
                                        index = 0,
                                        onAnimeClick = { onAnimeClick(anime.id) },
                                        showNewBadge = false,
                                        modifier = Modifier.width(115.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
