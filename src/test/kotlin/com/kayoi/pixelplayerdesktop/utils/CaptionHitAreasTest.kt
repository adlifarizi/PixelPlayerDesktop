// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CaptionHitAreasTest {

    /** The main window's bar: one owner, one surface. */
    private val bar = Any()

    /** The expanded player's header, drawn over the bar. */
    private val overlay = Any()

    private fun areas(): CaptionHitAreas = CaptionHitAreas().apply {
        set(bar, CaptionButton.Minimize, Rect(1000f, 20f, 1030f, 50f))
        set(bar, CaptionButton.Maximize, Rect(1032f, 20f, 1062f, 50f))
        set(bar, CaptionButton.Close, Rect(1064f, 20f, 1094f, 50f))
    }

    @Test
    fun `each button answers for its own rect`() {
        val areas = areas()
        assertEquals(CaptionButton.Minimize, areas.buttonAt(1010, 30))
        assertEquals(CaptionButton.Maximize, areas.buttonAt(1040, 30))
        assertEquals(CaptionButton.Close, areas.buttonAt(1080, 30))
    }

    @Test
    fun `space between buttons belongs to the client`() {
        val areas = areas()
        assertNull(areas.buttonAt(1031, 30))
        assertNull(areas.buttonAt(1063, 30))
        // The pill's own padding above the buttons, and the bar below them.
        assertNull(areas.buttonAt(1040, 10))
        assertNull(areas.buttonAt(1040, 60))
    }

    @Test
    fun `a rect edge is inclusive and its outside is not`() {
        val areas = areas()
        assertEquals(CaptionButton.Maximize, areas.buttonAt(1032, 20))
        assertNull(areas.buttonAt(1031, 20))
    }

    @Test
    fun `clearing drops every claim`() {
        val areas = areas()
        areas.clear()
        assertNull(areas.buttonAt(1040, 30))
        assertNull(areas.hovered)
    }

    @Test
    fun `close wins if the hit bands ever overlap`() {
        val areas = CaptionHitAreas().apply {
            set(bar, CaptionButton.Maximize, Rect(0f, 0f, 100f, 100f))
            set(bar, CaptionButton.Close, Rect(0f, 0f, 100f, 100f))
        }
        assertEquals(CaptionButton.Close, areas.buttonAt(50, 50))
    }

    @Test
    fun `the hit codes match the non-client constants Windows expects`() {
        assertEquals(8L, CaptionButton.Minimize.hitCode)
        assertEquals(9L, CaptionButton.Maximize.hitCode)
        assertEquals(20L, CaptionButton.Close.hitCode)
    }

    @Test
    fun `the bar registered last is the one answering the hit test`() {
        val areas = areas()
        areas.setDragRegion(overlay, "header", Rect(0f, 0f, 400f, 70f))

        // Over the overlay the caption is the overlay's; the bar's buttons are covered by it and
        // must not answer from underneath.
        assertEquals(true, areas.isDragArea(200, 40))
        assertNull(areas.buttonAt(1080, 30))
        assertEquals(overlay, areas.activeOwner)
    }

    @Test
    fun `dropping the covering bar hands the caption back to the one underneath`() {
        val areas = areas()
        areas.setDragRegion(overlay, "header", Rect(0f, 0f, 400f, 70f))
        areas.removeDragRegion(overlay, "header")

        assertEquals(false, areas.isDragArea(200, 40))
        assertEquals(CaptionButton.Close, areas.buttonAt(1080, 30))
        assertEquals(bar, areas.activeOwner)
    }

    @Test
    fun `publishing again does not push a covered bar back on top`() {
        val areas = areas()
        areas.setDragRegion(overlay, "header", Rect(0f, 0f, 400f, 70f))
        // A window resize relayouts the bar under the overlay too. That must not steal the caption.
        areas.setDragRegion(bar, "bar", Rect(0f, 0f, 1200f, 80f))

        assertEquals(overlay, areas.activeOwner)
        assertEquals(true, areas.isDragArea(200, 40))
    }

    @Test
    fun `an exclusion only carves out its own surface`() {
        val areas = areas()
        areas.setDragRegion(overlay, "header", Rect(0f, 0f, 400f, 70f))
        areas.setExclusion(overlay, "buttons", Rect(200f, 10f, 300f, 60f))
        // The bar's search field sits in the same band but is covered, so its carve-out is gone.
        areas.setExclusion(bar, "search", Rect(100f, 10f, 150f, 60f))

        assertEquals(false, areas.isDragArea(250, 30))
        assertEquals(true, areas.isDragArea(120, 30))
    }

    @Test
    fun `a bar that has published nothing is no surface at all`() {
        val areas = CaptionHitAreas()
        areas.setDragRegion(overlay, "header", Rect(0f, 0f, 400f, 70f))
        areas.removeDragRegion(overlay, "header")

        assertNull(areas.activeOwner)
        assertEquals(false, areas.isDragArea(10, 10))
    }
}
