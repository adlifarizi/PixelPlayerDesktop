// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TopBarMetricsTest {

    private val leadingMin = 96f
    private val iconQueueWidth = 72f
    private val labelledQueueWidth = 124f
    private val controlsWidth = WINDOW_CONTROLS_WIDTH_DP
    private val gap = 8f

    private fun width(
        available: Float,
        trailingMin: Float,
        horizontalPadding: Float
    ) = topBarSearchWidth(
        availableWidthDp = available,
        horizontalPaddingDp = horizontalPadding,
        leadingMinWidthDp = leadingMin,
        trailingMinWidthDp = trailingMin
    )

    /** The same reservations the top bar makes for a given window width. */
    private fun appWidth(available: Float): Float {
        val horizontalPadding = if (available < 780f) 12f else 20f
        val queueWidth = if (available < 800f) iconQueueWidth else labelledQueueWidth
        return width(available, queueWidth + controlsWidth + gap, horizontalPadding)
    }

    @Test
    fun `a wide window gets the full preferred search width`() {
        assertEquals(460f, appWidth(1400f))
    }

    @Test
    fun `the search width steps down with the window`() {
        assertEquals(380f, appWidth(1000f))
        assertEquals(300f, appWidth(820f))
        assertEquals(240f, appWidth(700f))
        assertEquals(216f, appWidth(600f))
    }

    @Test
    fun `window controls are paid for out of the search width`() {
        // At 620 dp the field cannot keep its 240 dp preference and still leave the trailing
        // slot room for the queue pill and the controls.
        val withControls = appWidth(620f)
        val withoutControls = width(620f, iconQueueWidth + gap, horizontalPadding = 12f)

        assertEquals(236f, withControls)
        assertEquals(240f, withoutControls)
        assertTrue(withControls < withoutControls)
    }

    @Test
    fun `the search field is dropped when it cannot fit`() {
        assertEquals(0f, width(520f, iconQueueWidth + controlsWidth + gap, horizontalPadding = 12f))
    }

    @Test
    fun `the trailing slot never overlaps the search field`() {
        for (available in 520..1600 step 20) {
            val horizontalPadding = if (available < 780f) 12f else 20f
            val trailingMin = if (available < 800f) {
                iconQueueWidth + controlsWidth + gap
            } else {
                labelledQueueWidth + controlsWidth + gap
            }
            val search = width(available.toFloat(), trailingMin, horizontalPadding)
            if (search <= 0f) continue

            val slotWidth = (available - 2f * horizontalPadding - search) / 2f
            assertTrue(
                slotWidth >= maxOf(leadingMin, trailingMin) - 0.01f,
                "slot $slotWidth too narrow at $available for search $search"
            )
            assertEquals(available - 2f * horizontalPadding, search + 2f * slotWidth)
        }
    }

    @Test
    fun `the leading slot keeps its minimum even when the trailing slot is smaller`() {
        val search = width(700f, trailingMin = 0f, horizontalPadding = 12f)
        val slotWidth = (700f - 24f - search) / 2f
        assertTrue(slotWidth >= leadingMin)
    }
}
