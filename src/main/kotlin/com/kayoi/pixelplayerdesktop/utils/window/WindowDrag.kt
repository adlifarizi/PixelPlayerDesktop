// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Dimension
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.Insets
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.Window
import kotlin.math.roundToInt

/**
 * The outcome of starting a drag.
 */
enum class DragStart {
    /** The window manager took the gesture over and is moving the window itself. */
    Native,

    /** The drag is being driven from here by following the pointer. */
    Managed,

    /** The window cannot be dragged right now; the caller should abandon the gesture. */
    Refused
}

/**
 * Moves a window along with the mouse.
 *
 * Compose reports pointer deltas in canvas pixels, while the window lives in AWT's screen
 * coordinate space; on Windows the two differ by the monitor scale. Rather than convert
 * between them, the drag keeps both ends of the measurement in AWT's space: the pointer
 * position is sampled from [MouseInfo] and only the difference from the position recorded
 * in [begin] is applied to the location the window had at that moment. That is the same
 * unit-safe approach Compose's own undecorated resizer uses.
 */
interface WindowDrag {
    /**
     * Starts a drag at the current pointer position and reports who owns the gesture from
     * here on.
     */
    fun begin(): DragStart

    /** Moves the window so it keeps the offset it had when [begin] was called. */
    fun update()

    /** Ends the drag and commits whatever snap zone the window is currently in. */
    fun end()
}

/**
 * Where a maximized window should be placed once a drag pulls it back to floating.
 *
 * A title bar drag on a maximized window is a restore followed by a move: the pointer has to
 * end up over the same place in the bar it grabbed, which means the horizontal position
 * follows the grab's fraction of the window width while the vertical one keeps the grab's
 * distance from the top edge. That is what the OS does, and it is why a window restored this
 * way does not jump under the cursor.
 *
 * @param pointer the pointer position at the moment of the restore, in screen coordinates.
 * @param grabOffset where inside the maximized window the drag started, relative to its
 *        top-left corner, in the same coordinates.
 * @param maximizedSize size of the window before the restore.
 * @param restoredSize size of the window after the restore.
 */
fun restoredDragLocation(
    pointer: Point,
    grabOffset: Point,
    maximizedSize: Dimension,
    restoredSize: Dimension
): Point {
    val fractionX = if (maximizedSize.width > 0) {
        (grabOffset.x.toFloat() / maximizedSize.width).coerceIn(0f, 1f)
    } else {
        0f
    }
    val x = pointer.x - (fractionX * restoredSize.width).roundToInt()
    val y = pointer.y - grabOffset.y
    return Point(x, y)
}

/**
 * [WindowDrag] for an AWT window.
 *
 * When [nativeMove] is supplied — the Windows frame that keeps the real frame and only hides
 * the caption — the drag is handed to the window manager, which brings the native snap
 * previews, the snap layouts flyout, the restore-then-move gesture for a maximized window and
 * the remembered restore position with it.
 *
 * Otherwise the drag is driven from here: it follows the cursor and implements the edge
 * gestures a native title bar has. When the pointer reaches the top of the work area the
 * window shows the maximized layout while the button is held, and releasing there maximizes
 * it; the left and right edges do the same with a half of the screen. Leaving a zone puts the
 * window back where it was, so the zone is a preview rather than a commitment until the drag
 * ends. The preview is the window itself: a separate always-on-top rectangle would either sit
 * under the cursor and swallow the drag, or need click-through support that does not exist
 * portably.
 *
 * [canStart] is consulted once per gesture, [restoreFromMaximized] is called when the gesture
 * begins on a maximized window, and [onMaximizeCommitted] is called when a drag released in
 * the top zone should leave the window maximized.
 */
