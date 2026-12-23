// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.system

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

object ClipboardUtils {

    fun copy(text: String) {
        try {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        } catch (_: Exception) {
            // Clipboard may be unavailable on some headless environments.
        }
    }
}
