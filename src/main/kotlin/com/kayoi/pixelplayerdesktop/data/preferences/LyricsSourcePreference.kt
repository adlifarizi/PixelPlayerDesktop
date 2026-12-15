// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.preferences

import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.settings_lyrics_source_api_first
import com.kayoi.pixelplayerdesktop.generated.resources.settings_lyrics_source_embedded_first
import com.kayoi.pixelplayerdesktop.generated.resources.settings_lyrics_source_local_first
import org.jetbrains.compose.resources.StringResource

enum class LyricsSourcePreference(val storageKey: String, val labelRes: StringResource) {
    EMBEDDED_FIRST("embedded_first", Res.string.settings_lyrics_source_embedded_first),
    API_FIRST("api_first", Res.string.settings_lyrics_source_api_first),
    LOCAL_FIRST("local_first", Res.string.settings_lyrics_source_local_first);

    companion object {
        fun fromStorageKey(key: String?): LyricsSourcePreference {
            return entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: EMBEDDED_FIRST
        }
    }
}
