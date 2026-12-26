// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import java.awt.Color
import java.awt.Component
import java.awt.Container
import java.awt.Window
import java.nio.charset.StandardCharsets
import javax.swing.RootPaneContainer

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.platform.unix.X11
import com.sun.jna.ptr.IntByReference

private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
private const val DWMWA_USE_IMMERSIVE_DARK_MODE_LEGACY = 19

private interface DwmApi : Library {
    fun DwmSetWindowAttribute(
        hwnd: Pointer,
        dwAttribute: Int,
        pvAttribute: IntByReference,
        cbAttribute: Int
    ): Int
}

private val dwmApi: DwmApi? by lazy {
    if (!Platform.isWindows()) return@lazy null
    try {
        Native.load("dwmapi", DwmApi::class.java)
    } catch (_: Throwable) {
        null
    }
}

fun applyNativeWindowAppearance(window: Window, darkTheme: Boolean) {
    when {
        Platform.isMac() -> applyMacOsAppearance(window, darkTheme)
        Platform.isWindows() -> applyWindowsAppearance(window, darkTheme)
        Platform.isLinux() -> applyLinuxAppearance(window, darkTheme)
    }
}

/**
 * Paints the surfaces AWT owns behind the Compose canvas.
 *
 * Growing the window exposes a strip below the current content before Compose's next frame
 * lands, and AWT fills that strip with the peer's background — white under the default
 * Look-and-Feel. Matching it to the colour that is about to be painted there makes the
 * exposed strip indistinguishable from the panel replacing it, so the resize reads as one
 * surface sliding rather than as a flash.
 */
fun applyWindowBackground(window: Window, argb: Int) {
    val color = Color(argb)
    runCatching { if (window.background != color) window.background = color }
    val container = window as? RootPaneContainer ?: return
    paintBackground(container.contentPane, color, depth = 3)
}

private fun paintBackground(component: Component?, color: Color, depth: Int) {
    if (component == null || depth < 0) return
    runCatching { if (component.background != color) component.background = color }
    (component as? Container)?.components?.forEach { child ->
        paintBackground(child, color, depth - 1)
    }
}

private fun applyMacOsAppearance(window: Window, darkTheme: Boolean) {
    if (window is RootPaneContainer) {
        val appearance = if (darkTheme) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua"
        window.rootPane.putClientProperty("apple.awt.windowAppearance", appearance)
        window.rootPane.putClientProperty("apple.awt.fullWindowContent", true)
        window.rootPane.putClientProperty("apple.awt.transparentTitleBar", true)
        window.rootPane.putClientProperty("apple.awt.windowTitleVisible", false)
    }
    hideMacTrafficLights(window)
}

private fun applyWindowsAppearance(window: Window, darkTheme: Boolean) {
    val dwm = dwmApi ?: return
    val hwnd = try {
        Native.getComponentPointer(window)
    } catch (_: Throwable) {
        return
    }
    val enabled = if (darkTheme) 1 else 0
    if (setAttribute(dwm, hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, enabled)) return
    setAttribute(dwm, hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE_LEGACY, enabled)
}

private fun applyLinuxAppearance(window: Window, darkTheme: Boolean) {
    runCatching {
        val x11 = X11.INSTANCE
        val display = x11.XOpenDisplay(null) ?: return
        try {
            val windowPointer = Native.getComponentPointer(window) ?: return
            val xid = X11.Window(Pointer.nativeValue(windowPointer))
            val propAtom = x11.XInternAtom(display, "_GTK_THEME_VARIANT", false)
            var typeAtom = x11.XInternAtom(display, "UTF8_STRING", false)
            if (typeAtom.toInt() == 0) {
                typeAtom = x11.XInternAtom(display, "STRING", false)
            }
            val variant = if (darkTheme) "dark" else "light"
            val bytes = variant.toByteArray(StandardCharsets.UTF_8)
            val mem = Memory(bytes.size.toLong())
            mem.write(0, bytes, 0, bytes.size)
            x11.XChangeProperty(
                display,
                xid,
                propAtom,
                typeAtom,
                8,
                X11.PropModeReplace,
                mem,
                variant.length
            )
            x11.XFlush(display)
        } finally {
            x11.XCloseDisplay(display)
        }
    }
}

private fun setAttribute(dwm: DwmApi, hwnd: Pointer, attribute: Int, value: Int): Boolean = try {
    val reference = IntByReference(value)
    dwm.DwmSetWindowAttribute(hwnd, attribute, reference, Int.SIZE_BYTES) == 0
} catch (_: Throwable) {
    false
}
