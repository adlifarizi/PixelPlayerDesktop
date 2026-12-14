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


import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ColorScheme

fun LazyListScope.appearanceSettingsContent(
    viewModel: PlayerViewModel,
    colors: ColorScheme,
    isDarkTheme: Boolean,
    isDynamicColor: Boolean,
    onToggleDarkTheme: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    onOpenPaletteStyleDetail: () -> Unit
) {
                item {
                    SettingsSubsection(title = stringResource(Res.string.settings_section_global_theme)) {
                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_dark_theme_title),
                            subtitle = stringResource(Res.string.settings_dark_theme_subtitle),
                            checked = isDarkTheme,
                            onCheckedChange = { onToggleDarkTheme() },
                            leadingIcon = {
                                Icon(painterResource(if (isDarkTheme) Res.drawable.ic_rounded_dark_mode else Res.drawable.ic_rounded_light_mode), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(0, 1)
                        )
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

                    SettingsSubsection(title = stringResource(Res.string.settings_section_now_playing)) {
                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_dynamic_color_title),
                            subtitle = stringResource(Res.string.settings_dynamic_color_subtitle),
                            checked = isDynamicColor,
                            onCheckedChange = { onToggleDynamicColor() },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_auto_awesome), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = if (isDynamicColor) getGroupShape(0, 3) else getGroupShape(0, 2)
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
                                shape = getGroupShape(1, 3),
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
                            shape = if (isDynamicColor) getGroupShape(2, 3) else getGroupShape(1, 2)
                        )
                    }
                }

                item {
                    val navBarCompactMode by viewModel.navBarCompactMode.collectAsState()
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
                        AlertDialog(
                            onDismissRequest = { showDefaultTabDialog = false },
                            icon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_tab),
                                    contentDescription = null,
                                    tint = colors.primary
                                )
                            },
                            title = {
                                Text(
                                    text = stringResource(Res.string.settings_default_tab_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    availableTabs.forEach { destination ->
                                        val isSelected = destination == currentSelectedTab
                                        Surface(
                                            onClick = {
                                                viewModel.setDefaultTab(destination.name)
                                                showDefaultTabDialog = false
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) colors.primaryContainer else colors.surfaceContainerHighest,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    painter = painterResource(destination.icon),
                                                    contentDescription = null,
                                                    tint = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = stringResource(destination.title),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) colors.onPrimaryContainer else colors.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showDefaultTabDialog = false }) {
                                    Text(stringResource(Res.string.action_close))
                                }
                            }
                        )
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
                            shape = getGroupShape(0, 2)
                        )

                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.settings_default_tab_title),
                            subtitle = stringResource(Res.string.settings_default_tab_subtitle, currentSelectedTab.title),
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_tab), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(1, 2),
                            onClick = { showDefaultTabDialog = true }
                        )
                    }
                }
}
