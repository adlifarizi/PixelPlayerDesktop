// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.library

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import com.kayoi.pixelplayerdesktop.data.model.Album
import com.kayoi.pixelplayerdesktop.data.model.Artist
import com.kayoi.pixelplayerdesktop.data.model.QuickAccessType
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.SortOption
import com.kayoi.pixelplayerdesktop.data.model.StorageFilter
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveScrollBar
import com.kayoi.pixelplayerdesktop.presentation.components.albumFastScrollLabel
import com.kayoi.pixelplayerdesktop.presentation.components.library.AlbumGridItem
import com.kayoi.pixelplayerdesktop.presentation.components.library.AlbumListItem
import com.kayoi.pixelplayerdesktop.presentation.components.library.LibraryActionRow
import com.kayoi.pixelplayerdesktop.presentation.components.library.LibraryEmptyState
import com.kayoi.pixelplayerdesktop.presentation.components.library.LibraryTabKind
import com.kayoi.pixelplayerdesktop.presentation.screens.library.AlbumDetailScreen
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache

@Composable
fun AlbumsTab(
    albums: List<Album>,
    songs: List<Song>,
    isDarkTheme: Boolean,
    searchQuery: String,
    selectedAlbum: Album? = null,
    onSelectAlbum: (Album?) -> Unit = {},
    viewModel: PlayerViewModel,
    filteredAlbums: List<Album> = albums,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onAddSongsToPlaylist: ((List<Song>) -> Unit)? = null,
    onNavigateToArtist: ((Artist) -> Unit)? = null,
    onDelete: ((Song) -> Unit)? = null,
    onEditMetadata: ((Song) -> Unit)? = null,
    onBatchEditMetadata: ((List<Song>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (selectedAlbum != null) {
        AlbumDetailScreen(
            album = selectedAlbum,
            songs = songs,
            viewModel = viewModel,
            onBack = { onSelectAlbum(null) },
            onAddToPlaylist = onAddToPlaylist,
            onDelete = onDelete,
            onEditMetadata = onEditMetadata,
            onBatchEditMetadata = onBatchEditMetadata,
            modifier = modifier
        )
    } else {
        val colors = MaterialTheme.colorScheme
        val allArtists by viewModel.artists.collectAsState()
        val currentAlbumSortOption by viewModel.libraryStateHolder.albumSortOption.collectAsState()
        val isAlbumsListView by viewModel.isAlbumsListView.collectAsState()
        val isDynamicColorEnabled by viewModel.isDynamicColorEnabled.collectAsState()
        val storageFilter by viewModel.storageFilter.collectAsState()
        val quickAccessItems by viewModel.quickAccessItems.collectAsState()
        val pinnedAlbumIds = remember(quickAccessItems) {
            quickAccessItems.filter { it.type == QuickAccessType.ALBUM }.mapNotNull { it.targetKey.toLongOrNull() }.toSet()
        }
        val albumsGridState = rememberLibraryTabGridScrollState(
            key = "albums:grid:$searchQuery"
        )
        val albumsListState = rememberLibraryTabListScrollState(
            key = "albums:list:$searchQuery"
        )
        val artistsByName = remember(allArtists) {
            buildMap<String, Artist> {
                allArtists.forEach { artist ->
                    putIfAbsent(artist.name.lowercase(), artist)
                }
            }
        }
        val resolveAlbumSongs: (Album) -> List<Song> = remember(songs) {
            val cache = mutableMapOf<Album, List<Song>>()
            val resolve: (Album) -> List<Song> = { album ->
                cache.getOrPut(album) {
                    songs.filter {
                        (it.albumId != 0L && it.albumId == album.id) ||
                        (it.album.equals(album.title, ignoreCase = true) && (album.artist.isBlank() || it.artist.equals(album.artist, ignoreCase = true)))
                    }.sortedWith(
                        compareBy<Song> { it.discNumber ?: 1 }
                            .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                            .thenBy { it.title.lowercase() }
                    )
                }
            }
            resolve
        }
        var lastHandledAlbumSortKey by remember { mutableStateOf(currentAlbumSortOption.storageKey) }
        var pendingAlbumSortScrollReset by remember { mutableStateOf(false) }

        var lastHandledSearchQuery by remember { mutableStateOf(searchQuery) }
        LaunchedEffect(filteredAlbums) {
            if (searchQuery != lastHandledSearchQuery) {
                lastHandledSearchQuery = searchQuery
                if (isAlbumsListView) albumsListState.scrollToItem(0) else albumsGridState.scrollToItem(0)
            }
        }

        val albumFastScrollLabelProvider = remember(filteredAlbums, currentAlbumSortOption) {
            { index: Int ->
                albumFastScrollLabel(
                    album = filteredAlbums.getOrNull(index),
                    sortOption = currentAlbumSortOption
                )
            }
        }

        LaunchedEffect(currentAlbumSortOption) {
            val currentSortKey = currentAlbumSortOption.storageKey
            if (currentSortKey != lastHandledAlbumSortKey) {
                lastHandledAlbumSortKey = currentSortKey
                pendingAlbumSortScrollReset = true
                if (isAlbumsListView) albumsListState.scrollToItem(0) else albumsGridState.scrollToItem(0)
            }
        }

        LaunchedEffect(filteredAlbums, pendingAlbumSortScrollReset) {
            if (pendingAlbumSortScrollReset) {
                if (isAlbumsListView) albumsListState.scrollToItem(0) else albumsGridState.scrollToItem(0)
                pendingAlbumSortScrollReset = false
            }
        }

        Column(modifier = modifier.fillMaxSize()) {
            LibraryActionRow(
                itemCount = filteredAlbums.size,
                itemCountText = pluralStringResource(Res.plurals.library_albums_count, filteredAlbums.size, filteredAlbums.size),
                currentSortOption = currentAlbumSortOption,
                availableSortOptions = SortOption.ALBUMS,
                showViewModeToggle = true,
                isListView = isAlbumsListView,
                onToggleViewMode = { viewModel.setAlbumsListView(!isAlbumsListView) },
                showStorageFilterButton = true,
                currentStorageFilter = storageFilter,
                onStorageFilterClick = { viewModel.toggleStorageFilter() },
                onSortOptionSelect = { option -> viewModel.setAlbumSortOption(option) },
                onShuffleClick = {
                    viewModel.shuffleRandomAlbum(filteredAlbums)
                }
            )

        if (filteredAlbums.isEmpty()) {
            LibraryEmptyState(
                tabKind = LibraryTabKind.ALBUMS,
                searchQuery = searchQuery,
                storageFilter = storageFilter
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val gridAvailableWidth = maxWidth - 24.dp - 28.dp
                val gridColumnCount = remember(gridAvailableWidth) {
                    val minSize = 150.dp
                    val spacing = 6.dp
                    ((gridAvailableWidth + spacing) / (minSize + spacing)).toInt().coerceAtLeast(1)
                }

                if (isAlbumsListView) {
                    LazyColumn(
                        state = albumsListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 28.dp, top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = filteredAlbums,
                            key = { _, it -> it.title + it.artist },
                            contentType = { _, _ -> "album_list_item" }
                        ) { index, album ->
                            val artist = artistsByName[album.artist.lowercase()]
                            val isPinned = album.id in pinnedAlbumIds
                            val onTogglePin = remember(isPinned, album) {
                                { viewModel.togglePin("album_${album.id}", album.title, QuickAccessType.ALBUM, album.id.toString(), isPinned) }
                            }
                            AlbumListItem(
                                album = album,
                                isDarkTheme = isDarkTheme,
                                isDynamicColorEnabled = isDynamicColorEnabled,
                                customShape = ShapeCache.ConnectedGroup.getShape(index, filteredAlbums.size),
                                onClick = { onSelectAlbum(album) },
                                onPlay = { viewModel.playSongs(resolveAlbumSongs(album), 0) },
                                onPlayNext = { viewModel.playSongsNext(resolveAlbumSongs(album)) },
                                onAddToQueue = { viewModel.addSongsToQueue(resolveAlbumSongs(album)) },
                                onAddToPlaylist = {
                                    if (onAddSongsToPlaylist != null || onAddToPlaylist != null) {
                                        val albumSongs = resolveAlbumSongs(album)
                                        if (onAddSongsToPlaylist != null) {
                                            onAddSongsToPlaylist(albumSongs)
                                        } else if (onAddToPlaylist != null && albumSongs.isNotEmpty()) {
                                            onAddToPlaylist(albumSongs.first())
                                        }
                                    }
                                },
                                onNavigateToArtist = if (artist != null && onNavigateToArtist != null) {
                                    { onNavigateToArtist(artist) }
                                } else null,
                                isPinned = isPinned,
                                onTogglePin = onTogglePin
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        state = albumsGridState,
                        columns = GridCells.Adaptive(minSize = 150.dp),
                        contentPadding = PaddingValues(start = 24.dp, end = 28.dp, top = 4.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        gridItemsIndexed(
                            items = filteredAlbums,
                            key = { _, it -> it.title + it.artist },
                            contentType = { _, _ -> "album_grid_item" }
                        ) { index, album ->
                            val artist = artistsByName[album.artist.lowercase()]
                            val isPinned = album.id in pinnedAlbumIds
                            val onTogglePin = remember(isPinned, album) {
                                { viewModel.togglePin("album_${album.id}", album.title, QuickAccessType.ALBUM, album.id.toString(), isPinned) }
                            }
                            AlbumGridItem(
                                album = album,
                                isDarkTheme = isDarkTheme,
                                isDynamicColorEnabled = isDynamicColorEnabled,
                                customShape = ShapeCache.ConnectedGrid.getShape(index, filteredAlbums.size, gridColumnCount),
                                onClick = { onSelectAlbum(album) },
                                onPlay = { viewModel.playSongs(resolveAlbumSongs(album), 0) },
                                onPlayNext = { viewModel.playSongsNext(resolveAlbumSongs(album)) },
                                onAddToQueue = { viewModel.addSongsToQueue(resolveAlbumSongs(album)) },
                                onAddToPlaylist = {
                                    if (onAddSongsToPlaylist != null || onAddToPlaylist != null) {
                                        val albumSongs = resolveAlbumSongs(album)
                                        if (onAddSongsToPlaylist != null) {
                                            onAddSongsToPlaylist(albumSongs)
                                        } else if (onAddToPlaylist != null && albumSongs.isNotEmpty()) {
                                            onAddToPlaylist(albumSongs.first())
                                        }
                                    }
                                },
                                onNavigateToArtist = if (artist != null && onNavigateToArtist != null) {
                                    { onNavigateToArtist(artist) }
                                } else null,
                                isPinned = isPinned,
                                onTogglePin = onTogglePin
                            )
                        }
                    }
                }

                ExpressiveScrollBar(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp, top = 4.dp, bottom = 16.dp),
                    listState = if (isAlbumsListView) albumsListState else null,
                    gridState = if (!isAlbumsListView) albumsGridState else null,
                    dragLabelProvider = albumFastScrollLabelProvider
                )
            }
        }
    }
    }
}
