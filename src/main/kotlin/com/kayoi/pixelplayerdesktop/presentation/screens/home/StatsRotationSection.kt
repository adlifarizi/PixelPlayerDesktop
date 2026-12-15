// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.home


import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

import androidx.compose.animation.AnimatedVisibility
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

import com.kayoi.pixelplayerdesktop.data.model.PlaybackStatsSummary
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.StatsTimeRange
import com.kayoi.pixelplayerdesktop.data.model.TimelineEntry
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_artist
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_album
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_auto_graph
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_bolt
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_calendar_month
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_category
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_hearing
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_person
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_play_circle_outline
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_check
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_close
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_headphones
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_info
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_refresh
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.utils.formatListeningDurationCompact
import com.kayoi.pixelplayerdesktop.ui.theme.RoundedStarShape


enum class RotationDimension(
    val labelRes: StringResource,
    val emptyTitleRes: StringResource,
    val emptySubtitleRes: StringResource,
    val emptyIcon: DrawableResource
) {
    Tracks(
        Res.string.stats_dim_tracks,
        Res.string.stats_dim_tracks_empty_title,
        Res.string.stats_dim_tracks_empty_subtitle,
        Res.drawable.ic_outlined_music_note
    ),
    Artists(
        Res.string.stats_dim_artists,
        Res.string.stats_dim_artists_empty_title,
        Res.string.stats_dim_artists_empty_subtitle,
        Res.drawable.ic_outlined_person
    ),
    Albums(
        Res.string.stats_dim_albums,
        Res.string.stats_dim_albums_empty_title,
        Res.string.stats_dim_albums_empty_subtitle,
        Res.drawable.ic_outlined_album
    ),
    Genres(
        Res.string.stats_dim_genres,
        Res.string.stats_dim_genres_empty_title,
        Res.string.stats_dim_genres_empty_subtitle,
        Res.drawable.ic_outlined_category
    )
}

private data class RotationEntry(
    val key: String,
    val dimension: RotationDimension,
    val title: String,
    val artist: String?,
    val artUri: String?,
    val durationMs: Long,
    val playCount: Int,
    val childCount: Int
)

private fun buildRotationEntries(
    summary: PlaybackStatsSummary,
    dimension: RotationDimension,
    songs: List<Song>
): List<RotationEntry> {
    val entries = when (dimension) {
        RotationDimension.Tracks -> summary.topSongs.ifEmpty { summary.songs }.map {
            RotationEntry(
                key = it.songId,
                dimension = dimension,
                title = it.title,
                artist = it.artist,
                artUri = it.albumArtUri ?: songs.firstOrNull { s -> s.id == it.songId }?.albumArtUriString,
                durationMs = it.totalDurationMs,
                playCount = it.playCount,
                childCount = 1
            )
        }
        RotationDimension.Artists -> summary.topArtists.map {
            RotationEntry(
                key = it.artist,
                dimension = dimension,
                title = it.artist,
                artist = null,
                artUri = songs.firstOrNull { s -> s.artist.equals(it.artist, ignoreCase = true) && !s.albumArtUriString.isNullOrBlank() }?.albumArtUriString,
                durationMs = it.totalDurationMs,
                playCount = it.playCount,
                childCount = it.uniqueSongs
            )
        }
        RotationDimension.Albums -> summary.topAlbums.map {
            RotationEntry(
                key = it.album,
                dimension = dimension,
                title = it.album,
                artist = null,
                artUri = it.albumArtUri ?: songs.firstOrNull { s -> s.album.equals(it.album, ignoreCase = true) }?.albumArtUriString,
                durationMs = it.totalDurationMs,
                playCount = it.playCount,
                childCount = it.uniqueSongs
            )
        }
        RotationDimension.Genres -> summary.topGenres.map {
            RotationEntry(
                key = it.genre,
                dimension = dimension,
                title = it.genre,
                artist = null,
                artUri = null,
                durationMs = it.totalDurationMs,
                playCount = it.playCount,
                childCount = it.uniqueArtists
            )
        }
    }
    return entries.filter { it.durationMs > 0L || it.playCount > 0 }.take(5)
}

