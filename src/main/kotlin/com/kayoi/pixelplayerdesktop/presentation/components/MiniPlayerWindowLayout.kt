package com.kayoi.pixelplayerdesktop.presentation.components

enum class MiniPlayerTier {
    ARTWORK,
    STANDARD,
    WIDE
}

internal const val ARTWORK_TIER_MAX_WIDTH_DP = 360f
internal const val WIDE_TIER_MIN_WIDTH_DP = 680f
internal const val WIDE_TIER_MIN_HEIGHT_DP = 200f

/**
 * How tall the standard tier is allowed to get.
 *
 * The standard tier is a horizontal bar: artwork, title and transport stacked to about
 * 184 dp. Allowing it to grow to the window's height cap left it stretched, with the
 * extra height appearing as empty space between the rows. Past this height the window
 * reads as portrait instead and the artwork tier takes over, since it is full-bleed and
 * letterboxes to any aspect rather than stretching.
 *
 * Kept above the content height so UI scaling has headroom before the tier switches.
 */
internal const val STANDARD_TIER_MAX_HEIGHT_DP = 240f

internal fun resolveMiniPlayerTier(widthDp: Float, heightDp: Float): MiniPlayerTier = when {
    widthDp >= WIDE_TIER_MIN_WIDTH_DP && heightDp >= WIDE_TIER_MIN_HEIGHT_DP -> MiniPlayerTier.WIDE
    widthDp < ARTWORK_TIER_MAX_WIDTH_DP || heightDp > STANDARD_TIER_MAX_HEIGHT_DP -> MiniPlayerTier.ARTWORK
    else -> MiniPlayerTier.STANDARD
}

/**
 * Mirrors the hero's press feedback (pressed control grows, its siblings shrink) as a
 * scale, since the artwork overlay has no room for the hero's weight-based row layout.
 */
internal fun artworkPressScale(pressed: MiniPlayerArtworkAction?, action: MiniPlayerArtworkAction): Float = when {
    pressed == null -> 1f
    pressed == action -> 1.18f
    else -> 0.90f
}

internal enum class MiniPlayerArtworkAction { PREVIOUS, PLAY_PAUSE, NEXT }
