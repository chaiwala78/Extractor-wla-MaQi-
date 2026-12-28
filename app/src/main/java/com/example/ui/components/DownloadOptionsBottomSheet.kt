package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.downloader.DownloadManager
import com.example.data.downloader.DownloadProgress
import com.example.data.downloader.DownloadState
import com.example.data.downloader.HlsParser
import com.example.data.downloader.MasterPlaylistInfo
import com.example.data.downloader.VideoQualityVariant
import com.example.data.extractor.DirectStreamResolver
import com.example.data.extractor.ExtractResult
import com.example.data.extractor.ExtractedStreamLink
import com.example.data.extractor.ExtractedSubtitleTrack
import com.example.data.local.AnimeDatabase
import com.example.data.moviebox.MovieBoxDubVariant
import com.example.ui.theme.LightGreyText
import com.example.ui.theme.LocalOnThemeColor
import com.example.ui.theme.LocalThemeColor
import com.example.ui.theme.MaQiDesign
import com.example.ui.theme.MazzardFontFamily
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class BulkEpisodeItem(
    val episodeNumber: Int,
    val seasonNumber: Int,
    val title: String,
    val pageUrl: String = ""
)

private data class DownloadableServerOption(
    val key: String,
    val url: String,
    val cdnLabel: String,
    val typeLabel: String,
    val sizeBytes: Long,
    val sizeLabel: String,
    val estimatedSizeMb: Double,
    val isRealSize: Boolean,
    val isLightest: Boolean,
    val headers: Map<String, String>,
    val subtitles: List<ExtractedSubtitleTrack>,
    val audioLabel: String
)

