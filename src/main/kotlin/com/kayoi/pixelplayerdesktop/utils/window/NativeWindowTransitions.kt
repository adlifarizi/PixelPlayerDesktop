// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Frame
import java.awt.Window

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer

private const val WM_SYSCOMMAND = 0x0112
private const val SC_MAXIMIZE = 0xF030L
private const val SC_RESTORE = 0xF120L
private const val SC_MINIMIZE = 0xF020L

private interface User32Messages : Library {
    fun SendMessageW(hWnd: Pointer, msg: Int, wParam: Long, lParam: Long): Long
}

/**
 * Asks the window manager to maximize or restore a window instead of writing the state
 * itself.
 *
 * A state change made through AWT is just a resize to the platform. Routing the request
 * through WM_SYSCOMMAND lets Windows run the same transition it runs for any other window —
 * the same path that carries the maximize/restore animation — and it applies the platform's
 * own maximized bounds. Returns `true` when the platform performed the change; callers must
 * fall back to setting the window state themselves when it returns `false`.
 */
fun applyNativeWindowTransition(window: Window, maximize: Boolean): Boolean {
    if (!Platform.isWindows()) return false

    val user32 = try {
        Native.load("user32", User32Messages::class.java)
    } catch (_: Throwable) {
        return false
    }
    val handle = try {
        Native.getComponentPointer(window)
    } catch (_: Throwable) {
        null
    } ?: return false

    return try {
        user32.SendMessageW(handle, WM_SYSCOMMAND, if (maximize) SC_MAXIMIZE else SC_RESTORE, 0L)
        isMaximized(window) == maximize
    } catch (_: Throwable) {
        false
    }
}

/** `true` when the window is currently maximized according to AWT. */
internal fun isMaximized(window: Window): Boolean {
    val frame = window as? Frame ?: return false
    return (frame.extendedState and Frame.MAXIMIZED_BOTH) != 0
}

/**
 * Minimizes the window through the window manager, for the same reason [applyNativeWindowTransition]
 * does: the state change AWT makes is only a resize/hide, while the system command is what runs
 * the platform's minimize transition (the shrink towards the taskbar).
 *
 * Returns `true` when the platform performed the change; callers must fall back to setting the
 * window state themselves when it returns `false`.
 */
fun applyNativeWindowMinimize(window: Window): Boolean {
    if (!Platform.isWindows()) return false

    val user32 = try {
        Native.load("user32", User32Messages::class.java)
    } catch (_: Throwable) {
        return false
    }
    val handle = try {
        Native.getComponentPointer(window)
    } catch (_: Throwable) {
        null
    } ?: return false

    return try {
        user32.SendMessageW(handle, WM_SYSCOMMAND, SC_MINIMIZE, 0L)
        isMinimized(window)
    } catch (_: Throwable) {
        false
    }
}

private fun isMinimized(window: Window): Boolean {
    val frame = window as? Frame ?: return false
    return (frame.extendedState and Frame.ICONIFIED) != 0
}
