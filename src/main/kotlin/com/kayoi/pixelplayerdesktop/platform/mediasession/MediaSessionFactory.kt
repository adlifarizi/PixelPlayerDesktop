// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.platform.mediasession

import java.util.Locale

import kotlinx.coroutines.CoroutineScope

import com.kayoi.pixelplayerdesktop.platform.mediasession.linux.LinuxMprisMediaSessionController
import com.kayoi.pixelplayerdesktop.platform.mediasession.macos.MacOsMediaSessionController
import com.kayoi.pixelplayerdesktop.platform.mediasession.windows.WindowsMediaKeySessionController

object MediaSessionFactory {
    fun create(
        commands: MediaSessionCommands,
        coroutineScope: CoroutineScope
    ): MediaSessionController {
        val os = System.getProperty("os.name", "").lowercase(Locale.ROOT)
        return when {
            os.contains("linux") || os.contains("nix") -> {
                AsyncMediaSessionController(coroutineScope) {
                    LinuxMprisMediaSessionController(commands, coroutineScope)
                }
            }
            os.contains("win") -> {
                AsyncMediaSessionController(coroutineScope) {
                    WindowsMediaKeySessionController(commands, coroutineScope)
                }
            }
            os.contains("mac") || os.contains("darwin") -> {
                AsyncMediaSessionController(coroutineScope) {
                    MacOsMediaSessionController(commands, coroutineScope)
                }
            }
            else -> NoOpMediaSessionController
        }
    }
}
