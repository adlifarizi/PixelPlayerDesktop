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

import com.kayoi.pixelplayerdesktop.data.model.Artist
import com.kayoi.pixelplayerdesktop.data.model.QuickAccessType
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.SortOption
import com.kayoi.pixelplayerdesktop.data.model.StorageFilter
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveScrollBar
import com.kayoi.pixelplayerdesktop.presentation.components.artistFastScrollLabel
import com.kayoi.pixelplayerdesktop.presentation.components.library.ArtistGridItem
import com.kayoi.pixelplayerdesktop.presentation.components.library.ArtistListItem
import com.kayoi.pixelplayerdesktop.presentation.components.library.LibraryActionRow
import com.kayoi.pixelplayerdesktop.presentation.components.library.LibraryEmptyState
import com.kayoi.pixelplayerdesktop.presentation.components.library.LibraryTabKind
import com.kayoi.pixelplayerdesktop.presentation.screens.library.ArtistDetailScreen
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.utils.audio.DEFAULT_ARTIST_DELIMITERS
import com.kayoi.pixelplayerdesktop.utils.audio.DEFAULT_WORD_DELIMITERS
import com.kayoi.pixelplayerdesktop.utils.audio.collectArtistNames

@Composable
fun ArtistsTab(
    artists: List<Artist>,
    songs: List<Song>,
    searchQuery: String,
    selectedArtist: Artist? = null,
    onSelectArtist: (Artist?) -> Unit = {},
    viewModel: PlayerViewModel,
    filteredArtists: List<Artist> = artists,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onAddSongsToPlaylist: ((List<Song>) -> Unit)? = null,
    onDelete: ((Song) -> Unit)? = null,
    onEditMetadata: ((Song) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (selectedArtist != null) {
        ArtistDetailScreen(
            artist = selectedArtist,
            songs = songs,
            viewModel = viewModel,
            onBack = { onSelectArtist(null) },
            onAddToPlaylist = onAddToPlaylist,
            onDelete = onDelete,
            onEditMetadata = onEditMetadata,
            modifier = modifier
        )
    } else {
        val colors = MaterialTheme.colorScheme
        val currentArtistSortOption by viewModel.libraryStateHolder.artistSortOption.collectAsState()
        val fetchDeezerImages by viewModel.fetchDeezerArtistImages.collectAsState()
        val isArtistsListView by viewModel.isArtistsListView.collectAsState()
        val storageFilter by viewModel.storageFilter.collectAsState()
        val quickAccessItems by viewModel.quickAccessItems.collectAsState()
        val pinnedArtistIds = remember(quickAccessItems) {
            quickAccessItems.filter { it.type == QuickAccessType.ARTIST }.mapNotNull { it.targetKey.toLongOrNull() }.toSet()
        }
        val artistsGridState = rememberLibraryTabGridScrollState(
            key = "artists:grid:$searchQuery"
        )
        val artistsListState = rememberLibraryTabListScrollState(
            key = "artists:list:$searchQuery"
        )
        var lastHandledArtistSortKey by remember { mutableStateOf(currentArtistSortOption.storageKey) }
        var pendingArtistSortScrollReset by remember { mutableStateOf(false) }

        var lastHandledSearchQuery by remember { mutableStateOf(searchQuery) }
        LaunchedEffect(filteredArtists) {
            if (searchQuery != lastHandledSearchQuery) {
                lastHandledSearchQuery = searchQuery
                if (isArtistsListView) artistsListState.scrollToItem(0) else artistsGridState.scrollToItem(0)
            }
        }

        val artistFastScrollLabelProvider = remember(filteredArtists, currentArtistSortOption) {
            { index: Int ->
                artistFastScrollLabel(
                    artist = filteredArtists.getOrNull(index),
                    sortOption = currentArtistSortOption
                )
            }
        }

        LaunchedEffect(currentArtistSortOption) {
            val currentSortKey = currentArtistSortOption.storageKey
            if (currentSortKey != lastHandledArtistSortKey) {
                lastHandledArtistSortKey = currentSortKey
                pendingArtistSortScrollReset = true
                if (isArtistsListView) artistsListState.scrollToItem(0) else artistsGridState.scrollToItem(0)
            }
        }

        LaunchedEffect(filteredArtists, pendingArtistSortScrollReset) {
            if (pendingArtistSortScrollReset) {
                if (isArtistsListView) artistsListState.scrollToItem(0) else artistsGridState.scrollToItem(0)
                pendingArtistSortScrollReset = false
            }
        }

        Column(modifier = modifier.fillMaxSize()) {
            LibraryActionRow(
                itemCount = filteredArtists.size,
                itemCountText = pluralStringResource(Res.plurals.library_artists_count, filteredArtists.size, filteredArtists.size),
                currentSortOption = currentArtistSortOption,
                availableSortOptions = SortOption.ARTISTS,
                showViewModeToggle = true,
                isListView = isArtistsListView,
                onToggleViewMode = { viewModel.setArtistsListView(!isArtistsListView) },
                showStorageFilterButton = true,
                currentStorageFilter = storageFilter,
                onStorageFilterClick = { viewModel.toggleStorageFilter() },
                onSortOptionSelect = { option -> viewModel.setArtistSortOption(option) },
                onShuffleClick = {
                    viewModel.shuffleRandomArtist(filteredArtists)
                }
            )

            if (filteredArtists.isEmpty()) {
                LibraryEmptyState(
                    tabKind = LibraryTabKind.ARTISTS,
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

                    val unknownAlbum = stringResource(Res.string.common_unknown_album)
                    val resolveArtistSongs: (Artist) -> List<Song> = remember(songs, unknownAlbum) {
                        val cache = mutableMapOf<Artist, List<Song>>()
                        val resolve: (Artist) -> List<Song> = { artist ->
                            cache.getOrPut(artist) {
                                val filtered = songs.filter { song ->
                                    (song.artistId != 0L && song.artistId == artist.id) ||
                                    song.artists.any { it.id == artist.id || it.name.equals(artist.name, ignoreCase = true) } ||
                                    song.artist.contains(artist.name, ignoreCase = true)
                                }
                                filtered.groupBy { it.album.ifBlank { unknownAlbum } }
                                    .map { (_, songsInAlbum) ->
                                        val maxYear = songsInAlbum.map { it.year }.filter { it > 0 }.maxOrNull()
                                        Pair(
                                            maxYear ?: 0,
                                            songsInAlbum.sortedWith(
                                                compareBy<Song> { it.discNumber ?: 1 }
                                                    .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                                                    .thenBy { it.title.lowercase() }
                                            )
                                        )
                                    }
                                    .sortedWith(
                                        compareByDescending<Pair<Int, List<Song>>> { it.first }
                                            .thenBy { it.second.firstOrNull()?.album?.lowercase().orEmpty() }
                                    )
                                    .flatMap { it.second }
                            }
                        }
                        resolve
                    }

                    if (isArtistsListView) {
                        LazyColumn(
                            state = artistsListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 24.dp, end = 28.dp, top = 4.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(
                                items = filteredArtists,
                                key = { _, it -> it.name },
                                contentType = { _, _ -> "artist_list_item" }
                            ) { index, artist ->
                                val isPinned = artist.id in pinnedArtistIds
                                val onTogglePin = remember(isPinned, artist) {
                                    { viewModel.togglePin("artist_${artist.id}", artist.name, QuickAccessType.ARTIST, artist.id.toString(), isPinned) }
                                }
                                ArtistListItem(
                                    artist = artist,
                                    fetchDeezerImages = fetchDeezerImages,
                                    customShape = ShapeCache.ConnectedGroup.getShape(index, filteredArtists.size),
                                    onClick = { onSelectArtist(artist) },
                                    onPlay = { viewModel.playSongs(resolveArtistSongs(artist), 0) },
                                    onPlayNext = { viewModel.playSongsNext(resolveArtistSongs(artist)) },
                                    onAddToQueue = { viewModel.addSongsToQueue(resolveArtistSongs(artist)) },
                                    onAddToPlaylist = {
                                        if (onAddSongsToPlaylist != null || onAddToPlaylist != null) {
                                            val artistSongs = resolveArtistSongs(artist)
                                            if (onAddSongsToPlaylist != null) {
                                                onAddSongsToPlaylist(artistSongs)
                                            } else if (onAddToPlaylist != null && artistSongs.isNotEmpty()) {
                                                onAddToPlaylist(artistSongs.first())
                                            }
                                        }
                                    },
                                    isPinned = isPinned,
                                    onTogglePin = onTogglePin
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            state = artistsGridState,
                            columns = GridCells.Adaptive(minSize = 150.dp),
                            contentPadding = PaddingValues(start = 24.dp, end = 28.dp, top = 4.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            gridItemsIndexed(
                                items = filteredArtists,
                                key = { _, it -> it.name },
                                contentType = { _, _ -> "artist_grid_item" }
                            ) { index, artist ->
                                val isPinned = artist.id in pinnedArtistIds
                                val onTogglePin = remember(isPinned, artist) {
                                    { viewModel.togglePin("artist_${artist.id}", artist.name, QuickAccessType.ARTIST, artist.id.toString(), isPinned) }
                                }
                                ArtistGridItem(
                                    artist = artist,
                                    fetchDeezerImages = fetchDeezerImages,
                                    customShape = ShapeCache.ConnectedGrid.getShape(index, filteredArtists.size, gridColumnCount),
                                    onClick = { onSelectArtist(artist) },
                                    onPlay = { viewModel.playSongs(resolveArtistSongs(artist), 0) },
                                    onPlayNext = { viewModel.playSongsNext(resolveArtistSongs(artist)) },
                                    onAddToQueue = { viewModel.addSongsToQueue(resolveArtistSongs(artist)) },
                                    onAddToPlaylist = {
                                        if (onAddSongsToPlaylist != null || onAddToPlaylist != null) {
                                            val artistSongs = resolveArtistSongs(artist)
                                            if (onAddSongsToPlaylist != null) {
                                                onAddSongsToPlaylist(artistSongs)
                                            } else if (onAddToPlaylist != null && artistSongs.isNotEmpty()) {
                                                onAddToPlaylist(artistSongs.first())
                                            }
                                        }
                                    },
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
                        listState = if (isArtistsListView) artistsListState else null,
                        gridState = if (!isArtistsListView) artistsGridState else null,
                        dragLabelProvider = artistFastScrollLabelProvider
                    )
                }
            }
        }
    }
}
