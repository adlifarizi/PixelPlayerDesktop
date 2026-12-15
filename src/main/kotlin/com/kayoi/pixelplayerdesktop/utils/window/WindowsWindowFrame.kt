// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import com.sun.jna.Callback
import com.sun.jna.CallbackReference
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import java.awt.Point
import java.awt.Window

private const val GWL_WNDPROC = -4
private const val GW_CHILD = 5
private const val HTTRANSPARENT = -1L
private const val SC_MOVE_MOUSE = 0xF012L

private const val WM_NCCALCSIZE = 0x0083
private const val WM_NCHITTEST = 0x0084
private const val WM_NCLBUTTONDOWN = 0x00A1
private const val HTCAPTION = 2L

private const val HTCLIENT = 1L
private const val HTSYSMENU = 3L
private const val HTMINBUTTON = 8L
private const val HTMAXBUTTON = 9L
private const val HTLEFT = 10L
private const val HTRIGHT = 11L
private const val HTTOP = 12L
private const val HTTOPLEFT = 13L
private const val HTTOPRIGHT = 14L
private const val HTBOTTOM = 15L
private const val HTBOTTOMLEFT = 16L
private const val HTBOTTOMRIGHT = 17L
private const val HTCLOSE = 20L

private const val WM_CLOSE = 0x0010
private const val WM_MOUSEMOVE = 0x0200
private const val WM_NCRBUTTONUP = 0x00A5
private const val WM_ENTERSIZEMOVE = 0x0231
private const val WM_EXITSIZEMOVE = 0x0232
private const val WM_NCMOUSELEAVE = 0x02A2
private const val WM_SYSCOMMAND = 0x0112

private const val SC_MINIMIZE = 0xF020L
private const val SC_MAXIMIZE = 0xF030L
private const val SC_RESTORE = 0xF120L

private const val TPM_RIGHTBUTTON = 0x0002
private const val TPM_RETURNCMD = 0x0100

private const val TME_LEAVE = 0x00000002
private const val TME_NONCLIENT = 0x00000010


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
    fun GetWindow(hWnd: Pointer, command: Int): Pointer?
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
    fun PostMessageW(hWnd: Pointer, msg: Int, wParam: Long, lParam: Long): Boolean
    fun GetSystemMenu(hWnd: Pointer, revert: Boolean): Pointer?
    fun TrackPopupMenu(
        menu: Pointer,
        flags: Int,
        x: Int,
        y: Int,
        reserved: Int,
        hWnd: Pointer,
        rect: Pointer?
    ): Int
    fun SetForegroundWindow(hWnd: Pointer): Boolean
    fun TrackMouseEvent(event: Pointer): Boolean
    fun GetAsyncKeyState(vKey: Int): Short
    fun GetForegroundWindow(): Pointer?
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
 * Opt-in stderr tracing for the frame hook, enabled with `PIXELPLAYER_FRAME_TRACE=1`.
 *
 * The window-procedure behaviour cannot be asserted from a unit test — it only exists on a
 * live window — so a run that misbehaves has to be able to say which branch it took.
 */
private val isFrameTraceEnabled: Boolean = System.getenv("PIXELPLAYER_FRAME_TRACE") != null

internal fun frameTrace(message: () -> String) {
    if (isFrameTraceEnabled) System.err.println("[window-frame] ${message()}")
}

/**
 * Hides the caption of [window], keeping the rest of the frame.
 *
 * Must be called before the window is shown for the first time, which is what Compose's
 * composition does: the content (and this effect) run before the frame is made visible.
 *
 * @param hitAreas where the app draws its own caption buttons, in client pixels. When given,
 *        those rects answer `WM_NCHITTEST` with the matching caption code, which is what makes
 *        Windows treat them as the window's own maximize/minimize/close: the snap layouts
 *        flyout on hover, the system menu, and the platform's click handling.
 * @return an opaque handle for [releaseWindowsWindowFrame], or `null` when the platform hook
 *         is unavailable. A null handle means the caller should keep the undecorated window
 *         and its Compose-side drag instead.
 */
