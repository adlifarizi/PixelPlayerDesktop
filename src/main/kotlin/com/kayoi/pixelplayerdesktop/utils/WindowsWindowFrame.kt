package com.kayoi.pixelplayerdesktop.utils

import com.sun.jna.Callback
import com.sun.jna.CallbackReference
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import java.awt.Window

private const val GWL_WNDPROC = -4

private const val WM_NCCALCSIZE = 0x0083
private const val WM_NCHITTEST = 0x0084
private const val WM_NCLBUTTONDOWN = 0x00A1
private const val HTCAPTION = 2

private const val HTCLIENT = 1L
private const val HTLEFT = 10L
private const val HTRIGHT = 11L
private const val HTTOP = 12L
private const val HTTOPLEFT = 13L
private const val HTTOPRIGHT = 14L
private const val HTBOTTOM = 15L
private const val HTBOTTOMLEFT = 16L
private const val HTBOTTOMRIGHT = 17L


private const val SWP_NOSIZE = 0x0001
private const val SWP_NOMOVE = 0x0002
private const val SWP_NOZORDER = 0x0004
private const val SWP_NOACTIVATE = 0x0010
private const val SWP_FRAMECHANGED = 0x0020

private const val DWMWA_WINDOW_CORNER_PREFERENCE = 33
private const val DWMWCP_ROUND = 2
private const val DWMWA_BORDER_COLOR = 34
private const val DWMWA_COLOR_NONE = 0xFFFFFFFE.toInt()

// System metrics giving the frame padding a maximized window hangs off the screen by.
private const val SM_CXSIZEFRAME = 32
private const val SM_CYSIZEFRAME = 33
private const val SM_CXPADDEDBORDER = 92

private interface User32Frame : Library {
    fun GetWindowLongPtrW(hWnd: Pointer, nIndex: Int): Pointer?
    fun SetWindowLongPtrW(hWnd: Pointer, nIndex: Int, newProc: Pointer): Pointer?
    fun CallWindowProcW(prevProc: Pointer, hWnd: Pointer, msg: Int, wParam: Long, lParam: Long): Long
    fun DefWindowProcW(hWnd: Pointer, msg: Int, wParam: Long, lParam: Long): Long
    fun SetWindowPos(hWnd: Pointer, after: Pointer?, x: Int, y: Int, cx: Int, cy: Int, flags: Int): Boolean
    fun GetWindowRect(hWnd: Pointer, rect: Pointer): Boolean
    fun IsZoomed(hWnd: Pointer): Boolean
    fun GetSystemMetrics(index: Int): Int
    fun GetCursorPos(point: Pointer): Boolean
    fun ScreenToClient(hWnd: Pointer, point: Pointer): Boolean
    fun ReleaseCapture(): Boolean
    fun SendMessageW(hWnd: Pointer, msg: Int, wParam: Long, lParam: Long): Long
}

private interface DwmFrame : Library {
    fun DwmSetWindowAttribute(hwnd: Pointer, attribute: Int, value: Pointer, size: Int): Int
}

private fun interface FrameWindowProcCallback : Callback {
    fun callback(hWnd: Pointer, msg: Int, wParam: Long, lParam: Long): Long
}

/**
 * `true` when this build can turn the window into a real Windows frame with a hidden caption.
 *
 * The window keeps every frame behaviour the OS implements — native drag with snap previews
 * and the snap layouts flyout, the maximize/restore animation, DWM shadow and rounded
 * corners, the resize border — and only the caption is removed, by answering WM_NCCALCSIZE
 * with "the whole window is client area". That is the same shape Electron, Chrome and every
 * other custom-title-bar app has on Windows, and it is why their drag feels native: the drag
 * really is native, started with WM_NCLBUTTONDOWN/HTCAPTION.
 */
val isWindowsNativeFrameSupported: Boolean = Platform.isWindows()

/**
 * Hides the caption of [window], keeping the rest of the frame.
 *
 * Must be called before the window is shown for the first time, which is what Compose's
 * composition does: the content (and this effect) run before the frame is made visible.
 *
 * @return an opaque handle for [releaseWindowsWindowFrame], or `null` when the platform hook
 *         is unavailable. A null handle means the caller should keep the undecorated window
 *         and its Compose-side drag instead.
 */
