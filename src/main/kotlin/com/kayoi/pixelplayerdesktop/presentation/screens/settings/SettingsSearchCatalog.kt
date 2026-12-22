// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings

import androidx.compose.runtime.Composable
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

import com.kayoi.pixelplayerdesktop.generated.resources.ic_lyrics
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_queue_music
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_folder
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_person
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_sync
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_account_circle
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_auto_awesome
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_brush
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_dark_mode
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_delete
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_delete_forever
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_fullscreen
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_graphic_eq
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_info
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_layers
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_palette
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_settings
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_settings_backup_restore
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_speed
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_tab
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_tune
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_view_week
import org.jetbrains.compose.resources.DrawableResource
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.LibrarySubDetail

data class SettingSearchItem(
    val title: StringResource,
    val description: StringResource,
    val section: SettingsSection,
    val subDetail: LibrarySubDetail = LibrarySubDetail.NONE,
    val keywords: List<String> = emptyList(),
    val icon: DrawableResource? = null,
    val targetKey: String? = null
)

object SettingsSearchCatalog {
    val allSettings: List<SettingSearchItem> = listOf(
        // --- LIBRARY: Structure & Details ---
        SettingSearchItem(
            title = Res.string.settings_music_folders_title,
            description = Res.string.settings_search_desc_configure_scanned_audio_directories_and_,
            section = SettingsSection.LIBRARY,
            subDetail = LibrarySubDetail.FOLDERS,
            keywords = listOf("directory", "folder", "scan", "paths", "exclude", "storage"),
            icon = Res.drawable.ic_outlined_folder,
            targetKey = "lib_structure"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_artist_delimiters_formatting,
            description = Res.string.settings_search_desc_multi_artist_splitting_delimiters_and_fe,
            section = SettingsSection.LIBRARY,
            subDetail = LibrarySubDetail.ARTISTS,
            keywords = listOf("artist", "delimiters", "feat", "featuring", "split", "separator"),
            icon = Res.drawable.ic_outlined_person,
            targetKey = "lib_structure"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_duplicate_tracks,
            description = Res.string.settings_search_desc_scan_and_resolve_duplicate_song_files_ac,
            section = SettingsSection.LIBRARY,
            subDetail = LibrarySubDetail.DUPLICATES,
            keywords = listOf("duplicate", "clean", "clones", "same songs"),
            icon = Res.drawable.ic_rounded_delete_forever,
            targetKey = "lib_structure"
        ),
        SettingSearchItem(
            title = Res.string.settings_min_song_duration_title,
            description = Res.string.settings_search_desc_filter_out_audio_files_shorter_than_spec,
            section = SettingsSection.LIBRARY,
            keywords = listOf("duration", "short", "filter", "seconds", "ringtone"),
            icon = Res.drawable.ic_rounded_tune,
            targetKey = "lib_filtering"
        ),
        SettingSearchItem(
            title = Res.string.settings_min_tracks_album_title,
            description = Res.string.settings_search_desc_hide_incomplete_albums_or_singles_with_f,
            section = SettingsSection.LIBRARY,
            keywords = listOf("album", "tracks", "filter", "threshold", "singles"),
            icon = Res.drawable.ic_rounded_tune,
            targetKey = "lib_filtering"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_rescan_music_library,
            description = Res.string.settings_search_desc_scan_folders_to_detect_newly_added_moved,
            section = SettingsSection.LIBRARY,
            keywords = listOf("rescan", "refresh", "scan", "sync", "reload", "library"),
            icon = Res.drawable.ic_outlined_sync,
            targetKey = "lib_sync"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_clear_album_art_cache,
            description = Res.string.settings_search_desc_delete_cached_image_thumbnails_from_disk,
            section = SettingsSection.LIBRARY,
            keywords = listOf("cache", "clear", "artwork", "thumbnails", "storage", "disk"),
            icon = Res.drawable.ic_lyrics,
            targetKey = "lib_sync"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_deezer_artist_images,
            description = Res.string.settings_search_desc_fetch_high_resolution_online_artist_prof,
            section = SettingsSection.LIBRARY,
            keywords = listOf("deezer", "artist", "pictures", "photos", "avatar", "online"),
            icon = Res.drawable.ic_outlined_person,
            targetKey = "lib_online"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_online_lyrics_fetching,
            description = Res.string.settings_search_desc_download_synchronized_and_plain_lyrics_a,
            section = SettingsSection.LIBRARY,
            keywords = listOf("lyrics", "online", "download", "lrc", "synced", "internet"),
            icon = Res.drawable.ic_lyrics,
            targetKey = "lib_online"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_lyrics_source_preference,
            description = Res.string.settings_search_desc_choose_priority_between_embedded_audio_t,
            section = SettingsSection.LIBRARY,
            keywords = listOf("lyrics", "priority", "embedded", "source", "provider"),
            icon = Res.drawable.ic_lyrics,
            targetKey = "lib_lyrics"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_auto_scan_lyric_files,
            description = Res.string.settings_search_desc_automatically_associate_external_lrc_and,
            section = SettingsSection.LIBRARY,
            keywords = listOf("lrc", "ttml", "sidecar", "lyrics", "external", "files"),
            icon = Res.drawable.ic_lyrics,
            targetKey = "lib_lyrics"
        ),

        // --- APPEARANCE ---
        SettingSearchItem(
            title = Res.string.settings_language_title,
            description = Res.string.settings_search_desc_choose_app_language,
            section = SettingsSection.APPEARANCE,
            keywords = listOf("language", "locale", "english", "translation", "system"),
            icon = Res.drawable.ic_rounded_settings,
            targetKey = "app_theme"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_dark_mode,
            description = Res.string.settings_search_desc_toggle_dark_theme_or_light_theme_appeara,
            section = SettingsSection.APPEARANCE,
            keywords = listOf("dark", "light", "theme", "mode", "color", "night"),
            icon = Res.drawable.ic_rounded_dark_mode,
            targetKey = "app_theme"
        ),
        SettingSearchItem(
            title = Res.string.settings_display_scale_title,
            description = Res.string.settings_search_desc_adjust_application_zoom_and_ui_scaling_l,
            section = SettingsSection.APPEARANCE,
            keywords = listOf("scale", "zoom", "dpi", "size", "display", "resolution"),
            icon = Res.drawable.ic_rounded_fullscreen,
            targetKey = "app_scale"
        ),
        SettingSearchItem(
            title = Res.string.settings_player_layout_title,
            description = Res.string.player_layout_subtitle,
            section = SettingsSection.APPEARANCE,
            subDetail = LibrarySubDetail.PLAYER_STYLE,
            keywords = listOf("player", "layout", "style", "classic", "immersive", "now playing", "expanded", "backdrop"),
            icon = Res.drawable.ic_rounded_view_quilt,
            targetKey = "app_now_playing"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_dynamic_color,
            description = Res.string.settings_search_desc_extract_ui_accents_and_theme_colors_from,
            section = SettingsSection.APPEARANCE,
            keywords = listOf("dynamic", "color", "accent", "album art", "monet", "material"),
            icon = Res.drawable.ic_rounded_brush,
            targetKey = "app_now_playing"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_palette_style_color_accuracy,
            description = Res.string.settings_search_desc_fine_tune_dynamic_color_scheme_harmony_s,
            section = SettingsSection.APPEARANCE,
            subDetail = LibrarySubDetail.PALETTE_STYLE,
            keywords = listOf("palette", "tonal", "vibrant", "expressive", "accuracy", "sampling"),
            icon = Res.drawable.ic_rounded_palette,
            targetKey = "app_now_playing"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_player_file_info,
            description = Res.string.settings_search_desc_display_bitrate_format_sampling_rate_and,
            section = SettingsSection.APPEARANCE,
            keywords = listOf("codec", "bitrate", "flac", "mp3", "sample rate", "audio info", "details"),
            icon = Res.drawable.ic_rounded_info,
            targetKey = "app_now_playing"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_lyrics_text_alignment,
            description = Res.string.settings_search_desc_align_lyrics_text_to_left_center_or_righ,
            section = SettingsSection.APPEARANCE,
            keywords = listOf("alignment", "center", "left", "right", "lyrics text"),
            icon = Res.drawable.ic_lyrics,
            targetKey = "app_now_playing"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_compact_sidebar,
            description = Res.string.settings_search_desc_collapse_main_navigation_sidebar_into_ic,
            section = SettingsSection.APPEARANCE,
            keywords = listOf("sidebar", "compact", "navigation", "rail", "narrow", "bar"),
            icon = Res.drawable.ic_rounded_view_week,
            targetKey = "app_nav"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_default_startup_tab,
            description = Res.string.settings_search_desc_select_default_landing_page_when_applica,
            section = SettingsSection.APPEARANCE,
            keywords = listOf("default", "startup", "landing", "tab", "initial", "home"),
            icon = Res.drawable.ic_rounded_tab,
            targetKey = "app_nav"
        ),

        // --- PLAYBACK ---
        SettingSearchItem(
            title = Res.string.settings_search_replaygain_volume_normalization,
            description = Res.string.settings_search_desc_normalize_track_loudness_across_differen,
            section = SettingsSection.PLAYBACK,
            keywords = listOf("replaygain", "volume", "normalize", "loudness", "gain", "peak"),
            icon = Res.drawable.ic_rounded_tune,
            targetKey = "pb_replaygain"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_replaygain_mode,
            description = Res.string.settings_search_desc_choose_between_track_gain_individual_tra,
            section = SettingsSection.PLAYBACK,
            keywords = listOf("replaygain", "mode", "track", "album gain"),
            icon = Res.drawable.ic_rounded_tune,
            targetKey = "pb_replaygain"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_track_crossfade,
            description = Res.string.settings_search_desc_smoothly_blend_outgoing_and_incoming_son,
            section = SettingsSection.PLAYBACK,
            keywords = listOf("crossfade", "fade", "transition", "blend", "gapless", "overlap"),
            icon = Res.drawable.ic_rounded_music_note,
            targetKey = "pb_queue"
        ),
        SettingSearchItem(
            title = Res.string.settings_crossfade_duration_title,
            description = Res.string.settings_search_desc_set_the_crossfade_overlap_transition_tim,
            section = SettingsSection.PLAYBACK,
            keywords = listOf("crossfade", "duration", "seconds", "length", "fade time"),
            icon = Res.drawable.ic_rounded_tune,
            targetKey = "pb_queue"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_show_queue_history,
            description = Res.string.settings_search_desc_display_previously_played_tracks_at_the_,
            section = SettingsSection.PLAYBACK,
            keywords = listOf("history", "queue", "previous", "played", "tracks"),
            icon = Res.drawable.ic_automirrored_rounded_queue_music,
            targetKey = "pb_queue"
        ),
        SettingSearchItem(
            title = Res.string.settings_saved_speeds_title,
            description = Res.string.settings_search_desc_view_count_of_individual_songs_with_cust,
            section = SettingsSection.PLAYBACK,
            keywords = listOf("speed", "playback speed", "tempo", "rate", "fast", "slow", "saved speed"),
            icon = Res.drawable.ic_rounded_speed,
            targetKey = "pb_speed"
        ),
        SettingSearchItem(
            title = Res.string.settings_search_close_to_system_tray,
            description = Res.string.settings_search_desc_keep_music_playing_in_background_system_,
            section = SettingsSection.PLAYBACK,
            keywords = listOf("tray", "background", "close", "minimize", "system tray", "exit"),
            icon = Res.drawable.ic_rounded_layers,
            targetKey = "pb_background"
        ),

        // --- EQUALIZER ---
        SettingSearchItem(
            title = Res.string.player_equalizer,
            description = Res.string.settings_search_desc_10_band_audio_frequency_equalizer_with_c,
            section = SettingsSection.EQUALIZER,
            keywords = listOf("equalizer", "eq", "frequency", "bands", "audio", "sound", "bass", "treble"),
            icon = Res.drawable.ic_rounded_graphic_eq
        ),
        SettingSearchItem(
            title = Res.string.settings_search_equalizer_presets,
            description = Res.string.settings_search_desc_switch_between_audio_presets_flat_bass_b,
            section = SettingsSection.EQUALIZER,
            keywords = listOf("presets", "bass boost", "vocal", "rock", "profiles", "sound profiles"),
            icon = Res.drawable.ic_rounded_graphic_eq
        ),
        SettingSearchItem(
            title = Res.string.settings_search_equalizer_preamp,
            description = Res.string.settings_search_desc_adjust_global_preamp_compensation_gain_i,
            section = SettingsSection.EQUALIZER,
            keywords = listOf("preamp", "gain", "decibels", "db", "boost", "loudness"),
            icon = Res.drawable.ic_rounded_tune
        ),

        // --- ACCOUNTS & STREAMING ---
        SettingSearchItem(
            title = Res.string.settings_search_listenbrainz_scrobbler,
            description = Res.string.settings_search_desc_scrobble_listened_tracks_and_history_to_,
            section = SettingsSection.ACCOUNTS,
            keywords = listOf("listenbrainz", "scrobble", "lastfm", "token", "history", "stats"),
            icon = Res.drawable.ic_rounded_account_circle
        ),
        SettingSearchItem(
            title = Res.string.settings_search_navidrome_subsonic_server,
            description = Res.string.settings_search_desc_connect_to_self_hosted_navidrome_or_subs,
            section = SettingsSection.ACCOUNTS,
            keywords = listOf("navidrome", "subsonic", "stream", "server", "remote", "cloud"),
            icon = Res.drawable.ic_rounded_account_circle
        ),
        SettingSearchItem(
            title = Res.string.settings_search_jellyfin_media_server,
            description = Res.string.settings_search_desc_connect_to_self_hosted_jellyfin_server_t,
            section = SettingsSection.ACCOUNTS,
            keywords = listOf("jellyfin", "emby", "stream", "server", "remote", "cloud"),
            icon = Res.drawable.ic_rounded_account_circle
        ),
        SettingSearchItem(
            title = Res.string.settings_search_telegram_streaming,
            description = Res.string.settings_search_desc_connect_telegram_account_to_stream_audio,
            section = SettingsSection.ACCOUNTS,
            keywords = listOf("telegram", "stream", "cloud", "saved messages", "channel"),
            icon = Res.drawable.ic_rounded_account_circle
        ),
        SettingSearchItem(
            title = Res.string.telegram_sync_title,
            description = Res.string.settings_search_desc_sync_saved_messages_and_manage_telegram_,
            section = SettingsSection.ACCOUNTS,
            subDetail = LibrarySubDetail.TELEGRAM_SYNC,
            keywords = listOf("telegram", "sync", "channel", "saved messages"),
            icon = Res.drawable.ic_rounded_account_circle
        ),

        // --- ABOUT ---
        SettingSearchItem(
            title = Res.string.settings_search_about_pixelplayer,
            description = Res.string.settings_search_desc_application_version_developer_links_buil,
            section = SettingsSection.ABOUT,
            keywords = listOf("about", "version", "update", "github", "license", "credits"),
            icon = Res.drawable.ic_rounded_info
        ),

        // --- BACKUP & RESTORE ---
        SettingSearchItem(
            title = Res.string.settings_cat_backup_title,
            description = Res.string.settings_search_desc_export_and_restore_playlists_favorites_l,
            section = SettingsSection.BACKUP,
            keywords = listOf("backup", "restore", "export", "import", "pxpl", "data", "playlists", "favorites", "migration"),
            icon = Res.drawable.ic_rounded_settings_backup_restore
        )
    )

    fun search(query: String): List<SettingSearchItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val tokens = trimmed.lowercase().split("\\s+".toRegex()).filter { it.isNotBlank() }
        return allSettings.filter { item ->
            val corpus = "${item.title} ${item.description} ${item.section.title} ${item.keywords.joinToString(" ")}".lowercase()
            tokens.all { token -> corpus.contains(token) }
        }
    }
}