class AwtWindowDrag(
    private val window: Window,
    private val canStart: () -> Boolean = { true },
    private val restoreFromMaximized: () -> Unit = {},
    private val onMaximizeCommitted: () -> Unit = {},
    private val edgeThresholdPx: Int = SNAP_EDGE_PX,
    /**
     * Whether the drag implements the work-area edge gestures. `false` for a window whose size
     * is the user's business: a mini player pulled to a screen edge must move there, not be
     * thrown into half the screen.
     */
    private val snapping: Boolean = true,
    /** Hands the gesture to the window manager; returns `false` when that is not possible. */
    private val nativeMove: (() -> Boolean)? = null
) : WindowDrag {

    private var pointerOrigin: Point? = null
    private var windowOrigin: Point? = null

    /** Recorded when a drag on a maximized window triggers a restore. */
    private var restoreGrabOffset: Point? = null
    private var restoreSourceSize: Dimension? = null
    private var restoreDeadline = 0L

    /** Bounds the window had before the live snap preview took it over. */
    private var freeBounds: Rectangle? = null
    private var snapTarget = SnapTarget.None

    override fun begin(): DragStart {
        if (!canStart()) return DragStart.Refused

        val pointer = MouseInfo.getPointerInfo()?.location ?: return DragStart.Refused
        pointerOrigin = Point(pointer)
        freeBounds = null
        snapTarget = SnapTarget.None
        restoreGrabOffset = null
        restoreSourceSize = null

        // The window manager handles a maximized window's restore-then-move itself, but only
        // from a real caption press; a move command cannot move a window that is pinned to the
        // work area. So a maximized window is restored here first, and the drag continues from
        // the restored bounds with the bar still under the pointer.
        if (isMaximized(window)) {
            restoreGrabOffset = Point(pointer.x - window.x, pointer.y - window.y)
            restoreSourceSize = window.size
            restoreDeadline = System.currentTimeMillis() + RESTORE_TIMEOUT_MS
            windowOrigin = null
            runCatching(restoreFromMaximized)
            frameTrace { "drag starts by restoring a maximized window" }
            return DragStart.Managed
        }

        // A floating window's drag is handed to the window manager: that is what brings the
        // snap previews, the snap layouts flyout and the platform's own move loop. The request
        // is queued, so it starts as soon as this handler returns and the window pump dispatches
        // it; there is nothing to observe yet, which is why the handover is taken on the call
        // having been accepted rather than on the window having moved.
        val move = nativeMove
        if (move != null) {
            if (runCatching(move).getOrDefault(false)) {
                frameTrace { "drag handed to the window manager" }
                return DragStart.Native
            }
            frameTrace { "window manager refused the drag; driving it from Compose" }
        } else {
            frameTrace { "drag driven from Compose (no native move hook)" }
        }

        pointerOrigin = Point(MouseInfo.getPointerInfo()?.location ?: pointer)
        windowOrigin = window.location
        return DragStart.Managed
    }

    override fun update() {
        val startPointer = pointerOrigin ?: return
        val pointer = MouseInfo.getPointerInfo()?.location ?: return

        val grabOffset = restoreGrabOffset
        val sourceSize = restoreSourceSize
        if (grabOffset != null && sourceSize != null) {
            if (isMaximized(window)) {
                if (System.currentTimeMillis() > restoreDeadline) end()
                return
            }
            // Restored: put the bar back under the pointer, then continue as a normal drag.
            val restored = window.size
            window.location = restoredDragLocation(pointer, grabOffset, sourceSize, restored)
            restoreGrabOffset = null
            restoreSourceSize = null
            pointerOrigin = Point(pointer)
            windowOrigin = window.location
            return
        }

        if (snapping && snapTarget != SnapTarget.None) {
            val next = snapTargetFor(pointer, workAreaAt(pointer), edgeThresholdPx)
            when {
                next == snapTarget -> Unit
                next == SnapTarget.None -> leaveSnap(pointer)
                else -> applySnap(next, pointer)
            }
            return
        }

        val startWindow = windowOrigin ?: return
        val target = Point(
            startWindow.x + (pointer.x - startPointer.x),
            startWindow.y + (pointer.y - startPointer.y)
        )
        if (window.location != target) {
            window.location = target
        }

        if (!snapping) return
        val zone = snapTargetFor(pointer, workAreaAt(pointer), edgeThresholdPx)
        if (zone != SnapTarget.None) {
            applySnap(zone, pointer)
        }
    }

    override fun end() {
        val committed = snapTarget
        pointerOrigin = null
        windowOrigin = null
        restoreGrabOffset = null
        restoreSourceSize = null
        snapTarget = SnapTarget.None
        freeBounds = null

        // A half-screen drop is already in place: the preview bounds are the result. The top
        // zone is a window state, not a rectangle, so the app is asked for it.
        if (committed == SnapTarget.Maximize) {
            runCatching(onMaximizeCommitted)
        }
    }

    private fun applySnap(target: SnapTarget, pointer: Point) {
        if (freeBounds == null) {
            freeBounds = window.bounds
        }
        snapTarget = target
        val area = workAreaAt(pointer)
        val bounds = snapBounds(target, area) ?: area
        if (window.bounds != bounds) {
            window.bounds = bounds
        }
    }

    private fun leaveSnap(pointer: Point) {
        freeBounds?.let { previous ->
            if (window.bounds != previous) {
                window.bounds = previous
            }
        }
        freeBounds = null
        snapTarget = SnapTarget.None
        // The window was pinned while the zone was active, so the follow offset has to be
        // taken again from where it landed.
        pointerOrigin = Point(pointer)
        windowOrigin = window.location
    }

    /** Work area of the screen the pointer is on, falling back to the window's own screen. */
    private fun workAreaAt(pointer: Point): Rectangle {
        val configuration = GraphicsEnvironment.getLocalGraphicsEnvironment()
            .screenDevices
            .firstOrNull { it.defaultConfiguration.bounds.contains(pointer) }
            ?.defaultConfiguration
            ?: window.graphicsConfiguration
            ?: return Rectangle(0, 0, 0, 0)
        val insets = try {
            Toolkit.getDefaultToolkit().getScreenInsets(configuration)
        } catch (_: Throwable) {
            Insets(0, 0, 0, 0)
        }
        return workArea(configuration.bounds, insets)
    }

    private companion object {
        /** A restore that has not landed by now is not going to; stop waiting for it. */
        const val RESTORE_TIMEOUT_MS = 600L
    }
}
