// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Insets
import java.awt.Point
import java.awt.Rectangle

/**
 * Where a dragged window would land if it were released now.
 *
 * The same zones a window manager offers for a native title bar drag: the top edge fills the
 * work area, the left and right edges take that half of it. [None] means the window is free
 * and follows the cursor.
 */
enum class SnapTarget {
    None,
    Maximize,
    LeftHalf,
    RightHalf
}

/** How close the pointer has to get to a work-area edge to pull the window into a zone. */
const val SNAP_EDGE_PX = 8

/** The usable part of a screen: its bounds without the taskbar/panel and dock insets. */
fun workArea(screenBounds: Rectangle, screenInsets: Insets): Rectangle = Rectangle(
    screenBounds.x + screenInsets.left,
    screenBounds.y + screenInsets.top,
    screenBounds.width - screenInsets.left - screenInsets.right,
    screenBounds.height - screenInsets.top - screenInsets.bottom
)

/**
 * Resolves the snap zone for a pointer position, preferring the top edge so the corners
 * behave like the maximising gesture rather than an arbitrary half.
 */
fun snapTargetFor(
    pointer: Point,
    area: Rectangle,
    edgeThresholdPx: Int = SNAP_EDGE_PX
): SnapTarget {
    if (area.width <= 0 || area.height <= 0) return SnapTarget.None
    val threshold = edgeThresholdPx.coerceAtLeast(0)
    val fromTop = pointer.y - area.y
    val fromLeft = pointer.x - area.x
    val fromRight = area.x + area.width - pointer.x
    return when {
        fromTop <= threshold -> SnapTarget.Maximize
        fromLeft <= threshold -> SnapTarget.LeftHalf
        fromRight <= threshold -> SnapTarget.RightHalf
        else -> SnapTarget.None
    }
}

/**
 * Bounds a window takes up for [target], or `null` when the zone is not a plain resize.
 *
 * Maximising is left to the window state rather than to a rectangle, so the window keeps the
 * difference between maximized and fullscreen (and whatever the platform does to the frame)
 * instead of this code inventing bounds for it.
 */
fun snapBounds(target: SnapTarget, area: Rectangle): Rectangle? = when (target) {
    SnapTarget.None, SnapTarget.Maximize -> null
    SnapTarget.LeftHalf -> Rectangle(
        area.x,
        area.y,
        area.width / 2,
        area.height
    )
    SnapTarget.RightHalf -> Rectangle(
        area.x + area.width / 2,
        area.y,
        area.width - area.width / 2,
        area.height
    )
}
