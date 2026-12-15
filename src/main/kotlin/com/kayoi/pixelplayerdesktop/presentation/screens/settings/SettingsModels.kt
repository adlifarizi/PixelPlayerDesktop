// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings

import com.kayoi.pixelplayerdesktop.generated.resources.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

enum class SettingsSection(
    val id: String,
    val title: StringResource,
    val subtitle: StringResource,
    val icon: DrawableResource
) {
    LIBRARY(
        id = "library",
        title = Res.string.settings_cat_music_title,
        subtitle = Res.string.settings_cat_music_subtitle,
        icon = Res.drawable.ic_rounded_library_music
    ),
    APPEARANCE(
        id = "appearance",
        title = Res.string.settings_cat_appearance_title,
        subtitle = Res.string.settings_cat_appearance_subtitle,
        icon = Res.drawable.ic_rounded_palette
    ),
    PLAYBACK(
        id = "playback",
        title = Res.string.settings_cat_playback_title,
        subtitle = Res.string.settings_cat_playback_subtitle,
        icon = Res.drawable.ic_rounded_music_note
    ),
    EQUALIZER(
        id = "equalizer",
        title = Res.string.settings_cat_equalizer_title,
        subtitle = Res.string.settings_cat_equalizer_subtitle,
        icon = Res.drawable.ic_rounded_graphic_eq
    ),
    ACCOUNTS(
        id = "accounts",
        title = Res.string.settings_cat_accounts_title,
        subtitle = Res.string.settings_cat_accounts_subtitle,
        icon = Res.drawable.ic_rounded_account_circle
    ),
    SHORTCUTS(
        id = "shortcuts",
        title = Res.string.settings_cat_shortcuts_title,
        subtitle = Res.string.settings_cat_shortcuts_subtitle,
        icon = Res.drawable.ic_rounded_keyboard
    ),
    BACKUP(
        id = "backup",
        title = Res.string.settings_cat_backup_title,
        subtitle = Res.string.settings_cat_backup_subtitle,
        icon = Res.drawable.ic_rounded_settings_backup_restore
    ),
    ABOUT(
        id = "about",
        title = Res.string.settings_cat_about_title,
        subtitle = Res.string.settings_cat_about_subtitle,
        icon = Res.drawable.ic_rounded_info
    )
}

fun getCategoryColors(category: SettingsSection, isDark: Boolean): Pair<Color, Color> {
    return if (isDark) {
        when (category) {
            SettingsSection.LIBRARY -> Color(0xFF004A77) to Color(0xFFC2E7FF)
            SettingsSection.APPEARANCE -> Color(0xFF7D5260) to Color(0xFFFFD8E4)
            SettingsSection.PLAYBACK -> Color(0xFF633B48) to Color(0xFFFFD8EC)
            SettingsSection.EQUALIZER -> Color(0xFF6E4E13) to Color(0xFFFFDEAC)
            SettingsSection.ACCOUNTS -> Color(0xFF37474F) to Color(0xFFBBD9E8)
            SettingsSection.SHORTCUTS -> Color(0xFF2E4369) to Color(0xFFBFD2F8)
            SettingsSection.BACKUP -> Color(0xFF3B4869) to Color(0xFFD9E2FF)
            SettingsSection.ABOUT -> Color(0xFF3F474D) to Color(0xFFDEE3EB)
        }
    } else {
        when (category) {
            SettingsSection.LIBRARY -> Color(0xFFD7E3FF) to Color(0xFF005AC1)
            SettingsSection.APPEARANCE -> Color(0xFFFFD8E4) to Color(0xFF631835)
            SettingsSection.PLAYBACK -> Color(0xFFFFD8EC) to Color(0xFF631B4B)
            SettingsSection.EQUALIZER -> Color(0xFFFFDEAC) to Color(0xFF281900)
            SettingsSection.ACCOUNTS -> Color(0xFFD6EAF5) to Color(0xFF103548)
            SettingsSection.SHORTCUTS -> Color(0xFFD6E3FF) to Color(0xFF285EA7)
            SettingsSection.BACKUP -> Color(0xFFD9E2FF) to Color(0xFF27304E)
            SettingsSection.ABOUT -> Color(0xFFEFF1F7) to Color(0xFF44474F)
        }
    }
}

fun getGroupShape(index: Int, totalItems: Int): Shape = when {
    totalItems <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    index == totalItems - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(4.dp)
}
