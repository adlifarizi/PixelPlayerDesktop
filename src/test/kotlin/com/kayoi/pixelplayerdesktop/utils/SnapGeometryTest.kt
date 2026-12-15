// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Insets
import java.awt.Point
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SnapGeometryTest {

    private val screen = Rectangle(0, 0, 1920, 1080)
    private val area = Rectangle(0, 0, 1920, 1032)

    @Test
    fun `the work area drops the panel insets`() {
        // Insets are (top, left, bottom, right): a taskbar at the bottom.
        val withTaskbar = workArea(Rectangle(0, 0, 1920, 1080), Insets(0, 0, 48, 0))
        assertEquals(Rectangle(0, 0, 1920, 1032), withTaskbar)
    }

    @Test
    fun `the work area handles a panel on the left`() {
        val withDock = workArea(Rectangle(0, 0, 1920, 1080), Insets(0, 64, 0, 0))
        assertEquals(Rectangle(64, 0, 1856, 1080), withDock)
    }

    @Test
    fun `the top edge maximizes`() {
        assertEquals(SnapTarget.Maximize, snapTargetFor(Point(800, 2), area))
        assertEquals(SnapTarget.Maximize, snapTargetFor(Point(800, SNAP_EDGE_PX), area))
    }

    @Test
    fun `a few pixels below the edge is free`() {
        assertEquals(SnapTarget.None, snapTargetFor(Point(800, SNAP_EDGE_PX + 1), area))
    }

    @Test
    fun `the side edges take half the screen`() {
        assertEquals(SnapTarget.LeftHalf, snapTargetFor(Point(3, 500), area))
        assertEquals(SnapTarget.RightHalf, snapTargetFor(Point(1917, 500), area))
    }

    @Test
    fun `a corner prefers the maximising gesture`() {
        assertEquals(SnapTarget.Maximize, snapTargetFor(Point(1, 1), area))
        assertEquals(SnapTarget.Maximize, snapTargetFor(Point(1919, 1), area))
    }

    @Test
    fun `a work area offset by a panel still snaps`() {
        val offsetArea = Rectangle(64, 0, 1856, 1032)
        assertEquals(SnapTarget.LeftHalf, snapTargetFor(Point(66, 400), offsetArea))
        // Behind the panel the work area's left edge is still within reach.
        assertEquals(SnapTarget.LeftHalf, snapTargetFor(Point(0, 400), offsetArea))
        assertEquals(SnapTarget.None, snapTargetFor(Point(200, 400), offsetArea))
    }

    @Test
    fun `an empty work area never snaps`() {
        assertEquals(SnapTarget.None, snapTargetFor(Point(10, 10), Rectangle(0, 0, 0, 0)))
    }

    @Test
    fun `halves cover the work area`() {
        val left = snapBounds(SnapTarget.LeftHalf, area)!!
        val right = snapBounds(SnapTarget.RightHalf, area)!!
        assertEquals(Rectangle(0, 0, 960, 1032), left)
        assertEquals(Rectangle(960, 0, 960, 1032), right)
        assertEquals(area.width, left.width + right.width)
    }

    @Test
    fun `an odd width does not leave a gap on the right`() {
        val odd = Rectangle(0, 0, 1921, 1032)
        val left = snapBounds(SnapTarget.LeftHalf, odd)!!
        val right = snapBounds(SnapTarget.RightHalf, odd)!!
        assertEquals(1921, left.width + right.width)
        assertEquals(1921, right.x + right.width)
    }

    @Test
    fun `maximizing is a window state, not a rectangle`() {
        assertNull(snapBounds(SnapTarget.Maximize, area))
        assertNull(snapBounds(SnapTarget.None, area))
    }

    @Test
    fun `the snap threshold tolerance is respected`() {
        assertEquals(SnapTarget.Maximize, snapTargetFor(Point(800, 20), area, edgeThresholdPx = 24))
        assertEquals(SnapTarget.None, snapTargetFor(Point(800, 20), area, edgeThresholdPx = 4))
        assertEquals(SnapTarget.Maximize, snapTargetFor(Point(800, -5), area, edgeThresholdPx = 24))
    }

    @Test
    fun `the screen bounds are only used through the work area`() {
        // A pointer inside the taskbar strip is outside the work area; it must not snap by
        // accident just because it is inside the screen bounds.
        assertEquals(SnapTarget.None, snapTargetFor(Point(800, 1050), area))
        assertEquals(screen.height, 1080)
    }
}
