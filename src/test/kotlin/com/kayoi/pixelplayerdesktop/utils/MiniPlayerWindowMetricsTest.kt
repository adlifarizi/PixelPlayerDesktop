// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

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
    fun `a slim height the user chose is stored as it is`() {
        // The mini player is resizable on purpose. A window dragged down to a slim bar used to
        // be stored at the old 120 dp floor, so the next open (or the next move) grew it back.
        // Whatever the user picked has to survive the round trip unchanged.
        assertEquals(96, clampPersistedMiniPlayerHeight(96))
        assertEquals(88, clampPersistedMiniPlayerHeight(88))
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, clampPersistedMiniPlayerHeight(MINI_PLAYER_CLOSED_HEIGHT_DP))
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

    @Test
    fun `a closed drawer sits at the closed height`() {
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, drawerWindowHeightDp(0f, 280f))
    }

    @Test
    fun `a fully open drawer adds the whole panel`() {
        assertEquals(
            MINI_PLAYER_CLOSED_HEIGHT_DP + 280,
            drawerWindowHeightDp(1f, 280f)
        )
    }

    @Test
    fun `the window tracks the panel between the two ends`() {
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP + 140, drawerWindowHeightDp(0.5f, 280f))
    }

    @Test
    fun `a fraction outside the unit range cannot overshoot either end`() {
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, drawerWindowHeightDp(-0.5f, 280f))
        assertEquals(
            MINI_PLAYER_CLOSED_HEIGHT_DP + 280,
            drawerWindowHeightDp(1.5f, 280f)
        )
    }

    @Test
    fun `a panel that cannot open leaves the window closed`() {
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, drawerWindowHeightDp(1f, 0f))
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP, drawerWindowHeightDp(0.5f, -120f))
    }

    @Test
    fun `window height grows monotonically with the reveal`() {
        var previous = drawerWindowHeightDp(0f, 280f)
        // Fractions are built from integers, so the sweep reaches exactly 1 and cannot end
        // short of it the way an accumulated 0.05f step does.
        (0..20).map { it / 20f }.forEach { fraction ->
            val height = drawerWindowHeightDp(fraction, 280f)
            assertTrue(height >= previous, "height regressed at $fraction")
            previous = height
        }
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP + 280, previous)
    }

    @Test
    fun `window height lands on a whole dp`() {
        assertEquals(MINI_PLAYER_CLOSED_HEIGHT_DP + 141, drawerWindowHeightDp(0.5f, 281f))
    }

    @Test
    fun `a hidden panel reveals nothing`() {
        assertEquals(0, drawerRevealHeightPx(280, 0f))
    }

    @Test
    fun `a full reveal reports the measured height`() {
        assertEquals(280, drawerRevealHeightPx(280, 1f))
    }

    @Test
    fun `revealed height never exceeds what was measured`() {
        assertEquals(280, drawerRevealHeightPx(280, 1.4f))
        assertEquals(0, drawerRevealHeightPx(280, -0.4f))
        assertEquals(0, drawerRevealHeightPx(0, 0.6f))
        assertEquals(0, drawerRevealHeightPx(-40, 1f))
    }

    @Test
    fun `the extra window height always equals the revealed panel`() {
        // The invariant the animation relies on: the frame's bottom edge is the panel's
        // bottom edge, so growing the window by N reveals exactly N of panel.
        listOf(0f, 0.1f, 0.25f, 0.5f, 0.75f, 0.9f, 1f).forEach { fraction ->
            assertEquals(
                drawerRevealHeightPx(280, fraction),
                drawerWindowHeightDp(fraction, 280f) - MINI_PLAYER_CLOSED_HEIGHT_DP
            )
        }
    }

    @Test
    fun `the drag strip is a thin band on a closed bar`() {
        // A closed bar is 200 dp tall and loses only the window insets; the strip stays the
        // same slender band in both cases rather than scaling with the bar.
        assertEquals(MINI_PLAYER_DRAG_STRIP_HEIGHT_DP, miniPlayerDragStripHeightDp(200f))
        assertEquals(
            MINI_PLAYER_DRAG_STRIP_HEIGHT_DP,
            miniPlayerDragStripHeightDp(miniPlayerBarContentHeightDp(MINI_PLAYER_CLOSED_HEIGHT_DP, 30f))
        )
    }

    @Test
    fun `the drag strip shrinks on a bar too short to carry it`() {
        assertEquals(10f, miniPlayerDragStripHeightDp(40f))
        assertEquals(0f, miniPlayerDragStripHeightDp(0f))
        assertEquals(0f, miniPlayerDragStripHeightDp(-8f))
    }

    @Test
    fun `the drag strip never eats the bar content height`() {
        // The strip overlays the bar instead of stacking above it, so the bar still reports its
        // full content height and the strip only has to fit inside it. This is the invariant the
        // window size contract depends on: no strip height is ever added to the closed frame.
        listOf(0f, 30f).forEach { insets ->
            val barHeight = miniPlayerBarContentHeightDp(MINI_PLAYER_CLOSED_HEIGHT_DP, insets)
            val strip = miniPlayerDragStripHeightDp(barHeight)
            assertTrue(strip < barHeight, "strip of $strip dp covers a bar of $barHeight dp")
            assertTrue(
                strip <= barHeight * MINI_PLAYER_DRAG_STRIP_MAX_BAR_FRACTION + 0.001f,
                "strip of $strip dp claims more than a quarter of a bar of $barHeight dp"
            )
        }
        assertEquals(
            MINI_PLAYER_CLOSED_HEIGHT_DP.toFloat(),
            miniPlayerBarContentHeightDp(MINI_PLAYER_CLOSED_HEIGHT_DP, 0f)
        )
    }

    @Test
    fun `the window controls pill belongs to the artwork tier`() {
        // The artwork tier stops just short of 360 dp and is the only tier whose top edge is
        // free, so it is the one that shows the pill.
        assertTrue(miniPlayerWindowControlsFit(340f))
        assertTrue(miniPlayerWindowControlsFit(320f))
    }

    @Test
    fun `the narrowest window still offers the window controls`() {
        // A frameless window with nothing else to click has to keep a way to reduce or close it,
        // so the pill is not gated on the edge share it takes.
        assertTrue(miniPlayerWindowControlsFit(MINI_PLAYER_MIN_WIDTH_DP.toFloat()))
        assertTrue(miniPlayerWindowControlsFit(300f))
        assertTrue(miniPlayerWindowControlsFit(314f))
    }

    @Test
    fun `the window controls pill does not depend on the window width`() {
        assertTrue(miniPlayerWindowControlsFit(315f))
        assertTrue(miniPlayerWindowControlsFit(360f))
        assertTrue(miniPlayerWindowControlsFit(1200f))
    }

    @Test
    fun `a bar with its own trailing actions never gets overlay window controls`() {
        // The standard and wide tiers put favorite, lyrics, always-on-top and restore in their
        // top row and carry the window's own reduce/close there, so there is no free top-end to
        // put the pill in, whatever the width.
        assertFalse(miniPlayerWindowControlsFit(360f, barHasTrailingActions = true))
        assertFalse(miniPlayerWindowControlsFit(1200f, barHasTrailingActions = true))
    }

    @Test
    fun `the window controls pill never fits a non-positive width`() {
        assertFalse(miniPlayerWindowControlsFit(0f))
        assertFalse(miniPlayerWindowControlsFit(-20f))
    }
}
