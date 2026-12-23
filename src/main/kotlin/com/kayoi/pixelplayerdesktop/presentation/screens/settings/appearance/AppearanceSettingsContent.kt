// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.appearance

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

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
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_view_quilt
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.kayoi.pixelplayerdesktop.data.preferences.AppLanguage
import com.kayoi.pixelplayerdesktop.data.preferences.LyricsSourcePreference
import com.kayoi.pixelplayerdesktop.data.scanner.ScanProgress
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AudioDeviceSelectorDialog
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveSwitchRow
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import kotlin.math.roundToInt


import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ColorScheme

fun LazyListScope.appearanceSettingsContent(
    viewModel: PlayerViewModel,
    colors: ColorScheme,
    isDarkTheme: Boolean,
    isDynamicColor: Boolean,
    onToggleDarkTheme: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    onOpenPaletteStyleDetail: () -> Unit,
    onOpenPlayerStyleDetail: () -> Unit
) {
                item {
                    val appLanguage by viewModel.appLanguage.collectAsState()
                    var showLanguageDialog by remember { mutableStateOf(false) }
                    val systemLabel = stringResource(Res.string.settings_language_system_default)
                    val languageOptions = remember(systemLabel) {
                        AppLanguage.getLanguageOptions(systemLabel)
                    }
                    val currentLanguageLabel = languageOptions.firstOrNull { it.first == appLanguage }?.second
                        ?: systemLabel

                    SettingsSubsection(title = stringResource(Res.string.settings_section_global_theme)) {
                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_dark_theme_title),
                            subtitle = stringResource(Res.string.settings_dark_theme_subtitle),
                            checked = isDarkTheme,
                            onCheckedChange = { onToggleDarkTheme() },
                            leadingIcon = {
                                Icon(painterResource(if (isDarkTheme) Res.drawable.ic_rounded_dark_mode else Res.drawable.ic_rounded_light_mode), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(0, 2)
                        )
                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.settings_language_title),
                            subtitle = currentLanguageLabel,
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_language), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_automirrored_rounded_keyboard_arrow_right),
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            shape = getGroupShape(1, 2),
                            onClick = { showLanguageDialog = true }
                        )
                    }

                    if (showLanguageDialog) {
                        TrackDialogInput()
                        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
                        BasicAlertDialog(onDismissRequest = { showLanguageDialog = false }) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = colors.surfaceContainerHigh,
                                tonalElevation = 6.dp,
                                modifier = Modifier
                                    .width(440.dp)
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(colors.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_settings),
                                                contentDescription = null,
                                                tint = colors.onPrimaryContainer,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = stringResource(Res.string.settings_language_title),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = stringResource(Res.string.settings_search_desc_choose_app_language),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .heightIn(max = 320.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        languageOptions.forEach { (code, label) ->
                                            val isSelected = appLanguage == code
                                            val containerColor by animateColorAsState(
                                                targetValue = if (isSelected) colors.primaryContainer else colors.surfaceContainer
                                            )
                                            val contentColor by animateColorAsState(
                                                targetValue = if (isSelected) colors.onPrimaryContainer else colors.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = containerColor,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        viewModel.setAppLanguage(code)
                                                        showLanguageDialog = false
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = contentColor
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            painter = painterResource(Res.drawable.ic_rounded_check),
                                                            contentDescription = null,
                                                            tint = contentColor,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = { showLanguageDialog = false },
                                            shape = CircleShape
                                        ) {
                                            Text(stringResource(Res.string.action_close))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    val uiScale by viewModel.uiScale.collectAsState()
                    var uiScaleDraft by remember(uiScale) { mutableStateOf(uiScale) }

                    SettingsSubsection(title = stringResource(Res.string.settings_section_interface_scale)) {
                        ExpressiveSliderSettingsRow(
                            title = stringResource(Res.string.settings_display_scale_title),
                            subtitle = stringResource(Res.string.settings_display_scale_subtitle),
                            value = uiScaleDraft,
                            valueRange = 0.70f..2.00f,
                            steps = 12,
                            onValueChange = { uiScaleDraft = ((it * 10).roundToInt() / 10f) },
                            onValueChangeFinished = {
                                if (uiScaleDraft != uiScale) {
                                    viewModel.setUiScale(uiScaleDraft)
                                }
                            },
                            shape = getGroupShape(0, 1),
                            valueText = { "${(it * 100).roundToInt()}%" }
                        )
                    }
                }

                item {
                    val currentPaletteStyle by viewModel.albumArtPaletteStyle.collectAsState()
                    val showPlayerFileInfo by viewModel.showPlayerFileInfo.collectAsState()
                    val nowPlayingCount = if (isDynamicColor) 4 else 3

                    SettingsSubsection(title = stringResource(Res.string.settings_section_now_playing)) {
                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.settings_player_layout_title),
                            subtitle = stringResource(Res.string.settings_player_layout_subtitle),
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_view_quilt), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(0, nowPlayingCount),
                            onClick = onOpenPlayerStyleDetail
                        )

                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_dynamic_color_title),
                            subtitle = stringResource(Res.string.settings_dynamic_color_subtitle),
                            checked = isDynamicColor,
                            onCheckedChange = { onToggleDynamicColor() },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_auto_awesome), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(1, nowPlayingCount)
                        )

                        AnimatedVisibility(
                            visible = isDynamicColor,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            ExpressiveSettingsRow(
                                title = stringResource(Res.string.settings_palette_style_title),
                                subtitle = stringResource(Res.string.settings_palette_style_subtitle, currentPaletteStyle.label),
                                leadingIcon = {
                                    Icon(painterResource(Res.drawable.ic_rounded_palette), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                                },
                                trailingIcon = {
                                    Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                                },
                                shape = getGroupShape(2, nowPlayingCount),
                                onClick = onOpenPaletteStyleDetail
                            )
                        }

                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_player_file_info_title),
                            subtitle = stringResource(Res.string.settings_player_file_info_subtitle),
                            checked = showPlayerFileInfo,
                            onCheckedChange = { viewModel.setShowPlayerFileInfo(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_attach_file), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(nowPlayingCount - 1, nowPlayingCount)
                        )
                    }
                }

                item {
                    val navBarCompactMode by viewModel.navBarCompactMode.collectAsState()
                    val showMenuBar by viewModel.showMenuBar.collectAsState()
                    val isMacOs = remember { System.getProperty("os.name").contains("mac", ignoreCase = true) }
                    val navRowCount = if (isMacOs) 2 else 3
                    val defaultTabKey by viewModel.defaultTab.collectAsState()
                    var showDefaultTabDialog by remember { mutableStateOf(false) }

                    val availableTabs = remember {
                        DesktopNavDestination.entries.filter { it != DesktopNavDestination.SETTINGS }
                    }
                    val currentSelectedTab = remember(defaultTabKey) {
                        availableTabs.firstOrNull { it.name == defaultTabKey } ?: DesktopNavDestination.HOME
                    }

                    if (showDefaultTabDialog) {
                        TrackDialogInput()
                        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
                        BasicAlertDialog(onDismissRequest = { showDefaultTabDialog = false }) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = colors.surfaceContainerHigh,
                                tonalElevation = 6.dp,
                                modifier = Modifier
                                    .width(440.dp)
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(colors.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_tab),
                                                contentDescription = null,
                                                tint = colors.onPrimaryContainer,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = stringResource(Res.string.settings_default_tab_title),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .heightIn(max = 320.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        availableTabs.forEach { destination ->
                                            val isSelected = destination == currentSelectedTab
                                            val containerColor by animateColorAsState(
                                                targetValue = if (isSelected) colors.primaryContainer else colors.surfaceContainer
                                            )
                                            val contentColor by animateColorAsState(
                                                targetValue = if (isSelected) colors.onPrimaryContainer else colors.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = containerColor,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        viewModel.setDefaultTab(destination.name)
                                                        showDefaultTabDialog = false
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            painter = painterResource(destination.icon),
                                                            contentDescription = null,
                                                            tint = contentColor,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Text(
                                                            text = stringResource(destination.title),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = contentColor
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            painter = painterResource(Res.drawable.ic_rounded_check),
                                                            contentDescription = null,
                                                            tint = contentColor,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = { showDefaultTabDialog = false },
                                            shape = CircleShape
                                        ) {
                                            Text(stringResource(Res.string.action_close))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSubsection(title = stringResource(Res.string.settings_section_navigation_bar)) {
                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_compact_mode_title),
                            subtitle = stringResource(Res.string.settings_compact_mode_subtitle),
                            checked = navBarCompactMode,
                            onCheckedChange = { viewModel.setNavBarCompactMode(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_view_week), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(0, navRowCount)
                        )

                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.settings_default_tab_title),
                            subtitle = stringResource(Res.string.settings_default_tab_subtitle, stringResource(currentSelectedTab.title)),
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_tab), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(1, navRowCount),
                            onClick = { showDefaultTabDialog = true }
                        )

                        if (!isMacOs) {
                            ExpressiveSwitchRow(
                                title = stringResource(Res.string.settings_show_menu_bar_title),
                                subtitle = stringResource(Res.string.settings_show_menu_bar_subtitle),
                                checked = showMenuBar,
                                onCheckedChange = { viewModel.setShowMenuBar(it) },
                                leadingIcon = {
                                    Icon(painterResource(Res.drawable.ic_rounded_view_quilt), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                                },
                                shape = getGroupShape(2, navRowCount)
                            )
                        }
                    }
                }
}
