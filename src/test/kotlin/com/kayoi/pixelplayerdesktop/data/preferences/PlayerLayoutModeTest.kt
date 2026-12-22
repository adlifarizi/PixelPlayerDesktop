// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.preferences

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerLayoutModeTest {

    @Test
    fun storageKeysRoundTrip() {
        PlayerLayoutMode.entries.forEach { mode ->
            assertEquals(mode, PlayerLayoutMode.fromStorageKey(mode.storageKey))
        }
    }

    @Test
    fun unknownOrMissingStorageKeyFallsBackToDefault() {
        assertEquals(PlayerLayoutMode.default, PlayerLayoutMode.fromStorageKey(null))
        assertEquals(PlayerLayoutMode.default, PlayerLayoutMode.fromStorageKey(""))
        assertEquals(PlayerLayoutMode.default, PlayerLayoutMode.fromStorageKey("unknown-layout"))
    }
}
