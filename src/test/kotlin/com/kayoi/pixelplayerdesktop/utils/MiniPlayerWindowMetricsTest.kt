package com.kayoi.pixelplayerdesktop.utils

import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun `height cap uses the preferred maximum on a tall display`() {
        assertEquals(MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP, miniPlayerHeightCap(2160f))
    }

    @Test
    fun `height cap shrinks on a short display`() {
        assertEquals(300, miniPlayerHeightCap(500f))
    }

    @Test
    fun `height cap never drops below the minimum height`() {
        assertEquals(MINI_PLAYER_MIN_HEIGHT_DP, miniPlayerHeightCap(50f))
    }

    @Test
    fun `height cap is expressed in dp so density scaling does not shrink it`() {
        // The same physical display reports fewer dp at higher OS zoom; both common
        // laptop resolutions still land on the preferred cap.
        assertEquals(MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP, miniPlayerHeightCap(1440f))
        assertEquals(MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP, miniPlayerHeightCap(960f))
    }
}
