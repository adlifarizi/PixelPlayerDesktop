package com.kayoi.pixelplayerdesktop.utils

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CaptionHitAreasTest {

    private fun areas(): CaptionHitAreas = CaptionHitAreas().apply {
        set(CaptionButton.Minimize, Rect(1000f, 20f, 1030f, 50f))
        set(CaptionButton.Maximize, Rect(1032f, 20f, 1062f, 50f))
        set(CaptionButton.Close, Rect(1064f, 20f, 1094f, 50f))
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
            set(CaptionButton.Maximize, Rect(0f, 0f, 100f, 100f))
            set(CaptionButton.Close, Rect(0f, 0f, 100f, 100f))
        }
        assertEquals(CaptionButton.Close, areas.buttonAt(50, 50))
    }

    @Test
    fun `the hit codes match the non-client constants Windows expects`() {
        assertEquals(8L, CaptionButton.Minimize.hitCode)
        assertEquals(9L, CaptionButton.Maximize.hitCode)
        assertEquals(20L, CaptionButton.Close.hitCode)
    }
}
