package com.kayoi.pixelplayerdesktop.utils

import kotlin.math.roundToInt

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

/**
 * Height the standard and wide tiers close at.
 *
 * Both are bars with roughly 184 dp of content, so anything past this is not more bar: the
 * surplus is the lyrics drawer. Keeping the closed height fixed is what stops the bar from
 * being dragged into a stretched layout, and it means the bar itself never changes height
 * while the drawer is being opened.
 */
const val MINI_PLAYER_CLOSED_HEIGHT_DP = 200

/** How tall the window may get while the lyrics drawer is showing. */
const val MINI_PLAYER_LYRICS_HEIGHT_DP = 480

/**
 * Window height for a drawer reveal [fraction].
 *
 * The frame follows the panel rather than running its own curve: while the drawer moves the
 * window's bottom edge is meant to sit on the panel's bottom edge, so the two cannot drift
 * apart and leave either a strip of background or a clipped line. At 0 the window is closed,
 * at 1 it is open by [panelHeightDp].
 *
 * [fraction] is clamped, because an interrupted animation can hand over a value slightly
 * outside the unit range and the window must never end up shorter than its closed height.
 */
fun drawerWindowHeightDp(
    fraction: Float,
    panelHeightDp: Float,
    closedHeightDp: Int = MINI_PLAYER_CLOSED_HEIGHT_DP
): Int =
    (closedHeightDp + fraction.coerceIn(0f, 1f) * panelHeightDp.coerceAtLeast(0f)).roundToInt()

/**
 * Visible height of the drawer panel for a reveal [fraction], bounded by the height the panel
 * was measured at.
 *
 * Measured once at full height and then clipped, so this is the only thing that changes while
 * the drawer opens: the lines never re-lay out or re-scroll. Clamping keeps a fraction
 * outside the unit range — which an interrupted animation can produce — from reporting more
 * content than was measured.
 */
fun drawerRevealHeightPx(fullHeightPx: Int, fraction: Float): Int =
    (fullHeightPx * fraction.coerceIn(0f, 1f))
        .roundToInt()
        .coerceIn(0, fullHeightPx.coerceAtLeast(0))

fun miniPlayerHeightCap(
    screenHeightDp: Float,
    isArtworkTier: Boolean = false,
    hasLyrics: Boolean = false
): Int {
    val preferred = when {
        isArtworkTier -> MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP
        hasLyrics -> MINI_PLAYER_LYRICS_HEIGHT_DP
        else -> MINI_PLAYER_CLOSED_HEIGHT_DP
    }
    val screenBound = (screenHeightDp * 0.6f).toInt()
    return screenBound.coerceIn(MINI_PLAYER_MIN_HEIGHT_DP, preferred)
}

/**
 * Upper bound applied to a stored height before the actual screen is known. Uses the
 * preferred cap rather than the absolute maximum, so a value persisted by an older build
 * (or a hand-edited file) cannot open a window taller than the cap allows.
 */
fun clampPersistedMiniPlayerHeight(heightDp: Int): Int =
    heightDp.coerceIn(MINI_PLAYER_MIN_HEIGHT_DP, MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP)

/**
 * Height available to the bar's own content once the window level insets are taken off the
 * closed frame, so the bar never overflows the visible area.
 */
fun miniPlayerBarContentHeightDp(closedFrameDp: Int, insetsDp: Float): Float =
    if (insetsDp <= 0f) closedFrameDp.toFloat() else (closedFrameDp - insetsDp).coerceAtLeast(0f)

/** Lyrics may be shown while content exists, and also while it is still loading. */
fun lyricsCapEligible(hasLyricsContent: Boolean, isLoading: Boolean): Boolean =
    hasLyricsContent || isLoading

enum class DrawerAction { NONE, OPEN, CLOSE }

/**
 * Decides what the lyrics drawer should do for the current state: close when an open drawer
 * has nothing to show, open only on an explicit intent with content ready, and never move
 * while lyrics are still loading.
 */
fun resolveDrawerAction(
    intent: Boolean,
    windowOpen: Boolean,
    hasLyricsContent: Boolean,
    isLoading: Boolean
): DrawerAction = when {
    isLoading -> DrawerAction.NONE
    windowOpen && !hasLyricsContent -> DrawerAction.CLOSE
    !windowOpen && intent && hasLyricsContent -> DrawerAction.OPEN
    else -> DrawerAction.NONE
}
