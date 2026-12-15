// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.library

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.data.model.StorageFilter

enum class LibraryTabKind {
    SONGS,
    LIKED,
    ALBUMS,
    ARTISTS
}

@Composable
fun LibraryEmptyState(
    tabKind: LibraryTabKind,
    searchQuery: String,
    storageFilter: StorageFilter,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    val icon: DrawableResource
    val title: String
    val subtitle: String

    if (searchQuery.isNotBlank()) {
        icon = Res.drawable.ic_rounded_search_off
        title = when (tabKind) {
            LibraryTabKind.SONGS -> stringResource(Res.string.library_empty_songs_search, searchQuery)
            LibraryTabKind.LIKED -> stringResource(Res.string.library_empty_liked_search, searchQuery)
            LibraryTabKind.ALBUMS -> stringResource(Res.string.library_empty_albums_search, searchQuery)
            LibraryTabKind.ARTISTS -> stringResource(Res.string.library_empty_artists_search, searchQuery)
        }
        subtitle = stringResource(Res.string.library_empty_search_subtitle)
    } else {
        when (storageFilter) {
            StorageFilter.ALL -> {
                when (tabKind) {
                    LibraryTabKind.SONGS -> {
                        icon = Res.drawable.ic_rounded_music_note
                        title = stringResource(Res.string.library_empty_songs_title)
                        subtitle = stringResource(Res.string.library_empty_add_dirs_subtitle)
                    }
                    LibraryTabKind.LIKED -> {
                        icon = Res.drawable.ic_rounded_favorite_border
                        title = stringResource(Res.string.library_empty_liked_title)
                        subtitle = stringResource(Res.string.library_empty_liked_subtitle)
                    }
                    LibraryTabKind.ALBUMS -> {
                        icon = Res.drawable.ic_rounded_album
                        title = stringResource(Res.string.library_empty_albums_title)
                        subtitle = stringResource(Res.string.library_empty_add_dirs_subtitle)
                    }
                    LibraryTabKind.ARTISTS -> {
                        icon = Res.drawable.ic_artist
                        title = stringResource(Res.string.library_empty_artists_title)
                        subtitle = stringResource(Res.string.library_empty_add_dirs_subtitle)
                    }
                }
            }
            StorageFilter.ONLINE -> {
                icon = Res.drawable.ic_rounded_cloud_off
                when (tabKind) {
                    LibraryTabKind.SONGS -> {
                        title = stringResource(Res.string.library_empty_cloud_songs_title)
                        subtitle = stringResource(Res.string.library_empty_cloud_connect_subtitle)
                    }
                    LibraryTabKind.LIKED -> {
                        title = stringResource(Res.string.library_empty_cloud_liked_title)
                        subtitle = stringResource(Res.string.library_empty_cloud_liked_subtitle)
                    }
                    LibraryTabKind.ALBUMS -> {
                        title = stringResource(Res.string.library_empty_cloud_albums_title)
                        subtitle = stringResource(Res.string.library_empty_cloud_connect_subtitle)
                    }
                    LibraryTabKind.ARTISTS -> {
                        title = stringResource(Res.string.library_empty_cloud_artists_title)
                        subtitle = stringResource(Res.string.library_empty_cloud_connect_subtitle)
                    }
                }
            }
            StorageFilter.OFFLINE -> {
                when (tabKind) {
                    LibraryTabKind.SONGS -> {
                        icon = Res.drawable.ic_rounded_computer
                        title = stringResource(Res.string.library_empty_local_songs_title)
                        subtitle = stringResource(Res.string.library_empty_local_add_dirs_subtitle)
                    }
                    LibraryTabKind.LIKED -> {
                        icon = Res.drawable.ic_rounded_favorite_border
                        title = stringResource(Res.string.library_empty_local_liked_title)
                        subtitle = stringResource(Res.string.library_empty_local_liked_subtitle)
                    }
                    LibraryTabKind.ALBUMS -> {
                        icon = Res.drawable.ic_rounded_computer
                        title = stringResource(Res.string.library_empty_local_albums_title)
                        subtitle = stringResource(Res.string.library_empty_local_add_dirs_subtitle)
                    }
                    LibraryTabKind.ARTISTS -> {
                        icon = Res.drawable.ic_rounded_computer
                        title = stringResource(Res.string.library_empty_local_artists_title)
                        subtitle = stringResource(Res.string.library_empty_local_add_dirs_subtitle)
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(54.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
        }
    }
}
