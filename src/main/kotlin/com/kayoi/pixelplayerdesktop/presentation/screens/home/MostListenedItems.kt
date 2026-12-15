// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.home

import androidx.compose.animation.animateColorAsState
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.PointerMatcher
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.onClick
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

import com.kayoi.pixelplayerdesktop.data.model.Album
import com.kayoi.pixelplayerdesktop.data.model.Artist
import com.kayoi.pixelplayerdesktop.data.model.QuickAccessItem
import com.kayoi.pixelplayerdesktop.data.model.QuickAccessType
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_artist
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_album
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_more_vert
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_music_note
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.presentation.components.library.AlbumOptionsDropdownMenu
import com.kayoi.pixelplayerdesktop.presentation.components.library.ArtistOptionsDropdownMenu
import com.kayoi.pixelplayerdesktop.presentation.components.library.EnhancedSongListItem
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache


@Composable
internal fun MostListenedRankPill(
    rank: Int,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val pillBg = if (isHighlighted) colors.onPrimaryContainer.copy(alpha = 0.16f) else colors.surfaceContainerHighest.copy(alpha = 0.65f)
    val pillTextColor = if (isHighlighted) colors.onPrimaryContainer else colors.onSurfaceVariant

    Surface(
        modifier = modifier
            .width(36.dp)
            .height(48.dp),
        shape = CircleShape,
        color = pillBg
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (rank >= 100) 11.sp else 13.sp
                ),
                color = pillTextColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun MostListenedConnectedButtons(
    selectedTab: MostListenedTab,
    onSelectTab: (MostListenedTab) -> Unit,
    isVeryCompact: Boolean = false,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val tabs = MostListenedTab.entries

    val rowHeight = when {
        isVeryCompact -> 48.dp
        isCompact -> 52.dp
        else -> 56.dp
    }
    val outerCorner = when {
        isVeryCompact -> 24.dp
        isCompact -> 26.dp
        else -> 28.dp
    }
    val innerCorner = 8.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tabs.forEachIndexed { index, tab ->
            val isSelected = selectedTab == tab
            val shape = if (isSelected) {
                CircleShape
            } else {
                when (index) {
                    0 -> RoundedCornerShape(
                        topStart = outerCorner,
                        bottomStart = outerCorner,
                        topEnd = innerCorner,
                        bottomEnd = innerCorner
                    )
                    tabs.size - 1 -> RoundedCornerShape(
                        topStart = innerCorner,
                        bottomStart = innerCorner,
                        topEnd = outerCorner,
                        bottomEnd = outerCorner
                    )
                    else -> RoundedCornerShape(innerCorner)
                }
            }

            val containerColor by animateColorAsState(
                targetValue = if (isSelected) colors.primary else colors.surfaceContainerHighest.copy(alpha = 0.65f),
                animationSpec = tween(durationMillis = 200),
                label = "tabContainerColor"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                animationSpec = tween(durationMillis = 200),
                label = "tabContentColor"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(shape)
                    .background(containerColor)
                    .clickable { onSelectTab(tab) },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isSelected) {
                        Icon(
                            painter = painterResource(tab.icon),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(if (isVeryCompact) 18.dp else 20.dp)
                        )
                        Spacer(modifier = Modifier.width(if (isVeryCompact) 6.dp else 8.dp))
                    }
                    Text(
                        text = stringResource(tab.labelRes),
                        style = if (isVeryCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MostListenedAlbumItem(
    album: Album,
    rank: Int,
    customShape: Shape? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onPlay: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onNavigateToArtist: (() -> Unit)? = null,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    var isMenuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val surfaceShape = customShape ?: RoundedCornerShape(20.dp)
    val hoverColor = colors.onSurface.copy(alpha = 0.06f)
    val effectiveContainerColor = if (isHovered) lerpColor(colors.surfaceContainerLow, hoverColor, 0.45f) else colors.surfaceContainerLow

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(surfaceShape)
            .hoverable(interactionSource),
        shape = surfaceShape,
        color = effectiveContainerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MostListenedRankPill(rank = rank)

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    .onClick(
                        matcher = PointerMatcher.mouse(PointerButton.Secondary),
                        onClick = { isMenuExpanded = true }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncArtworkImage(
                    artworkUri = album.albumArtUriString,
                    placeholderIcon = Res.drawable.ic_rounded_album,
                    placeholderIconSize = 22.dp,
                    containerColor = colors.surfaceContainerHighest,
                    contentColor = colors.onSurfaceVariant,
                    contentDescription = stringResource(Res.string.album_cover_cd, album.title),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val songCountText = if (album.songCount == 1) {
                        stringResource(Res.string.most_listened_song_count_one)
                    } else {
                        stringResource(Res.string.most_listened_song_count_other, album.songCount)
                    }
                    val subtitle = buildString {
                        if (album.artist.isNotBlank()) append(album.artist)
                        if (album.songCount > 0) {
                            if (isNotEmpty()) append(" • ")
                            append(songCountText)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            Box {
                FilledIconButton(
                    onClick = { isMenuExpanded = !isMenuExpanded },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = colors.surfaceContainerHighest.copy(alpha = 0.6f),
                        contentColor = colors.onSurfaceVariant
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_more_vert),
                        contentDescription = stringResource(Res.string.album_options_cd),
                        modifier = Modifier.size(20.dp)
                    )
                }

                AlbumOptionsDropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = { isMenuExpanded = false },
                    album = album,
                    onPlay = onPlay ?: {},
                    onPlayNext = onPlayNext ?: {},
                    onAddToQueue = onAddToQueue ?: {},
                    onAddToPlaylist = onAddToPlaylist,
                    onNavigateToArtist = onNavigateToArtist,
                    isPinned = isPinned,
                    onTogglePin = onTogglePin
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MostListenedArtistItem(
    artist: Artist,
    rank: Int,
    customShape: Shape? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onPlay: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    var isMenuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val surfaceShape = customShape ?: RoundedCornerShape(20.dp)
    val hoverColor = colors.onSurface.copy(alpha = 0.06f)
    val effectiveContainerColor = if (isHovered) lerpColor(colors.surfaceContainerLow, hoverColor, 0.45f) else colors.surfaceContainerLow

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(surfaceShape)
            .hoverable(interactionSource),
        shape = surfaceShape,
        color = effectiveContainerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MostListenedRankPill(rank = rank)

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    .onClick(
                        matcher = PointerMatcher.mouse(PointerButton.Secondary),
                        onClick = { isMenuExpanded = true }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(ShapeCache.ExpressiveAvatar)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    val imageUri = artist.effectiveImageUrl
                    if (!imageUri.isNullOrBlank()) {
                        AsyncArtworkImage(
                            artworkUri = imageUri,
                            shape = ShapeCache.ExpressiveAvatar,
                            placeholderIcon = Res.drawable.ic_artist,
                            placeholderIconSize = 22.dp,
                            containerColor = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer,
                            contentDescription = stringResource(Res.string.artist_portrait_cd, artist.name),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            painter = painterResource(Res.drawable.ic_artist),
                            contentDescription = artist.name,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val subtitle = if (artist.songCount == 1) {
                        stringResource(Res.string.common_song_count_one)
                    } else {
                        stringResource(Res.string.common_song_count_other, artist.songCount)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            Box {
                FilledIconButton(
                    onClick = { isMenuExpanded = !isMenuExpanded },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = colors.surfaceContainerHighest.copy(alpha = 0.6f),
                        contentColor = colors.onSurfaceVariant
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_more_vert),
                        contentDescription = stringResource(Res.string.artist_options_cd),
                        modifier = Modifier.size(20.dp)
                    )
                }

                ArtistOptionsDropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = { isMenuExpanded = false },
                    artist = artist,
                    onPlay = onPlay ?: {},
                    onPlayNext = onPlayNext ?: {},
                    onAddToQueue = onAddToQueue ?: {},
                    onAddToPlaylist = onAddToPlaylist,
                    isPinned = isPinned,
                    onTogglePin = onTogglePin
                )
            }
        }
    }
}

