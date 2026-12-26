// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.library

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

internal class LibraryTabScrollRegistry {
    private val listStates = object : LinkedHashMap<String, LazyListState>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LazyListState>?): Boolean {
            return size > MAX_RETAINED_STATES_PER_KIND
        }
    }

    private val gridStates = object : LinkedHashMap<String, LazyGridState>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LazyGridState>?): Boolean {
            return size > MAX_RETAINED_STATES_PER_KIND
        }
    }

    fun getListState(key: String): LazyListState =
        listStates.getOrPut(key) { LazyListState() }

    fun getGridState(key: String): LazyGridState =
        gridStates.getOrPut(key) { LazyGridState() }

    private companion object {
        const val MAX_RETAINED_STATES_PER_KIND = 16
    }
}

internal val LocalLibraryTabScrollRegistry = staticCompositionLocalOf<LibraryTabScrollRegistry> {
    error("LibraryTabScrollRegistry is not provided")
}

@Composable
internal fun rememberLibraryTabListScrollState(key: String): LazyListState {
    val registry = LocalLibraryTabScrollRegistry.current
    return remember(key) { registry.getListState(key) }
}

@Composable
internal fun rememberLibraryTabGridScrollState(key: String): LazyGridState {
    val registry = LocalLibraryTabScrollRegistry.current
    return remember(key) { registry.getGridState(key) }
}