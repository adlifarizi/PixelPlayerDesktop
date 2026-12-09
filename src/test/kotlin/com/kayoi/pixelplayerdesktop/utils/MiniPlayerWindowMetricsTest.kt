package com.kayoi.pixelplayerdesktop.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MiniPlayerWindowMetricsTest {

    @Test
    fun `width within bounds is unchanged`() {
        assertEquals(360, clampMiniPlayerWidth(360))
    }

    @Test
    fun `width below minimum clamps up`() {
        assertEquals(MINI_PLAYER_MIN_WIDTH_DP, clampMiniPlayerWidth(10))
    }

    @Test
    fun `width above maximum clamps down`() {
        assertEquals(MINI_PLAYER_MAX_WIDTH_DP, clampMiniPlayerWidth(5000))
    }

    @Test
    fun `persisted height within bounds is unchanged`() {
        assertEquals(184, clampPersistedMiniPlayerHeight(184))
    }

    @Test
    fun `persisted height below minimum clamps up`() {
        assertEquals(MINI_PLAYER_MIN_HEIGHT_DP, clampPersistedMiniPlayerHeight(0))
    }

    @Test
    fun `persisted height above the cap clamps down`() {
        assertEquals(MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP, clampPersistedMiniPlayerHeight(400))
    }

    @Test
    fun `a bar closes at the drawer start on a tall display`() {
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, miniPlayerHeightCap(2160f))
    }

    @Test
    fun `lyrics allow the window to grow past the closed height`() {
        assertEquals(MINI_PLAYER_LYRICS_HEIGHT_DP, miniPlayerHeightCap(2160f, hasLyrics = true))
    }

    @Test
    fun `the artwork tier keeps the taller cap`() {
        assertEquals(
            MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP,
            miniPlayerHeightCap(2160f, isArtworkTier = true)
        )
    }

    @Test
    fun `a short display still bounds the lyrics cap`() {
        assertEquals(300, miniPlayerHeightCap(500f, hasLyrics = true))
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, miniPlayerHeightCap(500f))
    }

    @Test
    fun `height cap never drops below the minimum height`() {
        assertEquals(MINI_PLAYER_MIN_HEIGHT_DP, miniPlayerHeightCap(50f))
        assertEquals(MINI_PLAYER_MIN_HEIGHT_DP, miniPlayerHeightCap(50f, hasLyrics = true))
    }

    @Test
    fun `caps are expressed in dp so density scaling does not shrink them`() {
        // The same physical display reports fewer dp at higher OS zoom; both common
        // laptop resolutions still land on the cap.
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, miniPlayerHeightCap(1440f))
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, miniPlayerHeightCap(960f))
        assertEquals(MINI_PLAYER_LYRICS_HEIGHT_DP, miniPlayerHeightCap(1440f, hasLyrics = true))
    }

    @Test
    fun `bar content height removes the window insets`() {
        assertEquals(170f, miniPlayerBarContentHeightDp(200, 30f))
    }

    @Test
    fun `bar content height ignores zero insets`() {
        assertEquals(200f, miniPlayerBarContentHeightDp(200, 0f))
    }

    @Test
    fun `bar content height never goes below zero`() {
        assertEquals(0f, miniPlayerBarContentHeightDp(20, 50f))
    }

    @Test
    fun `lyrics cap is eligible in the full truth table`() {
        assertTrue(lyricsCapEligible(hasLyricsContent = true, isLoading = true))
        assertTrue(lyricsCapEligible(hasLyricsContent = true, isLoading = false))
        assertTrue(lyricsCapEligible(hasLyricsContent = false, isLoading = true))
        assertFalse(lyricsCapEligible(hasLyricsContent = false, isLoading = false))
    }

    @Test
    fun `drawer does nothing while lyrics are loading open`() {
        assertEquals(
            DrawerAction.NONE,
            resolveDrawerAction(
                intent = true,
                windowOpen = true,
                hasLyricsContent = true,
                isLoading = true
            )
        )
    }

    @Test
    fun `an open drawer without lyrics closes`() {
        assertEquals(
            DrawerAction.CLOSE,
            resolveDrawerAction(
                intent = false,
                windowOpen = true,
                hasLyricsContent = false,
                isLoading = false
            )
        )
    }

    @Test
    fun `a closed drawer with lyrics and intent opens`() {
        assertEquals(
            DrawerAction.OPEN,
            resolveDrawerAction(
                intent = true,
                windowOpen = false,
                hasLyricsContent = true,
                isLoading = false
            )
        )
    }

    @Test
    fun `a closed drawer without intent stays closed`() {
        assertEquals(
            DrawerAction.NONE,
            resolveDrawerAction(
                intent = false,
                windowOpen = false,
                hasLyricsContent = true,
                isLoading = false
            )
        )
    }

    @Test
    fun `an open drawer with lyrics stays open`() {
        assertEquals(
            DrawerAction.NONE,
            resolveDrawerAction(
                intent = true,
                windowOpen = true,
                hasLyricsContent = true,
                isLoading = false
            )
        )
    }

    @Test
    fun `drawer does nothing while lyrics are loading closed`() {
        assertEquals(
            DrawerAction.NONE,
            resolveDrawerAction(
                intent = true,
                windowOpen = false,
                hasLyricsContent = false,
                isLoading = true
            )
        )
    }
}
