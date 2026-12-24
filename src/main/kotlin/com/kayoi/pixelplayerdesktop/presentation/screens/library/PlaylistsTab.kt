// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.library

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource

import com.kayoi.pixelplayerdesktop.data.model.Playlist
import com.kayoi.pixelplayerdesktop.data.model.QuickAccessType
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.SortOption
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.CreatePlaylistDialog
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveScrollBar
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.components.playlistFastScrollLabel
import com.kayoi.pixelplayerdesktop.presentation.components.library.LibraryActionRow
import com.kayoi.pixelplayerdesktop.presentation.components.library.PlaylistListItem
import com.kayoi.pixelplayerdesktop.presentation.screens.library.PlaylistDetailScreen
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.utils.system.DirectoryPicker

@Composable
fun PlaylistsTab(
    playlists: List<Playlist>,
    songs: List<Song>,
    searchQuery: String,
    selectedPlaylistId: String?,
    onSelectPlaylist: (String?) -> Unit,
    viewModel: PlayerViewModel,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onDelete: ((Song) -> Unit)? = null,
    onEditMetadata: ((Song) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (selectedPlaylistId != null) {
        PlaylistDetailScreen(
            playlistId = selectedPlaylistId,
            viewModel = viewModel,
            onBack = { onSelectPlaylist(null) },
            onAddToPlaylist = onAddToPlaylist,
            onDelete = onDelete,
            onEditMetadata = onEditMetadata
        )
    } else {
        val colors = MaterialTheme.colorScheme
        val currentPlaylistSortOption by viewModel.libraryStateHolder.playlistSortOption.collectAsState()
        val quickAccessItems by viewModel.quickAccessItems.collectAsState()
        val pinnedPlaylistIds = remember(quickAccessItems) {
            quickAccessItems.filter { it.type == QuickAccessType.PLAYLIST }.map { it.targetKey }.toSet()
        }
        var lastHandledPlaylistSortKey by remember { mutableStateOf(currentPlaylistSortOption.storageKey) }
        var pendingPlaylistSortScrollReset by remember { mutableStateOf(false) }

        var showCreatePlaylistDialog by remember { mutableStateOf(false) }
        var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
        var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }

        val filteredPlaylists = remember(playlists, searchQuery) {
            if (searchQuery.isBlank()) playlists
            else playlists.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }

        val songById = remember(songs) { songs.associateBy { it.id } }

        val playlistsListState = rememberLibraryTabListScrollState(
            key = "playlists:$searchQuery"
        )

        val playlistFastScrollLabelProvider = remember(filteredPlaylists, currentPlaylistSortOption) {
            { index: Int ->
                playlistFastScrollLabel(
                    playlist = filteredPlaylists.getOrNull(index),
                    sortOption = currentPlaylistSortOption
                )
            }
        }

        LaunchedEffect(currentPlaylistSortOption) {
            val currentSortKey = currentPlaylistSortOption.storageKey
            if (currentSortKey != lastHandledPlaylistSortKey) {
                lastHandledPlaylistSortKey = currentSortKey
                pendingPlaylistSortScrollReset = true
                playlistsListState.scrollToItem(0)
            }
        }

        LaunchedEffect(filteredPlaylists, pendingPlaylistSortScrollReset) {
            if (pendingPlaylistSortScrollReset) {
                playlistsListState.scrollToItem(0)
                pendingPlaylistSortScrollReset = false
            }
        }

        Column(modifier = modifier.fillMaxSize()) {
            LibraryActionRow(
                itemCount = filteredPlaylists.size,
                itemCountText = pluralStringResource(Res.plurals.library_playlists_count, filteredPlaylists.size, filteredPlaylists.size),
                currentSortOption = currentPlaylistSortOption,
                availableSortOptions = SortOption.PLAYLISTS,
                showCreateButton = true,
                createButtonLabel = stringResource(Res.string.action_new),
                onCreateClick = { showCreatePlaylistDialog = true },
                showImportButton = true,
                importButtonLabel = stringResource(Res.string.action_import),
                onImportClick = {
                    DirectoryPicker.chooseM3uFile { file ->
                        viewModel.importPlaylistFromM3u(file)
                    }
                },
                showShuffleButton = false,
                onSortOptionSelect = { option -> viewModel.setPlaylistSortOption(option) }
            )

            if (filteredPlaylists.isEmpty()) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val isSmall = maxWidth < 800.dp
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_automirrored_rounded_playlist_play),
                            contentDescription = null,
                            tint = colors.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(54.dp)
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                        stringResource(Res.string.library_playlists_empty_search, searchQuery)
                    } else {
                        stringResource(Res.string.library_playlists_empty)
                    },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant
                        )
                        if (searchQuery.isBlank()) {
                            val buttonModifier = if (isSmall) Modifier.width(220.dp) else Modifier
                            val buttons = @Composable {
                                Button(
                                    onClick = { showCreatePlaylistDialog = true },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = buttonModifier,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary
                                    )
                                ) {
                                    Icon(painterResource(Res.drawable.ic_rounded_add), contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(Res.string.playlist_create), fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        DirectoryPicker.chooseM3uFile { file ->
                                            viewModel.importPlaylistFromM3u(file)
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = buttonModifier,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.secondaryContainer,
                                        contentColor = colors.onSecondaryContainer
                                    )
                                ) {
                                    Icon(painterResource(Res.drawable.ic_rounded_upload_file), contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(Res.string.playlist_import_m3u), fontWeight = FontWeight.Bold)
                                }
                            }

                            if (isSmall) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    buttons()
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    buttons()
                                }
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = playlistsListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 28.dp, top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = filteredPlaylists,
                            key = { _, it -> it.id },
                            contentType = { _, _ -> "playlist_list_item" }
                        ) { index, pl ->
                            val previewSongs = remember(pl.songIds, songById) {
                                pl.songIds.asSequence()
                                    .mapNotNull { songById[it] }
                                    .take(4)
                                    .toList()
                            }
                            val isPinned = pl.id in pinnedPlaylistIds
                            val onTogglePin = remember(isPinned, pl) {
                                { viewModel.togglePin("playlist_${pl.id}", pl.name, QuickAccessType.PLAYLIST, pl.id, isPinned) }
                            }
                            PlaylistListItem(
                                playlist = pl,
                                playlistSongs = previewSongs,
                                customShape = ShapeCache.ConnectedGroup.getShape(index, filteredPlaylists.size),
                                onClick = { onSelectPlaylist(pl.id) },
                                onPlayClick = {
                                    val plSongs = pl.songIds.mapNotNull { songById[it] }
                                    if (plSongs.isNotEmpty()) {
                                        viewModel.playSongs(plSongs, 0)
                                    }
                                },
                                onRenameClick = { playlistToRename = pl },
                                onDeleteClick = { playlistToDelete = pl },
                                onExportClick = {
                                    DirectoryPicker.saveM3uFile(defaultFileName = "${pl.name}.m3u") { targetFile ->
                                        viewModel.exportPlaylistToM3u(pl.id, targetFile)
                                    }
                                },
                                isPinned = isPinned,
                                onTogglePin = onTogglePin
                            )
                        }
                    }

                    ExpressiveScrollBar(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp, top = 4.dp, bottom = 16.dp),
                        listState = playlistsListState,
                        dragLabelProvider = playlistFastScrollLabelProvider
                    )
                }
            }
        }

        if (showCreatePlaylistDialog) {
            CreatePlaylistDialog(
                title = stringResource(Res.string.playlist_new_title),
                showCoverCustomization = true,
                onDismiss = { showCreatePlaylistDialog = false },
                onConfirm = { name, coverImageUri, coverColorArgb, coverIconName, coverShapeType ->
                    viewModel.createPlaylist(
                        name = name,
                        coverImageUri = coverImageUri,
                        coverColorArgb = coverColorArgb,
                        coverIconName = coverIconName,
                        coverShapeType = coverShapeType
                    )
                    showCreatePlaylistDialog = false
                }
            )
        }

        playlistToRename?.let { pl ->
            CreatePlaylistDialog(
                title = stringResource(Res.string.playlist_edit_title),
                initialName = pl.name,
                confirmButtonText = stringResource(Res.string.action_save),
                showCoverCustomization = true,
                initialCoverImageUri = pl.coverImageUri,
                initialCoverColor = pl.coverColorArgb,
                initialCoverIconName = pl.coverIconName,
                initialCoverShapeType = pl.coverShapeType,
                onDismiss = { playlistToRename = null },
                onConfirm = { newName, coverUri, colorArgb, iconName, shapeType ->
                    viewModel.updatePlaylist(
                        pl.copy(
                            name = newName,
                            coverImageUri = coverUri,
                            coverColorArgb = colorArgb,
                            coverIconName = iconName,
                            coverShapeType = shapeType
                        )
                    )
                    playlistToRename = null
                }
            )
        }

        playlistToDelete?.let { pl ->
            TrackDialogInput()
            AlertDialog(
                onDismissRequest = { playlistToDelete = null },
                title = { Text(stringResource(Res.string.playlist_delete_title)) },
                text = { Text(stringResource(Res.string.playlist_delete_message, pl.name)) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deletePlaylist(pl.id)
                            playlistToDelete = null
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
                        onClick = { playlistToDelete = null },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(Res.string.action_cancel))
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        }
    }
}