private data class DownloadableQualityItem(
    val key: String,
    val qualityLabel: String,
    val height: Int,
    val estimatedSizeMb: Double,
    val isRealSize: Boolean,
    val directUrl: String,
    val headers: Map<String, String>,
    val subtitles: List<ExtractedSubtitleTrack>,
    val audioLabel: String,
    val cdnLabel: String = "",
    val serverOptions: List<DownloadableServerOption> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadOptionsBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    animeId: Int,
    animeTitle: String,
    seasonNumber: Int,
    episodeNumber: Int,
    episodeTitle: String,
    thumbnail: String?,
    pageUrl: String,
    currentServerName: String = "Server 1",
    isMovie: Boolean = false,
    preExtractedResult: ExtractResult? = null,
    episodeList: List<BulkEpisodeItem> = emptyList(),
    audioDubs: List<MovieBoxDubVariant> = emptyList(),
    activeDubSubjectId: String = ""
) {
    if (!visible) return

    val context = LocalContext.current
    val themeColor = LocalThemeColor.current
    val onThemeColor = LocalOnThemeColor.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val activeDownloadsMap by DownloadManager.activeDownloads.collectAsState()
    LaunchedEffect(context) {
        com.example.data.DataSaverManager.init(context)
    }
    val dataSaverEnabled by com.example.data.DataSaverManager.isEnabled.collectAsState()
    val animeDao = remember(context) { AnimeDatabase.getDatabase(context).animeDao() }
    val completedDownloads by animeDao.getAllDownloads().collectAsState(initial = emptyList())

    val sortedDubs = remember(audioDubs, activeDubSubjectId) {
        audioDubs.sortedByDescending { it.subjectId == activeDubSubjectId }
    }
    var selectedDubSubjectId by remember(animeId, activeDubSubjectId, sortedDubs) {
        mutableStateOf(
            activeDubSubjectId.ifBlank { sortedDubs.firstOrNull()?.subjectId.orEmpty() }
        )
    }
    val selectedDub = remember(sortedDubs, selectedDubSubjectId) {
        sortedDubs.firstOrNull { it.subjectId == selectedDubSubjectId }
    }

    var isLoadingInfo by remember { mutableStateOf(true) }
    var extractionError by remember { mutableStateOf<AppErrorInfo?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var extractedResult by remember { mutableStateOf<ExtractResult?>(preExtractedResult) }
    var playlistInfo by remember { mutableStateOf<MasterPlaylistInfo?>(null) }
    var selectedLanguage by remember(animeId, activeDubSubjectId) {
        mutableStateOf(
            sortedDubs.firstOrNull { it.subjectId == activeDubSubjectId }?.language
                ?: sortedDubs.firstOrNull()?.language
                ?: "Hindi Dub"
        )
    }
    var selectedQualityKey by remember(animeId, seasonNumber) { mutableStateOf("") }
    var selectedServerUrl by remember(animeId, seasonNumber) { mutableStateOf("") }

    val distinctEpisodes = remember(episodeList, seasonNumber) {
        episodeList
            .distinctBy { "${it.seasonNumber}_${it.episodeNumber}" }
            .sortedBy { it.episodeNumber }
    }
    val isBulkSeriesMode = !isMovie && distinctEpisodes.size > 1
    val effectiveSeason = if (isMovie) 1 else seasonNumber
    val effectiveEpisode = if (isMovie) 1 else episodeNumber

    val selectedEpisodeNumbers = remember(animeId, effectiveSeason, distinctEpisodes.size) {
        val defaultEp = distinctEpisodes.firstOrNull { it.episodeNumber == effectiveEpisode }?.episodeNumber
            ?: distinctEpisodes.firstOrNull()?.episodeNumber
        mutableStateListOf<Int>().apply {
            if (defaultEp != null) add(defaultEp)
        }
    }

    val isUsingInitialDub = selectedDubSubjectId.isBlank() ||
        selectedDubSubjectId == activeDubSubjectId ||
        sortedDubs.size <= 1

    LaunchedEffect(pageUrl, preExtractedResult, selectedDubSubjectId, retryNonce) {
        isLoadingInfo = true
        extractionError = null
        withContext(Dispatchers.IO) {
            try {
                val preHasDownloadable = preExtractedResult?.let { pre ->
                    val pool = (pre.downloadLinks + pre.streamLinks)
                    if (pool.isNotEmpty()) {
                        pool.any { !it.type.equals("dash", ignoreCase = true) && !it.url.contains(".mpd", ignoreCase = true) }
                    } else {
                        !pre.url.contains(".mpd", ignoreCase = true)
                    }
                } ?: false
                val result: ExtractResult? = if (retryNonce == 0 && preExtractedResult != null && preHasDownloadable) {
                    preExtractedResult
                } else {
                    val effectiveTmdbId = when {
                        animeId >= 50_000_000 -> 0
                        animeId >= 10_000_000 -> animeId - 10_000_000
                        else -> animeId.coerceAtLeast(0)
                    }
                    val isAnimeItem = pageUrl.startsWith("tmdb://anime/", ignoreCase = true)
                    val anilistId = if (isAnimeItem && animeId in 1..9_999_999) animeId else null
                    com.example.data.extractor.DirectStreamResolver.resolve(
                        context = context,
                        tmdbId = effectiveTmdbId,
                        anilistId = anilistId,
                        title = animeTitle,
                        isMovie = isMovie,
                        isAnime = isAnimeItem,
                        seasonNumber = effectiveSeason,
                        episodeNumber = effectiveEpisode,
                        candidateEmbedUrl = pageUrl.takeIf { it.startsWith("http", ignoreCase = true) }
                    )
                }

                if (result != null) {
                    val isDirectMp4 = result.url.lowercase().contains(".mp4") ||
                        result.url.lowercase().contains("hakunaymatata") ||
                        result.streamLinks.any { it.type.equals("mp4", ignoreCase = true) }

                    val isDashStream = result.url.contains(".mpd", ignoreCase = true) ||
                        result.streamLinks.firstOrNull { it.url == result.url }?.type.equals("dash", ignoreCase = true)
                    val parsedHls = if (!isDashStream && (!isDirectMp4 || result.url.contains(".m3u8", ignoreCase = true))) {
                        try {
                            HlsParser.parseMasterPlaylist(result)
                        } catch (_: Exception) {
                            null
                        }
                    } else {
                        null
                    }

                    withContext(Dispatchers.Main) {
                        extractedResult = result
                        playlistInfo = parsedHls
                        run {
                            val allPool = (result.downloadLinks + result.streamLinks).distinctBy { it.url }
                            val nonDashPool = allPool
                                .filter { !it.type.equals("dash", ignoreCase = true) && !it.url.contains(".mpd", ignoreCase = true) }
                                .ifEmpty { allPool }
                            val mergedPool = if (dataSaverEnabled) {
                                com.example.data.DataSaverManager.filterLinksForDataSaver(nonDashPool, isMovie)
                            } else {
                                nonDashPool
                            }
                            val linkAudios = mergedPool.map { it.audio.ifBlank { "Hindi Dub" } }.distinct()
                            val hlsAudios = parsedHls?.audioTracks?.map { it.name }.orEmpty()
                            val allAudios = (linkAudios + hlsAudios).distinct()
                            if (allAudios.isNotEmpty()) {
                                val hindiMatch = allAudios.firstOrNull {
                                    it.contains("hindi", ignoreCase = true) ||
                                        it.equals("hi", ignoreCase = true) ||
                                        it.equals("hin", ignoreCase = true)
                                }
                                selectedLanguage = hindiMatch ?: allAudios.first()
                            }
                        }
                        extractionError = null
                        isLoadingInfo = false
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        extractedResult = null
                        playlistInfo = null
                        extractionError = AppErrorFormatter.fromRawMessage(
                            "Unable to extract stream for $animeTitle",
                            "download"
                        )
                        isLoadingInfo = false
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    extractionError = AppErrorFormatter.fromThrowable(e, "download")
                    isLoadingInfo = false
                }
            }
        }
    }

    val availableLanguages = remember(extractedResult, playlistInfo, dataSaverEnabled, isMovie) {
        val res = extractedResult
        val pool = if (res != null) {
            val all = (res.downloadLinks + res.streamLinks).distinctBy { it.url }
            val nonDash = all.filter { !it.type.equals("dash", ignoreCase = true) && !it.url.contains(".mpd", ignoreCase = true) }
                .ifEmpty { all }
            if (dataSaverEnabled) {
                com.example.data.DataSaverManager.filterLinksForDataSaver(nonDash, isMovie)
            } else {
                nonDash
            }
        } else emptyList()
        val fromLinks = pool
            .map { it.audio.ifBlank { "Hindi Dub" } }
            .distinct()
        val fromHls = playlistInfo?.audioTracks
            ?.map { it.name }
            ?.distinct()
            .orEmpty()
        (fromLinks + fromHls).distinct()
    }

    val qualityItems = remember(extractedResult, playlistInfo, selectedLanguage, selectedDub, isMovie, pageUrl, dataSaverEnabled) {
        val list = mutableListOf<DownloadableQualityItem>()
        val res = extractedResult
        val activeAudioLabel = selectedDub?.language ?: selectedLanguage
        val isAnimeItem = pageUrl.startsWith("tmdb://anime/", ignoreCase = true)
        val preferredAudioCode = if (activeAudioLabel.contains("en", ignoreCase = true) ||
            activeAudioLabel.contains("orig", ignoreCase = true)
        ) "en" else "hi"

        val candidatePool = if (res != null) {
            val all = (res.downloadLinks + res.streamLinks).distinctBy { it.url }
            val nonDash = all.filter { !it.type.equals("dash", ignoreCase = true) && !it.url.contains(".mpd", ignoreCase = true) }
                .ifEmpty { all }
            if (dataSaverEnabled) {
                com.example.data.DataSaverManager.filterLinksForDataSaver(nonDash, isMovie)
            } else {
                nonDash
            }
        } else {
            emptyList()
        }

        if (res != null && candidatePool.isNotEmpty()) {
            val matchingLinks = candidatePool.filter {
                selectedDub != null ||
                    it.audio.equals(activeAudioLabel, ignoreCase = true) ||
                    (activeAudioLabel.contains("hindi", ignoreCase = true) &&
                        (it.audio.contains("hindi", ignoreCase = true) || it.audio.contains("multi", ignoreCase = true))) ||
                    availableLanguages.size <= 1
            }.ifEmpty { candidatePool }

            val rawHlsVariants = playlistInfo?.videoVariants.orEmpty()
            val hlsVariants = if (dataSaverEnabled && rawHlsVariants.isNotEmpty()) {
                rawHlsVariants.filter { it.height <= com.example.data.DataSaverManager.MAX_HEIGHT }
                    .ifEmpty { listOfNotNull(rawHlsVariants.minByOrNull { it.height }) }
            } else {
                rawHlsVariants
            }
            val firstLink = matchingLinks.first()

            if (firstLink.type.equals("hls", ignoreCase = true) && hlsVariants.size > 1 && matchingLinks.none { it.type.equals("mp4", ignoreCase = true) }) {
                val hlsServerOptions = buildRankedServerOptions(
                    links = matchingLinks,
                    res = res,
                    fallbackHeight = hlsVariants.firstOrNull()?.height ?: 1080,
                    isMovie = isMovie,
                    isAnime = isAnimeItem,
                    preferredAudioCode = preferredAudioCode,
                    activeAudioLabel = activeAudioLabel,
                    selectedDubLanguage = selectedDub?.language
                )
                val primaryServer = hlsServerOptions.firstOrNull()
                hlsVariants.forEach { v ->
                    val qLabel = if (v.height >= 2160) "4K" else "${v.height}p"
                    list.add(
                        DownloadableQualityItem(
                            key = "${qLabel}_${activeAudioLabel}",
                            qualityLabel = qLabel,
                            height = v.height,
                            estimatedSizeMb = v.estimatedSizeMb,
                            isRealSize = false,
                            directUrl = primaryServer?.url ?: firstLink.url.ifBlank { res.url },
                            headers = primaryServer?.headers ?: firstLink.headers.ifEmpty { res.headers },
                            subtitles = primaryServer?.subtitles ?: firstLink.subtitles.ifEmpty { res.subtitleTracks },
                            audioLabel = activeAudioLabel,
                            cdnLabel = primaryServer?.cdnLabel.orEmpty(),
                            serverOptions = hlsServerOptions
                        )
                    )
                }
            } else {
                val groupedByHeight = matchingLinks
                    .distinctBy { it.url }
                    .groupBy { parseQualityHeight(it.quality) }
                    .entries
                    .sortedByDescending { it.key }
                    .take(5)

                groupedByHeight.forEach { (height, linksForHeight) ->
                    val serverOptions = buildRankedServerOptions(
                        links = linksForHeight,
                        res = res,
                        fallbackHeight = height,
                        isMovie = isMovie,
                        isAnime = isAnimeItem,
                        preferredAudioCode = preferredAudioCode,
                        activeAudioLabel = activeAudioLabel,
                        selectedDubLanguage = selectedDub?.language
                    )
                    val primary = serverOptions.firstOrNull() ?: return@forEach
                    val qLabel = if (height >= 2160) "4K" else "${height}p"
                    list.add(
                        DownloadableQualityItem(
                            key = "${qLabel}_${primary.key}",
                            qualityLabel = qLabel,
                            height = height,
                            estimatedSizeMb = primary.estimatedSizeMb,
                            isRealSize = primary.isRealSize,
                            directUrl = primary.url,
                            headers = primary.headers,
                            subtitles = primary.subtitles,
                            audioLabel = primary.audioLabel,
                            cdnLabel = primary.cdnLabel,
                            serverOptions = serverOptions
                        )
                    )
                }
            }
        } else {
            val rawVariants = playlistInfo?.videoVariants.orEmpty()
            val variants = if (dataSaverEnabled && rawVariants.isNotEmpty()) {
                rawVariants.filter { it.height <= com.example.data.DataSaverManager.MAX_HEIGHT }
                    .ifEmpty { listOfNotNull(rawVariants.minByOrNull { it.height }) }
            } else {
                rawVariants
            }
            variants.forEach { v ->
                val qLabel = if (v.height >= 2160) "4K" else "${v.height}p"
                list.add(
                    DownloadableQualityItem(
                        key = qLabel,
                        qualityLabel = qLabel,
                        height = v.height,
                        estimatedSizeMb = v.estimatedSizeMb,
                        isRealSize = false,
                        directUrl = res?.url ?: "",
                        headers = res?.headers ?: emptyMap(),
                        subtitles = res?.subtitleTracks ?: emptyList(),
                        audioLabel = activeAudioLabel
                    )
                )
            }
        }
        list.sortedByDescending { it.height }
    }

    val selectedQualityItem = remember(qualityItems, selectedQualityKey) {
        qualityItems.firstOrNull { it.qualityLabel == selectedQualityKey }
            ?: qualityItems.firstOrNull()
    }

    LaunchedEffect(qualityItems) {
        if (qualityItems.isNotEmpty() && qualityItems.none { it.qualityLabel == selectedQualityKey }) {
            selectedQualityKey = qualityItems.first().qualityLabel
        }
    }

    LaunchedEffect(selectedQualityItem?.key, selectedQualityItem?.serverOptions) {
        val opts = selectedQualityItem?.serverOptions.orEmpty()
        if (opts.isNotEmpty() && opts.none { it.url == selectedServerUrl }) {
            selectedServerUrl = opts.first().url
        } else if (opts.isEmpty()) {
            selectedServerUrl = ""
        }
    }

    val activeQualityResolved = remember(selectedQualityItem, selectedServerUrl) {
        selectedQualityItem?.let { q ->
            val chosen = q.serverOptions.firstOrNull { it.url == selectedServerUrl }
                ?: q.serverOptions.firstOrNull()
            if (chosen != null) {
                val keepHlsVariantSize = !chosen.isRealSize && chosen.typeLabel == "HLS" && q.estimatedSizeMb > 0.0 && !q.isRealSize
                q.copy(
                    estimatedSizeMb = if (keepHlsVariantSize) q.estimatedSizeMb else chosen.estimatedSizeMb,
                    isRealSize = if (keepHlsVariantSize) false else chosen.isRealSize,
                    directUrl = chosen.url,
                    headers = chosen.headers,
                    subtitles = chosen.subtitles,
                    audioLabel = chosen.audioLabel.ifBlank { q.audioLabel },
                    cdnLabel = chosen.cdnLabel
                )
            } else q
        }
    }

    var showAudioDropdown by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaQiDesign.Surface,
        scrimColor = MaQiDesign.Scrim,
        dragHandle = { com.example.ui.theme.MaQiSheetDragHandle() },
        shape = MaQiDesign.SheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // 1. MINIMAL TOP HEADER ("Download" + X)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Download",
                        color = PureWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MazzardFontFamily
                    )
                    val headerSub = when {
                        isMovie -> animeTitle
                        isBulkSeriesMode -> "$animeTitle • Season $effectiveSeason"
                        else -> "S$seasonNumber E$episodeNumber • $animeTitle"
                    }
                    Text(
                        text = headerSub,
                        color = LightGreyText.copy(alpha = 0.72f),
                        fontSize = 11.5.sp,
                        fontFamily = MazzardFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("download_sheet_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = PureWhite.copy(alpha = 0.85f),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            if (isLoadingInfo) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = themeColor,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Loading download options...",
                            color = LightGreyText,
                            fontSize = 12.5.sp,
                            fontFamily = MazzardFontFamily
                        )
                    }
                }
            } else if (extractionError != null && extractedResult == null) {
                MaQiInlineErrorCard(
                    error = extractionError!!,
                    onRetry = { retryNonce++ },
                    retryLabel = "Retry",
                    secondaryLabel = "Close",
                    onSecondaryClick = onDismiss,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            } else if (qualityItems.isEmpty()) {
                MaQiInlineErrorCard(
                    error = AppErrorInfo(
                        title = "Stream Not Downloadable",
                        message = "Only adaptive streaming (DASH) is available for this title right now. Online playback works, offline download isn't available yet.",
                        suggestion = "Tap Retry to check for a direct MP4 mirror, or watch it online.",
                        category = AppErrorCategory.STREAM_UNAVAILABLE,
                        badgeText = "STREAM ONLY"
                    ),
                    onRetry = { retryNonce++ },
                    retryLabel = "Retry",
                    secondaryLabel = "Close",
                    onSecondaryClick = onDismiss,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            } else {
                val activeQuality = activeQualityResolved
                val activeQualityLabel = activeQuality?.qualityLabel ?: "1080p"
                val activeAudioLabel = activeQuality?.audioLabel ?: (selectedDub?.language ?: selectedLanguage)
                val hasAudioChoices = sortedDubs.size > 1 || availableLanguages.size > 1

                // 2. COMPACT RESOURCES CARD (Audio Dropdown + Quality Pills + Server/Size Picker)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaQiDesign.Card,
                    border = BorderStroke(0.8.dp, MaQiDesign.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Resources",
                                    color = PureWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = MazzardFontFamily
                                )
                                if (dataSaverEnabled) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(themeColor.copy(alpha = 0.14f))
                                            .border(0.7.dp, themeColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                            .testTag("download_data_saver_pill")
                                    ) {
                                        Text(
                                            text = "Data Saver",
                                            color = themeColor,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = MazzardFontFamily
                                        )
                                    }
                                }
                            }
                            if (activeQuality != null) {
                                val sizeStr = formatMbSize(activeQuality.estimatedSizeMb)
                                val baseSizeText = if (activeQuality.isRealSize) sizeStr else "~$sizeStr / ${if (isMovie) "movie" else "ep"}"
                                val headerRight = if (activeQuality.serverOptions.size > 1 && activeQuality.cdnLabel.isNotBlank()) {
                                    "${activeQuality.cdnLabel} • $baseSizeText"
                                } else {
                                    baseSizeText
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = headerRight,
                                    color = LightGreyText.copy(alpha = 0.78f),
                                    fontSize = 11.5.sp,
                                    fontFamily = MazzardFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Audio Dropdown Pill
                        Box {
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaQiDesign.CardElevated)
                                    .border(0.8.dp, MaQiDesign.BorderStrong, RoundedCornerShape(8.dp))
                                    .then(
                                        if (hasAudioChoices) {
                                            Modifier.clickable { showAudioDropdown = true }
                                        } else Modifier
                                    )
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = activeAudioLabel.ifBlank { "Original Audio" },
                                    color = PureWhite,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = MazzardFontFamily,
                                    maxLines = 1
                                )
                                if (hasAudioChoices) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select Audio",
                                        tint = PureWhite.copy(alpha = 0.78f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            if (hasAudioChoices) {
                                DropdownMenu(
                                    expanded = showAudioDropdown,
                                    onDismissRequest = { showAudioDropdown = false },
                                    containerColor = MaQiDesign.Surface
                                ) {
                                    if (sortedDubs.size > 1) {
                                        sortedDubs.forEach { dub ->
                                            val isSelected = dub.subjectId == selectedDubSubjectId
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = dub.language,
                                                            color = if (isSelected) PureWhite else LightGreyText,
                                                            fontSize = 13.sp,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                            fontFamily = MazzardFontFamily
                                                        )
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = themeColor,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    if (dub.subjectId != selectedDubSubjectId) {
                                                        selectedDubSubjectId = dub.subjectId
                                                        selectedLanguage = dub.language
                                                    }
                                                    showAudioDropdown = false
                                                },
                                                modifier = Modifier.testTag("download_dub_${dub.subjectId}")
                                            )
                                        }
                                    } else {
                                        availableLanguages.forEach { langName ->
                                            val isSelected = selectedLanguage.equals(langName, ignoreCase = true)
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = langName,
                                                            color = if (isSelected) PureWhite else LightGreyText,
                                                            fontSize = 13.sp,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                            fontFamily = MazzardFontFamily
                                                        )
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = themeColor,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    selectedLanguage = langName
                                                    showAudioDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Equal-width Quality Pills (360P / 480P / 720P / 1080P)
                        if (qualityItems.size <= 4) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                qualityItems.forEach { item ->
                                    val isSelected = item.qualityLabel == activeQualityLabel
                                    QualitySelectorPill(
                                        label = item.qualityLabel.uppercase(Locale.US),
                                        selected = isSelected,
                                        themeColor = themeColor,
                                        onClick = { selectedQualityKey = item.qualityLabel },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("bulk_quality_${item.qualityLabel}")
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(qualityItems, key = { it.key }) { item ->
                                    val isSelected = item.qualityLabel == activeQualityLabel
                                    QualitySelectorPill(
                                        label = item.qualityLabel.uppercase(Locale.US),
                                        selected = isSelected,
                                        themeColor = themeColor,
                                        onClick = { selectedQualityKey = item.qualityLabel },
                                        modifier = Modifier
                                            .widthIn(min = 78.dp)
                                            .testTag("bulk_quality_${item.qualityLabel}")
                                    )
                                }
                            }
                        }

                        val serverOptions = activeQuality?.serverOptions.orEmpty()
                        if (serverOptions.size > 1) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Server & Size",
                                    color = LightGreyText.copy(alpha = 0.78f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = MazzardFontFamily
                                )
                                Text(
                                    text = "${serverOptions.size} options",
                                    color = LightGreyText.copy(alpha = 0.56f),
                                    fontSize = 11.sp,
                                    fontFamily = MazzardFontFamily
                                )
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 176.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                serverOptions.forEachIndexed { idx, opt ->
                                    val isSelected = opt.url == activeQuality?.directUrl
                                    ServerOptionRow(
                                        option = opt,
                                        selected = isSelected,
                                        themeColor = themeColor,
                                        onClick = { selectedServerUrl = opt.url },
                                        modifier = Modifier.testTag("download_server_${activeQualityLabel}_$idx")
                                    )
                                }
                            }
                        }
                    }
                }

                if (isBulkSeriesMode) {
                    // =====================================================
                    // 3. CLEAN EPISODE CHECKLIST (Series with >1 episode)
                    // =====================================================
                    val completedEpNumbers = remember(completedDownloads, activeDownloadsMap, animeId, effectiveSeason, activeQualityLabel, activeAudioLabel) {
                        distinctEpisodes.mapNotNull { ep ->
                            val dlId = DownloadManager.generateDownloadId(
                                animeId = animeId,
                                seasonNumber = ep.seasonNumber,
                                episodeNumber = ep.episodeNumber,
                                quality = activeQualityLabel,
                                language = activeAudioLabel
                            )
                            val inDb = completedDownloads.any {
                                it.id == dlId &&
                                    com.example.data.downloader.OfflineDashHelper.isValidOfflineDownload(it)
                            }
                            if (inDb || activeDownloadsMap[dlId]?.state == DownloadState.COMPLETED) ep.episodeNumber else null
                        }.toSet()
                    }
                    val selectableEpNumbers = remember(distinctEpisodes, completedEpNumbers) {
                        distinctEpisodes.map { it.episodeNumber }.filterNot { it in completedEpNumbers }
                    }
                    val selectedSelectableCount = selectedEpisodeNumbers.count { it in selectableEpNumbers }
                    val allSelectableSelected = selectableEpNumbers.isNotEmpty() && selectedSelectableCount == selectableEpNumbers.size

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp)
                    ) {
                        items(distinctEpisodes, key = { "${it.seasonNumber}_${it.episodeNumber}" }) { ep ->
                            val dlId = DownloadManager.generateDownloadId(
                                animeId = animeId,
                                seasonNumber = ep.seasonNumber,
                                episodeNumber = ep.episodeNumber,
                                quality = activeQualityLabel,
                                language = activeAudioLabel
                            )
                            val activeProgress = activeDownloadsMap[dlId]
                            val isCompleted = ep.episodeNumber in completedEpNumbers
                            val isChecked = !isCompleted && selectedEpisodeNumbers.contains(ep.episodeNumber)
                            val sizeStr = activeQuality?.let {
                                val s = formatMbSize(it.estimatedSizeMb)
                                if (it.isRealSize) s else "~$s"
                            } ?: ""

                            BulkEpisodeCheckRow(
                                episode = ep,
                                checked = isChecked,
                                isCompleted = isCompleted,
                                activeProgress = activeProgress,
                                sizeHint = sizeStr,
                                themeColor = themeColor,
                                onThemeColor = onThemeColor,
                                onToggle = {
                                    if (!isCompleted) {
                                        if (selectedEpisodeNumbers.contains(ep.episodeNumber)) {
                                            selectedEpisodeNumbers.remove(ep.episodeNumber)
                                        } else {
                                            selectedEpisodeNumbers.add(ep.episodeNumber)
                                        }
                                    }
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = MaQiDesign.Border, thickness = 0.7.dp)

                    val episodesToDownload = remember(distinctEpisodes, selectedEpisodeNumbers.toList(), completedEpNumbers) {
                        distinctEpisodes
                            .filter { it.episodeNumber in selectedEpisodeNumbers && it.episodeNumber !in completedEpNumbers }
                            .sortedBy { it.episodeNumber }
                    }

                    // 4. STICKY BOTTOM BAR (Select All + Download)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = selectableEpNumbers.isNotEmpty()) {
                                    selectedEpisodeNumbers.clear()
                                    if (!allSelectableSelected) {
                                        selectedEpisodeNumbers.addAll(selectableEpNumbers)
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .testTag("bulk_select_all_btn"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (allSelectableSelected) themeColor else Color.Transparent)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (allSelectableSelected) themeColor else Color.White.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (allSelectableSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = onThemeColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Select All",
                                color = if (selectableEpNumbers.isNotEmpty()) PureWhite else LightGreyText.copy(alpha = 0.5f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = MazzardFontFamily
                            )
                        }

                        Button(
                            onClick = {
                                val qItem = activeQuality ?: return@Button
                                val reqs = episodesToDownload.map { ep ->
                                    val isSamePreExtractedEp = isUsingInitialDub &&
                                        ep.seasonNumber == effectiveSeason &&
                                        ep.episodeNumber == effectiveEpisode &&
                                        qItem.directUrl.isNotBlank()
                                    val effectiveTmdbId = if (animeId >= 10_000_000) animeId - 10_000_000 else animeId
                                    val schemeType = if (pageUrl.startsWith("tmdb://anime/", ignoreCase = true)) "anime" else "tv"
                                    val rawUrl = ep.pageUrl.ifBlank {
                                        "tmdb://$schemeType/$effectiveTmdbId/${ep.seasonNumber}/${ep.episodeNumber}"
                                    }
                                    val finalUrl = normalizeTmdbDownloadUrl(appendDubQuery(rawUrl, selectedDubSubjectId))
                                    DownloadManager.BatchDownloadRequest(
                                        animeId = animeId,
                                        animeTitle = animeTitle,
                                        seasonNumber = ep.seasonNumber,
                                        episodeNumber = ep.episodeNumber,
                                        episodeTitle = ep.title.ifBlank { "Episode ${ep.episodeNumber}" },
                                        thumbnail = thumbnail,
                                        pageUrl = finalUrl,
                                        quality = qItem.qualityLabel,
                                        language = qItem.audioLabel,
                                        directStreamUrl = if (isSamePreExtractedEp) qItem.directUrl else "",
                                        headersJson = if (isSamePreExtractedEp) encodeHeadersJson(qItem.headers) else "",
                                        subtitlesJson = if (isSamePreExtractedEp) encodeSubtitlesJson(qItem.subtitles) else ""
                                    )
                                }
                                val added = DownloadManager.enqueueBatchDownloads(context, reqs)
                                if (added > 0) {
                                    MaQiToaster.info(
                                        if (added == 1) "Queued 1 episode for download"
                                        else "Queued $added episodes for download"
                                    )
                                } else {
                                    MaQiToaster.info("Selected episodes are already queued or saved")
                                }
                                onDismiss()
                            },
                            enabled = episodesToDownload.isNotEmpty() && activeQuality != null,
                            shape = MaQiDesign.ButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = themeColor,
                                contentColor = onThemeColor,
                                disabledContainerColor = MaQiDesign.CardElevated,
                                disabledContentColor = LightGreyText.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("bulk_download_start_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (episodesToDownload.size > 1) "Download (${episodesToDownload.size})" else "Download",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MazzardFontFamily,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    // =====================================================
                    // SINGLE ITEM DOWNLOAD UI (Movie or 1-episode title)
                    // =====================================================
                    val item = activeQuality
                    if (item != null) {
                        val downloadId = DownloadManager.generateDownloadId(
                            animeId = animeId,
                            seasonNumber = effectiveSeason,
                            episodeNumber = effectiveEpisode,
                            quality = item.qualityLabel,
                            language = item.audioLabel
                        )
                        val activeProgress = activeDownloadsMap[downloadId]
                        val isCompletedInDb = completedDownloads.any {
                            it.id == downloadId &&
                                com.example.data.downloader.OfflineDashHelper.isValidOfflineDownload(it)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            val isServerSwitched = activeProgress != null &&
                                (activeProgress.state == DownloadState.FAILED || activeProgress.state == DownloadState.PAUSED) &&
                                item.directUrl.isNotBlank() &&
                                activeProgress.directStreamUrl.isNotBlank() &&
                                item.directUrl != activeProgress.directStreamUrl
                            QualityDownloadItemRow(
                                item = item,
                                themeColor = themeColor,
                                onThemeColor = onThemeColor,
                                activeProgress = activeProgress,
                                isCompleted = isCompletedInDb || activeProgress?.state == DownloadState.COMPLETED,
                                isServerSwitched = isServerSwitched,
                                onStartDownload = {
                                    val headersJson = encodeHeadersJson(item.headers)
                                    val subtitlesJson = encodeSubtitlesJson(item.subtitles)
                                    val finalPageUrl = normalizeTmdbDownloadUrl(
                                        appendDubQuery(
                                            pageUrl.ifBlank {
                                                val effectiveTmdbId = if (animeId >= 10_000_000) animeId - 10_000_000 else animeId
                                                val schemeType = if (isMovie) "movie" else "tv"
                                                "tmdb://$schemeType/$effectiveTmdbId/$effectiveSeason/$effectiveEpisode"
                                            },
                                            selectedDubSubjectId
                                        )
                                    )
                                    DownloadManager.startDownload(
                                        context = context,
                                        animeId = animeId,
                                        animeTitle = animeTitle,
                                        seasonNumber = effectiveSeason,
                                        episodeNumber = effectiveEpisode,
                                        episodeTitle = if (isMovie) "Full Movie" else episodeTitle,
                                        thumbnail = thumbnail,
                                        pageUrl = finalPageUrl,
                                        quality = item.qualityLabel,
                                        language = item.audioLabel,
                                        directStreamUrl = item.directUrl,
                                        headersJson = headersJson,
                                        subtitlesJson = subtitlesJson
                                    )
                                    MaQiToaster.info("Downloading ${item.qualityLabel} in background")
                                },
                                onPauseDownload = {
                                    DownloadManager.pauseDownload(context, downloadId)
                                },
                                onResumeDownload = {
                                    DownloadManager.resumeDownload(context, downloadId)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                    } else {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QualitySelectorPill(
    label: String,
    selected: Boolean,
    themeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) themeColor.copy(alpha = 0.16f)
                else MaQiDesign.CardElevated
            )
            .border(
                width = if (selected) 1.dp else 0.7.dp,
                color = if (selected) themeColor.copy(alpha = 0.65f) else MaQiDesign.Border,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) themeColor else PureWhite.copy(alpha = 0.85f),
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = MazzardFontFamily,
            maxLines = 1
        )
    }
}

@Composable
private fun BulkEpisodeCheckRow(
    episode: BulkEpisodeItem,
    checked: Boolean,
    isCompleted: Boolean,
    activeProgress: DownloadProgress?,
    sizeHint: String,
    themeColor: Color,
    onThemeColor: Color,
    onToggle: () -> Unit
) {
    val isDownloading = activeProgress != null && (
        activeProgress.state == DownloadState.DOWNLOADING ||
            activeProgress.state == DownloadState.EXTRACTING
        )
    val isQueued = activeProgress?.state == DownloadState.QUEUED
    val isPaused = activeProgress?.state == DownloadState.PAUSED
    val isFailed = activeProgress?.state == DownloadState.FAILED

    val epCode = "E${String.format(Locale.US, "%02d", episode.episodeNumber)}"
    val hasRealTitle = episode.title.isNotBlank() &&
        !episode.title.trim().equals("Episode ${episode.episodeNumber}", ignoreCase = true) &&
        !episode.title.trim().equals("Ep ${episode.episodeNumber}", ignoreCase = true)
    val displayTitle = if (hasRealTitle) "$epCode • ${episode.title.trim()}" else epCode

    val subtitle = when {
        isCompleted -> "Saved • Offline"
        isDownloading -> {
            val pct = activeProgress?.progressPercent ?: 0
            if (activeProgress?.state == DownloadState.EXTRACTING) "Preparing stream..."
            else "Downloading $pct% • ${activeProgress?.speedFormatted.orEmpty()}"
        }
        isQueued -> "Queued"
        isPaused -> "Paused (${activeProgress?.progressPercent ?: 0}%)"
        isFailed -> "Failed • Tap to retry"
        else -> buildString {
            if (sizeHint.isNotBlank()) append(sizeHint)
            if (isNotEmpty()) append(" | ")
            append("S${String.format(Locale.US, "%02d", episode.seasonNumber)}")
        }
    }

    val subtitleColor = when {
        isCompleted -> Color(0xFF4ADE80)
        isDownloading || isQueued -> themeColor
        isPaused -> Color(0xFFFFB74D)
        isFailed -> MaQiDesign.Danger
        else -> LightGreyText.copy(alpha = 0.65f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !isCompleted, onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag("bulk_ep_${episode.episodeNumber}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular radio-style check matching reference screenshot
        Box(
            modifier = Modifier
                .size(21.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isCompleted -> Color(0xFF4ADE80).copy(alpha = 0.16f)
                        checked -> themeColor
                        else -> Color.Transparent
                    }
                )
                .border(
                    width = 1.5.dp,
                    color = when {
                        isCompleted -> Color(0xFF4ADE80).copy(alpha = 0.65f)
                        checked -> themeColor
                        else -> Color.White.copy(alpha = 0.45f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Saved",
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(13.dp)
                )
            } else if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = onThemeColor,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayTitle,
                color = if (isCompleted) PureWhite.copy(alpha = 0.65f) else PureWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = MazzardFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = subtitleColor,
                fontSize = 11.5.sp,
                fontWeight = if (isCompleted || isDownloading || isQueued || isPaused || isFailed) FontWeight.Medium else FontWeight.Normal,
                fontFamily = MazzardFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isCompleted) {
            Text(
                text = "Saved",
                color = Color(0xFF4ADE80),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = MazzardFontFamily
            )
        } else if (isQueued) {
            Text(
                text = "Queued",
                color = themeColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = MazzardFontFamily
            )
        }
    }
}

private fun appendDubQuery(rawUrl: String, dubSubjectId: String): String {
    if (dubSubjectId.isBlank()) return rawUrl
    val normalized = if (rawUrl.startsWith("moviebox://", ignoreCase = true)) {
        "tmdb://tv/${rawUrl.removePrefix("moviebox://")}"
    } else {
        rawUrl
    }
    if (!normalized.startsWith("tmdb://", ignoreCase = true)) return normalized
    if (normalized.contains("dub=", ignoreCase = true)) return normalized
    return if (normalized.contains("?")) "$normalized&dub=$dubSubjectId" else "$normalized?dub=$dubSubjectId"
}

private fun normalizeTmdbDownloadUrl(rawUrl: String): String {
    if (!rawUrl.startsWith("tmdb://", ignoreCase = true)) return rawUrl
    val query = if (rawUrl.contains("?")) "?" + rawUrl.substringAfter("?") else ""
    val body = rawUrl.removePrefix("tmdb://").substringBefore("?")
    val parts = body.split("/").toMutableList()
    val rawId = parts.getOrNull(1)?.toIntOrNull() ?: return rawUrl
    if (rawId >= 10_000_000) {
        parts[1] = (rawId - 10_000_000).toString()
    }
    return "tmdb://${parts.joinToString("/")}$query"
}

private fun formatMbSize(mb: Double): String = if (mb >= 1024.0) {
    String.format(Locale.US, "%.2f GB", mb / 1024.0)
} else {
    String.format(Locale.US, "%.0f MB", mb)
}

private fun estimateSizeMb(height: Int, isMovie: Boolean): Double {
    val multiplier = if (isMovie) 2.5 else 1.0
    return when {
        height >= 2160 -> 1450.0 * multiplier
        height >= 1080 -> 420.0 * multiplier
        height >= 720 -> 210.0 * multiplier
        height >= 480 -> 115.0 * multiplier
        else -> 75.0 * multiplier
    }
}

private fun encodeHeadersJson(headers: Map<String, String>): String {
    if (headers.isEmpty()) return ""
    return try {
        val obj = JSONObject()
        headers.forEach { (k, v) -> obj.put(k, v) }
        obj.toString()
    } catch (_: Exception) {
        ""
    }
}

private fun encodeSubtitlesJson(subtitles: List<ExtractedSubtitleTrack>): String {
    if (subtitles.isEmpty()) return ""
    return try {
        val arr = JSONArray()
        subtitles.forEach { sub ->
            arr.put(
                JSONObject().apply {
                    put("lang", sub.lang)
                    put("url", sub.url)
                    put("isDefault", sub.isDefault)
                }
            )
        }
        arr.toString()
    } catch (_: Exception) {
        ""
    }
}

@Composable
private fun ServerOptionRow(
    option: DownloadableServerOption,
    selected: Boolean,
    themeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayRight = when {
        option.isRealSize -> option.sizeLabel
        else -> option.typeLabel
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (selected) themeColor.copy(alpha = 0.14f)
                else MaQiDesign.CardElevated
            )
            .border(
                width = if (selected) 1.dp else 0.7.dp,
                color = if (selected) themeColor.copy(alpha = 0.65f) else MaQiDesign.Border,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = option.cdnLabel,
                color = if (selected) PureWhite else PureWhite.copy(alpha = 0.88f),
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontFamily = MazzardFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (option.isRealSize && !option.cdnLabel.contains(option.typeLabel, ignoreCase = true)) {
                Text(
                    text = option.typeLabel,
                    color = LightGreyText.copy(alpha = 0.68f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = MazzardFontFamily,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaQiDesign.Surface.copy(alpha = 0.75f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            if (option.isLightest) {
                Text(
                    text = "Lighter",
                    color = Color(0xFF4ADE80),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = MazzardFontFamily,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF4ADE80).copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = displayRight,
                color = if (selected) themeColor else LightGreyText.copy(alpha = 0.78f),
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFamily = MazzardFontFamily,
                maxLines = 1
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected server",
                    tint = themeColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

private fun parseQualityHeight(quality: String): Int = when {
    quality.contains("2160") || quality.contains("4K", ignoreCase = true) || quality.contains("UHD", ignoreCase = true) -> 2160
    quality.contains("1080") || quality.equals("FHD", ignoreCase = true) -> 1080
    quality.contains("720") -> 720
    quality.contains("480") -> 480
    quality.contains("360") -> 360
    else -> 1080
}

private fun inferCdnLabel(link: ExtractedStreamLink): String {
    val host = link.cdnHost.trim()
    if (host.isNotBlank()) return host
    val urlLower = link.url.lowercase(Locale.US)
    val idLower = link.id.lowercase(Locale.US)
    return when {
        urlLower.contains("pixeldrain") -> "PixelDrain"
        urlLower.contains("r2.cloudflarestorage") ||
            urlLower.contains("r2.dev") ||
            urlLower.contains("workers.dev") -> "Cloudflare R2"
        urlLower.contains("fsl") || urlLower.contains("polgen") || urlLower.contains("hubcdn") -> "FSLv2"
        idLower.startsWith("w2m_s31_") -> "Server 31"
        idLower.startsWith("w2m_s39_") -> "Server 39"
        idLower.startsWith("w2m_s42_") -> "Server 42"
        idLower.startsWith("w2m_s33_") -> "Server 33"
        idLower.startsWith("justanime_") -> link.name.substringBefore("•").trim().ifBlank { "Anime HD" }
        else -> "Direct CDN"
    }
}

private fun buildRankedServerOptions(
    links: List<ExtractedStreamLink>,
    res: ExtractResult,
    fallbackHeight: Int,
    isMovie: Boolean,
    isAnime: Boolean,
    preferredAudioCode: String,
    activeAudioLabel: String,
    selectedDubLanguage: String?
): List<DownloadableServerOption> {
    val deduped = links.filter { it.url.isNotBlank() }.distinctBy { it.url }
    if (deduped.isEmpty()) return emptyList()

    val ranked = DirectStreamResolver.rankForDownload(
        links = deduped,
        isAnime = isAnime,
        preferredAudio = preferredAudioCode
    )

    val positiveSizes = ranked.mapNotNull { it.sizeBytes.takeIf { b -> b > 0L } }.distinct()
    val minPositiveSize = if (positiveSizes.size >= 2) positiveSizes.minOrNull() else null

    return ranked.map { link ->
        val urlLower = link.url.lowercase(Locale.US)
        val isHls = link.type.equals("hls", ignoreCase = true) ||
            urlLower.contains(".m3u8") ||
            urlLower.contains("/resolve/cj/")
        val pathOnly = urlLower.substringBefore("?").substringBefore("#")
        val typeLabel = when {
            isHls -> "HLS"
            pathOnly.endsWith(".mkv") -> "MKV"
            else -> "MP4"
        }
        val isReal = link.sizeBytes > 0L
        val realMb = if (isReal) {
            link.sizeBytes.toDouble() / (1024.0 * 1024.0)
        } else {
            estimateSizeMb(fallbackHeight, isMovie)
        }
        val sizeText = when {
            link.sizeLabel.isNotBlank() -> link.sizeLabel.trim()
            isReal -> formatMbSize(realMb)
            else -> typeLabel
        }
        val cdnLabel = inferCdnLabel(link)
        DownloadableServerOption(
            key = link.id.ifBlank { link.url },
            url = link.url,
            cdnLabel = cdnLabel,
            typeLabel = typeLabel,
            sizeBytes = link.sizeBytes,
            sizeLabel = sizeText,
            estimatedSizeMb = realMb,
            isRealSize = isReal,
            isLightest = minPositiveSize != null && link.sizeBytes == minPositiveSize,
            headers = link.headers.ifEmpty { res.headers },
            subtitles = link.subtitles.ifEmpty { res.subtitleTracks },
            audioLabel = selectedDubLanguage ?: link.audio.ifBlank { activeAudioLabel }
        )
    }
}

@Composable
private fun QualityDownloadItemRow(
    item: DownloadableQualityItem,
    themeColor: Color,
    onThemeColor: Color,
    activeProgress: DownloadProgress?,
    isCompleted: Boolean,
    isServerSwitched: Boolean = false,
    onStartDownload: () -> Unit,
    onPauseDownload: () -> Unit,
    onResumeDownload: () -> Unit
) {
    val isDownloadingOrQueued = activeProgress != null && (
        activeProgress.state == DownloadState.DOWNLOADING ||
            activeProgress.state == DownloadState.EXTRACTING ||
            activeProgress.state == DownloadState.QUEUED
        )
    val isPaused = activeProgress?.state == DownloadState.PAUSED
    val isFailed = activeProgress?.state == DownloadState.FAILED

    val animatedProgress by animateFloatAsState(
        targetValue = ((activeProgress?.progressPercent ?: 0) / 100f).coerceIn(0f, 1f),
        animationSpec = tween(250),
        label = "sheetDownloadProgress"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        if (isDownloadingOrQueued || isPaused) {
            val pct = activeProgress?.progressPercent ?: 0
            val statusText = when {
                isPaused -> "Paused • $pct%"
                activeProgress?.state == DownloadState.EXTRACTING -> "Preparing stream..."
                activeProgress?.state == DownloadState.QUEUED -> "Queued..."
                else -> "Downloading $pct% • ${activeProgress?.speedFormatted.orEmpty()}"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusText,
                    color = if (isPaused) Color(0xFFFFB74D) else themeColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = MazzardFontFamily
                )
                Text(
                    text = if (item.height >= 2160) "4K" else "${item.height}P",
                    color = LightGreyText,
                    fontSize = 11.5.sp,
                    fontFamily = MazzardFontFamily
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaQiDesign.BorderStrong)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .background(
                            color = if (isPaused) Color(0xFFFFB74D) else themeColor,
                            shape = RoundedCornerShape(50)
                        )
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        } else if (isFailed && !activeProgress?.errorMessage.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaQiDesign.Danger.copy(alpha = 0.11f))
                    .border(0.8.dp, MaQiDesign.Danger.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaQiDesign.Danger,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = AppErrorFormatter.sanitizeMessage(activeProgress?.errorMessage, "download"),
                    color = Color(0xFFFFC2C2),
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    fontFamily = MazzardFontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        val btnColor = when {
            isCompleted -> Color(0xFF4ADE80).copy(alpha = 0.16f)
            isFailed && isServerSwitched -> themeColor
            isFailed -> MaQiDesign.Danger
            isPaused && isServerSwitched -> themeColor
            isPaused -> Color(0xFFFFB74D)
            else -> themeColor
        }
        val btnContentColor = when {
            isCompleted -> Color(0xFF4ADE80)
            isFailed && isServerSwitched -> onThemeColor
            isFailed -> PureWhite
            isPaused && isServerSwitched -> onThemeColor
            isPaused -> Color(0xFF09090B)
            else -> onThemeColor
        }
        val btnIcon = when {
            isCompleted -> Icons.Default.Check
            isDownloadingOrQueued -> Icons.Default.Pause
            isPaused && !isServerSwitched -> Icons.Default.PlayArrow
            isFailed && !isServerSwitched -> Icons.Default.Refresh
            else -> Icons.Default.Download
        }
        val btnLabel = when {
            isCompleted -> "Downloaded"
            isDownloadingOrQueued -> "Pause (${activeProgress?.progressPercent ?: 0}%)"
            isPaused && isServerSwitched -> "Download"
            isPaused -> "Resume Download"
            isFailed && isServerSwitched -> "Download"
            isFailed -> "Retry Download"
            else -> "Download"
        }

        Button(
            onClick = {
                when {
                    isCompleted -> Unit
                    isDownloadingOrQueued -> onPauseDownload()
                    (isPaused || isFailed) && !isServerSwitched -> onResumeDownload()
                    else -> onStartDownload()
                }
            },
            enabled = !isCompleted,
            shape = MaQiDesign.ButtonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = btnColor,
                contentColor = btnContentColor,
                disabledContainerColor = Color(0xFF4ADE80).copy(alpha = 0.16f),
                disabledContentColor = Color(0xFF4ADE80)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Icon(
                imageVector = btnIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = btnLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MazzardFontFamily
            )
        }
    }
}
