// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

/**
 * The narrowest the search field is allowed to get before it is dropped altogether. Below
 * this the placeholder is no longer readable, so the top bar gives the space to the
 * navigation slot and the window controls instead.
 */
const val TOP_BAR_MIN_SEARCH_WIDTH_DP = 160f

/**
 * Horizontal room reserved for the window controls pill: three 30 dp buttons, two 2 dp gaps
 * and the pill's 3 dp padding on either side.
 */
const val WINDOW_CONTROLS_WIDTH_DP = 100f

/**
 * Width of the top bar search field for a given top bar width.
 *
 * The field is centred between two equally weighted slots, so each slot receives
 * `(available - padding * 2 - search) / 2`. The caller passes the minimum each slot needs;
 * the search is capped so those minimums always fit, and dropped entirely when even
 * [TOP_BAR_MIN_SEARCH_WIDTH_DP] cannot fit. That keeps the leading navigation, the trailing
 * queue pill and the window controls from ever sliding under the field.
 */
fun topBarSearchWidth(
    availableWidthDp: Float,
    horizontalPaddingDp: Float,
    leadingMinWidthDp: Float,
    trailingMinWidthDp: Float
): Float {
    val preferred = when {
        availableWidthDp >= 1150f -> 460f
        availableWidthDp >= 900f -> 380f
        availableWidthDp >= 720f -> 300f
        availableWidthDp >= 560f -> 240f
        else -> availableWidthDp - 220f
    }
    val sideMin = maxOf(leadingMinWidthDp, trailingMinWidthDp)
    val maxFit = availableWidthDp - 2f * horizontalPaddingDp - 2f * sideMin
    if (maxFit < TOP_BAR_MIN_SEARCH_WIDTH_DP) return 0f
    return preferred.coerceIn(TOP_BAR_MIN_SEARCH_WIDTH_DP, maxFit)
}