@Composable
private fun rotationSupportingText(entry: RotationEntry): String? = when (entry.dimension) {
    RotationDimension.Tracks -> entry.artist?.takeIf { it.isNotBlank() }
    RotationDimension.Artists,
    RotationDimension.Albums -> if (entry.childCount == 1) stringResource(Res.string.stats_track_count_one) else stringResource(Res.string.stats_track_count_other, entry.childCount)
    RotationDimension.Genres -> if (entry.childCount == 1) stringResource(Res.string.stats_artist_count_one) else stringResource(Res.string.stats_artist_count_other, entry.childCount)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HeavyRotationSection(
    summary: PlaybackStatsSummary,
    selected: RotationDimension,
    onSelected: (RotationDimension) -> Unit,
    songs: List<Song> = emptyList(),
    onPlaySong: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.stats_heavy_rotation_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Text(
                text = stringResource(Res.string.stats_heavy_rotation_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RotationDimension.entries.forEach { dimension ->
                val isSelected = dimension == selected
                val containerColor = if (isSelected) colors.primary else colors.surfaceContainer
                val contentColor = if (isSelected) colors.onPrimary else colors.onSurface

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(containerColor)
                        .clickable { onSelected(dimension) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(dimension.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor
                    )
                }
            }
        }

        val entries = remember(summary, selected, songs) {
            buildRotationEntries(summary, selected, songs)
        }

        if (entries.isEmpty()) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(selected.emptyIcon),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = stringResource(selected.emptyTitleRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            text = stringResource(selected.emptySubtitleRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val leader = entries.first()
            val chasers = entries.drop(1)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RotationSpotlightCard(
                    entry = leader,
                    onEntryClick = { if (it.dimension == RotationDimension.Tracks) onPlaySong?.invoke(it.key) }
                )

                if (chasers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        chasers.forEachIndexed { index, entry ->
                            RotationRankRow(
                                entry = entry,
                                rank = index + 2,
                                fractionOfLeader = (entry.durationMs.toFloat() / leader.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                                shape = segmentedItemShape(index, chasers.size),
                                onEntryClick = { if (it.dimension == RotationDimension.Tracks) onPlaySong?.invoke(it.key) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RotationSpotlightCard(
    entry: RotationEntry,
    onEntryClick: (RotationEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val container = MaterialTheme.colorScheme.secondaryContainer
    val content = MaterialTheme.colorScheme.onSecondaryContainer
    val badgeShape = ShapeCache.ExpressiveAvatar

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(container)
            .clickable { onEntryClick(entry) }
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(106.dp)) {
            RotationArtwork(
                entry = entry,
                cornerRadius = 22.dp,
                large = true,
                modifier = Modifier
                    .size(98.dp)
                    .align(Alignment.BottomEnd)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.TopStart)
                    .clip(badgeShape)
                    .background(container)
                    .padding(3.dp)
                    .clip(badgeShape)
                    .background(MaterialTheme.colorScheme.tertiary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "1",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onTertiary
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(Res.string.stats_top_pick),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = content.copy(alpha = 0.76f)
            )
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val supporting = rotationSupportingText(entry)
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = content.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpotlightStatChip(
                    text = formatListeningDurationCompact(entry.durationMs),
                    contentColor = content
                )
                val playText = if (entry.playCount == 1) {
                    stringResource(Res.string.stats_play_count_one)
                } else {
                    stringResource(Res.string.stats_play_count_other, entry.playCount)
                }
                SpotlightStatChip(
                    text = playText,
                    contentColor = content
                )
            }
        }
    }
}

@Composable
private fun SpotlightStatChip(text: String, contentColor: Color) {
    Text(
        text = text,
        modifier = Modifier
            .clip(CircleShape)
            .background(contentColor.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = contentColor,
        maxLines = 1
    )
}

@Composable
private fun RotationRankRow(
    entry: RotationEntry,
    rank: Int,
    fractionOfLeader: Float,
    shape: Shape,
    onEntryClick: (RotationEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val meterColor = MaterialTheme.colorScheme.primary
    val meterTrack = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { onEntryClick(entry) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$rank",
            modifier = Modifier.width(20.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        RotationArtwork(
            entry = entry,
            cornerRadius = 12.dp,
            large = false,
            modifier = Modifier.size(48.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val supporting = rotationSupportingText(entry)
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .height(5.dp)
                    .drawBehind {
                        val radius = CornerRadius(size.height / 2f)
                        drawRoundRect(color = meterTrack, cornerRadius = radius)
                        val width = size.width * fractionOfLeader.coerceIn(0f, 1f)
                        if (width > 0f) {
                            drawRoundRect(
                                color = meterColor,
                                size = Size(width.coerceAtLeast(size.height), size.height),
                                cornerRadius = radius
                            )
                        }
                    }
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatListeningDurationCompact(entry.durationMs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            val playsText = if (entry.playCount == 1) {
                stringResource(Res.string.stats_play_count_one)
            } else {
                stringResource(Res.string.stats_play_count_other, entry.playCount)
            }
            Text(
                text = playsText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RotationArtwork(
    entry: RotationEntry,
    cornerRadius: Dp,
    large: Boolean,
    modifier: Modifier = Modifier
) {
    when {
        entry.dimension == RotationDimension.Genres -> MonogramArtwork(
            text = entry.title,
            shape = RoundedStarShape(sides = 8, curve = 0.1, rotation = 0f),
            large = large,
            modifier = modifier
        )
        entry.dimension == RotationDimension.Artists && entry.artUri.isNullOrBlank() -> MonogramArtwork(
            text = entry.title,
            shape = CircleShape,
            large = large,
            modifier = modifier
        )
        else -> {
            val artShape = if (entry.dimension == RotationDimension.Artists) CircleShape else RoundedCornerShape(cornerRadius)
            AsyncArtworkImage(
                artworkUri = entry.artUri,
                shape = artShape,
                placeholderIcon = if (entry.dimension == RotationDimension.Artists) Res.drawable.ic_artist else Res.drawable.ic_outlined_music_note,
                modifier = modifier.clip(artShape)
            )
        }
    }
}

@Composable
private fun MonogramArtwork(
    text: String,
    shape: Shape,
    large: Boolean,
    modifier: Modifier = Modifier
) {
    val initials = remember(text) {
        text.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(separator = "") { it.first().uppercaseChar().toString() }
            .ifBlank { "?" }
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.tertiaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = if (large) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }
}

internal fun bentoShape(index: Int): Shape {
    val outer = 26.dp
    val inner = 8.dp
    return RoundedCornerShape(
        topStart = if (index == 0) outer else inner,
        topEnd = if (index == 1) outer else inner,
        bottomStart = if (index == 2) outer else inner,
        bottomEnd = if (index == 3) outer else inner
    )
}

