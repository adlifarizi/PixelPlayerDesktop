package com.kayoi.pixelplayerdesktop.utils

const val MINI_PLAYER_MIN_WIDTH_DP = 240
const val MINI_PLAYER_MAX_WIDTH_DP = 1200
const val MINI_PLAYER_MIN_HEIGHT_DP = 120

fun clampMiniPlayerWidth(widthDp: Int): Int =
    widthDp.coerceIn(MINI_PLAYER_MIN_WIDTH_DP, MINI_PLAYER_MAX_WIDTH_DP)

/**
 * Height cap for the mini window. Expressed in dp, which Compose converts through the
 * display's density scale, so the cap tracks OS zoom and per-monitor scaling without
 * needing a separate multiplier: 320 dp is a fixed physical size at 100%, and the same
 * physical size at 150% (where 320 dp covers more device pixels).
 *
 * Also bounded by a fraction of the usable screen height so the window can never be
 * taller than the display it is on, whatever its scale factor.
 */
const val MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP = 320

fun miniPlayerHeightCap(screenHeightDp: Float): Int {
    val screenBound = (screenHeightDp * 0.6f).toInt()
    return screenBound.coerceIn(MINI_PLAYER_MIN_HEIGHT_DP, MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP)
}

/**
 * Upper bound applied to a stored height before the actual screen is known. Uses the
 * preferred cap rather than the absolute maximum, so a value persisted by an older build
 * (or a hand-edited file) cannot open a window taller than the cap allows.
 */
fun clampPersistedMiniPlayerHeight(heightDp: Int): Int =
    heightDp.coerceIn(MINI_PLAYER_MIN_HEIGHT_DP, MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP)