fun installWindowsWindowFrame(window: Window, hitAreas: CaptionHitAreas? = null): Any? {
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
            // through instead. A caption button press is dispatched here for the same reason:
            // the app's rect is non-client, so no client code will ever see the click.
            WM_NCLBUTTONDOWN -> when {
                wParam == HTCAPTION -> {
                    runCatching { user32.DefWindowProcW(hWnd, msg, wParam, lParam) }.getOrDefault(0L)
                }

                captionButtonAction(user32, hWnd, wParam) -> 0L

                else -> callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
            }

            // The title bar's own context menu. A custom caption otherwise has no system menu
            // at all, which is why right-clicking it felt like right-clicking a canvas. The
            // real caption buttons answer this too, so a right-click there opens it as well.
            WM_NCRBUTTONUP -> when (wParam) {
                HTCAPTION, HTSYSMENU, HTMINBUTTON, HTMAXBUTTON, HTCLOSE -> {
                    showSystemMenu(user32, hWnd, lParam)
                    0L
                }

                else -> callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
            }

            // The move command has to reach DefWindowProc for the same reason as the drag
            // message above: it is DefWindowProc that owns the modal move loop, and AWT's own
            // procedure answers the command without one.
            WM_SYSCOMMAND -> when (wParam) {
                SC_MOVE_MOUSE -> runCatching {
                    user32.DefWindowProcW(hWnd, msg, wParam, lParam)
                }.getOrDefault(0L)

                else -> callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
            }

            // The modal loop's own bookends. Seeing these proves the window manager really
            // entered the move loop instead of answering the message and returning.
            WM_ENTERSIZEMOVE -> {
                frameTrace { "WM_ENTERSIZEMOVE" }
                callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
            }

            WM_EXITSIZEMOVE -> {
                frameTrace { "WM_EXITSIZEMOVE" }
                callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
            }

            // With the client area covering the whole window, nothing reports the frame's edge
            // band as a resize border any more, so the window would lose the ability to be
            // resized by its edges. The band is restored here: AWT answers every point as
            // HTCLIENT, and the outer frame width is turned back into the matching resize
            // cursor, which the window manager then drags natively.
            //
            // The app's caption buttons come first: reporting their rects as HTMINBUTTON /
            // HTMAXBUTTON / HTCLOSE is what hands them to the shell, and it is the only way to
            // get the snap layouts flyout for a button the app draws itself. A point on one of
            // them is non-client from then on, so the hover is published to Compose here.
            WM_NCHITTEST -> {
                val result = callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
                if (result != HTCLIENT) {
                    publishCaptionHover(hitAreas, null)
                    result
                } else {
                    val point = clientPoint(user32, hWnd, lParam)
                    val caption = point?.let { hitAreas?.buttonAt(it.x, it.y) }
                    publishCaptionHover(hitAreas, caption)
                    val resize = resizeHitTest(user32, hWnd, lParam)
                    when {
                        caption != null -> {
                            trackNonClientLeave(user32, hWnd)
                            caption.hitCode
                        }

                        // The edge band wins over the bar, like a native caption's top border.
                        resize != null -> resize

                        // A published drag region is the caption: answering HTCAPTION is what
                        // makes the shell run its own move loop, with the snap preview, the
                        // layouts flyout and the double-click maximize that go with it.
                        point != null && hitAreas?.isDragArea(point.x, point.y) == true -> HTCAPTION

                        else -> result
                    }
                }
            }

            // Moving back onto client area means the caption is no longer hovered.
            WM_MOUSEMOVE, WM_NCMOUSELEAVE -> {
                publishCaptionHover(hitAreas, null)
                callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
            }

            else -> callPrevious(user32, previousProc, hWnd, msg, wParam, lParam)
        }
    }

    return try {
        val installed = CallbackReference.getFunctionPointer(callback)
        val replaced = user32.SetWindowLongPtrW(hwnd, GWL_WNDPROC, installed)
        if (replaced == null) {
            frameTrace { "frame install failed: SetWindowLongPtrW returned null" }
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
            val child = installChildPassThrough(user32, hwnd, hitAreas)
            frameTrace { "frame installed on $hwnd, child pass-through on ${child?.hwnd}" }
            NativeFrameHandle(
                hwnd = hwnd,
                child = child?.hwnd,
                user32 = user32,
                previousProc = previousProc,
                callback = callback,
                childCallback = child?.callback,
                previousChildProc = child?.previousProc
            )
        }
    } catch (error: Throwable) {
        frameTrace { "frame install failed: $error" }
        null
    }
}

