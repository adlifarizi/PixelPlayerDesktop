// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.preferences

enum class PlayerLayoutMode(val storageKey: String) {
    CLASSIC("classic"),
    IMMERSIVE("immersive");

    companion object {
        val default: PlayerLayoutMode = IMMERSIVE

        fun fromStorageKey(value: String?): PlayerLayoutMode =
            entries.firstOrNull { it.storageKey == value } ?: default
    }
}
