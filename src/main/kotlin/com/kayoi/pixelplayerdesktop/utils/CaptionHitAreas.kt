package com.kayoi.pixelplayerdesktop.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect

/**
 * The caption buttons a window can carry, named after the non-client hit codes they map to.
 *
 * These are not app actions: Windows decides what a point on a window means through
 * `WM_NCHITTEST`, and a point answered with one of these codes is a *caption button* to the
 * whole shell — it gets the hover feedback, the snap layouts flyout on maximize, the system
 * menu on right-click and the keyboard behaviour that no client-drawn button can ask for.
 */
enum class CaptionButton {
    Minimize,
    Maximize,
    Close
}

/**
 * Where the caption buttons currently are, in window-client pixels.
 *
 * Compose owns the layout, so the rects come from the composed controls; the native window
 * procedure only reads them. The two run on the same thread, so plain fields are enough; the
 * hit test is a pointer-position query, not a state machine.
 *
 * [hovered] is the one piece of state that flows the other way: while a point is a caption
 * button Windows reports it as non-client, so Compose never sees the hover itself. The
 * procedure publishes it here and the buttons read it back to keep their highlight.
 */
class CaptionHitAreas {

    private var minimize: Rect? = null
    private var maximize: Rect? = null
    private var close: Rect? = null

    /** The caption button under the pointer, as last reported by the window procedure. */
    var hovered: CaptionButton? by mutableStateOf(null)

    private val dragRegions = LinkedHashMap<Any, Rect>()
    private val exclusions = LinkedHashMap<Any, Rect>()

    /**
     * Publishes a region the frame may treat as its caption — a place where a press should
     * move the window — keyed so a recomposition replaces rather than accumulates it.
     */
    fun setDragRegion(key: Any, bounds: Rect) {
        val previous = dragRegions.put(key, bounds)
        if (previous != bounds) {
            frameTrace {
                "drag region ${bounds.left.toInt()},${bounds.top.toInt()} " +
                    "${bounds.width.toInt()}x${bounds.height.toInt()}"
            }
        }
    }

    fun removeDragRegion(key: Any) {
        dragRegions.remove(key)
    }

    /**
     * Publishes a region inside a drag region that must keep its own clicks (a search field, a
     * button). Without this the shell would treat it as caption and the control would go dead.
     */
    fun setExclusion(key: Any, bounds: Rect) {
        exclusions[key] = bounds
    }

    fun removeExclusion(key: Any) {
        exclusions.remove(key)
    }

    /** Whether a point is window chrome the frame owns, rather than UI. */
    fun isDragArea(x: Int, y: Int): Boolean {
        if (exclusions.values.any { it.covers(x, y) }) return false
        return dragRegions.values.any { it.covers(x, y) }
    }

    fun set(button: CaptionButton, bounds: Rect) {
        when (button) {
            CaptionButton.Minimize -> minimize = bounds
            CaptionButton.Maximize -> maximize = bounds
            CaptionButton.Close -> close = bounds
        }
    }

    /** Drops every rect, so a bar that left the composition stops claiming its points. */
    fun clear() {
        minimize = null
        maximize = null
        close = null
        hovered = null
    }

    /**
     * The caption button at a client-space point, or `null` when the point is not on one.
     *
     * Close is checked first: the three never overlap, but the destructive one must win if a
     * future layout ever lets their hit bands touch.
     */
    fun buttonAt(x: Int, y: Int): CaptionButton? {
        if (close?.covers(x, y) == true) return CaptionButton.Close
        if (maximize?.covers(x, y) == true) return CaptionButton.Maximize
        if (minimize?.covers(x, y) == true) return CaptionButton.Minimize
        return null
    }

    /** Whether [this] rect owns a point; right and bottom are open, like a layout bound. */
    private fun Rect.covers(x: Int, y: Int): Boolean =
        x >= left && x < right && y >= top && y < bottom
}

/** The `WM_NCHITTEST` code Windows expects for [this] button. */
val CaptionButton.hitCode: Long
    get() = when (this) {
        CaptionButton.Minimize -> 8L // HTMINBUTTON
        CaptionButton.Maximize -> 9L // HTMAXBUTTON
        CaptionButton.Close -> 20L // HTCLOSE
    }