/**
 * Makes the child window that covers the client area hand the frame's furniture back up.
 *
 * Compose renders into a heavyweight `SunAwtCanvas` that fills the whole window, so every
 * mouse point hits the *child*: the frame's `WM_NCHITTEST` is never consulted, and every
 * non-client behaviour the frame owns — the resize border, the caption buttons, the snap
 * layouts flyout — is unreachable no matter what the frame answers. This is why a custom frame
 * on Compose needs a second hook.
 *
 * The child answers `HTTRANSPARENT` for the points that belong to the frame, which makes the
 * system continue the hit test to the parent in the same thread. Everything else (all the
 * actual UI) keeps its client hit and reaches Compose untouched.
 */
private fun installChildPassThrough(
    user32: User32Frame,
    frame: Pointer,
    hitAreas: CaptionHitAreas?
): ChildProcHandle? {
    val child = runCatching { user32.GetWindow(frame, GW_CHILD) }.getOrNull() ?: return null
    if (child == Pointer.NULL) return null
    val previous = runCatching { user32.GetWindowLongPtrW(child, GWL_WNDPROC) }.getOrNull() ?: return null

    // Traces the transition rather than every move: the hit test runs on each pointer move.
    var wasFrameHit = false

    val callback = FrameWindowProcCallback { hWnd, msg, wParam, lParam ->
        if (msg != WM_NCHITTEST) {
            callPrevious(user32, previous, hWnd, msg, wParam, lParam)
        } else {
            val result = callPrevious(user32, previous, hWnd, msg, wParam, lParam)
            if (result != HTCLIENT) {
                result
            } else {
                val point = clientPoint(user32, frame, lParam)
                val isCaption = point != null && hitAreas?.buttonAt(point.x, point.y) != null
                val isDrag = point != null && hitAreas?.isDragArea(point.x, point.y) == true
                val isFrame = isCaption || isDrag || resizeHitTest(user32, frame, lParam) != null
                if (isFrame) {
                    if (!wasFrameHit) {
                        frameTrace { "hit test: frame owns (${point?.x},${point?.y}) drag=$isDrag" }
                    }
                    wasFrameHit = true
                    HTTRANSPARENT
                } else {
                    if (wasFrameHit) frameTrace { "hit test: back on the client" }
                    wasFrameHit = false
                    result
                }
            }
        }
    }

    return try {
        val installed = CallbackReference.getFunctionPointer(callback)
        user32.SetWindowLongPtrW(child, GWL_WNDPROC, installed)
        ChildProcHandle(child, previous, callback)
    } catch (error: Throwable) {
        frameTrace { "child pass-through failed: $error" }
        null
    }
}

