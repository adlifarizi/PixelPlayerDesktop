// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Dimension
import java.awt.Point
import kotlin.test.Test
import kotlin.test.assertEquals

class WindowDragTest {

    @Test
    fun `restoring to the same width keeps the grab under the cursor`() {
        val location = restoredDragLocation(
            pointer = Point(900, 40),
            grabOffset = Point(500, 20),
            maximizedSize = Dimension(1920, 1080),
            restoredSize = Dimension(1920, 1080)
        )

        // Same width, so the horizontal fraction maps back to the same 500 px grab.
        assertEquals(400, location.x)
        assertEquals(20, location.y)
    }

    @Test
    fun `a narrower restored window keeps the grab at the same fraction of its width`() {
        val location = restoredDragLocation(
            pointer = Point(960, 500),
            grabOffset = Point(960, 10),
            maximizedSize = Dimension(1920, 1080),
            restoredSize = Dimension(960, 720)
        )

        // Grabbed dead centre, so the pointer stays dead centre of the restored window.
        assertEquals(480, location.x)
        assertEquals(490, location.y)
    }

    @Test
    fun `the grab fraction is clamped to the window`() {
        val location = restoredDragLocation(
            pointer = Point(500, 10),
            grabOffset = Point(2000, 0),
            maximizedSize = Dimension(1920, 1080),
            restoredSize = Dimension(1000, 700)
        )

        assertEquals(-500, location.x)
    }

    @Test
    fun `a zero width source window falls back to the left edge`() {
        val location = restoredDragLocation(
            pointer = Point(300, 10),
            grabOffset = Point(200, 4),
            maximizedSize = Dimension(0, 0),
            restoredSize = Dimension(800, 600)
        )

        assertEquals(300, location.x)
        assertEquals(6, location.y)
    }
}
