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

/**
 * Height of the window-drag strip drawn across the top edge of the mini bar.
 *
 * The strip is an overlay inside the bar's own bounds, never a row above it: the window keeps
 * the height its size contract gives it ([MINI_PLAYER_CLOSED_HEIGHT_DP], [drawerWindowHeightDp],
 * [miniPlayerBarContentHeightDp]) and the strip is drawn over the top of that content instead of
 * being added to it. It is deliberately slender, because the band only has to be grabbable with
 * a pointer and on a two-hundred-dp bar a thicker one would read as a second title bar.
 */
const val MINI_PLAYER_DRAG_STRIP_HEIGHT_DP = 18f

/**
 * Largest share of the bar the drag strip may cover before it stops being an edge band.
 *
 * A quarter still leaves three quarters of the bar's own content visible under it, which is the
 * contract that lets the strip overlay the bar rather than stack on top of it.
 */
const val MINI_PLAYER_DRAG_STRIP_MAX_BAR_FRACTION = 0.25f

/**
 * Height of the drag strip for a bar that is [barContentHeightDp] tall.
 *
 * Returns [MINI_PLAYER_DRAG_STRIP_HEIGHT_DP] for any normal bar, and shrinks it for a bar too
 * short to carry the full band. That is the "overlay, do not stack" contract expressed where it
 * can be tested: the strip never claims more than [MINI_PLAYER_DRAG_STRIP_MAX_BAR_FRACTION] of
 * the bar, so whatever is composed underneath keeps the height it was given. This is how tall
 * the strip draws, not a height added to the frame.
 */
fun miniPlayerDragStripHeightDp(barContentHeightDp: Float): Float {
    if (barContentHeightDp <= 0f) return 0f
    return MINI_PLAYER_DRAG_STRIP_HEIGHT_DP
        .coerceAtMost(barContentHeightDp * MINI_PLAYER_DRAG_STRIP_MAX_BAR_FRACTION)
}

/**
 * Width the compact window-controls pill occupies: three 28 dp buttons, the two 2 dp gaps
 * between them and the pill's 3 dp padding on either side.
 *
 * Mirrors [WINDOW_CONTROLS_WIDTH_DP], which gives the same figure for the non-compact pill, so
 * the mini frame can budget for the controls without measuring them.
 */
const val MINI_PLAYER_WINDOW_CONTROLS_WIDTH_DP = 94f

/** Gap between the hover-revealed window controls and the window's top-end corner. */
const val MINI_PLAYER_WINDOW_CONTROLS_MARGIN_DP = 8f

/**
 * Largest share of the top edge the hover-revealed window controls may claim.
 *
 * At 35 % the pill still fits on an artwork-tier window while two thirds of the top edge stay a
 * drag surface. Above that the pill is most of the edge, and artwork covered by window furniture
 * stops being a frame around the player and starts being the player.
 */
const val MINI_PLAYER_WINDOW_CONTROLS_MAX_TOP_EDGE_FRACTION = 0.35f

/**
 * Whether the hover-revealed window controls fit at [windowWidthDp].
 *
 * Two independent answers. A bar that already draws its own buttons in its top row
 * ([barHasTrailingActions] — true for the standard and wide tiers, which carry favorite, lyrics,
 * always-on-top and restore there) has no free top-end for the frame to put window furniture in,
 * so the controls are off there however wide the window is. On a free top edge the pill fits once
 * it plus its margins stay under [MINI_PLAYER_WINDOW_CONTROLS_MAX_TOP_EDGE_FRACTION] of the
 * width, which is also what keeps a drag surface reachable beside it.
 */
fun miniPlayerWindowControlsFit(
    windowWidthDp: Float,
    barHasTrailingActions: Boolean = false
): Boolean {
    if (barHasTrailingActions) return false
    if (windowWidthDp <= 0f) return false
    val occupied = MINI_PLAYER_WINDOW_CONTROLS_WIDTH_DP + 2f * MINI_PLAYER_WINDOW_CONTROLS_MARGIN_DP
    return occupied <= windowWidthDp * MINI_PLAYER_WINDOW_CONTROLS_MAX_TOP_EDGE_FRACTION
}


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
