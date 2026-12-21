// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.window.WindowPlacement
import java.awt.Frame

internal fun enterWindowFullscreen(window: ComposeWindow): Boolean {
    if (window.placement == WindowPlacement.Fullscreen) return true
    return runCatching {
        window.placement = WindowPlacement.Fullscreen
        window.placement == WindowPlacement.Fullscreen
    }.getOrDefault(false)
}

/**
 * Leaves fullscreen without routing through [WindowPlacement.Floating], which Compose implements
 * as `setFullscreen(false)` followed by `setMaximized(false)` and visibly unmaximizes the window
 * before [restore] can be applied again.
 */
internal fun exitWindowFullscreen(window: ComposeWindow, restore: WindowPlacement) {
    if (restore == WindowPlacement.Fullscreen) return
    leaveFullscreen(window)
    restorePlacement(window, restore)
}

private fun leaveFullscreen(window: ComposeWindow) {
    // Linux and Windows share Skiko's AWT path, which only toggles the device's fullscreen window.
    // Clearing it exits fullscreen while leaving the maximized state alone.
    val device = runCatching { window.graphicsConfiguration?.device }.getOrNull()
    if (device != null && runCatching { device.fullScreenWindow === window }.getOrDefault(false)) {
        if (runCatching { device.fullScreenWindow = null }.isSuccess) return
    }
    if (window.placement != WindowPlacement.Fullscreen) return

    // macOS keeps fullscreen in Skiko's native NSWindow state. Compose exposes no exit that skips
    // the unmaximize side effect, so call the panel directly and fall back to Compose if the
    // internal layout changes.
    if (!setComposePanelFullscreen(window, false)) {
        runCatching { window.placement = WindowPlacement.Floating }
    }
}

private fun restorePlacement(window: ComposeWindow, restore: WindowPlacement) {
    val maximized = (window.extendedState and Frame.MAXIMIZED_BOTH) != 0
    when {
        restore == WindowPlacement.Maximized && !maximized ->
            runCatching { window.placement = WindowPlacement.Maximized }
        restore == WindowPlacement.Floating && maximized ->
            runCatching { window.placement = WindowPlacement.Floating }
    }
}

private val composePanelField by lazy {
    runCatching {
        ComposeWindow::class.java.getDeclaredField("composePanel").apply { isAccessible = true }
    }.getOrNull()
}

private fun setComposePanelFullscreen(window: ComposeWindow, fullscreen: Boolean): Boolean {
    val panel = runCatching { composePanelField?.get(window) }.getOrNull() ?: return false
    val method = runCatching {
        panel.javaClass.getMethod("setFullscreen", Boolean::class.javaPrimitiveType)
    }.getOrNull() ?: return false
    return runCatching {
        method.invoke(panel, fullscreen)
        true
    }.getOrDefault(false)
}
