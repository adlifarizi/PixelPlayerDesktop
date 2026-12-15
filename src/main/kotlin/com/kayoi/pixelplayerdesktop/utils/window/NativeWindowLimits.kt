// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Window

import com.sun.jna.Callback
import com.sun.jna.CallbackReference
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer

private const val GWL_WNDPROC = -4
private const val WM_GETMINMAXINFO = 0x0024

// MINMAXINFO holds five POINTs: ptReserved, ptMaxSize, ptMaxPosition, ptMinTrackSize,
// ptMaxTrackSize. A POINT is two 32-bit ints, so ptMinTrackSize starts at byte 24 and
// ptMaxTrackSize at byte 32.
private const val MIN_TRACK_SIZE_X_OFFSET = 24L
private const val MIN_TRACK_SIZE_Y_OFFSET = 28L
private const val MAX_TRACK_SIZE_X_OFFSET = 32L
private const val MAX_TRACK_SIZE_Y_OFFSET = 36L

private interface User32WindowProc : Library {
    fun GetWindowLongPtrW(hWnd: Pointer, nIndex: Int): Pointer?
    fun SetWindowLongPtrW(hWnd: Pointer, nIndex: Int, newProc: Pointer): Pointer?
    fun CallWindowProcW(prevProc: Pointer, hWnd: Pointer, msg: Int, wParam: Long, lParam: Long): Long
}

private fun interface WindowProcCallback : Callback {
    fun callback(hWnd: Pointer, msg: Int, wParam: Long, lParam: Long): Long
}

/**
 * The tracking size the window procedure answers with. Held by reference so the limit can
 * be moved without installing a second window procedure.
 *
 * Both ends are held: the maximum is what a drag may grow the window to, and the minimum is
 * what stops a drag shrinking it below what the content can be. Answering only the maximum
 * leaves the minimum to whoever else replies, which is how a window could be dragged smaller
 * than the app's own floor and then be pushed back up to it later.
 */
private class TrackingSize(
    val minWidthPx: Int,
    val minHeightPx: Int,
    var maxWidthPx: Int,
    var maxHeightPx: Int
)

/**
 * Restores a window procedure installed by [limitNativeMaxTrackingSize].
 */
private class NativeMaxTrackingLimit(
    private val hwnd: Pointer,
    private val user32: User32WindowProc,
    private val previousProc: Pointer,
    private val callback: WindowProcCallback,
    private val size: TrackingSize
) : NativeTrackingLimit {
    override fun restore() {
        try {
            user32.SetWindowLongPtrW(hwnd, GWL_WNDPROC, previousProc)
        } catch (_: Throwable) {
        }
        callback.hashCode()
    }

    override fun updateMaxSize(maxWidthPx: Int, maxHeightPx: Int) {
        size.maxWidthPx = maxWidthPx
        size.maxHeightPx = maxHeightPx
    }
}

/**
 * Physically prevents the OS from dragging a window past the given size.
 *
 * AWT's `Window.maximumSize` is not honoured: it applies to neither programmatic nor
 * interactive resizes, so any limit set that way can be dragged straight through. Each
 * platform exposes a different hook for the equivalent constraint:
 *
 *  - Windows: subclass the window procedure and answer WM_GETMINMAXINFO, which the OS
 *    sends before applying a drag.
 *  - macOS: set the NSWindow's min/max size through AppKit.
 *  - Linux: publish ICCCM WM_NORMAL_HINTS, which the window manager enforces.
 *
 * Returns an opaque handle for [restoreNativeMaxTrackingSize], or null when the platform
 * hook is unavailable, in which case no drag limit applies.
 */
fun limitNativeMaxTrackingSize(
    window: Window,
    maxWidthPx: Int,
    maxHeightPx: Int,
    density: Double = 1.0,
    minWidthPx: Int = 0,
    minHeightPx: Int = 0
): Any? {
    return when {
        Platform.isWindows() -> limitWindowsTrackingSize(window, maxWidthPx, maxHeightPx, minWidthPx, minHeightPx)
        Platform.isMac() -> applyMacOsTrackingLimit(window, maxWidthPx, maxHeightPx)
        Platform.isLinux() -> applyLinuxTrackingLimit(window, maxWidthPx, maxHeightPx, density)
        else -> null
    }
}

private fun limitWindowsTrackingSize(
    window: Window,
    maxWidthPx: Int,
    maxHeightPx: Int,
    minWidthPx: Int,
    minHeightPx: Int
): Any? {
    val hwnd = try {
        Native.getComponentPointer(window)
    } catch (_: Throwable) {
        null
    } ?: return null

    val user32 = try {
        Native.load("user32", User32WindowProc::class.java)
    } catch (_: Throwable) {
        return null
    }

    val previousProc = try {
        user32.GetWindowLongPtrW(hwnd, GWL_WNDPROC)
    } catch (_: Throwable) {
        null
    } ?: return null

    val size = TrackingSize(minWidthPx, minHeightPx, maxWidthPx, maxHeightPx)

    val callback = WindowProcCallback { hWnd, msg, wParam, lParam ->
        if (msg == WM_GETMINMAXINFO && lParam != 0L) {
            val info = Pointer(lParam)
            if (size.minWidthPx > 0) info.setInt(MIN_TRACK_SIZE_X_OFFSET, size.minWidthPx)
            if (size.minHeightPx > 0) info.setInt(MIN_TRACK_SIZE_Y_OFFSET, size.minHeightPx)
            info.setInt(MAX_TRACK_SIZE_X_OFFSET, size.maxWidthPx)
            info.setInt(MAX_TRACK_SIZE_Y_OFFSET, size.maxHeightPx)
            0L
        } else {
            user32.CallWindowProcW(previousProc, hWnd, msg, wParam, lParam)
        }
    }

    return try {
        val installed = CallbackReference.getFunctionPointer(callback)
        val replaced = user32.SetWindowLongPtrW(hwnd, GWL_WNDPROC, installed)
        if (replaced == null) {
            null
        } else {
            NativeMaxTrackingLimit(hwnd, user32, previousProc, callback, size)
        }
    } catch (_: Throwable) {
        null
    }
}

fun restoreNativeMaxTrackingSize(handle: Any?) {
    (handle as? NativeTrackingLimit)?.restore()
}

/** Implemented by each platform's limit so it can be released generically. */
interface NativeTrackingLimit {
    fun restore()

    /**
     * Moves the cap without reinstalling the platform hook, so the window can be allowed to
     * grow (or forced back) while it is already on screen. Only constrains future drags:
     * a window already taller than the new cap has to be resized by the caller.
     */
    fun updateMaxSize(maxWidthPx: Int, maxHeightPx: Int)
}
