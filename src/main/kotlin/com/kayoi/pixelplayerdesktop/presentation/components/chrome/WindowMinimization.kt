// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.chrome

import java.awt.Window
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

val LocalWindowMinimized = compositionLocalOf { false }
val LocalWindowActive = compositionLocalOf { true }

@Composable
fun rememberWindowFocused(window: Window): Boolean {
    var isFocused by remember(window) { mutableStateOf(window.isFocused) }

    DisposableEffect(window) {
        val listener = object : WindowAdapter() {
            override fun windowGainedFocus(e: WindowEvent?) {
                isFocused = true
            }

            override fun windowLostFocus(e: WindowEvent?) {
                isFocused = false
            }
        }
        window.addWindowFocusListener(listener)
        isFocused = window.isFocused
        onDispose {
            window.removeWindowFocusListener(listener)
        }
    }

    return isFocused
}