fun installWindowsWindowFrame(window: Window): Any? {
    if (!isWindowsNativeFrameSupported) return null

    val user32 = try {
        Native.load("user32", User32Frame::class.java)
    } catch (_: Throwable) {
        return null
    }
    val hwnd = try {
        Native.getComponentPointer(window)
    } catch (_: Throwable) {
        null
    } ?: return null

    val previousProc = try {
        user32.GetWindowLongPtrW(hwnd, GWL_WNDPROC)
    } catch (_: Throwable) {
        null
    } ?: return null

    val callback = FrameWindowProcCallback { hWnd, msg, wParam, lParam ->
        when (msg) {
            // Answering 0 leaves the client area equal to the window rect, so the caption is
            // never drawn and Compose owns the whole window. A maximized framed window is
            // positioned with its frame hanging off the screen edges, so there the client is
            // pulled back in by exactly that frame padding; the visible area then covers the
            // work area and nothing more.
            WM_NCCALCSIZE -> if (wParam != 0L) {
                applyMaximizedClientInset(user32, hWnd, lParam)
                0L
            } else {
                callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
            }

            // A caption drag request has to reach DefWindowProc, which is what enters the
            // window manager's move loop. AWT's own procedure sits in front of it in the chain
            // and answers this message without moving the window, so it is passed straight
            // through instead.
            WM_NCLBUTTONDOWN -> if (wParam == HTCAPTION.toLong()) {
                runCatching { user32.DefWindowProcW(hWnd, msg, wParam, lParam) }.getOrDefault(0L)
            } else {
                callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
            }

            // With the client area covering the whole window, nothing reports the frame's edge
            // band as a resize border any more, so the window would lose the ability to be
            // resized by its edges. The band is restored here: AWT answers every point as
            // HTCLIENT, and the outer frame width is turned back into the matching resize
            // cursor, which the window manager then drags natively.
            WM_NCHITTEST -> {
                val result = callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
                if (result != HTCLIENT) {
                    result
                } else {
                    resizeHitTest(user32, hWnd, lParam) ?: result
                }
            }

            else -> callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
        }
    }

    return try {
        val installed = CallbackReference.getFunctionPointer(callback)
        val replaced = user32.SetWindowLongPtrW(hwnd, GWL_WNDPROC, installed)
        if (replaced == null) {
            null
        } else {
            // Recalculate the non-client area now that the new procedure is in place, otherwise
            // the window keeps the caption geometry it was created with until the next resize.
            user32.SetWindowPos(
                hwnd,
                null,
                0, 0, 0, 0,
                SWP_NOMOVE or SWP_NOSIZE or SWP_NOZORDER or SWP_NOACTIVATE or SWP_FRAMECHANGED
            )
            applyDwmFrameStyle(hwnd)
            NativeFrameHandle(hwnd, user32, previousProc, callback)
        }
    } catch (_: Throwable) {
        null
    }
}

/** Restores the window procedure installed by [installWindowsWindowFrame]. */
fun releaseWindowsWindowFrame(handle: Any?) {
    (handle as? NativeFrameHandle)?.release()
}

/**
 * Starts the window manager's own move loop, which is what gives a custom title bar its
 * native drag: snapping to the work area edges with the ghost preview, the snap layouts
 * flyout at the top edge, the restore-then-move gesture for a maximized window, and the
 * restored position memory. The call blocks until the drag ends.
 *
 * Safe to call from a pointer handler: it is the same thing WinForms and every other
 * custom-frame toolkit does on a title-bar mouse-down.
 */
fun startNativeWindowMove(window: Window): Boolean {
    if (!isWindowsNativeFrameSupported) return false

    val user32 = try {
        Native.load("user32", User32Frame::class.java)
    } catch (_: Throwable) {
        return false
    }
    val hwnd = try {
        Native.getComponentPointer(window)
    } catch (_: Throwable) {
        null
    } ?: return false

    return try {
        val point = Memory(8)
        user32.GetCursorPos(point)
        user32.ScreenToClient(hwnd, point)
        val x = point.getInt(0L).toLong() and 0xFFFF
        val y = point.getInt(4L).toLong() and 0xFFFF
        user32.ReleaseCapture()
        user32.SendMessageW(hwnd, WM_NCLBUTTONDOWN, HTCAPTION.toLong(), (y shl 16) or x)
        true
    } catch (_: Throwable) {
        false
    }
}

private fun callPrevious(
    user32: User32Frame,
    previousProc: Pointer,
    hWnd: Pointer,
    msg: Int,
    wParam: Long,
    lParam: Long
): Long = try {
    user32.CallWindowProcW(previousProc, hWnd, msg, wParam, lParam)
} catch (_: Throwable) {
    0L
}

