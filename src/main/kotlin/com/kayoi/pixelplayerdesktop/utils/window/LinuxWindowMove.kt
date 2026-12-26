// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Toolkit
import java.awt.Window

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLong
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.platform.unix.X11
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.NativeLongByReference
import com.sun.jna.ptr.PointerByReference

private const val X11_TOOLKIT_CLASS = "sun.awt.X11.XToolkit"
private const val NET_WM_MOVERESIZE_MOVE = 8L
private const val PRIMARY_BUTTON = 1L
private const val SOURCE_APPLICATION = 1L
private const val ONLY_IF_EXISTS = 1

private interface LinuxX11 : Library {
    fun XOpenDisplay(displayName: String?): X11.Display?
    fun XCloseDisplay(display: X11.Display): Int
    fun XDefaultRootWindow(display: X11.Display): X11.Window
    fun XInternAtom(display: X11.Display, name: String, onlyIfExists: Int): X11.Atom
    fun XGetWindowProperty(
        display: X11.Display,
        window: X11.Window,
        property: X11.Atom,
        longOffset: NativeLong,
        longLength: NativeLong,
        delete: Int,
        reqType: X11.Atom,
        actualType: X11.AtomByReference,
        actualFormat: IntByReference,
        nitems: NativeLongByReference,
        bytesAfter: NativeLongByReference,
        prop: PointerByReference
    ): Int
    fun XFree(data: Pointer): Int
    fun XQueryPointer(
        display: X11.Display,
        window: X11.Window,
        rootReturn: X11.WindowByReference,
        childReturn: X11.WindowByReference,
        rootX: IntByReference,
        rootY: IntByReference,
        winX: IntByReference,
        winY: IntByReference,
        maskReturn: IntByReference
    ): Int
    fun XSendEvent(
        display: X11.Display,
        window: X11.Window,
        propagate: Int,
        eventMask: NativeLong,
        event: X11.XEvent
    ): Int
    fun XFlush(display: X11.Display): Int
    fun XUngrabPointer(display: X11.Display, time: NativeLong): Int
    fun XSync(display: X11.Display, discard: Int): Int

    companion object {
        val INSTANCE: LinuxX11 by lazy { Native.load("X11", LinuxX11::class.java) }
    }
}

/**
 * Returns the callback [AwtWindowDrag] hands a title-bar drag to on Linux.
 *
 * The window stays undecorated because X11 has no equivalent of hiding only the caption of a
 * window the window manager still decorates. EWMH `_NET_WM_MOVERESIZE` is the client-side
 * decoration protocol that asks the window manager to run the move loop instead, bringing its
 * snap previews, tiling and restore-then-move gesture. Returns `null` outside Linux; when the
 * window manager does not advertise the protocol the callback reports failure and the drag
 * falls back to [AwtWindowDrag]'s own movement.
 */
fun createLinuxWindowManagerMove(window: Window): (() -> Boolean)? {
    if (!Platform.isLinux()) return null
    return { LinuxX11WindowManager.startMove(window) }
}

private object LinuxX11WindowManager {
    private val isSupported: Boolean by lazy {
        probeSupport().also { frameTrace { "Linux _NET_WM_MOVERESIZE supported=$it" } }
    }

    fun startMove(window: Window): Boolean {
        if (!isSupported || !window.isDisplayable) return false

        val x11 = runCatching { LinuxX11.INSTANCE }.getOrNull() ?: return false
        val windowId = runCatching { Native.getComponentID(window) }.getOrNull() ?: return false
        if (windowId == 0L) return false

        val display = runCatching { x11.XOpenDisplay(null) }.getOrNull() ?: return false
        return try {
            val target = X11.Window(windowId)
            val root = x11.XDefaultRootWindow(display)
            if (root.toLong() == 0L) return false

            val rootX = IntByReference()
            val rootY = IntByReference()
            val localX = IntByReference()
            val localY = IntByReference()
            val buttons = IntByReference()
            val hasPointer = x11.XQueryPointer(
                display,
                target,
                X11.WindowByReference(),
                X11.WindowByReference(),
                rootX,
                rootY,
                localX,
                localY,
                buttons
            ) != 0
            if (!hasPointer || (buttons.value and X11.Button1Mask) == 0) {
                frameTrace { "Linux move skipped: pointer=$hasPointer buttons=${buttons.value}" }
                return false
            }

            val atom = x11.XInternAtom(display, "_NET_WM_MOVERESIZE", ONLY_IF_EXISTS)
            if (atom.toLong() == 0L) return false

            // AWT's implicit grab from the press would make the window manager's own grab fail.
            if (!LinuxAwtPointerGrab.release()) {
                frameTrace { "Linux AWT pointer bridge unavailable; keeping Compose drag" }
                return false
            }

            val event = buildMoveResizeEvent(
                display = display,
                window = target,
                atom = atom,
                rootX = rootX.value,
                rootY = rootY.value,
                direction = NET_WM_MOVERESIZE_MOVE
            )
            val sent = x11.XSendEvent(
                display,
                root,
                propagate = 0,
                NativeLong((X11.SubstructureRedirectMask or X11.SubstructureNotifyMask).toLong()),
                event
            ) != 0
            x11.XFlush(display)
            if (!sent) frameTrace { "Linux _NET_WM_MOVERESIZE send failed" }
            sent
        } catch (error: Throwable) {
            frameTrace { "Linux native move failed: $error" }
            false
        } finally {
            runCatching { x11.XCloseDisplay(display) }
        }
    }