/** Restores the window procedure installed by [installWindowsWindowFrame]. */
fun releaseWindowsWindowFrame(handle: Any?) {
    (handle as? NativeFrameHandle)?.release()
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

/** Publishes the caption button under the pointer, writing only on an actual change. */
private fun publishCaptionHover(hitAreas: CaptionHitAreas?, button: CaptionButton?) {
    if (hitAreas == null) return
    if (hitAreas.hovered != button) hitAreas.hovered = button
}

/** Runs the action a caption button press asks for, and reports whether [hit] was one. */
private fun captionButtonAction(user32: User32Frame, hwnd: Pointer, hit: Long): Boolean = when (hit) {
    HTMINBUTTON -> {
        postSysCommand(user32, hwnd, SC_MINIMIZE)
        true
    }

    HTMAXBUTTON -> {
        // Same command the real caption button sends, so the platform runs its own
        // maximize/restore transition instead of an instant bounds change.
        val isZoomed = runCatching { user32.IsZoomed(hwnd) }.getOrDefault(false)
        postSysCommand(user32, hwnd, if (isZoomed) SC_RESTORE else SC_MAXIMIZE)
        true
    }

    HTCLOSE -> {
        runCatching { user32.PostMessageW(hwnd, WM_CLOSE, 0L, 0L) }
        true
    }

    else -> false
}

private fun postSysCommand(user32: User32Frame, hwnd: Pointer, command: Long) {
    runCatching { user32.PostMessageW(hwnd, WM_SYSCOMMAND, command, 0L) }
}

/**
 * Opens the window's system menu where the pointer is.
 *
 * Posted, not sent: the menu runs its own modal loop, and doing that inside the message that
 * opened it would leave the window without its usual re-entrancy guards.
 */
private fun showSystemMenu(user32: User32Frame, hwnd: Pointer, lParam: Long) {
    val menu = runCatching { user32.GetSystemMenu(hwnd, false) }.getOrNull() ?: return
    val x = (lParam and 0xFFFF).toShort().toInt()
    val y = ((lParam shr 16) and 0xFFFF).toShort().toInt()
    runCatching {
        user32.SetForegroundWindow(hwnd)
        val command = user32.TrackPopupMenu(
            menu,
            TPM_RETURNCMD or TPM_RIGHTBUTTON,
            x, y, 0, hwnd, null
        )
        if (command != 0) {
            user32.PostMessageW(hwnd, WM_SYSCOMMAND, (command.toLong() and 0xFFFF), 0L)
        }
    }
}

/**
 * Asks for `WM_NCMOUSELEAVE` while the pointer sits on a caption button, so a pointer that
 * leaves the window without crossing client area still clears the hover.
 */
private fun trackNonClientLeave(user32: User32Frame, hwnd: Pointer) {
    // TRACKMOUSEEVENT: cbSize, dwFlags, hwndTrack, dwHoverTime — 24 bytes with LP64 alignment.
    val event = Memory(24)
    event.setInt(0L, 24)
    event.setInt(4L, TME_LEAVE or TME_NONCLIENT)
    event.setPointer(8L, hwnd)
    event.setInt(16L, 0)
    runCatching { user32.TrackMouseEvent(event) }
}

/** The client-space point a `WM_NCHITTEST`/`WM_NC*` message carries in its lParam. */
private fun clientPoint(user32: User32Frame, hwnd: Pointer, lParam: Long): Point? {
    val point = Memory(8)
    point.setInt(0L, (lParam and 0xFFFF).toShort().toInt())
    point.setInt(4L, ((lParam shr 16) and 0xFFFF).toShort().toInt())
    val converted = runCatching { user32.ScreenToClient(hwnd, point) }.getOrDefault(false)
    if (!converted) return null
    return Point(point.getInt(0L), point.getInt(4L))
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

/** The child window hooked by [installChildPassThrough]. */
private class ChildProcHandle(
    val hwnd: Pointer,
    val previousProc: Pointer,
    val callback: FrameWindowProcCallback
)

private class NativeFrameHandle(
    private val hwnd: Pointer,
    private val child: Pointer?,
    private val user32: User32Frame,
    private val previousProc: Pointer,
    private val callback: FrameWindowProcCallback,
    private val childCallback: FrameWindowProcCallback?,
    private val previousChildProc: Pointer?
) {
    fun release() {
        try {
            user32.SetWindowLongPtrW(hwnd, GWL_WNDPROC, previousProc)
        } catch (_: Throwable) {
        }
        val childHandle = child
        val childProc = previousChildProc
        if (childHandle != null && childProc != null) {
            runCatching { user32.SetWindowLongPtrW(childHandle, GWL_WNDPROC, childProc) }
        }
        // Keep the callbacks reachable until the procedures have been swapped back.
        callback.hashCode()
        childCallback?.hashCode()
    }
}