private fun applyMaximizedClientInset(user32: User32Frame, hwnd: Pointer, lParam: Long) {
    if (lParam == 0L) return
    val isZoomed = runCatching { user32.IsZoomed(hwnd) }.getOrDefault(false)
    if (!isZoomed) return

    // The frame padding a maximized window hangs off the screen by: the sizing frame plus the
    // padded border Windows 10+ adds around it.
    val frameX = runCatching {
        user32.GetSystemMetrics(SM_CXSIZEFRAME) + user32.GetSystemMetrics(SM_CXPADDEDBORDER)
    }.getOrDefault(0)
    val frameY = runCatching {
        user32.GetSystemMetrics(SM_CYSIZEFRAME) + user32.GetSystemMetrics(SM_CXPADDEDBORDER)
    }.getOrDefault(0)
    if (frameX <= 0 && frameY <= 0) return

    val clientRect = try {
        Pointer(lParam)
    } catch (_: Throwable) {
        return
    }
    // rgrc[0] is the proposed window rectangle, left/top/right/bottom at 0/4/8/12.
    clientRect.setInt(0L, clientRect.getInt(0L) + frameX)
    clientRect.setInt(4L, clientRect.getInt(4L) + frameY)
    clientRect.setInt(8L, clientRect.getInt(8L) - frameX)
    clientRect.setInt(12L, clientRect.getInt(12L) - frameY)
}

/**
 * The resize border code for a point on the window edge, or `null` when the point is not on
 * it.
 *
 * Only meaningful while the window floats: a maximized window has no edge left on screen.
 */
private fun resizeHitTest(user32: User32Frame, hwnd: Pointer, lParam: Long): Long? {
    val isZoomed = runCatching { user32.IsZoomed(hwnd) }.getOrDefault(false)
    if (isZoomed) return null

    val borderX = runCatching {
        user32.GetSystemMetrics(SM_CXSIZEFRAME) + user32.GetSystemMetrics(SM_CXPADDEDBORDER)
    }.getOrDefault(0)
    val borderY = runCatching {
        user32.GetSystemMetrics(SM_CYSIZEFRAME) + user32.GetSystemMetrics(SM_CXPADDEDBORDER)
    }.getOrDefault(0)
    if (borderX <= 0 || borderY <= 0) return null

    val rect = Memory(16)
    val hasRect = runCatching { user32.GetWindowRect(hwnd, rect) }.getOrDefault(false)
    if (!hasRect) return null

    val left = rect.getInt(0L)
    val top = rect.getInt(4L)
    val right = rect.getInt(8L)
    val bottom = rect.getInt(12L)

    // WM_NCHITTEST packs the pointer position as two signed 16-bit values.
    val x = (lParam and 0xFFFF).toShort().toInt()
    val y = ((lParam shr 16) and 0xFFFF).toShort().toInt()

    val atLeft = x - left <= borderX
    val atRight = right - x <= borderX
    val atTop = y - top <= borderY
    val atBottom = bottom - y <= borderY

    return when {
        atTop && atLeft -> HTTOPLEFT
        atTop && atRight -> HTTOPRIGHT
        atBottom && atLeft -> HTBOTTOMLEFT
        atBottom && atRight -> HTBOTTOMRIGHT
        atLeft -> HTLEFT
        atRight -> HTRIGHT
        atTop -> HTTOP
        atBottom -> HTBOTTOM
        else -> null
    }
}

/**
 * Lets DWM round the frame like any other Windows 11 window, and drops the accent border DWM
 * would otherwise draw around a framed window and that this app does not have a use for.
 */
private fun applyDwmFrameStyle(hwnd: Pointer) {
    val dwm = try {
        Native.load("dwmapi", DwmFrame::class.java)
    } catch (_: Throwable) {
        return
    }
    val preference = Memory(4)
    preference.setInt(0L, DWMWCP_ROUND)
    runCatching {
        dwm.DwmSetWindowAttribute(hwnd, DWMWA_WINDOW_CORNER_PREFERENCE, preference, 4)
    }
    val borderColor = Memory(4)
    borderColor.setInt(0L, DWMWA_COLOR_NONE)
    runCatching {
        dwm.DwmSetWindowAttribute(hwnd, DWMWA_BORDER_COLOR, borderColor, 4)
    }
}

private class NativeFrameHandle(
    private val hwnd: Pointer,
    private val user32: User32Frame,
    private val previousProc: Pointer,
    private val callback: FrameWindowProcCallback
) {
    fun release() {
        try {
            user32.SetWindowLongPtrW(hwnd, GWL_WNDPROC, previousProc)
        } catch (_: Throwable) {
        }
        // Keep the callback reachable until the procedure has been swapped back.
        callback.hashCode()
    }
}