    private fun probeSupport(): Boolean {
        val toolkitName = runCatching {
            Toolkit.getDefaultToolkit().javaClass.name
        }.getOrNull()
        if (toolkitName != X11_TOOLKIT_CLASS) return false

        val x11 = runCatching { LinuxX11.INSTANCE }.getOrNull() ?: return false
        val display = runCatching { x11.XOpenDisplay(null) }.getOrNull() ?: return false
        return try {
            val root = x11.XDefaultRootWindow(display)
            if (root.toLong() == 0L) return false
            val moveResize = x11.XInternAtom(display, "_NET_WM_MOVERESIZE", ONLY_IF_EXISTS)
            if (moveResize.toLong() == 0L) return false
            val supported = x11.XInternAtom(display, "_NET_SUPPORTED", ONLY_IF_EXISTS)
            if (supported.toLong() == 0L) return false
            hasAtom(x11, display, root, supported, moveResize)
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { x11.XCloseDisplay(display) }
        }
    }

    private fun hasAtom(
        x11: LinuxX11,
        display: X11.Display,
        root: X11.Window,
        property: X11.Atom,
        atom: X11.Atom
    ): Boolean {
        val actualType = X11.AtomByReference()
        val actualFormat = IntByReference()
        val count = NativeLongByReference()
        val remaining = NativeLongByReference()
        val data = PointerByReference()
        val status = x11.XGetWindowProperty(
            display,
            root,
            property,
            NativeLong(0),
            NativeLong(4096),
            delete = 0,
            X11.XA_ATOM,
            actualType,
            actualFormat,
            count,
            remaining,
            data
        )
        try {
            if (status != X11.Success ||
                actualType.value?.toLong() != X11.XA_ATOM.toLong() ||
                actualFormat.value != 32
            ) {
                return false
            }
            val values = data.value ?: return false
            val stride = NativeLong.SIZE.toLong()
            for (index in 0 until count.value.toInt()) {
                if (values.getNativeLong(index * stride).toLong() == atom.toLong()) return true
            }
            return false
        } finally {
            data.value?.let { runCatching { x11.XFree(it) } }
        }
    }

    private fun buildMoveResizeEvent(
        display: X11.Display,
        window: X11.Window,
        atom: X11.Atom,
        rootX: Int,
        rootY: Int,
        direction: Long
    ): X11.XEvent {
        val event = X11.XEvent()
        event.type = X11.ClientMessage
        event.setType(X11.XClientMessageEvent::class.java)
        val message = event.xclient
        message.type = X11.ClientMessage
        message.serial = NativeLong(0)
        message.send_event = 1
        message.display = display
        message.window = window
        message.message_type = atom
        message.format = 32
        message.data.setType("l")
        message.data.l[0] = NativeLong(rootX.toLong())
        message.data.l[1] = NativeLong(rootY.toLong())
        message.data.l[2] = NativeLong(direction)
        message.data.l[3] = NativeLong(PRIMARY_BUTTON)
        message.data.l[4] = NativeLong(SOURCE_APPLICATION)
        return event
    }
}

/**
 * Releases AWT's implicit X11 pointer grab before the move request is sent.
 *
 * The `sun.awt.X11` bridge needs the module opens configured for the application's JVM in
 * `build.gradle.kts`; without them the drag simply stays on the Compose implementation.
 */
private object LinuxAwtPointerGrab {
    private val bridge: Bridge? by lazy { runCatching { Bridge() }.getOrNull() }

    fun release(): Boolean = runCatching { bridge?.release() == true }.getOrDefault(false)

    private class Bridge {
        private val toolkit = Toolkit.getDefaultToolkit().javaClass.also {
            check(it.name == X11_TOOLKIT_CLASS)
        }
        private val getDisplay = toolkit.getMethod("getDisplay").apply { check(trySetAccessible()) }
        private val lock = toolkit.getMethod("awtLock").apply { check(trySetAccessible()) }
        private val unlock = toolkit.getMethod("awtUnlock").apply { check(trySetAccessible()) }
        private val ungrab = Class.forName("sun.awt.X11.XBaseWindow")
            .getMethod("ungrabInput")
            .apply { check(trySetAccessible()) }

        private fun display(): X11.Display = X11.Display().apply {
            pointer = Pointer(getDisplay.invoke(null) as Long)
        }

        private fun <T> locked(block: (X11.Display) -> T): T {
            lock.invoke(null)
            try {
                return block(display())
            } finally {
                unlock.invoke(null)
            }
        }

        fun release(): Boolean = locked { display ->
            ungrab.invoke(null)
            LinuxX11.INSTANCE.XUngrabPointer(display, NativeLong(0))
            LinuxX11.INSTANCE.XSync(display, discard = 0)
            true
        }
    }
}
