// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.preferences

import kotlin.test.Test
import kotlin.test.assertEquals

class FullscreenBackdropModeTest {

    @Test
    fun cyclesSplitAmbientPlain() {
        assertEquals(FullscreenBackdropMode.AMBIENT, FullscreenBackdropMode.SPLIT.next())
        assertEquals(FullscreenBackdropMode.PLAIN, FullscreenBackdropMode.AMBIENT.next())
        assertEquals(FullscreenBackdropMode.SPLIT, FullscreenBackdropMode.PLAIN.next())
    }

    @Test
    fun storageKeysRoundTrip() {
        FullscreenBackdropMode.entries.forEach { mode ->
            assertEquals(mode, FullscreenBackdropMode.fromStorageKey(mode.storageKey))
        }
    }

    @Test
    fun unknownOrMissingStorageKeyFallsBackToSplit() {
        assertEquals(FullscreenBackdropMode.SPLIT, FullscreenBackdropMode.fromStorageKey(null))
        assertEquals(FullscreenBackdropMode.SPLIT, FullscreenBackdropMode.fromStorageKey(""))
        assertEquals(FullscreenBackdropMode.SPLIT, FullscreenBackdropMode.fromStorageKey("removed-mode"))
    }
}
