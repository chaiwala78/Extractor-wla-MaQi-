package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.util.AppLocaleManager
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AnimeDetailsScreen
import com.example.ui.screens.AnimeWorkerDetailsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.AnimeScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.MediaPlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.AnimeSearchScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SignUpScreen
import com.example.ui.screens.SeeAllScreen
import com.example.ui.screens.OttProviderScreen
import com.example.ui.screens.AnimeMoreScreen
import com.example.ui.screens.CuratedCollectionScreen
import com.example.ui.screens.RankedGenreMoviesScreen
import com.example.ui.screens.StarDetailScreen
import com.example.ui.screens.SplashScreen
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import com.example.ui.components.OfflineOverlay
import com.example.ui.components.rememberIsOnline
import com.example.ui.components.MaQiLogo
import com.example.ui.components.PersistentSearchBar
import com.example.ui.components.SearchBarDropdown
import com.example.ui.components.GlassmorphicBottomBar
import com.example.ui.components.GlassmorphicNavItem
import com.example.ui.components.AnimatedNavIcon
import com.example.ui.components.PlayerState
import com.example.ui.components.getAvatarForString
import androidx.compose.foundation.shape.CircleShape
import com.example.data.ProfileSyncManager
import com.example.data.AppUpdateService
import com.example.ui.components.AppUpdateDialog
import com.example.ui.theme.AppThemeConfig
import com.example.ui.theme.BrandRed
import com.example.ui.theme.LightGreyText
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.LocalShowLabels
import com.example.ui.theme.LocalThemeColor
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.DeepGrey
import com.example.ui.theme.ActiveTabBackground
import com.example.ui.theme.BorderGrey
import com.example.ui.viewmodel.AnimeViewModel
import com.example.ui.theme.rememberHapticFeedback
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import com.example.data.model.Anime
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.text.font.FontFamily
import com.example.ui.theme.MazzardFontFamily
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.RemoteConfigManager
import com.example.data.notification.NotificationHelper
import com.example.ui.components.AnnouncementDialog
import com.example.ui.components.MaintenanceScreen
import android.content.pm.ActivityInfo
import com.example.ui.components.MandatoryUpdateScreen

class MainActivity : ComponentActivity() {
    private val viewModel: AnimeViewModel by viewModels()

