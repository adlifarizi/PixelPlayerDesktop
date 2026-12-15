// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.library

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

import com.kayoi.pixelplayerdesktop.data.model.QuickAccessType
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_file_upload
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_add
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_delete
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_drag_indicator
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_edit
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_more_vert
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_play_arrow
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_push_pin
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_remove_circle_outline
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_shuffle
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AddSongsToPlaylistDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.CreatePlaylistDialog
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveScrollBar
import com.kayoi.pixelplayerdesktop.presentation.components.PlaylistCover
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.components.library.EnhancedSongListItem
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.utils.system.DirectoryPicker

private data class PlaylistSongUiItem(val stableKey: String, val song: Song)

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    viewModel: PlayerViewModel,
    onBack: (() -> Unit)? = null,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onDelete: ((Song) -> Unit)? = null,
    onEditMetadata: ((Song) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val playlists by viewModel.playlists.collectAsState()
    val allSongs by viewModel.songs.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val playerInfo by viewModel.playerInfo.collectAsState()

    val playlist = remember(playlists, playlistId) {
        playlists.find { it.id == playlistId }
    }

    val quickAccessItems by viewModel.quickAccessItems.collectAsState()
    val isPinned = remember(quickAccessItems, playlist?.id) {
        if (playlist == null) false
        else quickAccessItems.any { it.type == QuickAccessType.PLAYLIST && it.targetKey == playlist.id }
    }
    val onTogglePin = remember(isPinned, playlist) {
        if (playlist == null) null
        else {
            { viewModel.togglePin("playlist_${playlist.id}", playlist.name, QuickAccessType.PLAYLIST, playlist.id, isPinned) }
        }
    }

    if (playlist == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(Res.string.playlist_not_found),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(onClick = { onBack?.invoke() }) {
                    Text(stringResource(Res.string.playlist_back_to_playlists))
                }
            }
        }
        return
    }

    val songMap = remember(allSongs) {
        allSongs.associateBy { it.id }
    }

    var localSongs by remember(playlist.songIds, songMap) {
        var counter = 0
        mutableStateOf(
            playlist.songIds.mapNotNull { songMap[it] }.map { song ->
                PlaylistSongUiItem(stableKey = "pl_${counter++}_${song.id}", song = song)
            }
        )
    }

    val plainSongs = remember(localSongs) {
        localSongs.map { it.song }
    }

    val totalDurationMs = remember(plainSongs) {
        plainSongs.sumOf { it.duration }
    }

    var showAddSongsDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showEditCoverDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var isRemoveModeEnabled by remember { mutableStateOf(false) }
    var isReorderModeEnabled by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    var lastMovedFrom by remember { mutableStateOf<Int?>(null) }
    var lastMovedTo by remember { mutableStateOf<Int?>(null) }

    val reorderableState = rememberReorderableLazyListState(
        lazyListState = listState,
        onMove = { from, to ->
            localSongs = localSongs.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
            if (lastMovedFrom == null) {
                lastMovedFrom = from.index
            }
            lastMovedTo = to.index
        }
    )

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging && (lastMovedFrom != null || lastMovedTo != null)) {
            val newSongIds = localSongs.map { it.song.id }
            viewModel.reorderPlaylistSongs(playlist.id, newSongIds)
            lastMovedFrom = null
            lastMovedTo = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            val isWide = maxWidth >= 860.dp
            val isVeryCompact = maxWidth < 460.dp
            val isCompact = maxWidth < 680.dp
            val coverSize = if (isWide) 110.dp else if (isVeryCompact) 56.dp else if (isCompact) 72.dp else 90.dp
            val horizontalPad = if (isVeryCompact) 14.dp else 24.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = horizontalPad, end = horizontalPad, top = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlaylistCover(
                        playlist = playlist,
                        playlistSongs = plainSongs,
                        size = coverSize,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { showEditCoverDialog = true }
                    )

                    Spacer(modifier = Modifier.width(20.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.playlist_eyebrow),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            letterSpacing = 1.2.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            FilledTonalIconButton(
                                onClick = { showEditCoverDialog = true },
                                modifier = Modifier.size(32.dp),
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colors.surfaceContainerHighest,
                                    contentColor = colors.onSurfaceVariant
                                )
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_edit),
                                    contentDescription = stringResource(Res.string.playlist_edit_title),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        val countText = if (plainSongs.size == 1) stringResource(Res.string.common_song_count_one) else stringResource(Res.string.common_song_count_other, plainSongs.size)
                        val durationText = formatDurationHuman(totalDurationMs)
                        Text(
                            text = if (durationText.isNotBlank()) "$countText • $durationText" else countText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    PlaylistHeaderActions(
                        localSongs = plainSongs,
                        isRemoveModeEnabled = isRemoveModeEnabled,
                        onToggleRemoveMode = {
                            isRemoveModeEnabled = !isRemoveModeEnabled
                            if (isRemoveModeEnabled) isReorderModeEnabled = false
                        },
                        isReorderModeEnabled = isReorderModeEnabled,
                        onToggleReorderMode = {
                            isReorderModeEnabled = !isReorderModeEnabled
                            if (isReorderModeEnabled) isRemoveModeEnabled = false
                        },
                        onPlay = { viewModel.playSongs(plainSongs, 0) },
                        onShuffle = { viewModel.shuffleSongs(plainSongs) },
                        onAddSongs = { showAddSongsDialog = true },
                        onEditPlaylist = { showEditCoverDialog = true },
                        onRename = { showRenameDialog = true },
                        onExport = {
                            DirectoryPicker.saveM3uFile(defaultFileName = "${playlist.name}.m3u") { targetFile ->
                                viewModel.exportPlaylistToM3u(playlist.id, targetFile)
                            }
                        },
                        onDelete = { showDeleteConfirmDialog = true },
                        isWide = true,
                        isPinned = isPinned,
                        onTogglePin = onTogglePin
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = horizontalPad, end = horizontalPad, top = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlaylistCover(
                            playlist = playlist,
                            playlistSongs = plainSongs,
                            size = coverSize,
                            modifier = Modifier
                                .clip(RoundedCornerShape(if (isVeryCompact) 12.dp else 16.dp))
                                .clickable { showEditCoverDialog = true }
                        )

                        Spacer(modifier = Modifier.width(if (isVeryCompact) 12.dp else 16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(Res.string.playlist_eyebrow),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = playlist.name,
                                    style = if (isVeryCompact) MaterialTheme.typography.titleMedium else if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                FilledTonalIconButton(
                                    onClick = { showEditCoverDialog = true },
                                    modifier = Modifier.size(28.dp),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = colors.surfaceContainerHighest,
                                        contentColor = colors.onSurfaceVariant
                                    )
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_rounded_edit),
                                        contentDescription = stringResource(Res.string.playlist_edit_title),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            val countText = if (plainSongs.size == 1) stringResource(Res.string.common_song_count_one) else stringResource(Res.string.common_song_count_other, plainSongs.size)
                            val durationText = formatDurationHuman(totalDurationMs)
                            Text(
                                text = if (durationText.isNotBlank()) "$countText • $durationText" else countText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    PlaylistHeaderActions(
                        localSongs = plainSongs,
                        isRemoveModeEnabled = isRemoveModeEnabled,
                        onToggleRemoveMode = {
                            isRemoveModeEnabled = !isRemoveModeEnabled
                            if (isRemoveModeEnabled) isReorderModeEnabled = false
                        },
                        isReorderModeEnabled = isReorderModeEnabled,
                        onToggleReorderMode = {
                            isReorderModeEnabled = !isReorderModeEnabled
                            if (isReorderModeEnabled) isRemoveModeEnabled = false
                        },
                        onPlay = { viewModel.playSongs(plainSongs, 0) },
                        onShuffle = { viewModel.shuffleSongs(plainSongs) },
                        onAddSongs = { showAddSongsDialog = true },
                        onEditPlaylist = { showEditCoverDialog = true },
                        onRename = { showRenameDialog = true },
                        onExport = {
                            DirectoryPicker.saveM3uFile(defaultFileName = "${playlist.name}.m3u") { targetFile ->
                                viewModel.exportPlaylistToM3u(playlist.id, targetFile)
                            }
                        },
                        onDelete = { showDeleteConfirmDialog = true },
                        isWide = false,
                        isPinned = isPinned,
                        onTogglePin = onTogglePin
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (localSongs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_music_note),
                            contentDescription = null,
                            tint = colors.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = stringResource(Res.string.playlist_empty),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant
                        )
                        Button(
                            onClick = { showAddSongsDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            )
                        ) {
                            Icon(painterResource(Res.drawable.ic_rounded_add), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(Res.string.playlist_add_songs), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                val isReordering = reorderableState.isAnyItemDragging

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        count = localSongs.size,
                        key = { index -> localSongs[index].stableKey },
                        contentType = { "playlist_song_item" }
                    ) { index ->
                        val song = localSongs[index].song
                        val isSelected = currentSong?.id == song.id

                        ReorderableItem(
                            state = reorderableState,
                            key = localSongs[index].stableKey,
                            animateItemModifier = if (isReordering) {
                                Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            } else {
                                Modifier
                            }
                        ) { isDragging ->
                            val scale by animateFloatAsState(
                                targetValue = if (isDragging) 1.025f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "scaleAnimation"
                            )

                            EnhancedSongListItem(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    },
                                song = song,
                                customShape = ShapeCache.ConnectedGroup.getShape(index, localSongs.size),
                                isCurrentSong = isSelected,
                                isPlaying = playerInfo.isPlaying && isSelected,
                                isDragging = isDragging,
                                isDragHandleVisible = isReorderModeEnabled,
                                dragHandle = {
                                    Box(
                                        modifier = Modifier
                                            .draggableHandle()
                                            .size(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_rounded_drag_indicator),
                                            contentDescription = stringResource(Res.string.playlist_reorder_song_cd),
                                            tint = if (isSelected || isDragging) colors.onPrimaryContainer.copy(alpha = 0.85f) else colors.onSurfaceVariant.copy(alpha = 0.45f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                isRemoveButtonVisible = isRemoveModeEnabled,
                                onRemoveClick = {
                                    viewModel.removeSongFromPlaylist(playlist.id, song.id)
                                },
                                showMoreOptionsButton = !isRemoveModeEnabled && !isReorderModeEnabled,
                                onPlayNext = { viewModel.playSongNext(song) },
                                onAddToQueue = { viewModel.addSongToQueue(song) },
                                onAddToPlaylist = if (onAddToPlaylist != null) { { onAddToPlaylist(song) } } else null,
                                onToggleFavorite = { viewModel.toggleFavorite(song) },
                                onEditMetadata = if (onEditMetadata != null) { { onEditMetadata(song) } } else null,
                                onRemoveFromPlaylist = { viewModel.removeSongFromPlaylist(playlist.id, song.id) },
                                onDelete = if (onDelete != null) { { onDelete(song) } } else null,
                                onClick = {
                                    if (!isDragging) {
                                        viewModel.playSongs(plainSongs, index)
                                    }
                                }
                            )
                        }
                    }
                }

                ExpressiveScrollBar(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp, top = 4.dp, bottom = 20.dp),
                    listState = listState
                )
            }
        }
    }

    if (showAddSongsDialog) {
        AddSongsToPlaylistDialog(
            allSongs = allSongs,
            existingSongIds = playlist.songIds.toSet(),
            onDismiss = { showAddSongsDialog = false },
            onAddSongs = { newSongIds ->
                viewModel.addSongsToPlaylist(playlist.id, newSongIds)
                showAddSongsDialog = false
            }
        )
    }

    if (showEditCoverDialog) {
        CreatePlaylistDialog(
            title = stringResource(Res.string.playlist_edit_cover_title),
            initialName = playlist.name,
            confirmButtonText = stringResource(Res.string.action_save),
            showCoverCustomization = true,
            initialCoverImageUri = playlist.coverImageUri,
            initialCoverColor = playlist.coverColorArgb,
            initialCoverIconName = playlist.coverIconName,
            initialCoverShapeType = playlist.coverShapeType,
            onDismiss = { showEditCoverDialog = false },
            onConfirm = { name, coverImageUri, coverColorArgb, coverIconName, coverShapeType ->
                viewModel.updatePlaylist(
                    playlist.copy(
                        name = name,
                        coverImageUri = coverImageUri,
                        coverColorArgb = coverColorArgb,
                        coverIconName = coverIconName,
                        coverShapeType = coverShapeType
                    )
                )
                showEditCoverDialog = false
            }
        )
    }

    if (showRenameDialog) {
        CreatePlaylistDialog(
            title = stringResource(Res.string.playlist_rename_title),
            initialName = playlist.name,
            confirmButtonText = stringResource(Res.string.action_save),
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.renamePlaylist(playlist.id, newName)
                showRenameDialog = false
            }
        )
    }

    if (showDeleteConfirmDialog) {
        TrackDialogInput()
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(stringResource(Res.string.playlist_delete_title)) },
            text = { Text(stringResource(Res.string.playlist_delete_message, playlist.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePlaylist(playlist.id)
                        showDeleteConfirmDialog = false
                        onBack?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(Res.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

