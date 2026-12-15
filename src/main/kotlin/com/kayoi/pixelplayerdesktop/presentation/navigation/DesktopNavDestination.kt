// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.navigation

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

enum class NavSection(val label: StringResource) {
    MENU(Res.string.nav_section_menu),
    LIBRARY(Res.string.nav_section_library),
    SYSTEM(Res.string.nav_section_system)
}

enum class DesktopNavDestination(
    val title: StringResource,
    val icon: DrawableResource,
    val section: NavSection
) {
    HOME(Res.string.nav_home, Res.drawable.ic_rounded_home, NavSection.MENU),

    SONGS(Res.string.nav_songs, Res.drawable.ic_rounded_music_note, NavSection.LIBRARY),
    ALBUMS(Res.string.nav_albums, Res.drawable.ic_rounded_album, NavSection.LIBRARY),
    ARTISTS(Res.string.nav_artists, Res.drawable.ic_artist, NavSection.LIBRARY),
    PLAYLISTS(Res.string.nav_playlists, Res.drawable.ic_automirrored_rounded_playlist_play, NavSection.LIBRARY),
    FOLDERS(Res.string.nav_folders, Res.drawable.ic_rounded_folder, NavSection.LIBRARY),
    LIKED(Res.string.nav_liked, Res.drawable.ic_rounded_favorite, NavSection.LIBRARY),

    SETTINGS(Res.string.nav_settings, Res.drawable.ic_rounded_settings, NavSection.SYSTEM)
}