    override fun attachBaseContext(newBase: android.content.Context) {
        val lang = AppLocaleManager.getSavedLanguageCode(newBase)
        super.attachBaseContext(AppLocaleManager.getLocalizedContext(newBase, lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        com.example.data.ads.AdConfigManager.init(applicationContext)
        AppLocaleManager.init(this)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        coil.Coil.setImageLoader {
            MaQiApplication.createImageLoader(applicationContext)
        }
        com.example.data.CrashlyticsManager.init(applicationContext)
        com.example.data.CrashlyticsManager.logBreadcrumb("MainActivity onCreate launched")
        ProfileSyncManager.init(applicationContext)
        RemoteConfigManager.init(applicationContext)
        NotificationHelper.initializeFcm(applicationContext)
        NotificationHelper.startBroadcastListener(applicationContext)
        com.example.data.notification.SmartEngagementScheduler.recordAppOpen(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            MaQiApplication.ensureWebViewDirectories(applicationContext)
        }
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            MyApplicationTheme {
                val context = androidx.compose.ui.platform.LocalContext.current
                val isOnlineState = rememberIsOnline()
                val navController = rememberNavController()
                val triggerHaptic = rememberHapticFeedback()
                val remoteConfigData by RemoteConfigManager.configState.collectAsStateWithLifecycle()

                // Request POST_NOTIFICATIONS permission for Android 13+ (API 33+)
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    if (isGranted) {
                        NotificationHelper.initializeFcm(context.applicationContext)
                    }
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                // Handle push notification launch arguments, deep links & app links with strict input validation
                LaunchedEffect(intent, intent?.data) {
                    fun isValidParam(param: String?): Boolean {
                        if (param.isNullOrBlank()) return false
                        val trimmed = param.trim()
                        if (trimmed.length > 64) return false
                        return trimmed.all { it.isLetterOrDigit() }
                    }

                    val dataUri = intent?.data
                    if (dataUri != null) {
                        val scheme = dataUri.scheme?.lowercase()
                        val host = dataUri.host?.lowercase()
                        val isDeepLink = (scheme == "maqi") || (scheme == "https" && host == "maqiii.web.app")

                        if (isDeepLink) {
                            // 1. Check collectionId
                            val queryCollectionId = dataUri.getQueryParameter("collectionId")
                            val pathCollectionId = if (dataUri.pathSegments.firstOrNull() in listOf("collection", "curated_collection") || host == "collection") {
                                dataUri.pathSegments.getOrNull(1) ?: dataUri.lastPathSegment
                            } else null
                            val rawCollectionId = queryCollectionId ?: pathCollectionId

                            if (isValidParam(rawCollectionId)) {
                                val validCollectionId = rawCollectionId!!.trim()
                                navController.navigate("curated_collection/$validCollectionId")
                                return@LaunchedEffect
                            }

                            // 2. Check animeId
                            val queryAnimeId = dataUri.getQueryParameter("animeId") ?: dataUri.getQueryParameter("id")
                            val pathAnimeId = dataUri.lastPathSegment
                            val rawAnimeId = queryAnimeId ?: pathAnimeId

                            if (isValidParam(rawAnimeId)) {
                                val validAnimeId = rawAnimeId!!.trim()
                                val numId = validAnimeId.toIntOrNull()
                                if (numId != null) {
                                    navController.navigate("details/$numId")
                                    return@LaunchedEffect
                                }
                            }
                        }
                    }

                    // Handle Intent Extras (from FCM Push Notifications or internal intents)
                    val extraCollectionId = intent?.getStringExtra("collectionId")
                    if (isValidParam(extraCollectionId)) {
                        navController.navigate("curated_collection/${extraCollectionId!!.trim()}")
                        return@LaunchedEffect
                    }

                    val animeIdStr = intent?.getStringExtra("animeId") ?: intent?.getStringExtra("id")
                    if (isValidParam(animeIdStr)) {
                        val numId = animeIdStr!!.trim().toIntOrNull()
                        if (numId != null) {
                            navController.navigate("details/$numId")
                            return@LaunchedEffect
                        }
                    }

                    val targetRoute = intent?.getStringExtra("route")
                    if (!targetRoute.isNullOrBlank() && targetRoute.length <= 64 && targetRoute.matches(Regex("^[a-zA-Z0-9_/-]+$"))) {
                        navController.navigate(targetRoute)
                    }
                }


                var showSplashScreen by rememberSaveable { mutableStateOf(true) }
                var currentRoute by remember { mutableStateOf("home") }
                var activeTab by remember { mutableStateOf("home") }
                var homeScrollToTopTrigger by remember { mutableIntStateOf(0) }
                var resetProfileSubScreens by remember { mutableStateOf(0) }
                var activePlayerState by remember { mutableStateOf<PlayerState?>(null) }
                var pendingPlayerState by remember { mutableStateOf<PlayerState?>(null) }
                val requestPlay: (PlayerState) -> Unit = { state ->
                    val isOffline = state.playerType.equals("OFFLINE", ignoreCase = true) ||
                        state.playerType.equals("LOCAL", ignoreCase = true)
                    if (com.example.data.ads.AdConfigManager.shouldGatePlay(context, isOfflineLocal = isOffline)) {
                        pendingPlayerState = state
                    } else {
                        activePlayerState = state
                    }
                }
                val isInPipMode by com.example.util.PipManager.isInPipMode.collectAsState()

                val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
                val isLoadingSearch by viewModel.isLoadingSearch.collectAsStateWithLifecycle()
                val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()

                val isLoggedIn by ProfileSyncManager.isLoggedIn.collectAsStateWithLifecycle()
                val avatarColorHex by ProfileSyncManager.avatarColor.collectAsStateWithLifecycle()
                val userAvatar = remember(avatarColorHex) { getAvatarForString(avatarColorHex) }

                // RemoteConfig App Update Integration
                val updateInfo by AppUpdateService.updateInfo.collectAsStateWithLifecycle()
                var showUpdateDialog by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    if (!com.example.BuildConfig.DEBUG) {
                        AppUpdateService.checkForUpdates(applicationContext)
                    }
                }

                LaunchedEffect(updateInfo) {
                    if (!com.example.BuildConfig.DEBUG && updateInfo?.isUpdateAvailable == true) {
                        showUpdateDialog = true
                    }
                }

                val isProfileSubScreenOpen by AppThemeConfig.isProfileSubScreenOpen
                val isFullscreenPlayerActive by AppThemeConfig.isFullscreenPlayerActive

                // Prevent unwanted auto-rotation on HomeScreen, AnimeScreen, and other content screens
                LaunchedEffect(currentRoute, activePlayerState, isProfileSubScreenOpen, isFullscreenPlayerActive) {
                    if (activePlayerState == null && !isProfileSubScreenOpen && !isFullscreenPlayerActive) {
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }

                // Strictly lock down background playback, navigation, and orientation when Update or Maintenance is active
                val isUpdateBlocked = !com.example.BuildConfig.DEBUG && remoteConfigData.isUpdateRequired
                val isAppLocked = !showSplashScreen && (isUpdateBlocked || remoteConfigData.maintenanceMode)
                LaunchedEffect(isAppLocked) {
                    if (isAppLocked) {
                        activePlayerState = null
                        com.example.util.PipManager.setVideoPlaying(this@MainActivity, false)
                        com.example.ui.components.MaQiPosterPeekController.activeRequest = null
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        val route = navController.currentDestination?.route ?: "home"
                        if (route != "home") {
                            runCatching {
                                navController.popBackStack("home", inclusive = false)
                            }
                        }
                    }
                }

                DisposableEffect(navController) {
                    val listener = androidx.navigation.NavController.OnDestinationChangedListener { _, destination, _ ->
                        val route = destination.route ?: "home"
                        if (route.startsWith("anime_details")) {
                            currentRoute = "anime_details"
                        } else if (route.startsWith("details")) {
                            currentRoute = "details"
                        } else if (route.startsWith("see_all")) {
                            currentRoute = "see_all"
                        } else if (route.startsWith("ott_provider")) {
                            currentRoute = "ott_provider"
                        } else if (route.startsWith("anime_channel")) {
                            currentRoute = "anime_channel"
                        } else if (route.startsWith("anime_more")) {
                            currentRoute = "anime_more"
                        } else if (route.startsWith("curated_collection")) {
                            currentRoute = "curated_collection"
                        } else if (route.startsWith("ranked_genre_movies")) {
                            currentRoute = "ranked_genre_movies"
                        } else if (route.startsWith("star/")) {
                            currentRoute = "star"
                        } else if (route.startsWith("anime_search")) {
                            currentRoute = "anime_search"
                        } else if (route.startsWith("search")) {
                            currentRoute = "search"
                        } else if (route == "login" || route == "signup" || route == "watchlist") {
                            currentRoute = route
                        } else {
                            currentRoute = route
                            activeTab = route
                        }
                    }
                    navController.addOnDestinationChangedListener(listener)
                    onDispose {
                        navController.removeOnDestinationChangedListener(listener)
                    }
                }

                val continueWatchingGlobal by viewModel.continueWatchingList.collectAsStateWithLifecycle()

                if (showSplashScreen) {
                    SplashScreen(
                        onSplashFinished = {
                            showSplashScreen = false
                        }
                    )
                } else if (activePlayerState != null && !isAppLocked) {
                    val pState = activePlayerState!!
                    
                    LaunchedEffect(pState.animeId) {
                        pState.animeId?.let { id ->
                            viewModel.loadAnimeDetails(id)
                        }
                    }

                    val animeDetails by viewModel.selectedAnimeDetails.collectAsStateWithLifecycle()
                    val suggestedList by viewModel.trendingAnime.collectAsStateWithLifecycle()

                    key(pState.animeId, pState.seasonNumber, pState.episodeNumber) {
                    MediaPlayerScreen(
                        title = pState.title,
                        episodeInfo = pState.episodeInfo,
                        initialProgressSeconds = pState.progressSeconds,
                        totalSeconds = pState.totalSeconds,
                        onProgressUpdate = { currentSecs, actualTotalSecs, currentProvider ->
                            if (pState.animeId != null) {
                                val effectiveTotal = if (actualTotalSecs > 0) actualTotalSecs else pState.totalSeconds
                                viewModel.savePlaybackProgress(
                                    animeId = pState.animeId,
                                    title = if (pState.title.isNotBlank()) pState.title else (animeDetails?.displayTitle ?: "Anime #${pState.animeId}"),
                                    coverImage = if (pState.coverImage.isNotBlank()) pState.coverImage else (animeDetails?.coverImage?.displayImage ?: ""),
                                    bannerImage = pState.bannerImage ?: animeDetails?.bannerImage,
                                    episodeNumber = pState.episodeNumber,
                                    episodeTitle = pState.episodeTitle,
                                    progressSeconds = currentSecs,
                                    totalSeconds = effectiveTotal,
                                    playerType = currentProvider
                                )
                            }
                        },
                        onClose = { activePlayerState = null },
                        anime = pState.anime ?: animeDetails,
                        recommendations = suggestedList,
                        onEpisodeClick = { newEp ->
                            if (pState.animeId != null) {
                                viewModel.savePlaybackProgress(
                                    animeId = pState.animeId,
                                    title = if (pState.title.isNotBlank()) pState.title else (animeDetails?.displayTitle ?: "Anime #${pState.animeId}"),
                                    coverImage = if (pState.coverImage.isNotBlank()) pState.coverImage else (animeDetails?.coverImage?.displayImage ?: ""),
                                    bannerImage = pState.bannerImage ?: animeDetails?.bannerImage,
                                    episodeNumber = newEp,
                                    episodeTitle = "Episode $newEp",
                                    progressSeconds = 0,
                                    totalSeconds = pState.totalSeconds,
                                    playerType = pState.playerType
                                )
                            }
                            activePlayerState = pState.copy(
                                episodeNumber = newEp,
                                episodeTitle = "Episode $newEp",
                                progressSeconds = 0,
                                episodeInfo = "Episode $newEp"
                            )
                        },
                        episodeNumber = pState.episodeNumber,
                        seasonNumber = pState.seasonNumber,
                        playerType = pState.playerType,
                        animeId = pState.animeId,
                        isCleanMode = pState.isCleanMode
                    )
                    }
                } else {
                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) { innerPadding ->
                        val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
                        val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                        val isPosterPeekActive = com.example.ui.components.MaQiPosterPeekController.activeRequest != null
                        val isBlurEnabled = AppThemeConfig.blurTransparencyState.value
                        val rootBlurRadius by androidx.compose.animation.core.animateDpAsState(
                            targetValue = when {
                                isAppLocked && isBlurEnabled -> 18.dp
                                isPosterPeekActive && isBlurEnabled -> 36.dp
                                else -> 0.dp
                            },
                            animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
                            label = "root_poster_peek_blur"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (isAppLocked) {
                                        Modifier.pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                        }
                                    } else Modifier
                                )
                        ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (rootBlurRadius > 0.5.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        Modifier.blur(
                                            radius = rootBlurRadius,
                                            edgeTreatment = BlurredEdgeTreatment.Rectangle
                                        )
                                    } else Modifier
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        top = 0.dp,
                                        bottom = 0.dp,
                                        start = innerPadding.calculateStartPadding(layoutDirection),
                                        end = innerPadding.calculateEndPadding(layoutDirection)
                                    )
                            ) {
                            AnimatedVisibility(
                                visible = isOffline,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .background(Color(0xFFE50914))
                                        .padding(vertical = 8.dp, horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                   ) {
                                    Text(
                                        text = "⚠️ Connection Lost. Viewing Cached Search Results.",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            val globalErrorMessage by viewModel.globalErrorMessage.collectAsStateWithLifecycle()
                            com.example.ui.components.GlobalErrorBanner(
                                errorMessage = globalErrorMessage,
                                onDismiss = { viewModel.dismissGlobalError() },
                                onRetry = { viewModel.retryHome() }
                            )

                            val adaptiveNestedScrollConnection = remember {
                                object : NestedScrollConnection {
                                    override fun onPreScroll(
                                        available: Offset,
                                        source: NestedScrollSource
                                    ): Offset {
                                        val delta = available.y
                                        if (delta < -8f) {
                                            // Scrolling down -> Compact mode
                                            if (!AppThemeConfig.isCompactScrolled.value) {
                                                AppThemeConfig.setCompactScrolled(true)
                                            }
                                        } else if (delta > 8f) {
                                            // Scrolling up -> Expanded mode
                                            if (AppThemeConfig.isCompactScrolled.value) {
                                                AppThemeConfig.setCompactScrolled(false)
                                            }
                                        }
                                        return Offset.Zero
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .nestedScroll(adaptiveNestedScrollConnection)
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = "home",
                                    modifier = Modifier.fillMaxSize(),
                                    enterTransition = {
                                        val initialRoute = initialState.destination.route ?: ""
                                        val targetRoute = targetState.destination.route ?: ""
                                        val isBottomTabSwitch = initialRoute in listOf("home", "anime", "search", "downloads", "profile") &&
                                                targetRoute in listOf("home", "anime", "search", "downloads", "profile")
                                        val isDetailsTarget = targetRoute.startsWith("details/") || targetRoute.startsWith("anime_details/")
                                        when {
                                            isBottomTabSwitch -> {
                                                fadeIn(animationSpec = com.example.ui.components.MaQiMotion.springSpec()) +
                                                    scaleIn(initialScale = 0.97f, animationSpec = com.example.ui.components.MaQiMotion.springSpec())
                                            }
                                            isDetailsTarget -> {
                                                // Mochy-Style Card-to-Screen Container Transform from tapped poster bounds
                                                val origin = com.example.ui.components.MaQiContainerOriginTracker.currentTransformOrigin()
                                                scaleIn(
                                                    initialScale = 0.28f,
                                                    transformOrigin = origin,
                                                    animationSpec = com.example.ui.components.MaQiMotion.tweenSpec(360)
                                                ) + fadeIn(
                                                    animationSpec = com.example.ui.components.MaQiMotion.tweenSpec(240)
                                                )
                                            }
                                            else -> {
                                                slideIntoContainer(
                                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                                    animationSpec = com.example.ui.components.MaQiMotion.springSpec()
                                                ) + fadeIn(animationSpec = com.example.ui.components.MaQiMotion.springSpec())
                                            }
                                        }
                                    },
                                    exitTransition = {
                                        val initialRoute = initialState.destination.route ?: ""
                                        val targetRoute = targetState.destination.route ?: ""
                                        val isBottomTabSwitch = initialRoute in listOf("home", "anime", "search", "downloads", "profile") &&
                                                targetRoute in listOf("home", "anime", "search", "downloads", "profile")
                                        val isDetailsTarget = targetRoute.startsWith("details/") || targetRoute.startsWith("anime_details/")
                                        when {
                                            isBottomTabSwitch -> {
                                                fadeOut(animationSpec = com.example.ui.components.MaQiMotion.springSpec())
                                            }
                                            isDetailsTarget -> {
                                                scaleOut(
                                                    targetScale = 0.94f,
                                                    animationSpec = com.example.ui.components.MaQiMotion.tweenSpec(320)
                                                ) + fadeOut(animationSpec = com.example.ui.components.MaQiMotion.tweenSpec(260))
                                            }
                                            else -> {
                                                slideOutOfContainer(
                                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                                    animationSpec = com.example.ui.components.MaQiMotion.springSpec()
                                                ) + fadeOut(animationSpec = com.example.ui.components.MaQiMotion.springSpec())
                                            }
                                        }
                                    },
                                    popEnterTransition = {
                                        val initialRoute = initialState.destination.route ?: ""
                                        val targetRoute = targetState.destination.route ?: ""
                                        val isBottomTabSwitch = initialRoute in listOf("home", "anime", "search", "downloads", "profile") &&
                                                targetRoute in listOf("home", "anime", "search", "downloads", "profile")
                                        val isDetailsOrigin = initialRoute.startsWith("details/") || initialRoute.startsWith("anime_details/")
                                        when {
                                            isBottomTabSwitch -> {
                                                fadeIn(animationSpec = com.example.ui.components.MaQiMotion.springSpec())
                                            }
                                            isDetailsOrigin -> {
                                                scaleIn(
                                                    initialScale = 0.94f,
                                                    animationSpec = com.example.ui.components.MaQiMotion.closeTweenSpec(300)
                                                ) + fadeIn(animationSpec = com.example.ui.components.MaQiMotion.closeTweenSpec(280))
                                            }
                                            else -> {
                                                slideIntoContainer(
                                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                                    animationSpec = com.example.ui.components.MaQiMotion.springSpec()
                                                ) + fadeIn(animationSpec = com.example.ui.components.MaQiMotion.springSpec())
                                            }
                                        }
                                    },
                                    popExitTransition = {
                                        val initialRoute = initialState.destination.route ?: ""
                                        val isDetailsOrigin = initialRoute.startsWith("details/") || initialRoute.startsWith("anime_details/")
                                        if (isDetailsOrigin) {
                                            // Shrinks gently back into the exact tapped poster card (Mochy ContainerTransform curve)
                                            val origin = com.example.ui.components.MaQiContainerOriginTracker.currentTransformOrigin()
                                            scaleOut(
                                                targetScale = 0.26f,
                                                transformOrigin = origin,
                                                animationSpec = com.example.ui.components.MaQiMotion.closeTweenSpec(300)
                                            ) + fadeOut(
                                                animationSpec = com.example.ui.components.MaQiMotion.closeTweenSpec(240)
                                            )
                                        } else {
                                            slideOutOfContainer(
                                                towards = AnimatedContentTransitionScope.SlideDirection.End,
                                                animationSpec = com.example.ui.components.MaQiMotion.springSpec()
                                            ) + fadeOut(animationSpec = com.example.ui.components.MaQiMotion.springSpec())
                                        }
                                    }
                                ) {
                            composable("home") {
                                val featuredAnime by viewModel.featuredAnime.collectAsStateWithLifecycle()
                                val trendingHomeList by viewModel.trendingHome.collectAsStateWithLifecycle()
                                val homeCategoriesMap by viewModel.homeCategories.collectAsStateWithLifecycle()
                                val homeSections by viewModel.homeSections.collectAsStateWithLifecycle()
                                val continueWatchingHome by viewModel.continueWatchingHome.collectAsStateWithLifecycle()
                                val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
                                val curatedCollections by viewModel.curatedCollections.collectAsStateWithLifecycle()
                                val franchiseItems by viewModel.franchiseItems.collectAsStateWithLifecycle()
                                val heroItems by viewModel.heroItems.collectAsStateWithLifecycle()
                                val selectedHomeCategory by viewModel.selectedHomeCategory.collectAsStateWithLifecycle()
                                val homeCategoryFeeds by viewModel.homeCategoryFeeds.collectAsStateWithLifecycle()
                                val isLoadingHome by viewModel.isLoadingHome.collectAsStateWithLifecycle()
                                val isRefreshingHome by viewModel.isRefreshingHome.collectAsStateWithLifecycle()
                                val homeError by viewModel.homeError.collectAsStateWithLifecycle()
                                val indianStars by viewModel.indianStars.collectAsStateWithLifecycle()
                                val tabbedMovieShelves by viewModel.tabbedMovieShelves.collectAsStateWithLifecycle()
                                val tabbedSeriesShelves by viewModel.tabbedSeriesShelves.collectAsStateWithLifecycle()
                                val mostTrendingGridItems by viewModel.mostTrendingGridItems.collectAsStateWithLifecycle()
                                val isLoadingMoreMostTrending by viewModel.isLoadingMoreMostTrending.collectAsStateWithLifecycle()
                                val hasMoreMostTrending by viewModel.hasMoreMostTrending.collectAsStateWithLifecycle()
                                val becauseYouWatched by viewModel.becauseYouWatched.collectAsStateWithLifecycle()
                                val iconicCollections by viewModel.iconicCollections.collectAsStateWithLifecycle()
                                val activeCategoryFeed = homeCategoryFeeds[selectedHomeCategory] ?: com.example.data.moviebox.CategoryFeedState()

                                HomeScreen(
                                    featuredAnime = featuredAnime,
                                    trendingList = trendingHomeList,
                                    heroItems = heroItems,
                                    homeCategories = homeCategoriesMap,
                                    homeSections = homeSections,
                                    continueWatchingList = continueWatchingHome,
                                    watchlist = watchlist,
                                    curatedCollections = curatedCollections,
                                    franchiseList = franchiseItems,
                                    selectedCategory = selectedHomeCategory,
                                    categoryFeed = activeCategoryFeed,
                                    indianStars = indianStars,
                                    tabbedMovieShelves = tabbedMovieShelves,
                                    tabbedSeriesShelves = tabbedSeriesShelves,
                                    mostTrendingGridItems = mostTrendingGridItems,
                                    isLoadingMoreMostTrending = isLoadingMoreMostTrending,
                                    hasMoreMostTrending = hasMoreMostTrending,
                                    onCategorySelect = { tab -> viewModel.selectHomeCategory(tab) },
                                    onLoadMoreCategory = { viewModel.loadMoreHomeCategory() },
                                    onUpdateLanguageFilter = { tab, filter -> viewModel.updateLanguageCatalogFilter(tab, filter) },
                                    onUpdateTvFilter = { filter -> viewModel.updateTvCatalogFilter(filter) },
                                    onShortTvSortSelect = { sortLabel -> viewModel.selectShortTvQuickSort(sortLabel) },
                                    onInlineMovieSubTabSelect = { subTab -> viewModel.loadInlineMovieSubTab(subTab) },
                                    onInlineSeriesSubTabSelect = { subTab -> viewModel.loadInlineSeriesSubTab(subTab) },
                                    onLoadMoreMostTrending = { viewModel.loadMoreMostTrendingHome() },
                                    isLoading = isLoadingHome,
                                    isRefreshing = isRefreshingHome,
                                    errorMessage = homeError,
                                    onRetry = { viewModel.retryHome() },
                                    onRefresh = { viewModel.refreshActiveHomeCategory() },
                                    onDeleteContinueWatching = { cw ->
                                        viewModel.deleteContinueWatching(cw.animeId)
                                    },
                                    onToggleWatchlist = { media ->
                                        val alreadySaved = watchlist.any { it.id == media.id }
                                        if (alreadySaved) {
                                            viewModel.removeFromWatchlist(media.id)
                                            com.example.ui.components.MaQiToaster.info(
                                                message = "Removed from Watchlist",
                                                actionLabel = "Undo",
                                                onAction = {
                                                    val tmdbType = if (media.isMovie) "movie" else "tv"
                                                    viewModel.adjustWatchlist(media, "PLANNING", forceType = tmdbType)
                                                }
                                            )
                                        } else {
                                            val tmdbType = if (media.isMovie) "movie" else "tv"
                                            viewModel.adjustWatchlist(media, "PLANNING", forceType = tmdbType)
                                            com.example.data.analytics.DeviceTelemetryManager.onGuestWatchlistAdded(context, media.displayTitle)
                                            com.example.ui.components.MaQiToaster.success("Saved '${media.displayTitle}' to Watchlist")
                                        }
                                    },
                                    onAnimeClick = { animeId ->
                                        currentRoute = "details"
                                        navController.navigate("details/$animeId")
                                    },
                                    onPlayDemo = { anime ->
                                        val matchingCw = continueWatchingGlobal.find { it.animeId == anime.id }
                                        val resumeEp = matchingCw?.episodeNumber ?: 1
                                        val resumeProgress = matchingCw?.progressSeconds ?: 0
                                        val totalSecs = if (matchingCw != null && matchingCw.totalSeconds > 0) matchingCw.totalSeconds else 1440
                                        val resolvedPlayerType = when {
                                            anime.id >= 10_000_000 -> "DIRECT"
                                            !matchingCw?.playerType.isNullOrBlank() -> matchingCw!!.playerType
                                            anime.seasonsData != null && anime.seasonsData.isNotEmpty() -> "SERVER1"
                                            else -> ""
                                        }
                                        requestPlay(PlayerState(
                                            animeId = anime.id,
                                            title = anime.displayTitle,
                                            coverImage = anime.coverImage.displayImage,
                                            bannerImage = anime.bannerImage,
                                            episodeNumber = resumeEp,
                                            episodeTitle = if (matchingCw != null) matchingCw.episodeTitle else "Episode $resumeEp",
                                            progressSeconds = resumeProgress,
                                            totalSeconds = totalSecs,
                                            episodeInfo = if (matchingCw != null && resumeProgress > 30) "Episode $resumeEp - Resuming" else "Episode $resumeEp",
                                            playerType = resolvedPlayerType,
                                            anime = anime
                                        ))
                                    },
                                    onContinueWatchingPlay = { cw ->
                                        requestPlay(PlayerState(
                                            animeId = cw.animeId,
                                            title = cw.title,
                                            coverImage = cw.coverImage,
                                            bannerImage = cw.bannerImage,
                                            episodeNumber = cw.episodeNumber,
                                            episodeTitle = cw.episodeTitle,
                                            progressSeconds = cw.progressSeconds,
                                            totalSeconds = cw.totalSeconds,
                                            episodeInfo = "Episode ${cw.episodeNumber} - Resuming",
                                            playerType = cw.playerType
                                        ))
                                    },
                                    onSearchShortcut = {
                                        currentRoute = "search"
                                        navController.navigate("search")
                                    },
                                    onSearchShortcutWithQuery = { q ->
                                        viewModel.triggerImmediateSearch(q)
                                        if (currentRoute != "search") {
                                            currentRoute = "search"
                                            navController.navigate("search")
                                        }
                                    },
                                    onStarClick = { star ->
                                        if (star.personId > 0) {
                                            val encodedName = java.net.URLEncoder.encode(star.name, "UTF-8")
                                            val encodedAvatar = java.net.URLEncoder.encode(star.avatarUrl, "UTF-8")
                                            currentRoute = "star"
                                            navController.navigate("star/${star.personId}?name=$encodedName&avatar=$encodedAvatar")
                                        } else {
                                            viewModel.triggerImmediateSearch(star.name)
                                            if (currentRoute != "search") {
                                                currentRoute = "search"
                                                navController.navigate("search")
                                            }
                                        }
                                    },
                                    onSeeAllClick = { title, list ->
                                        val activeSections = viewModel.homeSections.value.ifEmpty {
                                            com.example.data.api.CloudflareConfigManager.currentHomeSections
                                        }
                                        val matchedSection = activeSections.firstOrNull {
                                            it.title.equals(title, ignoreCase = true) ||
                                            it.id.equals(title, ignoreCase = true) ||
                                            it.displayTabName.equals(title, ignoreCase = true) ||
                                            title.contains(it.title, ignoreCase = true) ||
                                            it.title.contains(title, ignoreCase = true)
                                        }
                                        val builderEndpoint = com.example.data.repository.TmdbHomeFeedBuilder.resolveEndpointForTitle(
                                            title = title,
                                            isTvContext = selectedHomeCategory == com.example.data.moviebox.HomeCategoryTab.SERIES
                                        )?.first
                                        viewModel.selectSeeAllList(
                                            title = title,
                                            list = list,
                                            isAnime = false,
                                            endpoint = builderEndpoint ?: matchedSection?.endpoint
                                        )
                                        currentRoute = "see_all"
                                        navController.navigate("see_all?source=home")
                                    },
                                    onOttPlatformClick = { platformName ->
                                        currentRoute = "ott_provider"
                                        val encodedPlatform = java.net.URLEncoder.encode(platformName, "UTF-8")
                                        navController.navigate("ott_provider/$encodedPlatform")
                                    },
                                    onCuratedCollectionClick = { collectionId ->
                                        currentRoute = "curated_collection"
                                        navController.navigate("curated_collection/$collectionId")
                                    },
                                    onFranchiseClick = { item ->
                                        viewModel.searchAnime(item.displayQuery, null)
                                        currentRoute = "search"
                                        navController.navigate("search")
                                    },
                                    scrollToTopTrigger = homeScrollToTopTrigger,
                                    becauseYouWatched = becauseYouWatched,
                                    iconicCollections = iconicCollections
                                )
                            }

                            composable("anime") {
                                val featuredAnime by viewModel.featuredAnime.collectAsStateWithLifecycle()
                                val trendingList by viewModel.trendingAnime.collectAsStateWithLifecycle()
                                val popularList by viewModel.popularAnime.collectAsStateWithLifecycle()
                                val animeCategories by viewModel.animeCategories.collectAsStateWithLifecycle()
                                val allAnimationList by viewModel.allAnimationAnime.collectAsStateWithLifecycle()
                                val continueWatchingAnime by viewModel.continueWatchingAnime.collectAsStateWithLifecycle()
                                val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
                                val tmdbAnimeList by viewModel.tmdbAnimeList.collectAsStateWithLifecycle()
                                val selectedAnimeFilter by viewModel.selectedAnimeFilter.collectAsStateWithLifecycle()
                                val animeFilterFeeds by viewModel.animeFilterFeeds.collectAsStateWithLifecycle()
                                val isLoadingAnime by viewModel.isLoadingAnime.collectAsStateWithLifecycle()
                                val isLoadingMoreAnimeGrid by viewModel.isLoadingMoreAnimeGrid.collectAsStateWithLifecycle()
                                val isRefreshingAnime by viewModel.isRefreshingAnime.collectAsStateWithLifecycle()
                                val animeError by viewModel.animeError.collectAsStateWithLifecycle()
                                val animeHindiOnly by viewModel.animeHindiOnly.collectAsStateWithLifecycle()
                                val activeAnimeFilterFeed = animeFilterFeeds[selectedAnimeFilter] ?: com.example.data.moviebox.CategoryFeedState()

                                AnimeScreen(
                                    featuredAnime = featuredAnime,
                                    trendingList = trendingList,
                                    popularList = popularList,
                                    animeCategories = animeCategories,
                                    allAnimationList = allAnimationList,
                                    continueWatchingList = continueWatchingAnime,
                                    watchlist = watchlist,
                                    tmdbAnimeList = tmdbAnimeList,
                                    selectedFilter = selectedAnimeFilter,
                                    filterFeed = activeAnimeFilterFeed,
                                    onFilterSelect = { tab -> viewModel.selectAnimeFilter(tab) },
                                    onLoadMoreFilter = { viewModel.loadMoreAnimeFilter() },
                                    onLoadMoreAllGrid = { viewModel.loadMoreAllAnimeGrid() },
                                    isLoadingMoreAllGrid = isLoadingMoreAnimeGrid,
                                    isLoading = isLoadingAnime,
                                    isRefreshing = isRefreshingAnime,
                                    errorMessage = animeError,
                                    onRetry = { viewModel.retryAnime() },
                                    onRefresh = { viewModel.refreshAnimeScreenData() },
                                    isHindiOnlyMode = animeHindiOnly,
                                    onToggleHindiMode = { hindi -> viewModel.setAnimeHindiOnly(hindi) },
                                    onChannelClick = { categoryId, channelTitle ->
                                        val encodedTitle = java.net.URLEncoder.encode(channelTitle, "UTF-8")
                                        currentRoute = "anime_channel"
                                        navController.navigate("anime_channel/$categoryId?title=$encodedTitle")
                                    },
                                    onDeleteContinueWatching = { cw ->
                                        viewModel.deleteContinueWatching(cw.animeId)
                                    },
                                    onAnimeClick = { animeId ->
                                        if (false) {
                                            currentRoute = "details"
                                            navController.navigate("details/$animeId")
                                        } else {
                                            currentRoute = "anime_details"
                                            navController.navigate("anime_details/$animeId?source=anime")
                                        }
                                    },
                                    onMovieGenreCardClick = { card ->
                                        val encTitle = java.net.URLEncoder.encode(card.title, "UTF-8")
                                        val encPoster = java.net.URLEncoder.encode(card.posterUrl, "UTF-8")
                                        val encKeyword = java.net.URLEncoder.encode(card.genreKeyword, "UTF-8")
                                        currentRoute = "ranked_genre_movies"
                                        navController.navigate("ranked_genre_movies/${card.id}?title=$encTitle&posterUrl=$encPoster&genreKeyword=$encKeyword")
                                    },
                                    onPlayMovieServer = { movie, serverNum ->
                                        val isMb = false
                                        val sType = "SERVER$serverNum"
                                        requestPlay(PlayerState(
                                            animeId = movie.id,
                                            title = movie.displayTitle,
                                            coverImage = movie.coverImage.displayImage,
                                            bannerImage = movie.bannerImage,
                                            episodeNumber = 1,
                                            episodeTitle = if (isMb) "Full Movie" else "Movie - Server $serverNum",
                                            progressSeconds = 0,
                                            totalSeconds = 6000,
                                            episodeInfo = if (isMb) "Movie • HD" else "Movie - Server $serverNum",
                                            playerType = sType,
                                            anime = movie,
                                            isCleanMode = !isMb
                                        ))
                                    },
                                    onPlayDemo = { anime ->
                                        val isMb = false
                                        val matchingCw = continueWatchingGlobal.find { it.animeId == anime.id }
                                        val resumeEp = matchingCw?.episodeNumber ?: 1
                                        val resumeProgress = matchingCw?.progressSeconds ?: 0
                                        val totalSecs = if (matchingCw != null && matchingCw.totalSeconds > 0) matchingCw.totalSeconds else 1440
                                        requestPlay(PlayerState(
                                            animeId = anime.id,
                                            title = anime.displayTitle,
                                            coverImage = anime.coverImage.displayImage,
                                            bannerImage = anime.bannerImage,
                                            episodeNumber = resumeEp,
                                            episodeTitle = if (matchingCw != null) matchingCw.episodeTitle else "Episode $resumeEp",
                                            progressSeconds = resumeProgress,
                                            totalSeconds = totalSecs,
                                            episodeInfo = if (matchingCw != null && resumeProgress > 30) "Episode $resumeEp - Resuming" else "Episode $resumeEp",
                                            playerType = (matchingCw?.playerType ?: if (anime.seasonsData != null && anime.seasonsData.isNotEmpty()) "SERVER1" else ""),
                                            anime = anime,
                                            isCleanMode = !isMb
                                        ))
                                    },
                                    onContinueWatchingPlay = { cw ->
                                        val isMb = false
                                        requestPlay(PlayerState(
                                            animeId = cw.animeId,
                                            title = cw.title,
                                            coverImage = cw.coverImage,
                                            bannerImage = cw.bannerImage,
                                            episodeNumber = cw.episodeNumber,
                                            episodeTitle = cw.episodeTitle,
                                            progressSeconds = cw.progressSeconds,
                                            totalSeconds = cw.totalSeconds,
                                            episodeInfo = "Episode ${cw.episodeNumber} - Resuming",
                                            playerType = cw.playerType,
                                            isCleanMode = !isMb
                                        ))
                                    },
                                    onSeeAllClick = { title, list ->
                                        val matchedSection = com.example.data.api.CloudflareConfigManager.currentAnimeSections.firstOrNull {
                                            it.title.equals(title, ignoreCase = true) ||
                                            it.id.equals(title, ignoreCase = true) ||
                                            it.displayTabName.equals(title, ignoreCase = true) ||
                                            title.contains(it.title, ignoreCase = true) ||
                                            it.title.contains(title, ignoreCase = true)
                                        }
                                        viewModel.selectSeeAllList(
                                            title = title,
                                            list = list,
                                            isAnime = true,
                                            endpoint = matchedSection?.endpoint
                                        )
                                        currentRoute = "anime_more"
                                        val encodedTitle = java.net.URLEncoder.encode(title, "UTF-8")
                                        navController.navigate("anime_more?title=$encodedTitle")
                                    },
                                    onSearchShortcut = {
                                        currentRoute = "anime_search"
                                        navController.navigate("anime_search")
                                    },
                                    onSearchShortcutWithQuery = { q ->
                                        viewModel.submitWorkerAnimeSearch(q)
                                        if (currentRoute != "anime_search") {
                                            currentRoute = "anime_search"
                                            navController.navigate("anime_search")
                                        }
                                    }
                                )
                            }

                            composable("search") {
                                BackHandler {
                                    viewModel.searchAnime("", null)
                                    navController.popBackStack()
                                }
                                val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                                val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
                                val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
                                val isLoadingSearch by viewModel.isLoadingSearch.collectAsStateWithLifecycle()
                                val searchError by viewModel.searchError.collectAsStateWithLifecycle()
                                val popularMovies by viewModel.popularMovies.collectAsStateWithLifecycle()
                                val popularTvShows by viewModel.popularTvShows.collectAsStateWithLifecycle()
                                val everyoneSearchTerms by viewModel.everyoneSearchTerms.collectAsStateWithLifecycle()
                                val topSearchedMovies by viewModel.topSearchedMovies.collectAsStateWithLifecycle()
                                val topSearchedSeries by viewModel.topSearchedSeries.collectAsStateWithLifecycle()
                                val isSearchSubmitted by viewModel.isSearchSubmitted.collectAsStateWithLifecycle()
                                val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()

                                SearchScreen(
                                    searchQuery = searchQuery,
                                    selectedGenre = selectedGenre,
                                    searchResults = searchResults,
                                    isLoading = isLoadingSearch,
                                    errorMessage = searchError,
                                    onRetry = { viewModel.retrySearch() },
                                    popularMoviesList = popularMovies,
                                    popularTvShowsList = popularTvShows,
                                    everyoneSearchTerms = everyoneSearchTerms,
                                    isSearchSubmitted = isSearchSubmitted,
                                    searchHistory = searchHistory,
                                    onRemoveSearchHistoryItem = { query -> viewModel.removeSearchQuery(query) },
                                    onClearSearchHistory = { viewModel.clearSearchHistory() },
                                    onSaveSearchQuery = { query -> viewModel.addSearchQuery(query) },
                                    onQueryChange = { query -> viewModel.searchAnime(query, selectedGenre) },
                                    onGenreSelect = { genre -> viewModel.selectGenre(genre) },
                                    onSearchSubmittedChange = { submitted ->
                                        viewModel.setSearchSubmitted(submitted)
                                        if (submitted) {
                                            viewModel.triggerImmediateSearch()
                                        }
                                    },
                                    onAnimeClick = { animeId ->
                                        currentRoute = "details"
                                        navController.navigate("details/$animeId")
                                    },
                                    onBackClick = {
                                        viewModel.searchAnime("", null)
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable("downloads") {
                                DownloadsScreen(
                                    onBackClick = {
                                        activeTab = "home"
                                        currentRoute = "home"
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = false }
                                        }
                                    },
                                    showBackButton = false
                                )
                            }

                            composable("watchlist") {
                                val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()

                                WatchlistScreen(
                                    watchlist = watchlist,
                                    onAnimeClick = { animeId ->
                                        if (false) {
                                            currentRoute = "details"
                                            navController.navigate("details/$animeId")
                                        } else {
                                            val clickedItem = watchlist.find { it.id == animeId }
                                            val isAnime = clickedItem?.type?.equals("anime", ignoreCase = true) == true ||
                                                          clickedItem?.type?.lowercase() in listOf("releasing", "finished", "not_yet_released", "cancelled", "hiatus") ||
                                                          viewModel.isWorkerAnime(animeId) ||
                                                          (animeId < 10_000_000 && clickedItem?.type?.equals("tv", ignoreCase = true) != true)

                                            if (isAnime) {
                                                currentRoute = "anime_details"
                                                navController.navigate("anime_details/$animeId?source=watchlist")
                                            } else {
                                                currentRoute = "details"
                                                navController.navigate("details/$animeId")
                                            }
                                        }
                                    },
                                    onRemove = { id -> viewModel.removeFromWatchlist(id) },
                                    onProgressChange = { id, progress -> viewModel.updateEpisodeProgress(id, progress) },
                                    onStatusChange = { id, status -> viewModel.updateWatchlistStatus(id, status) },
                                    onExploreClick = {
                                        activeTab = "home"
                                        currentRoute = "home"
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = false }
                                        }
                                    },
                                    onBackClick = {
                                        if (!navController.popBackStack()) {
                                            activeTab = "profile"
                                            currentRoute = "profile"
                                            navController.navigate("profile") {
                                                popUpTo("home") { inclusive = false }
                                            }
                                        }
                                    },
                                    onPlayCustomStream = { item ->
                                        val matchingCw = continueWatchingGlobal.find { it.animeId == item.id }
                                        val resumeEp = matchingCw?.episodeNumber ?: item.episodeProgress.coerceAtLeast(1)
                                        val resumeProgress = matchingCw?.progressSeconds ?: 0
                                        val totalSecs = if (matchingCw != null && matchingCw.totalSeconds > 0) matchingCw.totalSeconds else 1440
                                        requestPlay(PlayerState(
                                            animeId = item.id,
                                            title = item.title,
                                            coverImage = item.coverImage,
                                            bannerImage = item.bannerImage,
                                            episodeNumber = resumeEp,
                                            episodeTitle = "Episode $resumeEp",
                                            progressSeconds = resumeProgress,
                                            totalSeconds = totalSecs,
                                            episodeInfo = if (resumeProgress > 30) "Episode $resumeEp - Resuming" else "Episode $resumeEp",
                                            playerType = matchingCw?.playerType ?: ""
                                        ))
                                    }
                                )
                            }

                            composable("profile") {
                                val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
                                val continueWatchingList by viewModel.continueWatchingList.collectAsStateWithLifecycle()

                                ProfileScreen(
                                    watchlist = watchlist,
                                    continueWatchingList = continueWatchingList,
                                    onPlayContinueWatching = { cw ->
                                        requestPlay(PlayerState(
                                            animeId = cw.animeId,
                                            title = cw.title,
                                            coverImage = cw.coverImage,
                                            bannerImage = cw.bannerImage,
                                            episodeNumber = cw.episodeNumber,
                                            episodeTitle = cw.episodeTitle,
                                            progressSeconds = cw.progressSeconds,
                                            totalSeconds = cw.totalSeconds,
                                            episodeInfo = "Episode ${cw.episodeNumber} - Resuming",
                                            playerType = cw.playerType
                                        ))
                                    },
                                    onAnimeClick = { animeId ->
                                        currentRoute = "details"
                                        navController.navigate("details/$animeId")
                                    },
                                    onClearAllData = {
                                        viewModel.clearWatchlist()
                                    },
                                    onDeleteContinueWatching = { animeId ->
                                        viewModel.deleteContinueWatching(animeId)
                                    },
                                    onClearContinueWatching = {
                                        viewModel.clearContinueWatching()
                                    },
                                    onOpenWatchlist = {
                                        currentRoute = "watchlist"
                                        navController.navigate("watchlist")
                                    },
                                    resetSubScreenTrigger = resetProfileSubScreens,
                                    onNavigateToLogin = {
                                        navController.navigate("login")
                                    },
                                    onBack = {
                                        if (!navController.popBackStack()) {
                                            activeTab = "home"
                                            currentRoute = "home"
                                            navController.navigate("home") {
                                                popUpTo("home") { inclusive = false }
                                            }
                                        }
                                    }
                                )
                            }

                            composable("login") {
                                LoginScreen(
                                    onNavigateBack = {
                                        if (!navController.popBackStack()) {
                                            activeTab = "profile"
                                            currentRoute = "profile"
                                            navController.navigate("profile") {
                                                popUpTo("home") { inclusive = false }
                                            }
                                        }
                                    },
                                    onNavigateToSignUp = {
                                        navController.navigate("signup")
                                    }
                                )
                            }

                            composable("signup") {
                                SignUpScreen(
                                    onNavigateBack = {
                                        if (!navController.popBackStack()) {
                                            navController.navigate("login") {
                                                popUpTo("home") { inclusive = false }
                                            }
                                        }
                                    },
                                    onNavigateToLogin = {
                                        if (!navController.popBackStack()) {
                                            navController.navigate("login") {
                                                popUpTo("home") { inclusive = false }
                                            }
                                        }
                                    }
                                )
                            }

                            composable(
                                route = "details/{animeId}",
                                arguments = listOf(navArgument("animeId") { type = NavType.IntType })
                            ) { backStackEntry ->
                                val animeId = backStackEntry.arguments?.getInt("animeId") ?: 0
                                
                                LaunchedEffect(animeId) {
                                    viewModel.loadAnimeDetails(animeId, source = "home")
                                }

                                val animeDetails by viewModel.selectedAnimeDetails.collectAsStateWithLifecycle()
                                val localItem by viewModel.localWatchlistItem.collectAsStateWithLifecycle()
                                val isLoadingDetails by viewModel.isLoadingDetails.collectAsStateWithLifecycle()
                                val detailsError by viewModel.detailsError.collectAsStateWithLifecycle()
                                val seasonEpisodes by viewModel.seasonEpisodes.collectAsStateWithLifecycle()
                                val isLoadingEpisodes by viewModel.isLoadingEpisodes.collectAsStateWithLifecycle()
                                val popularMovies by viewModel.popularMovies.collectAsStateWithLifecycle()
                                val tmdbSimilarList by viewModel.detailsSimilarAnime.collectAsStateWithLifecycle()
                                val isLoadingSimilar by viewModel.isLoadingSimilar.collectAsStateWithLifecycle()
                                val movieBoxDubs by viewModel.movieBoxDubs.collectAsStateWithLifecycle()

                                AnimeDetailsScreen(
                                    anime = animeDetails,
                                    localWatchlistItem = localItem,
                                    continueWatching = continueWatchingGlobal.find { it.animeId == animeId },
                                    isLoading = isLoadingDetails,
                                    errorMessage = detailsError,
                                    onRetry = { viewModel.retryDetails(animeId) },
                                    seasonEpisodes = seasonEpisodes,
                                    isLoadingEpisodes = isLoadingEpisodes,
                                    recommendations = if (tmdbSimilarList.isNotEmpty()) tmdbSimilarList else popularMovies,
                                    isLoadingRecommendations = isLoadingSimilar,
                                    movieBoxDubs = movieBoxDubs,
                                    onSelectDub = { dub ->
                                        val dubLocalId = viewModel.switchMovieBoxDub(dub)
                                        if (dubLocalId != animeId) {
                                            navController.navigate("details/$dubLocalId") {
                                                popUpTo("details/$animeId") { inclusive = true }
                                            }
                                        }
                                    },
                                    onAnimeClick = { id ->
                                        currentRoute = "details"
                                        navController.navigate("details/$id")
                                    },
                                    onSeeAllClick = { title, list ->
                                        viewModel.selectSeeAllList(title, list)
                                        currentRoute = "see_all"
                                        navController.navigate("see_all?source=home")
                                    },
                                    onSeasonChange = { tvId, seasonNum ->
                                        viewModel.loadSeasonEpisodes(tvId, seasonNum)
                                    },
                                    onBackClick = {
                                        navController.popBackStack()
                                    },
                                    onAdjustWatchlist = { anime, status ->
                                        val tmdbType = if (
                                            anime.id >= 10_000_000 ||
                                            anime.status.equals("movie", ignoreCase = true) ||
                                            anime.type.equals("movie", ignoreCase = true)
                                        ) "movie" else "tv"
                                        viewModel.adjustWatchlist(anime, status, forceType = tmdbType)
                                        com.example.data.analytics.DeviceTelemetryManager.onGuestWatchlistAdded(context, anime.displayTitle)
                                    },
                                    onRemoveFromWatchlist = { id ->
                                        viewModel.removeFromWatchlist(id)
                                    },
                                    onPlayCustomStream = { anime, epIndex, seasonNum, playerType ->
                                        val matchingCw = continueWatchingGlobal.find { it.animeId == anime.id }
                                        val resumeProgress = if (matchingCw != null && matchingCw.episodeNumber == epIndex) matchingCw.progressSeconds else 0
                                        val totalDuration = if (matchingCw != null && matchingCw.totalSeconds > 0) matchingCw.totalSeconds else 1440
                                        requestPlay(PlayerState(
                                            animeId = anime.id,
                                            title = anime.displayTitle,
                                            seasonNumber = seasonNum,
                                            coverImage = anime.coverImage.displayImage,
                                            bannerImage = anime.bannerImage,
                                            episodeNumber = epIndex,
                                            episodeTitle = "Episode $epIndex",
                                            progressSeconds = resumeProgress,
                                            totalSeconds = totalDuration,
                                            episodeInfo = if (resumeProgress > 30) "Episode $epIndex - Resuming" else "Episode $epIndex",
                                            playerType = playerType,
                                            anime = anime
                                        ))
                                    }
                                )
                            }

                            composable(
                                route = "anime_details/{animeId}?source={source}",
                                arguments = listOf(
                                    navArgument("animeId") { type = NavType.IntType },
                                    navArgument("source") {
                                        type = NavType.StringType
                                        defaultValue = "anime"
                                    }
                                )
                            ) { backStackEntry ->
                                val animeId = backStackEntry.arguments?.getInt("animeId") ?: 0
                                val source = backStackEntry.arguments?.getString("source") ?: "anime"
                                val isCleanPlayerMode = (source == "anime")
                                
                                LaunchedEffect(animeId) {
                                    viewModel.loadWorkerAnimeDetails(animeId)
                                }

                                val workerAnime by viewModel.selectedWorkerAnime.collectAsStateWithLifecycle()
                                val localItem by viewModel.localWatchlistItem.collectAsStateWithLifecycle()
                                val isLoadingWorkerDetails by viewModel.isLoadingWorkerDetails.collectAsStateWithLifecycle()
                                val workerDetailsError by viewModel.workerDetailsError.collectAsStateWithLifecycle()
                                val workerSimilarAnime by viewModel.workerSimilarAnime.collectAsStateWithLifecycle()

                                AnimeWorkerDetailsScreen(
                                    anime = workerAnime,
                                    localWatchlistItem = localItem,
                                    similarAnime = workerSimilarAnime,
                                    continueWatchingItem = continueWatchingGlobal.find { it.animeId == animeId },
                                    isLoading = isLoadingWorkerDetails,
                                    errorMessage = workerDetailsError,
                                    isCleanMode = isCleanPlayerMode,
                                    onBackClick = {
                                        navController.popBackStack()
                                    },
                                    onRetry = { viewModel.loadWorkerAnimeDetails(animeId) },
                                    onAnimeClick = { id ->
                                        currentRoute = "anime_details"
                                        navController.navigate("anime_details/$id?source=$source")
                                    },
                                    onPlayEpisode = { anime, epIndex, seasonNum, serverName ->
                                        val matchingCw = continueWatchingGlobal.find { it.animeId == anime.id }
                                        val resumeProgress = if (matchingCw != null && matchingCw.episodeNumber == epIndex) matchingCw.progressSeconds else 0
                                        val totalDuration = if (matchingCw != null && matchingCw.totalSeconds > 0) matchingCw.totalSeconds else 1440
                                        requestPlay(PlayerState(
                                            animeId = anime.id,
                                            title = anime.displayTitle,
                                            seasonNumber = seasonNum,
                                            coverImage = anime.coverImage.displayImage,
                                            bannerImage = anime.bannerImage,
                                            episodeNumber = epIndex,
                                            episodeTitle = "Episode $epIndex",
                                            progressSeconds = resumeProgress,
                                            totalSeconds = totalDuration,
                                            episodeInfo = if (resumeProgress > 30) "Episode $epIndex - Resuming" else "Episode $epIndex",
                                            playerType = serverName,
                                            anime = anime,
                                            isCleanMode = isCleanPlayerMode
                                        ))
                                    },
                                    onAddToWatchlist = { anime, status ->
                                        viewModel.adjustWatchlist(anime, status, forceType = "anime")
                                        com.example.data.analytics.DeviceTelemetryManager.onGuestWatchlistAdded(context, anime.displayTitle)
                                    },
                                    onRemoveFromWatchlist = { id ->
                                        viewModel.removeFromWatchlist(id)
                                    }
                                )
                            }

                            composable("anime_search") {
                                BackHandler {
                                    viewModel.clearWorkerAnimeSearch()
                                    navController.popBackStack()
                                }
                                val aSearchQuery by viewModel.animeSearchQuery.collectAsStateWithLifecycle()
                                val aSelectedGenre by viewModel.animeSearchSelectedGenre.collectAsStateWithLifecycle()
                                val aSearchResults by viewModel.animeSearchResults.collectAsStateWithLifecycle()
                                val aIsLoading by viewModel.isLoadingAnimeSearch.collectAsStateWithLifecycle()
                                val aSuggestions by viewModel.animeSearchSuggestions.collectAsStateWithLifecycle()
                                val aSortOption by viewModel.animeSearchSortOption.collectAsStateWithLifecycle()
                                val trendingAnimeList by viewModel.trendingAnime.collectAsStateWithLifecycle()
                                val popularAnimeList by viewModel.popularAnime.collectAsStateWithLifecycle()
                                val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()

                                AnimeSearchScreen(
                                    searchQuery = aSearchQuery,
                                    selectedGenre = aSelectedGenre,
                                    searchResults = aSearchResults,
                                    trendingAnimeList = trendingAnimeList,
                                    popularAnimeList = popularAnimeList,
                                    searchHistory = searchHistory,
                                    searchSuggestions = aSuggestions,
                                    sortOption = aSortOption,
                                    isLoading = aIsLoading,
                                    onQueryChange = { query ->
                                        viewModel.searchWorkerAnime(query, aSelectedGenre)
                                    },
                                    onSearchSubmit = { query ->
                                        viewModel.submitWorkerAnimeSearch(query)
                                    },
                                    onGenreSelect = { genre ->
                                        viewModel.searchWorkerAnime(aSearchQuery, genre)
                                    },
                                    onSortChange = { sort ->
                                        viewModel.setAnimeSearchSort(sort)
                                    },
                                    onRemoveSearchHistoryItem = { item ->
                                        viewModel.removeSearchQuery(item)
                                    },
                                    onClearSearchHistory = {
                                        viewModel.clearSearchHistory()
                                    },
                                    onAnimeClick = { animeId ->
                                        if (false) {
                                            currentRoute = "details"
                                            navController.navigate("details/$animeId")
                                        } else {
                                            currentRoute = "anime_details"
                                            navController.navigate("anime_details/$animeId?source=anime")
                                        }
                                    },
                                    onBackClick = {
                                        viewModel.clearWorkerAnimeSearch()
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(
                                route = "see_all?source={source}",
                                arguments = listOf(navArgument("source") {
                                    type = NavType.StringType
                                    defaultValue = "home"
                                })
                            ) { backStackEntry ->
                                val source = backStackEntry.arguments?.getString("source") ?: "home"
                                val isAnimeSection = (source == "anime")

                                LaunchedEffect(source) {
                                    activeTab = if (isAnimeSection) "anime" else "home"
                                    viewModel.setIsSeeAllAnime(isAnimeSection)
                                }
                                val seeAllTitle by viewModel.seeAllTitle.collectAsStateWithLifecycle()
                                val seeAllItems by viewModel.seeAllItems.collectAsStateWithLifecycle()
                                val isSeeAllLoadingNextPage by viewModel.isSeeAllLoadingNextPage.collectAsStateWithLifecycle()
                                val seeAllError by viewModel.seeAllError.collectAsStateWithLifecycle()
                                val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()

                                val ottPlatforms = remember {
                                    listOf("Netflix", "Prime Video", "Jio Hotstar", "Disney+ Hotstar", "Sony LIV", "MX Player", "Zee5", "Zee 5", "Crunchyroll", "Amazon miniTV")
                                }

                                if (isAnimeSection) {
                                    AnimeMoreScreen(
                                        title = seeAllTitle,
                                        animeList = seeAllItems,
                                        isLoadingNextPage = isSeeAllLoadingNextPage,
                                        isRefreshing = isSeeAllLoadingNextPage,
                                        errorMessage = seeAllError,
                                        onLoadMore = { viewModel.loadSeeAllNextPage() },
                                        onRefresh = { viewModel.refreshSeeAllList() },
                                        onAnimeClick = { animeId ->
                                            if (false) {
                                                currentRoute = "details"
                                                navController.navigate("details/$animeId")
                                            } else {
                                                currentRoute = "anime_details"
                                                navController.navigate("anime_details/$animeId?source=anime")
                                            }
                                        },
                                        onBackClick = { navController.popBackStack() },
                                        watchlist = watchlist
                                    )
                                } else if (ottPlatforms.contains(seeAllTitle)) {
                                    OttProviderScreen(
                                        platformName = seeAllTitle,
                                        animeList = seeAllItems,
                                        isLoadingNextPage = isSeeAllLoadingNextPage,
                                        isRefreshing = isSeeAllLoadingNextPage,
                                        errorMessage = seeAllError,
                                        onLoadMore = { viewModel.loadSeeAllNextPage() },
                                        onRefresh = { viewModel.refreshSeeAllList() },
                                        onAnimeClick = { animeId ->
                                            currentRoute = "details"
                                            navController.navigate("details/$animeId")
                                        },
                                        onBackClick = { navController.popBackStack() },
                                        watchlist = watchlist
                                    )
                                } else {
                                    SeeAllScreen(
                                        title = seeAllTitle,
                                        animeList = seeAllItems,
                                        isLoadingNextPage = isSeeAllLoadingNextPage,
                                        isRefreshing = isSeeAllLoadingNextPage,
                                        errorMessage = seeAllError,
                                        onLoadMore = { viewModel.loadSeeAllNextPage() },
                                        onRefresh = { viewModel.refreshSeeAllList() },
                                        onAnimeClick = { animeId ->
                                            currentRoute = "details"
                                            navController.navigate("details/$animeId")
                                        },
                                        onBackClick = { navController.popBackStack() },
                                        watchlist = watchlist
                                    )
                                }
                            }

                            // Dedicated OTT Provider Screen
                            composable(
                                route = "ott_provider/{platformName}",
                                arguments = listOf(navArgument("platformName") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val rawPlatform = backStackEntry.arguments?.getString("platformName") ?: "Netflix"
                                val platformName = java.net.URLDecoder.decode(rawPlatform, "UTF-8")

                                LaunchedEffect(platformName) {
                                    activeTab = "home"
                                    viewModel.setIsSeeAllAnime(false)
                                    viewModel.selectSeeAllList(
                                        title = platformName,
                                        list = emptyList(),
                                        isAnime = false,
                                        endpoint = null
                                    )
                                }
                                val seeAllItems by viewModel.seeAllItems.collectAsStateWithLifecycle()
                                val isSeeAllLoadingNextPage by viewModel.isSeeAllLoadingNextPage.collectAsStateWithLifecycle()
                                val seeAllError by viewModel.seeAllError.collectAsStateWithLifecycle()
                                val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()

                                OttProviderScreen(
                                    platformName = platformName,
                                    animeList = seeAllItems,
                                    isLoadingNextPage = isSeeAllLoadingNextPage,
                                    isRefreshing = isSeeAllLoadingNextPage,
                                    errorMessage = seeAllError,
                                    onLoadMore = { viewModel.loadSeeAllNextPage() },
                                    onRefresh = { viewModel.refreshSeeAllList() },
                                    onAnimeClick = { animeId ->
                                        currentRoute = "details"
                                        navController.navigate("details/$animeId")
                                    },
                                    onBackClick = { navController.popBackStack() },
                                    watchlist = watchlist
                                )
                            }

                            // Dedicated Anime More Screen (No page limit)
                            composable(
                                route = "anime_more?title={title}",
                                arguments = listOf(navArgument("title") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                })
                            ) { backStackEntry ->
                                val rawTitle = backStackEntry.arguments?.getString("title") ?: ""
                                val paramTitle = if (rawTitle.isNotEmpty()) java.net.URLDecoder.decode(rawTitle, "UTF-8") else ""

                                LaunchedEffect(paramTitle) {
                                    activeTab = "anime"
                                    viewModel.setIsSeeAllAnime(true)
                                }
                                val seeAllTitle by viewModel.seeAllTitle.collectAsStateWithLifecycle()
                                val resolvedTitle = if (paramTitle.isNotEmpty()) paramTitle else seeAllTitle
                                val seeAllItems by viewModel.seeAllItems.collectAsStateWithLifecycle()
                                val isSeeAllLoadingNextPage by viewModel.isSeeAllLoadingNextPage.collectAsStateWithLifecycle()
                                val seeAllError by viewModel.seeAllError.collectAsStateWithLifecycle()
                                val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()

                                AnimeMoreScreen(
                                    title = resolvedTitle,
                                    animeList = seeAllItems,
                                    isLoadingNextPage = isSeeAllLoadingNextPage,
                                    isRefreshing = isSeeAllLoadingNextPage,
                                    errorMessage = seeAllError,
                                    onLoadMore = { viewModel.loadSeeAllNextPage() },
                                    onRefresh = { viewModel.refreshSeeAllList() },
                                    onAnimeClick = { animeId ->
                                        if (false) {
                                            currentRoute = "details"
                                            navController.navigate("details/$animeId")
                                        } else {
                                            currentRoute = "anime_details"
                                            navController.navigate("anime_details/$animeId?source=anime")
                                        }
                                    },
                                    onBackClick = { navController.popBackStack() },
                                    watchlist = watchlist
                                )
                            }

                            composable(
                                route = "curated_collection/{collectionId}",
                                arguments = listOf(navArgument("collectionId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val collectionId = backStackEntry.arguments?.getString("collectionId") ?: ""
                                LaunchedEffect(collectionId) {
                                    viewModel.loadCuratedCollection(collectionId)
                                }

                                val selectedCollection by viewModel.selectedCuratedCollection.collectAsStateWithLifecycle()
                                val collectionItems by viewModel.curatedCollectionItems.collectAsStateWithLifecycle()
                                val isLoadingCollection by viewModel.isLoadingCuratedCollection.collectAsStateWithLifecycle()
                                val isLoadingMoreCollection by viewModel.isLoadingMoreCuratedCollection.collectAsStateWithLifecycle()
                                val hasMoreCollectionItems by viewModel.hasMoreCuratedItems.collectAsStateWithLifecycle()

                                CuratedCollectionScreen(
                                    collection = selectedCollection,
                                    items = collectionItems,
                                    isLoading = isLoadingCollection,
                                    isLoadingMore = isLoadingMoreCollection,
                                    hasMore = hasMoreCollectionItems,
                                    onLoadMore = {
                                        viewModel.loadMoreCuratedItems()
                                    },
                                    onAnimeClick = { animeId ->
                                        currentRoute = "details"
                                        navController.navigate("details/$animeId")
                                    },
                                    onPlayMovieServer = { movie, serverNum ->
                                        val sType = "SERVER$serverNum"
                                        requestPlay(PlayerState(
                                            animeId = movie.id,
                                            title = movie.displayTitle,
                                            coverImage = movie.coverImage.displayImage,
                                            bannerImage = movie.bannerImage,
                                            episodeNumber = 1,
                                            episodeTitle = "Movie - Server $serverNum",
                                            progressSeconds = 0,
                                            totalSeconds = 6000,
                                            episodeInfo = "Movie - Server $serverNum",
                                            playerType = sType,
                                            anime = movie,
                                            isCleanMode = true
                                        ))
                                    },
                                    onBackClick = {
                                        navController.popBackStack()
                                    },
                                    onRetry = {
                                        viewModel.loadCuratedCollection(collectionId)
                                    }
                                )
                            }

                            composable(
                                route = "ranked_genre_movies/{genreId}?title={title}&posterUrl={posterUrl}&genreKeyword={genreKeyword}",
                                arguments = listOf(
                                    navArgument("genreId") { type = NavType.StringType },
                                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("posterUrl") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("genreKeyword") { type = NavType.StringType; defaultValue = "" }
                                )
                            ) { backStackEntry ->
                                val genreId = backStackEntry.arguments?.getString("genreId") ?: ""
                                val title = backStackEntry.arguments?.getString("title") ?: ""
                                val posterUrl = backStackEntry.arguments?.getString("posterUrl") ?: ""
                                val genreKeyword = backStackEntry.arguments?.getString("genreKeyword") ?: ""

                                LaunchedEffect(genreId) {
                                    viewModel.loadRankedGenreMovies(genreId, title, posterUrl, genreKeyword)
                                }

                                val genreCard by viewModel.rankedGenreCard.collectAsStateWithLifecycle()
                                val rankedTitle by viewModel.rankedGenreTitle.collectAsStateWithLifecycle()
                                val rankedPoster by viewModel.rankedGenrePoster.collectAsStateWithLifecycle()
                                val rankedAnimeList by viewModel.rankedGenreItems.collectAsStateWithLifecycle()
                                val isLoadingRanked by viewModel.isLoadingRankedGenre.collectAsStateWithLifecycle()

                                RankedGenreMoviesScreen(
                                    genreCard = genreCard,
                                    genreTitle = if (rankedTitle.isNotBlank()) rankedTitle else title,
                                    genrePosterUrl = if (rankedPoster.isNotBlank()) rankedPoster else posterUrl,
                                    rankedAnimeList = rankedAnimeList,
                                    isLoading = isLoadingRanked,
                                    onAnimeClick = { animeId ->
                                        if (false) {
                                            currentRoute = "details"
                                            navController.navigate("details/$animeId")
                                        } else {
                                            currentRoute = "anime_details"
                                            navController.navigate("anime_details/$animeId?source=anime")
                                        }
                                    },
                                    onPlayMovieServer = { movie, _ ->
                                        if (false) {
                                            currentRoute = "details"
                                            navController.navigate("details/${movie.id}")
                                        } else {
                                            currentRoute = "anime_details"
                                            navController.navigate("anime_details/${movie.id}?source=anime")
                                        }
                                    },
                                    onBackClick = {
                                        navController.popBackStack()
                                    },
                                    onRetry = {
                                        viewModel.loadRankedGenreMovies(genreId, title, posterUrl, genreKeyword)
                                    }
                                )
                            }

                            composable(
                                route = "star/{personId}?name={name}&avatar={avatar}",
                                arguments = listOf(
                                    navArgument("personId") { type = NavType.IntType },
                                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("avatar") { type = NavType.StringType; defaultValue = "" }
                                )
                            ) { backStackEntry ->
                                val personId = backStackEntry.arguments?.getInt("personId") ?: 0
                                val rawName = backStackEntry.arguments?.getString("name") ?: ""
                                val rawAvatar = backStackEntry.arguments?.getString("avatar") ?: ""
                                val decodedName = try {
                                    java.net.URLDecoder.decode(rawName, "UTF-8")
                                } catch (_: Exception) {
                                    rawName
                                }
                                val decodedAvatar = try {
                                    val decoded = java.net.URLDecoder.decode(rawAvatar, "UTF-8")
                                    if (decoded.startsWith("http")) decoded else rawAvatar
                                } catch (_: Exception) {
                                    rawAvatar
                                }

                                LaunchedEffect(personId) {
                                    viewModel.loadStarDetail(personId)
                                }

                                val starDetail by viewModel.selectedStarDetail.collectAsStateWithLifecycle()
                                val isLoadingStar by viewModel.isLoadingStarDetail.collectAsStateWithLifecycle()
                                val starError by viewModel.starDetailError.collectAsStateWithLifecycle()

                                StarDetailScreen(
                                    personId = personId,
                                    initialName = decodedName,
                                    initialAvatar = decodedAvatar,
                                    starDetail = starDetail?.takeIf { it.id == personId },
                                    isLoading = isLoadingStar,
                                    errorMessage = starError,
                                    onBackClick = { navController.popBackStack() },
                                    onRetry = { viewModel.loadStarDetail(personId) },
                                    onAnimeClick = { animeId ->
                                        currentRoute = "details"
                                        navController.navigate("details/$animeId")
                                    }
                                )
                            }

                            composable(
                                route = "anime_channel/{categoryId}?title={title}",
                                arguments = listOf(
                                    navArgument("categoryId") { type = NavType.IntType },
                                    navArgument("title") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { backStackEntry ->
                                val categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0
                                val rawTitle = backStackEntry.arguments?.getString("title") ?: ""
                                val decodedTitle = try {
                                    java.net.URLDecoder.decode(rawTitle, "UTF-8")
                                } catch (_: Exception) {
                                    rawTitle
                                }.ifBlank { "Channel" }

                                LaunchedEffect(categoryId, decodedTitle) {
                                    activeTab = "anime"
                                    viewModel.loadToonWorldChannel(categoryId, decodedTitle)
                                }

                                val channelItems by viewModel.channelItems.collectAsStateWithLifecycle()
                                val channelIsLoading by viewModel.channelIsLoading.collectAsStateWithLifecycle()
                                val channelIsLoadingMore by viewModel.channelIsLoadingMore.collectAsStateWithLifecycle()
                                val channelHasMore by viewModel.channelHasMore.collectAsStateWithLifecycle()
                                val channelError by viewModel.channelError.collectAsStateWithLifecycle()
                                val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()

                                AnimeMoreScreen(
                                    title = decodedTitle,
                                    animeList = channelItems,
                                    isLoadingNextPage = channelIsLoading || channelIsLoadingMore,
                                    isRefreshing = channelIsLoading,
                                    hasMore = channelHasMore,
                                    errorMessage = channelError,
                                    onLoadMore = { viewModel.loadMoreToonWorldChannel() },
                                    onRefresh = { viewModel.loadToonWorldChannel(categoryId, decodedTitle, forceRefresh = true) },
                                    onAnimeClick = { animeId ->
                                        currentRoute = "anime_details"
                                        navController.navigate("anime_details/$animeId?source=anime")
                                    },
                                    onBackClick = { navController.popBackStack() },
                                    watchlist = watchlist
                                )
                            }
                        }

                        // Real-time search results dropdown overlay
                        if (searchQuery.isNotEmpty() && currentRoute != "home" && currentRoute != "anime" && currentRoute != "search" && currentRoute != "anime_search" && currentRoute != "details" && currentRoute != "anime_details" && currentRoute != "see_all" && currentRoute != "ott_provider" && currentRoute != "anime_more" && currentRoute != "anime_channel" && currentRoute != "curated_collection" && currentRoute != "ranked_genre_movies" && currentRoute != "star") {
                                SearchBarDropdown(
                                    searchResults = searchResults,
                                    isLoading = isLoadingSearch,
                                    onAnimeClick = { animeId ->
                                        // Clear query to collapse dropdown
                                        viewModel.searchAnime("", selectedGenre)
                                        currentRoute = "details"
                                        navController.navigate("details/$animeId")
                                    },
                                    onDismiss = {
                                        viewModel.searchAnime("", selectedGenre)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopCenter)
                                        .zIndex(10f)
                                 )
                            }
                        }
                    }

                    // NUVIOMOBILE FLOATING GLASS NAVIGATION BAR WITH JELLY TAB SCRUBBING & DUAL-PASS PILL CLIP
                    if (!isInPipMode && !isProfileSubScreenOpen && !isFullscreenPlayerActive && (currentRoute == "home" || currentRoute == "anime" || currentRoute == "downloads" || currentRoute == "profile" || currentRoute == "see_all" || currentRoute == "ott_provider" || currentRoute == "anime_more" || currentRoute == "anime_channel" || currentRoute == "curated_collection" || currentRoute == "ranked_genre_movies" || currentRoute == "star" || currentRoute == "search" || currentRoute == "anime_search")) {
                        val selectedTabIndex = when (activeTab) {
                            "home" -> 0
                            "anime" -> 1
                            "downloads" -> 2
                            "profile" -> 3
                            else -> 0
                        }

                        val selectHomeTab: () -> Unit = {
                            AppThemeConfig.setCompactScrolled(false)
                            if (activeTab != "home") {
                                viewModel.searchAnime("", null)
                                activeTab = "home"
                                currentRoute = "home"
                                navController.navigate("home") {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            } else {
                                if (currentRoute == "details" || currentRoute == "anime_details" || currentRoute == "see_all" || currentRoute == "ott_provider" || currentRoute == "anime_more" || currentRoute == "anime_channel" || currentRoute == "star" || currentRoute == "search" || currentRoute == "anime_search") {
                                    navController.popBackStack("home", false)
                                } else if (currentRoute == "home") {
                                    homeScrollToTopTrigger++
                                }
                            }
                        }

                        val selectAnimeTab: () -> Unit = {
                            AppThemeConfig.setCompactScrolled(false)
                            if (activeTab != "anime") {
                                viewModel.searchAnime("", null)
                                activeTab = "anime"
                                currentRoute = "anime"
                                navController.navigate("anime") {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            } else {
                                if (currentRoute == "details" || currentRoute == "anime_details" || currentRoute == "see_all" || currentRoute == "ott_provider" || currentRoute == "anime_more" || currentRoute == "anime_channel" || currentRoute == "star" || currentRoute == "search" || currentRoute == "anime_search") {
                                    navController.popBackStack("anime", false)
                                }
                            }
                        }

                        val selectDownloadsTab: () -> Unit = {
                            AppThemeConfig.setCompactScrolled(false)
                            if (activeTab != "downloads") {
                                viewModel.searchAnime("", null)
                                activeTab = "downloads"
                                currentRoute = "downloads"
                                navController.navigate("downloads") {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            } else {
                                if (currentRoute == "details" || currentRoute == "see_all" || currentRoute == "ott_provider" || currentRoute == "anime_more" || currentRoute == "anime_channel" || currentRoute == "star" || currentRoute == "anime_details" || currentRoute == "anime_search") {
                                    navController.popBackStack("downloads", false)
                                }
                            }
                        }

                        val selectProfileTab: () -> Unit = {
                            AppThemeConfig.setCompactScrolled(false)
                            if (activeTab != "profile") {
                                viewModel.searchAnime("", null)
                                activeTab = "profile"
                                currentRoute = "profile"
                                navController.navigate("profile") {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            } else {
                                if (currentRoute == "details" || currentRoute == "see_all" || currentRoute == "ott_provider" || currentRoute == "anime_more" || currentRoute == "anime_channel" || currentRoute == "star" || currentRoute == "anime_details" || currentRoute == "anime_search") {
                                    navController.popBackStack("profile", false)
                                } else {
                                    resetProfileSubScreens++
                                }
                            }
                        }

                        GlassmorphicBottomBar(
                            selectedIndex = selectedTabIndex,
                            itemsCount = 4,
                            onSelectIndex = { idx ->
                                when (idx) {
                                    0 -> selectHomeTab()
                                    1 -> selectAnimeTab()
                                    2 -> selectDownloadsTab()
                                    3 -> selectProfileTab()
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .zIndex(5f)
                        ) {
                            // Tab 1: Home (Official Nuvio sidebar_home vector)
                            val homeSelected = activeTab == "home"
                            GlassmorphicNavItem(
                                selected = homeSelected,
                                onClick = selectHomeTab,
                                icon = {
                                    Icon(
                                        painter = painterResource(id = R.drawable.sidebar_home),
                                        contentDescription = "Home",
                                        tint = LocalContentColor.current,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = stringResource(R.string.nav_home),
                                modifier = Modifier.testTag("navigation_item_home")
                            )

                            // Tab 2: Anime
                            val animeSelected = activeTab == "anime"
                            GlassmorphicNavItem(
                                selected = animeSelected,
                                onClick = selectAnimeTab,
                                icon = {
                                    AnimatedNavIcon(
                                        selected = animeSelected,
                                        filledIcon = Icons.Filled.Tv,
                                        outlinedIcon = Icons.Outlined.Tv,
                                        contentDescription = "Anime",
                                        size = 22.dp
                                    )
                                },
                                label = stringResource(R.string.nav_anime),
                                modifier = Modifier.testTag("navigation_item_anime")
                            )

                            // Tab 3: Downloads
                            val downloadsSelected = activeTab == "downloads"
                            GlassmorphicNavItem(
                                selected = downloadsSelected,
                                onClick = selectDownloadsTab,
                                icon = {
                                    AnimatedNavIcon(
                                        selected = downloadsSelected,
                                        filledIcon = Icons.Filled.Download,
                                        outlinedIcon = Icons.Outlined.Download,
                                        contentDescription = "Downloads",
                                        size = 22.dp
                                    )
                                },
                                label = stringResource(R.string.nav_downloads),
                                modifier = Modifier.testTag("navigation_item_downloads")
                            )

                            // Tab 4: Profile
                            val profileSelected = activeTab == "profile"
                            GlassmorphicNavItem(
                                selected = profileSelected,
                                onClick = selectProfileTab,
                                icon = {
                                    val currentThemeColor = LocalThemeColor.current
                                    if (isLoggedIn) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .then(
                                                    if (profileSelected) {
                                                        Modifier
                                                            .border(
                                                                width = 1.8.dp,
                                                                color = currentThemeColor,
                                                                shape = CircleShape
                                                            )
                                                            .padding(1.5.dp)
                                                    } else {
                                                        Modifier
                                                            .border(
                                                                width = 1.dp,
                                                                color = Color.White.copy(alpha = 0.35f),
                                                                shape = CircleShape
                                                            )
                                                            .padding(1.dp)
                                                    }
                                                )
                                                .clip(CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AsyncImage(
                                                model = userAvatar.imageUrl,
                                                contentDescription = "Profile Avatar",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    } else {
                                        Icon(
                                            painter = painterResource(id = R.drawable.sidebar_settings),
                                            contentDescription = "Profile",
                                            tint = LocalContentColor.current,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                },
                                label = stringResource(R.string.nav_profile),
                                modifier = Modifier.testTag("navigation_item_profile")
                            )
                        }
                    }
                        }
                        // Root-level MaQi Poster Peek Host: renders edge-to-edge above top bar, content, and bottom bar
                        com.example.ui.components.MaQiPosterPeekHost(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(100f)
                        )
                        }
                }
                if (!showSplashScreen) {
                    if (activePlayerState == null && !isProfileSubScreenOpen && !isFullscreenPlayerActive && currentRoute != "downloads") {
                        OfflineOverlay(
                            isOnlineState = isOnlineState,
                            onOpenDownloads = {
                                activeTab = "downloads"
                                currentRoute = "downloads"
                                navController.navigate("downloads") {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }

                    // Mandatory Update Overlay (skipped in DEBUG builds for testing)
                    if (!com.example.BuildConfig.DEBUG && remoteConfigData.isUpdateRequired) {
                        val changelog = updateInfo?.changelog ?: ""
                        MandatoryUpdateScreen(
                            currentVersion = remoteConfigData.currentVersionName,
                            minimumVersion = remoteConfigData.minimumAppVersion,
                            updateUrl = remoteConfigData.updateUrl,
                            changelog = changelog
                        )
                    } else if (remoteConfigData.maintenanceMode) {
                        MaintenanceScreen(
                            message = remoteConfigData.maintenanceMessage,
                            isRefreshing = remoteConfigData.isChecking,
                            onRefresh = {
                                RemoteConfigManager.fetchAndActivate(context, forceRefresh = true)
                            }
                        )
                    }

                    // RemoteConfig App Update Dialog (Optional — skipped in DEBUG builds for testing)
                    if (!com.example.BuildConfig.DEBUG && showUpdateDialog && updateInfo != null && updateInfo!!.isUpdateAvailable && !remoteConfigData.isUpdateRequired && !remoteConfigData.maintenanceMode) {
                        AppUpdateDialog(
                            updateInfo = updateInfo!!,
                            onDismiss = {
                                showUpdateDialog = false
                            }
                        )
                    }

                    // RemoteConfig Announcement Dialog
                    if (remoteConfigData.announcementEnabled &&
                        !remoteConfigData.isAnnouncementDismissed &&
                        (remoteConfigData.announcementTitle.isNotBlank() || remoteConfigData.announcementMessage.isNotBlank()) &&
                        !remoteConfigData.isUpdateRequired &&
                        !remoteConfigData.maintenanceMode
                    ) {
                        AnnouncementDialog(
                            title = remoteConfigData.announcementTitle,
                            message = remoteConfigData.announcementMessage,
                            onDismiss = {
                                RemoteConfigManager.dismissAnnouncement(context, remoteConfigData.announcementId)
                            }
                        )
                    }
                    // Smart Guest-to-User Soft Prompt (Zero-Annoyance Cloud Sync & Auto-Merge Bottom Sheet)
                    val showGuestPrompt by com.example.data.analytics.DeviceTelemetryManager.shouldShowGuestLoginPrompt.collectAsStateWithLifecycle()
                    val guestPromptSubtitle by com.example.data.analytics.DeviceTelemetryManager.guestPromptSubtitle.collectAsStateWithLifecycle()
                    val guestTotalPlays by com.example.data.analytics.DeviceTelemetryManager.guestTotalPlays.collectAsStateWithLifecycle()

                    if (showGuestPrompt && !isLoggedIn && !isInPipMode && activePlayerState == null && !remoteConfigData.isUpdateRequired && !remoteConfigData.maintenanceMode) {
                        GuestSyncBottomSheet(
                            subtitle = guestPromptSubtitle,
                            totalPlays = guestTotalPlays,
                            onGoogleSignInSuccess = {
                                com.example.data.analytics.DeviceTelemetryManager.dismissGuestLoginPrompt(context)
                                com.example.ui.components.MaQiToaster.success(
                                    "Cloud Sync Activated! History & Watchlist backed up."
                                )
                            },
                            onOpenLoginScreen = {
                                com.example.data.analytics.DeviceTelemetryManager.dismissGuestLoginPrompt(context)
                                currentRoute = "login"
                                navController.navigate("login")
                            },
                            onDismiss = {
                                com.example.data.analytics.DeviceTelemetryManager.dismissGuestLoginPrompt(context)
                            }
                        )
                    }
                }

                // Play Gate Sponsor Unlock Dialog (Adsterra + Monetag rotation with fallback)
                pendingPlayerState?.let { pending ->
                    com.example.ui.components.MaQiAdUnlockDialog(
                        onUnlocked = {
                            pendingPlayerState = null
                            activePlayerState = pending
                        },
                        onDismiss = {
                            pendingPlayerState = null
                        }
                    )
                }

                // Root-level Dynamic Island Floating Top Toast Host (renders above all screens & overlays)
                com.example.ui.components.MaQiTopToastHost(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(250f)
                )
            }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.data.notification.SmartEngagementScheduler.recordAppOpen(applicationContext)
        if (AppThemeConfig.isFullscreenPlayerActive.value) {
            AppThemeConfig.applyImmersiveFullscreen(this, true)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && AppThemeConfig.isFullscreenPlayerActive.value) {
            AppThemeConfig.applyImmersiveFullscreen(this, true)
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (AppThemeConfig.isFullscreenPlayerActive.value) {
            AppThemeConfig.applyImmersiveFullscreen(this, true)
            window?.decorView?.postDelayed({
                if (AppThemeConfig.isFullscreenPlayerActive.value) {
                    AppThemeConfig.applyImmersiveFullscreen(this, true)
                }
            }, 150L)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (com.example.util.PipManager.isVideoPlaying.value) {
            com.example.util.PipManager.enterPip(this)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: android.content.res.Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        com.example.util.PipManager.updatePipMode(isInPictureInPictureMode)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuestSyncBottomSheet(
    subtitle: String,
    totalPlays: Int,
    onGoogleSignInSuccess: () -> Unit,
    onOpenLoginScreen: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val themeColor = LocalThemeColor.current
    val onThemeColor = com.example.ui.theme.LocalOnThemeColor.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF121318),
        scrimColor = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dynamic-themed glowing badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(themeColor.copy(alpha = 0.15f))
                    .border(1.dp, themeColor.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(themeColor)
                )
                Text(
                    text = if (totalPlays > 0) "CLOUD BACKUP • $totalPlays STREAMS WATCHED" else "INSTANT CLOUD SYNC",
                    color = themeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MazzardFontFamily
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Save Your Watch History & Watchlist?",
                color = PureWhite,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MazzardFontFamily,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle.ifBlank {
                    "Sign in with 1 tap to automatically merge and back up your guest watch history, resume points, and watchlist across devices."
                },
                color = Color(0xFFA1A1AA),
                fontSize = 13.sp,
                fontFamily = MazzardFontFamily,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Feature Highlights Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Auto-Merge", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = MazzardFontFamily)
                    Text("Keep Guest Data", color = Color(0xFF8E8E93), fontSize = 10.5.sp, fontFamily = MazzardFontFamily)
                }
                Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.1f)))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Cross-Device", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = MazzardFontFamily)
                    Text("Resume Anywhere", color = Color(0xFF8E8E93), fontSize = 10.5.sp, fontFamily = MazzardFontFamily)
                }
                Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.1f)))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("100% Free", color = themeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = MazzardFontFamily)
                    Text("1-Tap Sync", color = Color(0xFF8E8E93), fontSize = 10.5.sp, fontFamily = MazzardFontFamily)
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMsg!!,
                    color = Color(0xFFFF6B6B),
                    fontSize = 12.sp,
                    fontFamily = MazzardFontFamily,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1-Tap Google Sign-In Primary Button
            Button(
                onClick = {
                    if (!isSigningIn) {
                        isSigningIn = true
                        errorMsg = null
                        com.example.data.ProfileSyncManager.loginWithGoogle(
                            context = context,
                            coroutineScope = coroutineScope,
                            onSuccess = {
                                isSigningIn = false
                                onGoogleSignInSuccess()
                            },
                            onFailure = { err: String ->
                                isSigningIn = false
                                errorMsg = err
                            }
                        )
                    }
                },
                enabled = !isSigningIn,
                colors = ButtonDefaults.buttonColors(
                    containerColor = themeColor,
                    contentColor = onThemeColor
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("guest_sync_google_btn")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        color = onThemeColor,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Syncing your guest data...",
                        color = onThemeColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MazzardFontFamily
                    )
                } else {
                    Text(
                        text = "Continue with Google (1-Tap Sync)",
                        color = onThemeColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = MazzardFontFamily
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary Email / Account Login Button
            OutlinedButton(
                onClick = onOpenLoginScreen,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("guest_sync_email_btn")
            ) {
                Text(
                    text = "Sign In / Create Account with Email",
                    color = PureWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = MazzardFontFamily
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("guest_sync_dismiss_btn")
            ) {
                Text(
                    text = "Continue as Guest for now",
                    color = Color(0xFF8E8E93),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = MazzardFontFamily
                )
            }
        }
    }
}
