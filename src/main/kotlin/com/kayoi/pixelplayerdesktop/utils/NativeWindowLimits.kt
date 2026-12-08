package com.kayoi.pixelplayerdesktop.utils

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
// ptMaxTrackSize. A POINT is two 32-bit ints, so ptMaxTrackSize starts at byte 32.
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
 * Restores a window procedure installed by [limitNativeMaxTrackingSize].
 */
private class NativeMaxTrackingLimit(
    private val hwnd: Pointer,
    private val user32: User32WindowProc,
    private val previousProc: Pointer,
    private val callback: WindowProcCallback
) {
    fun restore() {
        try {
            user32.SetWindowLongPtrW(hwnd, GWL_WNDPROC, previousProc)
        } catch (_: Throwable) {
        }
        callback.hashCode()
    }
}

/**
 * Physically prevents the OS from dragging a window past the given size.
 *
 * AWT's `Window.maximumSize` is not honoured: it applies to neither programmatic nor
 * interactive resizes, so any limit set that way can be dragged straight through. Windows
 * does ask the window for its tracking limits through WM_GETMINMAXINFO immediately before
 * applying a drag, so the window procedure is subclassed just to answer that message. The
 * clamp happens inside the OS resize path, so the edge stops rather than springing back.
 *
 * Returns null when the platform, the window handle, or the hook is unavailable; callers
 * should keep whatever fallback they have.
 */
fun limitNativeMaxTrackingSize(window: Window, maxWidthPx: Int, maxHeightPx: Int): Any? {
    if (!Platform.isWindows()) return null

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

    val callback = WindowProcCallback { hWnd, msg, wParam, lParam ->
        if (msg == WM_GETMINMAXINFO && lParam != 0L) {
            val info = Pointer(lParam)
            info.setInt(MAX_TRACK_SIZE_X_OFFSET, maxWidthPx)
            info.setInt(MAX_TRACK_SIZE_Y_OFFSET, maxHeightPx)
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
            NativeMaxTrackingLimit(hwnd, user32, previousProc, callback)
        }
    } catch (_: Throwable) {
        null
    }
}

fun restoreNativeMaxTrackingSize(handle: Any?) {
    (handle as? NativeMaxTrackingLimit)?.restore()
}
