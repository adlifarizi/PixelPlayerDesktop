package com.kayoi.pixelplayerdesktop.utils

import java.awt.Dimension
import java.awt.Frame
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Window
import kotlin.math.roundToInt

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
     * Starts a drag at the current pointer position. Returns `false` when the window cannot
     * be dragged right now (a fullscreen window, for example), in which case the caller
     * should abandon the gesture.
     */
    fun begin(): Boolean

    /** Moves the window so it keeps the offset it had when [begin] was called. */
    fun update()

    /** Ends the drag and forgets the recorded origins. */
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
 * [canStart] is consulted once per gesture, and [restoreFromMaximized] is called when the
 * gesture begins on a maximized window: the window is put back to floating and the first
 * frame that reports it as restored re-anchors the grab, so the rest of the drag behaves like
 * any other.
 */
class AwtWindowDrag(
    private val window: Window,
    private val canStart: () -> Boolean = { true },
    private val restoreFromMaximized: () -> Unit = {}
) : WindowDrag {

    private var pointerOrigin: Point? = null
    private var windowOrigin: Point? = null

    /** Recorded when a drag on a maximized window triggers a restore. */
    private var restoreGrabOffset: Point? = null
    private var restoreSourceSize: Dimension? = null
    private var restoreDeadline = 0L

    override fun begin(): Boolean {
        if (!canStart()) return false
        val pointer = MouseInfo.getPointerInfo()?.location ?: return false
        pointerOrigin = Point(pointer)
        restoreGrabOffset = null
        restoreSourceSize = null

        if (isMaximized()) {
            // The window is pinned to the screen edges, so there is nothing to move yet: ask
            // for the restore and re-anchor once AWT reports the new frame.
            restoreGrabOffset = Point(pointer.x - window.x, pointer.y - window.y)
            restoreSourceSize = window.size
            restoreDeadline = System.currentTimeMillis() + RESTORE_TIMEOUT_MS
            windowOrigin = null
            runCatching(restoreFromMaximized)
            return true
        }

        windowOrigin = window.location
        return true
    }

    override fun update() {
        val startPointer = pointerOrigin ?: return
        val pointer = MouseInfo.getPointerInfo()?.location ?: return

        val grabOffset = restoreGrabOffset
        val sourceSize = restoreSourceSize
        if (grabOffset != null && sourceSize != null) {
            if (isMaximized()) {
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

        val startWindow = windowOrigin ?: return
        val target = Point(
            startWindow.x + (pointer.x - startPointer.x),
            startWindow.y + (pointer.y - startPointer.y)
        )
        if (window.location != target) {
            window.location = target
        }
    }

    override fun end() {
        pointerOrigin = null
        windowOrigin = null
        restoreGrabOffset = null
        restoreSourceSize = null
    }

    private fun isMaximized(): Boolean {
        val frame = window as? Frame ?: return false
        return (frame.extendedState and Frame.MAXIMIZED_BOTH) != 0
    }

    private companion object {
        /** A restore that has not landed by now is not going to; stop waiting for it. */
        const val RESTORE_TIMEOUT_MS = 600L
    }
}
