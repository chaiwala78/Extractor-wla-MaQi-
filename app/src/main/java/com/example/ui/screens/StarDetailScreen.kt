package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Anime
import com.example.data.repository.StarDetailData
import com.example.ui.theme.LocalThemeColor
import com.example.ui.theme.MaQiDesign
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.maqiMatteCard
import java.util.Locale

@Composable
fun StarDetailScreen(
    personId: Int,
    initialName: String = "",
    initialAvatar: String = "",
    starDetail: StarDetailData?,
    isLoading: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onAnimeClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColor = LocalThemeColor.current
    val resolvedName = starDetail?.name?.takeIf { it.isNotBlank() }
        ?: initialName.takeIf { it.isNotBlank() }
        ?: "Star"
    val resolvedAvatar = starDetail?.profileUrl?.takeIf { it.isNotBlank() }
        ?: initialAvatar.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaQiDesign.Background)
            .testTag("star_detail_screen")
    ) {
        // Top bar matching OttProviderScreen style
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaQiDesign.Background)
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("star_detail_back_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaQiDesign.CardElevated.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = resolvedName,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSansFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            )
        }

        when {
            isLoading && starDetail == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!resolvedAvatar.isNullOrBlank() || initialName.isNotBlank()) {
                        StarHeaderCard(
                            name = resolvedName,
                            avatarUrl = resolvedAvatar,
                            department = null,
                            birthday = null,
                            placeOfBirth = null,
                            biography = null,
                            themeColor = themeColor
                        )
                        Spacer(modifier = Modifier.height(36.dp))
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    CircularProgressIndicator(
                        color = themeColor,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Loading filmography...",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 13.sp,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            errorMessage != null && starDetail == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!resolvedAvatar.isNullOrBlank() || initialName.isNotBlank()) {
                        StarHeaderCard(
                            name = resolvedName,
                            avatarUrl = resolvedAvatar,
                            department = null,
                            birthday = null,
                            placeOfBirth = null,
                            biography = null,
                            themeColor = themeColor
                        )
                        Spacer(modifier = Modifier.height(40.dp))
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMessage,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 14.sp,
                        fontFamily = PlusJakartaSansFontFamily,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onRetry,
                        shape = MaQiDesign.ButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = themeColor,
                            contentColor = if (themeColor == Color.White) Color.Black else Color.White
                        )
                    ) {
                        Text(
                            text = "Retry",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            starDetail != null -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 110.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("star_detail_credits_grid")
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            StarHeaderCard(
                                name = resolvedName,
                                avatarUrl = resolvedAvatar,
                                department = starDetail.department,
                                birthday = starDetail.birthday,
                                placeOfBirth = starDetail.placeOfBirth,
                                biography = starDetail.biography,
                                themeColor = themeColor
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            Text(
                                text = "Movies & TV Shows (${starDetail.credits.size})",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSansFontFamily,
                                letterSpacing = (-0.2).sp
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }

                    if (starDetail.credits.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No movies or TV shows found.",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 14.sp,
                                    fontFamily = PlusJakartaSansFontFamily
                                )
                            }
                        }
                    } else {
                        items(
                            items = starDetail.credits,
                            key = { anime -> "${anime.status ?: "media"}_${anime.id}" }
                        ) { anime ->
                            StarCreditPosterCard(
                                anime = anime,
                                onClick = { onAnimeClick(anime.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarHeaderCard(
    name: String,
    avatarUrl: String?,
    department: String?,
    birthday: String?,
    placeOfBirth: String?,
    biography: String?,
    themeColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .maqiMatteCard(
                shape = MaQiDesign.CardShape,
                backgroundColor = MaQiDesign.Card,
                borderColor = MaQiDesign.Border
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(146.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(MaQiDesign.CardElevated, Color(0xFF101014))
                        )
                    )
                    .border(0.8.dp, MaQiDesign.BorderStrong, RoundedCornerShape(12.dp))
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = name,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSansFontFamily,
                    lineHeight = 25.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!department.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(themeColor.copy(alpha = 0.16f))
                            .border(
                                width = 0.8.dp,
                                color = themeColor.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = department,
                            color = themeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSansFontFamily,
                            maxLines = 1
                        )
                    }
                }

                if (!birthday.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Birthday",
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = birthday,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSansFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!placeOfBirth.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Birthplace",
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(14.dp)
                        )
                        Text(
                            text = placeOfBirth,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontFamily = PlusJakartaSansFontFamily,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (!biography.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaQiDesign.Border, thickness = 0.7.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = biography.trim(),
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                fontFamily = PlusJakartaSansFontFamily,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StarCreditPosterCard(
    anime: Anime,
    onClick: () -> Unit
) {
    val posterUrl = anime.coverImage.displayImage
    val rating = anime.tmdbRating?.takeIf { it > 0.0 }
    val year = anime.seasonYear?.takeIf { it > 0 }?.toString()
    val mediaTypeLabel = if (anime.isMovie) "Movie" else "TV"
    val metaLine = if (year != null) "$year • $mediaTypeLabel" else mediaTypeLabel

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaQiDesign.CardElevated)
                .border(0.6.dp, MaQiDesign.Border, RoundedCornerShape(10.dp))
        ) {
            if (posterUrl.isNotBlank()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = anime.displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (rating != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.76f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", rating),
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = anime.displayTitle,
            color = Color.White,
            fontSize = 11.5.sp,
            lineHeight = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = PlusJakartaSansFontFamily,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = metaLine,
            color = Color.White.copy(alpha = 0.56f),
            fontSize = 10.sp,
            fontFamily = PlusJakartaSansFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
