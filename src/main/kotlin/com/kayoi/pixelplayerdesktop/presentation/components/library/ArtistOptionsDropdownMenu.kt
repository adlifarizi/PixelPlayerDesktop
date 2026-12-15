// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource

import com.kayoi.pixelplayerdesktop.data.model.Artist
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_artist
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_playlist_add
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_queue_music
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_play_arrow
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_push_pin
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache

@Composable
fun ArtistOptionsDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    artist: Artist,
    onPlay: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    customItems: (@Composable ColumnScope.() -> Unit)? = null,
    menuWidth: Dp = 250.dp,
    offset: DpOffset = DpOffset(0.dp, 8.dp),
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    MaterialTheme(
        shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(20.dp))
    ) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            offset = offset,
            modifier = modifier
                .width(menuWidth)
                .background(colors.surfaceContainerHigh, RoundedCornerShape(20.dp))
                .border(1.dp, colors.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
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
                            placeholderIconSize = 20.dp,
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
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (artist.songCount > 0) {
                        "${artist.songCount} ${if (artist.songCount == 1) "song" else "songs"}"
                    } else {
                        "Artist"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                color = colors.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            if (onPlay != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.action_play), fontWeight = FontWeight.Medium) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_play_arrow),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    onClick = {
                        onDismissRequest()
                        onPlay()
                    }
                )
            }

            if (onPlayNext != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.action_play_next), fontWeight = FontWeight.Medium) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_automirrored_rounded_queue_music),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    onClick = {
                        onDismissRequest()
                        onPlayNext()
                    }
                )
            }

            if (onAddToQueue != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.action_add_to_queue), fontWeight = FontWeight.Medium) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_automirrored_rounded_queue_music),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    onClick = {
                        onDismissRequest()
                        onAddToQueue()
                    }
                )
            }

            if (onAddToPlaylist != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.action_add_to_playlist), fontWeight = FontWeight.Medium) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_automirrored_rounded_playlist_add),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    onClick = {
                        onDismissRequest()
                        onAddToPlaylist()
                    }
                )
            }

            if (onTogglePin != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isPinned) "Unpin from Quick Access" else "Pin to Quick Access",
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_push_pin),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    onClick = {
                        onDismissRequest()
                        onTogglePin()
                    }
                )
            }

            if (customItems != null) {
                customItems()
            }
        }
    }
}
