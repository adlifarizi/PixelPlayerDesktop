// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LyricsLayoutTest {

    @Test
    fun `a line that already fits does not move the list`() {
        // Panel 300 tall, limit 262: a single row at the anchor leaves plenty of room.
        assertEquals(0, lyricOverflowPx(panelHeightPx = 300, itemTopPx = 99, itemHeightPx = 40))
    }

    @Test
    fun `a wrapped line with a romanization reports the remainder`() {
        // Top at 99, block 190 tall -> bottom 289; limit 263 leaves 26 to pull up.
        assertEquals(26, lyricOverflowPx(panelHeightPx = 300, itemTopPx = 99, itemHeightPx = 190))
    }

    @Test
    fun `a line taller than the panel still reports an overflow`() {
        val limit = 300 - 300 / 8
        val overflow = lyricOverflowPx(panelHeightPx = 300, itemTopPx = 0, itemHeightPx = 400)
        assertEquals(400 - limit, overflow)
        assertTrue(overflow > 0)
    }

    @Test
    fun `a block ending exactly on the limit does not move`() {
        // 300 - 300/8 = 262; a block ending exactly there is already inside.
        assertEquals(0, lyricOverflowPx(panelHeightPx = 300, itemTopPx = 162, itemHeightPx = 100))
    }

    @Test
    fun `a collapsed panel reports no overflow`() {
        assertEquals(0, lyricOverflowPx(panelHeightPx = 0, itemTopPx = 0, itemHeightPx = 200))
        assertEquals(0, lyricOverflowPx(panelHeightPx = -50, itemTopPx = 0, itemHeightPx = 200))
    }

    @Test
    fun `overflow never goes negative`() {
        assertTrue(lyricOverflowPx(panelHeightPx = 300, itemTopPx = -200, itemHeightPx = 50) >= 0)
    }

    @Test
    fun `the correction is monotonic in the block height`() {
        var previous = 0
        (0..20).forEach { rows ->
            val overflow = lyricOverflowPx(
                panelHeightPx = 300,
                itemTopPx = 99,
                itemHeightPx = rows * 20
            )
            assertTrue(overflow >= previous, "overflow regressed at $rows rows")
            previous = overflow
        }
    }
}
