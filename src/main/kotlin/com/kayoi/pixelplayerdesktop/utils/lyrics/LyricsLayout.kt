// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.lyrics

/**
 * Extra scroll still needed so the active lyric, together with its romanization, stays
 * inside the lyric panel.
 *
 * The active line is parked with its top at a fixed fraction of the panel so that the lines
 * around it stay visible as context. That anchor assumes the line is roughly one row tall.
 * A CJK line is not: it wraps to two or three rows, and the romanization sits underneath it,
 * so the block can be taller than the room the anchor leaves below it and the translation
 * ends up clipped by the bottom edge.
 *
 * Returns 0 when the line already fits, so an ordinary line keeps the anchor's context and
 * the list does not move on every track change.
 *
 * @param panelHeightPx visible height of the lyric viewport
 * @param itemTopPx top of the active line, relative to the viewport
 * @param itemHeightPx measured height of the active line, romanization included
 */
fun lyricOverflowPx(panelHeightPx: Int, itemTopPx: Int, itemHeightPx: Int): Int {
    if (panelHeightPx <= 0) return 0
    // Eighth of the panel kept clear at the bottom as breathing room, matching the
    // bottom content padding the list uses when expanded.
    val limit = panelHeightPx - panelHeightPx / 8
    val bottom = itemTopPx + itemHeightPx
    return (bottom - limit).coerceAtLeast(0)
}
