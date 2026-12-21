// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.backup.BackupRestoreContent
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.about.AboutSectionContent
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.shortcuts.KeyboardShortcutsContent
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.AccountsSectionContent
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.equalizer.EqualizerContent
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.playback.playbackSettingsContent
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.appearance.appearanceSettingsContent
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.library.librarySettingsContent
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_attach_file
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_auto_awesome
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_chevron_right
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_dark_mode
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_layers
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_light_mode
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_palette
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_refresh
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_speaker
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_speed
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_tab
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_view_week
import org.jetbrains.compose.resources.painterResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopNavDestination
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kayoi.pixelplayerdesktop.data.preferences.AlbumArtColorAccuracy
import com.kayoi.pixelplayerdesktop.data.preferences.AlbumArtPaletteStyle
import com.kayoi.pixelplayerdesktop.data.preferences.LyricsSourcePreference
import com.kayoi.pixelplayerdesktop.data.scanner.ScanProgress
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AudioDeviceSelectorDialog
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveSwitchRow
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsCategoryDetail(
    section: SettingsSection,
    viewModel: PlayerViewModel,
    isDarkTheme: Boolean,
    isDynamicColor: Boolean,
    onToggleDarkTheme: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenFoldersDetail: () -> Unit,
    onOpenArtistsDetail: () -> Unit,
    onOpenDuplicatesDetail: () -> Unit,
    onOpenPaletteStyleDetail: () -> Unit,
    onOpenPlayerStyleDetail: () -> Unit = {},
    onOpenLicensesDetail: () -> Unit = {},
    onOpenTelegramSync: () -> Unit = {},
    onBack: () -> Unit,
    targetKey: String? = null,
    onTargetKeyConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()

    LaunchedEffect(section, targetKey) {
        if (targetKey != null) {
            val index = settingsSectionKeyIndex(section, targetKey)
            if (index >= 0) {
                listState.animateScrollToItem(index)
            }
            onTargetKeyConsumed()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPadding = if (maxWidth < 540.dp) 16.dp else 28.dp

        Column(modifier = Modifier.fillMaxSize()) {
            SettingsHeader(
                title = stringResource(section.title),
                horizontalPadding = horizontalPadding
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (section) {
            SettingsSection.LIBRARY -> librarySettingsContent(
                viewModel = viewModel,
                colors = colors,
                onRescanLibrary = onRescanLibrary,
                onOpenFoldersDetail = onOpenFoldersDetail,
                onOpenArtistsDetail = onOpenArtistsDetail,
                onOpenDuplicatesDetail = onOpenDuplicatesDetail
            )

            SettingsSection.APPEARANCE -> appearanceSettingsContent(
                viewModel = viewModel,
                colors = colors,
                isDarkTheme = isDarkTheme,
                isDynamicColor = isDynamicColor,
                onToggleDarkTheme = onToggleDarkTheme,
                onToggleDynamicColor = onToggleDynamicColor,
                onOpenPaletteStyleDetail = onOpenPaletteStyleDetail,
                onOpenPlayerStyleDetail = onOpenPlayerStyleDetail
            )

            SettingsSection.PLAYBACK -> playbackSettingsContent(
                viewModel = viewModel,
                colors = colors
            )

            SettingsSection.EQUALIZER -> {
                item {
                    EqualizerContent(viewModel = viewModel)
                }
            }

            SettingsSection.ACCOUNTS -> {
                item {
                    AccountsSectionContent(onOpenTelegramSync = onOpenTelegramSync)
                }
            }

            SettingsSection.SHORTCUTS -> {
                item {
                    KeyboardShortcutsContent()
                }
            }

            SettingsSection.ABOUT -> {
                item {
                    AboutSectionContent(
                        viewModel = viewModel,
                        onOpenLicenses = onOpenLicensesDetail
                    )
                }
            }

            SettingsSection.BACKUP -> {
                item {
                    BackupRestoreContent()
                }
            }
        }
    }
}

}

}

private fun settingsSectionKeyIndex(section: SettingsSection, key: String): Int = when (section) {
    SettingsSection.LIBRARY -> when (key) {
        "lib_structure" -> 0
        "lib_filtering" -> 1
        "lib_sync" -> 2
        "lib_online" -> 3
        "lib_lyrics" -> 4
        else -> -1
    }
    SettingsSection.APPEARANCE -> when (key) {
        "app_theme" -> 0
        "app_scale" -> 1
        "app_now_playing" -> 2
        "app_nav" -> 3
        else -> -1
    }
    SettingsSection.PLAYBACK -> when (key) {
        "pb_audio" -> 0
        "pb_replaygain" -> 1
        "pb_queue" -> 2
        "pb_speed" -> 3
        "pb_background" -> 4
        else -> -1
    }
    else -> -1
}


