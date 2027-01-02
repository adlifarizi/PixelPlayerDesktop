// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.preferences

enum class AppLanguage(val tag: String, val displayName: String) {
    SYSTEM("system", ""),
    ENGLISH("en", "English"),
    GERMAN("de", "Deutsch"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    INDONESIAN("id", "Bahasa Indonesia"),
    CHINESE_SIMPLIFIED("zh-CN", "简体中文");

    companion object {
        fun getLanguageOptions(systemLabel: String): List<Pair<String, String>> {
            val otherOptions = entries
                .filter { it != SYSTEM }
                .map { it.tag to it.displayName }
                .sortedBy { it.second.lowercase() }

            return listOf(SYSTEM.tag to systemLabel) + otherOptions
        }
    }
}
