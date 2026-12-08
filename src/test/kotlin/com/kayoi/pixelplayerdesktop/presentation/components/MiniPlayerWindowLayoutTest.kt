package com.kayoi.pixelplayerdesktop.presentation.components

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
    fun `artwork breakpoint is exclusive at 360 on both axes`() {
        assertEquals(MiniPlayerTier.ARTWORK, resolveMiniPlayerTier(359.9f, 300f))
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(360f, 300f))
    }

    @Test
    fun `a tall narrow window is not artwork tier`() {
        assertEquals(MiniPlayerTier.STANDARD, resolveMiniPlayerTier(300f, 380f))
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
