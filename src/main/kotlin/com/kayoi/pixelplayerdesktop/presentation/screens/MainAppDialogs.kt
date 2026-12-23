// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.data.model.Album
import com.kayoi.pixelplayerdesktop.data.model.Artist
import com.kayoi.pixelplayerdesktop.data.model.MusicFolder
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.domain.model.CrashReport
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AddToPlaylistDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AppUpdateDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.CrashRecoveryDialog
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.AppSidebar
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.AppTopBar
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.BatchEditMetadataDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.DeleteSongConfirmationDialog
import com.kayoi.pixelplayerdesktop.presentation.components.DismissUndoBar
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.EditSongMetadataDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.KeyboardShortcutsDialog
import com.kayoi.pixelplayerdesktop.presentation.components.miniplayer.MiniPlayerBar
import com.kayoi.pixelplayerdesktop.presentation.components.QueueSidePanel
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.QuickAccessLimitDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.QuickAccessSettingsDialog
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopBackDispatcher
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopBackHandler
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopNavDestination
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopNavTarget
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopNavigator
import com.kayoi.pixelplayerdesktop.presentation.navigation.LocalBackDispatcher
import com.kayoi.pixelplayerdesktop.presentation.navigation.toDefaultTarget
import com.kayoi.pixelplayerdesktop.presentation.screens.home.DailyMixScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.home.HomeScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.home.MostListenedScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.home.RecentlyAddedScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.home.RecentlyPlayedScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.home.StatsScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.library.AlbumDetailScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.library.AlbumsTab
import com.kayoi.pixelplayerdesktop.presentation.screens.library.ArtistDetailScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.library.ArtistsTab
import com.kayoi.pixelplayerdesktop.presentation.screens.library.FolderDetailScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.library.FoldersTab
import com.kayoi.pixelplayerdesktop.presentation.screens.library.PlaylistDetailScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.library.PlaylistsTab
import com.kayoi.pixelplayerdesktop.presentation.screens.library.SongsTab
import com.kayoi.pixelplayerdesktop.presentation.screens.player.ExpandedPlayerScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.player.ExpandedTab
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.LibrarySubDetail
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.SettingsScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.SettingsSection
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.PixelPlayerTheme
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.DynamicColorProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MainAppDialogs(
    viewModel: PlayerViewModel,
    playlists: List<com.kayoi.pixelplayerdesktop.data.model.Playlist>,
    albums: List<com.kayoi.pixelplayerdesktop.data.model.Album>,
    artists: List<com.kayoi.pixelplayerdesktop.data.model.Artist>,
    quickAccessItems: List<com.kayoi.pixelplayerdesktop.data.model.QuickAccessItem>,
    songToAddToPlaylist: com.kayoi.pixelplayerdesktop.data.model.Song?,
    onClearSongToAddToPlaylist: () -> Unit,
    songsToAddToPlaylist: List<com.kayoi.pixelplayerdesktop.data.model.Song>?,
    onClearSongsToAddToPlaylist: () -> Unit,
    songToDelete: com.kayoi.pixelplayerdesktop.data.model.Song?,
    onClearSongToDelete: () -> Unit,
    songToEditMetadata: com.kayoi.pixelplayerdesktop.data.model.Song?,
    onClearSongToEditMetadata: () -> Unit,
    batchSongsToEdit: List<com.kayoi.pixelplayerdesktop.data.model.Song>?,
    onClearBatchSongsToEdit: () -> Unit,
    showShortcutsDialog: Boolean,
    showQuickAccessLimitDialog: Boolean,
    showUpdateDialog: Boolean,
    availableRelease: com.kayoi.pixelplayerdesktop.domain.model.AppReleaseInfo?,
    pendingCrash: CrashReport?,
    onDismissCrash: () -> Unit,
    showQuickAccessSettingsDialog: Boolean,
    onDismissQuickAccessSettings: () -> Unit,
    onOpenQuickAccessSettings: () -> Unit
) {
        if (pendingCrash != null) {
            CrashRecoveryDialog(
                crash = pendingCrash,
                onDismiss = { onDismissCrash() }
            )
        }
        if (songToAddToPlaylist != null) {
            AddToPlaylistDialog(
                song = songToAddToPlaylist!!,
                playlists = playlists,
                onDismiss = { onClearSongToAddToPlaylist() },
                onPlaylistSelected = { playlist ->
                    viewModel.addSongToPlaylist(playlist.id, songToAddToPlaylist!!.id)
                },
                onCreatePlaylist = { name ->
                    viewModel.createPlaylist(name, listOf(songToAddToPlaylist!!.id))
                }
            )
        }

        if (songsToAddToPlaylist != null) {
            AddToPlaylistDialog(
                songs = songsToAddToPlaylist!!,
                playlists = playlists,
                onDismiss = { onClearSongsToAddToPlaylist() },
                onPlaylistSelected = { playlist ->
                    viewModel.addSongsToPlaylist(playlist.id, songsToAddToPlaylist!!.map { it.id })
                },
                onCreatePlaylist = { name ->
                    viewModel.createPlaylist(name, songsToAddToPlaylist!!.map { it.id })
                }
            )
        }

        if (songToDelete != null) {
            DeleteSongConfirmationDialog(
                song = songToDelete!!,
                onDismiss = { onClearSongToDelete() },
                onConfirm = {
                    viewModel.deleteSong(songToDelete!!)
                }
            )
        }

        if (songToEditMetadata != null) {
            EditSongMetadataDialog(
                song = songToEditMetadata!!,
                viewModel = viewModel,
                onDismiss = { onClearSongToEditMetadata() }
            )
        }

        if (batchSongsToEdit != null) {
            BatchEditMetadataDialog(
                songs = batchSongsToEdit!!,
                viewModel = viewModel,
                onDismiss = { onClearBatchSongsToEdit() }
            )
        }

        if (showShortcutsDialog) {
            KeyboardShortcutsDialog(
                onDismiss = { viewModel.hideShortcutsDialog() }
            )
        }

        val updateHolder = viewModel.updateStateHolder
        if (showUpdateDialog && availableRelease != null) {
            updateHolder?.let { holder ->
                AppUpdateDialog(
                    release = availableRelease,
                    onDismiss = { skipThisVersion ->
                        holder.dismissUpdateDialog(skipThisVersion)
                    },
                    onOpenRelease = { url ->
                        holder.openReleasePage(url)
                    }
                )
            }
        }

        if (showQuickAccessLimitDialog) {
            QuickAccessLimitDialog(
                onDismiss = { viewModel.dismissQuickAccessLimitDialog() },
                onManageQuickAccess = {
                    viewModel.dismissQuickAccessLimitDialog()
                    onOpenQuickAccessSettings()
                }
            )
        }

        if (showQuickAccessSettingsDialog) {
            QuickAccessSettingsDialog(
                items = quickAccessItems,
                playlists = playlists,
                albums = albums,
                artists = artists,
                onDismiss = { onDismissQuickAccessSettings() },
                onSave = { updatedItems ->
                    viewModel.setQuickAccessItems(updatedItems)
                }
            )
        }
}
