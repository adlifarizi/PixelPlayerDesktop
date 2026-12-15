// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Window

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.platform.unix.X11

/**
 * macOS: constrain the NSWindow through AppKit.
 *
 * The AWT window number is the NSWindow's `windowNumber`, so the window object is obtained
 * with `-[NSApplication windowWithWindowNumber:]`. `setMinSize:` and `setMaxSize:` take an
 * NSSize by value; on 64-bit macOS NSSize is two CGFloats (doubles), passed in registers,
 * which is what the two-double JNA signature below produces.
 *
 * Returns null when AppKit cannot be reached, in which case no drag limit is applied.
 */
private const val MAC_UNCONSTRAINED = 100_000.0

private interface MacObjC : Library {
    fun sel_registerName(name: String): Pointer
    fun objc_getClass(name: String): Pointer?
    fun objc_msgSend(receiver: Pointer?, selector: Pointer): Pointer?
}

private interface MacAppKit : Library {
    fun objc_msgSend_longArg(receiver: Pointer, selector: Pointer, arg: Long): Pointer?
    fun objc_msgSend_doubleDouble(receiver: Pointer, selector: Pointer, a: Double, b: Double)
}

private class MacOsTrackingLimit(
    private val nsWindow: Pointer,
    private val appKit: MacAppKit,
    private val selSetMaxSize: Pointer
) : NativeTrackingLimit {
    override fun restore() {
        try {
            appKit.objc_msgSend_doubleDouble(nsWindow, selSetMaxSize, MAC_UNCONSTRAINED, MAC_UNCONSTRAINED)
        } catch (_: Throwable) {
        }
    }

    override fun updateMaxSize(maxWidthPx: Int, maxHeightPx: Int) {
        try {
            appKit.objc_msgSend_doubleDouble(
                nsWindow,
                selSetMaxSize,
                maxWidthPx.toDouble(),
                maxHeightPx.toDouble()
            )
        } catch (_: Throwable) {
        }
    }
}

internal fun applyMacOsTrackingLimit(window: Window, maxWidthPx: Int, maxHeightPx: Int): Any? {
    if (!Platform.isMac()) return null

    val windowNumber = try {
        Native.getWindowID(window)
    } catch (_: Throwable) {
        return null
    }
    if (windowNumber <= 0L) return null

    val objc = try {
        Native.load("objc", MacObjC::class.java)
    } catch (_: Throwable) {
        return null
    }
    val nsApplicationClass = try {
        objc.objc_getClass("NSApplication")
    } catch (_: Throwable) {
        null
    } ?: return null

    val appKit = try {
        Native.load("AppKit", MacAppKit::class.java)
    } catch (_: Throwable) {
        return null
    }

    return try {
        val selSharedApplication = objc.sel_registerName("sharedApplication")
        val selWindowWithNumber = objc.sel_registerName("windowWithWindowNumber:")
        val selSetMinSize = objc.sel_registerName("setMinSize:")
        val selSetMaxSize = objc.sel_registerName("setMaxSize:")

        val shared = objc.objc_msgSend(nsApplicationClass, selSharedApplication) ?: return null
        val nsWindow = appKit.objc_msgSend_longArg(shared, selWindowWithNumber, windowNumber) ?: return null

        appKit.objc_msgSend_doubleDouble(
            nsWindow,
            selSetMinSize,
            MINI_PLAYER_MIN_WIDTH_DP.toDouble(),
            MINI_PLAYER_MIN_HEIGHT_DP.toDouble()
        )
        appKit.objc_msgSend_doubleDouble(
            nsWindow,
            selSetMaxSize,
            maxWidthPx.toDouble(),
            maxHeightPx.toDouble()
        )
        MacOsTrackingLimit(nsWindow, appKit, selSetMaxSize)
    } catch (_: Throwable) {
        null
    }
}

/**
 * Linux/X11: publish tracking limits through the ICCCM `WM_NORMAL_HINTS` property.
 *
 * `XSetWMNormalHints` is not bound in JNA, so the property is written directly from the
 * struct produced by [IcccmSizeHints]. Window managers read that property and stop the
 * drag at the advertised maximum, so the limit is honoured by the compositor rather than
 * by a post-hoc resize correction.
 *
 * Returns null when there is no X display or the window id is unavailable.
 */
internal fun applyLinuxTrackingLimit(window: Window, maxWidthPx: Int, maxHeightPx: Int, density: Double): Any? {
    if (!Platform.isLinux()) return null

    val x11 = try {
        Native.load("X11", X11::class.java)
    } catch (_: Throwable) {
        return null
    }

    val display = try {
        x11.XOpenDisplay(null)
    } catch (_: Throwable) {
        null
    } ?: return null

    return try {
        val windowId = try {
            Native.getWindowID(window)
        } catch (_: Throwable) {
            -1L
        }
        if (windowId <= 0L) return null

        val hintsAtom = x11.XInternAtom(display, "WM_NORMAL_HINTS", true) ?: return null

        publishX11Hints(x11, display, windowId, hintsAtom, density, maxWidthPx, maxHeightPx)
        X11TrackingLimit(x11, display, windowId, hintsAtom, density)
    } catch (_: Throwable) {
        null
    }
}

private fun publishX11Hints(
    x11: X11,
    display: X11.Display,
    windowId: Long,
    hintsAtom: X11.Atom,
    density: Double,
    maxWidthPx: Int,
    maxHeightPx: Int
) {
    val longSize = if (Native.LONG_SIZE >= 8) 8 else 4
    val fields = IcccmSizeHints.layout(
        minWidth = (MINI_PLAYER_MIN_WIDTH_DP * density).toInt(),
        minHeight = (MINI_PLAYER_MIN_HEIGHT_DP * density).toInt(),
        maxWidth = maxWidthPx,
        maxHeight = maxHeightPx
    )
    val bytes = IcccmSizeHints.toPropertyBytes(fields, longSize)

    val memory = Memory(bytes.size.toLong())
    memory.write(0L, bytes, 0, bytes.size)

    x11.XChangeProperty(
        display,
        X11.Window(windowId),
        hintsAtom,
        X11.XA_CARDINAL,
        32,
        X11.PropModeReplace,
        memory,
        fields.size
    )
    x11.XFlush(display)
}

/** The hints live on the window, so disposing the window removes them; nothing to undo. */
private class X11TrackingLimit(
    private val x11: X11,
    private val display: X11.Display,
    private val windowId: Long,
    private val hintsAtom: X11.Atom,
    private val density: Double
) : NativeTrackingLimit {
    override fun restore() {}

    override fun updateMaxSize(maxWidthPx: Int, maxHeightPx: Int) {
        try {
            publishX11Hints(x11, display, windowId, hintsAtom, density, maxWidthPx, maxHeightPx)
        } catch (_: Throwable) {
        }
    }
}
