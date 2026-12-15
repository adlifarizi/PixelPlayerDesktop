// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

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
 * What a window's frames have published as their own, in window-client pixels.
 *
 * Compose owns the layout, so the rects come from the composed bars; the native window
 * procedure only reads them. The two run on the same thread, so plain fields are enough; the
 * hit test is a pointer-position query, not a state machine.
 *
 * A window can have more than one bar that knows how to be a title bar — the main bar and the
 * expanded player's header both do, and one is drawn over the other. Each bar publishes into
 * its own [Surface] under an owner token ([com.kayoi.pixelplayerdesktop.presentation.components.LocalCaptionOwner]),
 * and only the surface registered last answers the hit test. That is what makes the bar on top
 * the one the pointer is really over.
 *
 * [hovered] is the one piece of state that flows the other way: while a point is a caption
 * button Windows reports it as non-client, so Compose never sees the hover itself. The
 * procedure publishes it here and the buttons read it back to keep their highlight.
 */
class CaptionHitAreas {

    /** Everything one bar claims: where it drags, what it carves out of that, its buttons. */
    private class Surface {
        val dragRegions = LinkedHashMap<Any, Rect>()
        val exclusions = LinkedHashMap<Any, Rect>()
        val buttons = LinkedHashMap<CaptionButton, Rect>()

        val isEmpty: Boolean
            get() = dragRegions.isEmpty() && exclusions.isEmpty() && buttons.isEmpty()
    }

    /**
     * Insertion order is the answer to "which bar is on top": the surface registered last is
     * the one covering the window, because the screen that covers composes after the one it
     * covers. Publishing again deliberately does not move a surface to the front — a window
     * resize relayouts the covered bar too, and that must not hand it the caption back.
     */
    private val surfaces = LinkedHashMap<Any, Surface>()

    /** The caption button under the pointer, as last reported by the window procedure. */
    var hovered: CaptionButton? by mutableStateOf(null)

    private val active: Surface? get() = surfaces.values.lastOrNull()

    private fun surfaceOf(owner: Any): Surface = surfaces.getOrPut(owner) { Surface() }

    private inline fun edit(owner: Any, block: (Surface) -> Unit) {
        val surface = surfaces[owner] ?: return
        block(surface)
        // A bar that has published nothing is not a surface any more: dropping it here is what
        // hands the caption back to whatever it was covering.
        if (surface.isEmpty) surfaces.remove(owner)
    }

    /**
     * Publishes a region the frame may treat as its caption — a place where a press should
     * move the window — keyed so a recomposition replaces rather than accumulates it.
     */
    fun setDragRegion(owner: Any, key: Any, bounds: Rect) {
        val region = surfaceOf(owner).dragRegions
        if (region.put(key, bounds) != bounds) {
            frameTrace {
                "drag region ${bounds.left.toInt()},${bounds.top.toInt()} " +
                    "${bounds.width.toInt()}x${bounds.height.toInt()}"
            }
        }
    }

    fun removeDragRegion(owner: Any, key: Any) = edit(owner) { it.dragRegions.remove(key) }

    /**
     * Publishes a region inside a drag region that must keep its own clicks (a search field, a
     * button). Without this the shell would treat it as caption and the control would go dead.
     */
    fun setExclusion(owner: Any, key: Any, bounds: Rect) {
        surfaceOf(owner).exclusions[key] = bounds
    }

    fun removeExclusion(owner: Any, key: Any) = edit(owner) { it.exclusions.remove(key) }

    fun set(owner: Any, button: CaptionButton, bounds: Rect) {
        surfaceOf(owner).buttons[button] = bounds
    }

    fun remove(owner: Any, button: CaptionButton) = edit(owner) { it.buttons.remove(button) }

    /** Drops one bar's buttons, for a pill that is being composed again elsewhere. */
    fun removeButtons(owner: Any) = edit(owner) { it.buttons.clear() }

    /** Whether a point is window chrome the frame owns, rather than UI. */
    fun isDragArea(x: Int, y: Int): Boolean {
        val surface = active ?: return false
        if (surface.exclusions.values.any { it.covers(x, y) }) return false
        return surface.dragRegions.values.any { it.covers(x, y) }
    }

    /**
     * The caption button at a client-space point, or `null` when the point is not on one.
     *
     * Close is checked first: the three never overlap, but the destructive one must win if a
     * future layout ever lets their hit bands touch.
     */
    fun buttonAt(x: Int, y: Int): CaptionButton? {
        val buttons = active?.buttons ?: return null
        if (buttons[CaptionButton.Close]?.covers(x, y) == true) return CaptionButton.Close
        if (buttons[CaptionButton.Maximize]?.covers(x, y) == true) return CaptionButton.Maximize
        if (buttons[CaptionButton.Minimize]?.covers(x, y) == true) return CaptionButton.Minimize
        return null
    }

    /** Drops every claim, for a window whose chrome is going away. */
    fun clear() {
        surfaces.clear()
        hovered = null
    }

    /** Whether [owner] has published anything at all. */
    fun hasSurface(owner: Any): Boolean = surfaces.containsKey(owner)

    /** The owner currently answering the hit test, for tests and the frame trace. */
    val activeOwner: Any? get() = surfaces.keys.lastOrNull()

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
