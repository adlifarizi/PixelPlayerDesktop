// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CrashReport(
    val timestampMs: Long,
    val appVersion: String,
    val osName: String,
    val osVersion: String,
    val throwableClass: String,
    val message: String?,
    val stackTrace: String,
    val crashedAtStartup: Boolean
)
