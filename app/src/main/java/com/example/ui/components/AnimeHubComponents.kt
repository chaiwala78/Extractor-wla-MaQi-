package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.MovieGenreCardDefaults
import com.example.ui.theme.LocalThemeColor
import com.example.ui.theme.MazzardFontFamily
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.rememberHapticFeedback

/**
 * MaQi-original "Classic Anime Legends" franchise strip for the dedicated Anime nav screen.
 * Square-framed cinematic cards with accent glow & micro badge — tapping jumps straight to
 * live search results for that franchise.
 */
@Composable
fun MaQiClassicFranchisesRow(
    title: String = "Classic Anime Legends ⭐",
    subtitle: String = "Timeless sagas & fan-favorite worlds",
    franchises: List<MovieGenreCardDefaults.ClassicAnimeFranchise> = MovieGenreCardDefaults.classicFranchises,
    onFranchiseClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColor = LocalThemeColor.current
    val triggerHaptic = rememberHapticFeedback()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("anime_classic_franchises_section")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(themeColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = MazzardFontFamily,
                        color = Color.White,
                        fontSize = 17.sp,
                        letterSpacing = (-0.2).sp
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF9EA2B0),
                        fontFamily = MazzardFontFamily,
                        fontSize = 11.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(franchises, key = { "franchise_${it.id}" }) { item ->
                val accent = remember(item.accentHex) {
                    try {
                        Color(android.graphics.Color.parseColor(item.accentHex))
                    } catch (_: Exception) {
                        themeColor
                    }
                }

                Card(
                    modifier = Modifier
                        .width(106.dp)
                        .height(114.dp)
                        .bouncyClickable(pressedScale = 0.94f) {
                            triggerHaptic()
                            onFranchiseClick(item.query)
                        }
                        .testTag("anime_franchise_card_${item.id}"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF13141B)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = item.posterUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.22f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )

                        Surface(
                            color = accent.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(bottomStart = 8.dp),
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Text(
                                text = item.tag,
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = MazzardFontFamily,
                                letterSpacing = 0.4.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = MazzardFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * MaQi-styled "Watch In Your Language" regional dub discovery row for the Anime nav screen.
 * Displays native script + crisp language label over dark-tinted anime artwork.
 */
@Composable
fun MaQiAnimeLanguageRow(
    languages: List<MovieGenreCardDefaults.AnimeLanguageTile> = MovieGenreCardDefaults.regionalLanguageTiles,
    onLanguageClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColor = LocalThemeColor.current
    val triggerHaptic = rememberHapticFeedback()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("anime_regional_languages_section")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(themeColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Watch In Your Language 🎙️",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = MazzardFontFamily,
                        color = Color.White,
                        fontSize = 17.sp,
                        letterSpacing = (-0.2).sp
                    )
                )
                Text(
                    text = "Hindi, South Indian & English dubbed anime",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF9EA2B0),
                        fontFamily = MazzardFontFamily,
                        fontSize = 11.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(languages, key = { "anime_lang_${it.id}" }) { tile ->
                val accent = remember(tile.accentHex) {
                    try {
                        Color(android.graphics.Color.parseColor(tile.accentHex))
                    } catch (_: Exception) {
                        themeColor
                    }
                }

                Card(
                    modifier = Modifier
                        .width(102.dp)
                        .height(134.dp)
                        .bouncyClickable(pressedScale = 0.94f) {
                            triggerHaptic()
                            onLanguageClick(tile.searchQuery)
                        }
                        .testTag("anime_language_tile_${tile.id}"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF14151C)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = tile.posterUrl,
                            contentDescription = "${tile.languageName} Dubbed Anime",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Rich multi-stop dark glass + subtle accent tint at bottom
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.30f),
                                            Color.Black.copy(alpha = 0.45f),
                                            accent.copy(alpha = 0.32f),
                                            Color(0xF00B0B10)
                                        )
                                    )
                                )
                        )

                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(7.dp)
                        ) {
                            Text(
                                text = "DUB",
                                color = accent,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = MazzardFontFamily,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tile.nativeScript,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tile.languageName,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = MazzardFontFamily,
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
