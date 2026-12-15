// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.miniplayer

import kotlin.test.Test
import kotlin.test.assertEquals

class MiniPlayerWindowLayoutTest {

    @Test
    fun `small square window resolves to artwork tier`() {
        assertEquals(MiniPlayerTier.ARTWORK, resolveMiniPlayerTier(240f, 240f))
        assertEquals(MiniPlayerTier.ARTWORK, resolveMiniPlayerTier(359f, 359f))
    }

    @Test
    fun `default size resolves to standard tier`() {
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(360f, 184f))
    }

    @Test
    fun `narrow windows stay artwork however tall they are`() {
        assertEquals(MiniPlayerTier.ARTWORK, resolveMiniPlayerTier(359.9f, 300f))
        assertEquals(MiniPlayerTier.ARTWORK, resolveMiniPlayerTier(300f, 380f))
        assertEquals(MiniPlayerTier.ARTWORK, resolveMiniPlayerTier(240f, 240f))
    }

    @Test
    fun `a tall window keeps the bar layout so the drawer has somewhere to go`() {
        // Past the closed height the extra space is the lyrics drawer, not a stretched bar,
        // so the tier must not change just because the window got taller.
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(360f, 240f))
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(360f, 560f))
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(500f, 320f))
    }

    @Test
    fun `a bar just under the wide threshold stays standard`() {
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(679f, 240f))
    }

    @Test
    fun `wide requires both width and height`() {
        assertEquals(MiniPlayerTier.WIDE, resolveMiniPlayerTier(680f, 200f))
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(680f, 199f))
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(679f, 200f))
    }

    @Test
    fun `very large window stays wide`() {
        assertEquals(MiniPlayerTier.WIDE, resolveMiniPlayerTier(1200f, 400f))
    }

    @Test
    fun `pressed control grows and siblings shrink`() {
        assertEquals(1.18f, artworkPressScale(MiniPlayerArtworkAction.PLAY_PAUSE, MiniPlayerArtworkAction.PLAY_PAUSE))
        assertEquals(0.90f, artworkPressScale(MiniPlayerArtworkAction.PLAY_PAUSE, MiniPlayerArtworkAction.PREVIOUS))
        assertEquals(0.90f, artworkPressScale(MiniPlayerArtworkAction.PLAY_PAUSE, MiniPlayerArtworkAction.NEXT))
    }

    @Test
    fun `all controls rest at natural scale`() {
        assertEquals(1f, artworkPressScale(null, MiniPlayerArtworkAction.PREVIOUS))
        assertEquals(1f, artworkPressScale(null, MiniPlayerArtworkAction.PLAY_PAUSE))
        assertEquals(1f, artworkPressScale(null, MiniPlayerArtworkAction.NEXT))
    }
}
