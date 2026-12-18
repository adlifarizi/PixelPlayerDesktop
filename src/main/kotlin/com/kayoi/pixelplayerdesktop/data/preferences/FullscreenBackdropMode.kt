// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.preferences

/**
 * Visual treatment of the fullscreen stage background.
 *
 * - [SPLIT] (default): the song and lyrics float as separate rounded cards; the song card uses
 *   the album's accent container.
 * - [AMBIENT]: blurred album art fills the window, tinted by the dynamic palette.
 * - [PLAIN]: no artwork backdrop at all, just the theme surface.
 */
enum class FullscreenBackdropMode(val storageKey: String) {
    SPLIT("split"),
    AMBIENT("ambient"),
    PLAIN("plain");

    fun next(): FullscreenBackdropMode = entries[(ordinal + 1) % entries.size]

    companion object {
        val default: FullscreenBackdropMode = SPLIT

        fun fromStorageKey(value: String?): FullscreenBackdropMode =
            entries.firstOrNull { it.storageKey == value } ?: default
    }
}
