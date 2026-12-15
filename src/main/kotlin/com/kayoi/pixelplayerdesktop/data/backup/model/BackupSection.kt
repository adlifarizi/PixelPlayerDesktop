// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.backup.model

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.StringResource

enum class BackupSection(
    val key: String,
    val labelRes: StringResource,
    val descriptionRes: StringResource,
    val sinceVersion: Int = 1,
    val label: String = key,
    val description: String = ""
) {
    PLAYLISTS(
        key = "playlists",
        labelRes = Res.string.backup_section_playlists_label,
        descriptionRes = Res.string.backup_section_playlists_desc
    ),
    GLOBAL_SETTINGS(
        key = "global_settings",
        labelRes = Res.string.backup_section_global_settings_label,
        descriptionRes = Res.string.backup_section_global_settings_desc
    ),
    FAVORITES(
        key = "favorites",
        labelRes = Res.string.backup_section_favorites_label,
        descriptionRes = Res.string.backup_section_favorites_desc
    ),
    LYRICS(
        key = "lyrics",
        labelRes = Res.string.backup_section_lyrics_label,
        descriptionRes = Res.string.backup_section_lyrics_desc
    ),
    SEARCH_HISTORY(
        key = "search_history",
        labelRes = Res.string.backup_section_search_history_label,
        descriptionRes = Res.string.backup_section_search_history_desc
    ),
    TRANSITIONS(
        key = "transitions",
        labelRes = Res.string.backup_section_transitions_label,
        descriptionRes = Res.string.backup_section_transitions_desc
    ),
    ENGAGEMENT_STATS(
        key = "engagement_stats",
        labelRes = Res.string.backup_section_engagement_stats_label,
        descriptionRes = Res.string.backup_section_engagement_stats_desc
    ),
    PLAYBACK_HISTORY(
        key = "playback_history",
        labelRes = Res.string.backup_section_playback_history_label,
        descriptionRes = Res.string.backup_section_playback_history_desc
    ),
    QUICK_FILL(
        key = "quick_fill",
        labelRes = Res.string.backup_section_quick_fill_label,
        descriptionRes = Res.string.backup_section_quick_fill_desc,
        sinceVersion = 3
    ),
    ARTIST_IMAGES(
        key = "artist_images",
        labelRes = Res.string.backup_section_artist_images_label,
        descriptionRes = Res.string.backup_section_artist_images_desc,
        sinceVersion = 3
    ),
    EQUALIZER(
        key = "equalizer",
        labelRes = Res.string.backup_section_equalizer_label,
        descriptionRes = Res.string.backup_section_equalizer_desc,
        sinceVersion = 3
    ),
    AUDIO_BOOKMARKS(
        key = "audio_bookmarks",
        labelRes = Res.string.backup_section_audio_bookmarks_label,
        descriptionRes = Res.string.backup_section_audio_bookmarks_desc,
        sinceVersion = 4
    );

    companion object {
        val defaultSelection: Set<BackupSection> = setOf(
            PLAYLISTS,
            GLOBAL_SETTINGS,
            FAVORITES,
            LYRICS,
            ENGAGEMENT_STATS,
            PLAYBACK_HISTORY,
            ARTIST_IMAGES,
            EQUALIZER
        )

        fun fromKey(key: String): BackupSection? = entries.find { it.key == key }
    }
}
