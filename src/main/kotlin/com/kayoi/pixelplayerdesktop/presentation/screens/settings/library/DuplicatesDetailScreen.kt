// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.library

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.utils.audio.AudioMetaUtils
import com.kayoi.pixelplayerdesktop.utils.audio.DuplicateFinder

@Composable
fun DuplicatesDetailScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4 }
    }

    val songs by viewModel.songs.collectAsState()
    val duplicateGroups = remember(songs) {
        DuplicateFinder.findDuplicates(songs)
    }
    val totalDuplicateTracks = remember(duplicateGroups) {
        duplicateGroups.sumOf { it.songs.size }
    }

    val subtitle = if (duplicateGroups.isEmpty()) {
        stringResource(Res.string.settings_duplicates_none)
    } else {
        pluralStringResource(Res.plurals.settings_duplicates_summary, duplicateGroups.size, duplicateGroups.size, totalDuplicateTracks)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPadding = if (maxWidth < 540.dp) 16.dp else 28.dp

        Column(modifier = Modifier.fillMaxSize()) {
            SettingsHeader(
                title = stringResource(Res.string.settings_duplicates_title),
                subtitle = subtitle,
                horizontalPadding = horizontalPadding
            )

            if (duplicateGroups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.secondaryContainer,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_outlined_check_circle),
                                    contentDescription = null,
                                    tint = colors.onSecondaryContainer,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(Res.string.settings_duplicates_none),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(Res.string.settings_duplicates_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(duplicateGroups, key = { it.title + "|" + it.artist + "|" + it.songs.first().id }) { group ->
                        DuplicateGroupCard(
                            group = group,
                            onPlaySong = { song -> viewModel.playSong(song) },
                            onDeleteSong = { song -> viewModel.deleteSong(song) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateFinder.DuplicateGroup,
    onPlaySong: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = group.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.primaryContainer
                ) {
                    Text(
                        text = pluralStringResource(Res.plurals.settings_duplicates_copies, group.songs.size, group.songs.size),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                group.songs.forEachIndexed { index, song ->
                    DuplicateSongRow(
                        song = song,
                        onPlay = { onPlaySong(song) },
                        onDelete = { onDeleteSong(song) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DuplicateSongRow(
    song: Song,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPlay)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncArtworkImage(
                artworkUri = song.albumArtUriString,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = song.album.ifBlank { stringResource(Res.string.common_unknown_album) },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val durationSec = song.duration / 1000
                val durationText = "${durationSec / 60}:${(durationSec % 60).toString().padStart(2, '0')}"
                val bitrateText = AudioMetaUtils.formatBitrate(song.bitrate)?.let { " • $it" }.orEmpty()
                val extText = song.path.substringAfterLast(".", "").uppercase().ifBlank {
                    song.mimeType?.substringAfterLast("/")?.uppercase() ?: "AUDIO"
                }

                Text(
                    text = "$extText • $durationText$bitrateText",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = song.path,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp
                )
            }

            IconButton(
                onClick = onPlay,
                colors = IconButtonDefaults.iconButtonColors(contentColor = colors.primary),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(painterResource(Res.drawable.ic_outlined_play_arrow), contentDescription = stringResource(Res.string.settings_duplicates_play_cd), modifier = Modifier.size(20.dp))
            }

            IconButton(
                onClick = onDelete,
                colors = IconButtonDefaults.iconButtonColors(contentColor = colors.error),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(painterResource(Res.drawable.ic_outlined_delete), contentDescription = stringResource(Res.string.settings_duplicates_delete_cd), modifier = Modifier.size(20.dp))
            }
        }
    }
}
