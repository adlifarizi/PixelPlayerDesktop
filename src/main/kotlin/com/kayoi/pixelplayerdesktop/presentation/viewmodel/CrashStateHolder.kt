// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.kayoi.pixelplayerdesktop.domain.model.CrashReport
import com.kayoi.pixelplayerdesktop.utils.system.CrashReportStore

class CrashStateHolder {

    private val _crashReport = MutableStateFlow<CrashReport?>(null)
    val crashReport: StateFlow<CrashReport?> = _crashReport.asStateFlow()

    fun loadCrashReport() {
        _crashReport.value = CrashReportStore.load()
    }

    fun dismissCrashReport() {
        _crashReport.value = null
        CrashReportStore.delete()
    }
}
