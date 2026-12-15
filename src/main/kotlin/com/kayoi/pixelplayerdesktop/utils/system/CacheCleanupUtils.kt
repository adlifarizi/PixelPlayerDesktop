// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.system

import java.io.File

internal fun trimDirectoryLru(
    dir: File,
    maxBytes: Long,
    targetBytes: Long,
    excludeFile: File? = null
) {
    if (!dir.exists() || !dir.isDirectory) return
    val files = dir.walkTopDown()
        .filter { it.isFile }
        .toList()
    var totalBytes = files.sumOf { it.length() }
    if (totalBytes <= maxBytes) return

    val excludePath = excludeFile?.absolutePath
    val sorted = files.sortedBy { it.lastModified() }
    for (file in sorted) {
        if (totalBytes <= targetBytes) break
        if (excludePath != null && file.absolutePath == excludePath) continue
        val len = file.length()
        if (file.delete()) {
            totalBytes -= len
        }
    }
}
