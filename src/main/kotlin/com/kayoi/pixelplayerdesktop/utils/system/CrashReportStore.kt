// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.system

import com.kayoi.pixelplayerdesktop.domain.model.CrashReport
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object CrashReportStore {

    private val json = Json { ignoreUnknownKeys = true }

    private val crashReportFile: File by lazy {
        File(DesktopPathProvider.configDir, "last_crash.json")
    }

    fun save(report: CrashReport) {
        try {
            crashReportFile.writeText(json.encodeToString(CrashReport.serializer(), report))
        } catch (_: Exception) {
            // Never let crash reporting itself throw.
        }
    }

    fun load(): CrashReport? {
        return try {
            val file = crashReportFile
            if (!file.exists()) null else {
                json.decodeFromString(CrashReport.serializer(), file.readText())
            }
        } catch (_: Exception) {
            null
        }
    }

    fun delete() {
        try {
            crashReportFile.delete()
        } catch (_: Exception) {
            // Best effort cleanup.
        }
    }
}
