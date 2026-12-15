// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.miniplayer

import com.kayoi.pixelplayerdesktop.presentation.components.*

enum class MiniPlayerTier {
    ARTWORK,
    STANDARD,
    WIDE
}

internal const val ARTWORK_TIER_MAX_WIDTH_DP = 360f
internal const val WIDE_TIER_MIN_WIDTH_DP = 680f
internal const val WIDE_TIER_MIN_HEIGHT_DP = 200f

internal fun resolveMiniPlayerTier(widthDp: Float, heightDp: Float): MiniPlayerTier = when {
    widthDp < ARTWORK_TIER_MAX_WIDTH_DP -> MiniPlayerTier.ARTWORK
    widthDp >= WIDE_TIER_MIN_WIDTH_DP && heightDp >= WIDE_TIER_MIN_HEIGHT_DP -> MiniPlayerTier.WIDE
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
