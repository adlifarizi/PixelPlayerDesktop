// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.domain.player

import kotlinx.serialization.Serializable

@Serializable
data class AudioDevice(
    val name: String,
    val description: String
)
