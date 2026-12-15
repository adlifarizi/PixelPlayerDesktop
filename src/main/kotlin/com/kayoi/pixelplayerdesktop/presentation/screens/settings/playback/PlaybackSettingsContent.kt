// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.playback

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

fun LazyListScope.playbackSettingsContent(
    viewModel: PlayerViewModel,
    colors: ColorScheme
) {
                item {
                    val selectedAudioDevice by viewModel.selectedAudioDevice.collectAsState()
                    val availableAudioDevices by viewModel.availableAudioDevices.collectAsState()
                    var showAudioDeviceDialog by remember { mutableStateOf(false) }

                    SettingsSubsection(title = stringResource(Res.string.settings_section_audio_output)) {
                        val currentDesc = availableAudioDevices.firstOrNull { it.name == selectedAudioDevice }?.description
                            ?: if (selectedAudioDevice == "auto") stringResource(Res.string.audio_device_auto_desc) else selectedAudioDevice

                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.player_audio_output_device),
                            subtitle = currentDesc,
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_speaker), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(0, 1),
                            onClick = { showAudioDeviceDialog = true }
                        )
                    }

                    if (showAudioDeviceDialog) {
                        AudioDeviceSelectorDialog(
                            selectedDevice = selectedAudioDevice,
                            availableDevices = availableAudioDevices,
                            onSelectDevice = { viewModel.setSelectedAudioDevice(it) },
                            onRefreshDevices = { viewModel.refreshAudioDevices() },
                            onDismiss = { showAudioDeviceDialog = false }
                        )
                    }
                }

                item {
                    val replayGainEnabled by viewModel.replayGainEnabled.collectAsState()
                    val replayGainMode by viewModel.replayGainMode.collectAsState()

                    SettingsSubsection(title = stringResource(Res.string.settings_section_replaygain)) {
                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_replaygain_title),
                            subtitle = stringResource(Res.string.settings_replaygain_subtitle),
                            checked = replayGainEnabled,
                            onCheckedChange = { viewModel.setReplayGainEnabled(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_automirrored_rounded_volume_down), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = if (replayGainEnabled) getGroupShape(0, 2) else getGroupShape(0, 1)
                        )

                        AnimatedVisibility(
                            visible = replayGainEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                shape = getGroupShape(1, 2),
                                color = colors.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_automirrored_rounded_volume_down),
                                            contentDescription = null,
                                            tint = colors.secondary,
                                            modifier = Modifier.size(22.dp)
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = stringResource(Res.string.settings_gain_mode_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = stringResource(Res.string.settings_gain_mode_subtitle),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                    }

                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("track" to stringResource(Res.string.settings_gain_mode_track), "album" to stringResource(Res.string.settings_gain_mode_album)).forEach { (modeKey, modeLabel) ->
                                            val isSelected = replayGainMode == modeKey
                                            val animatedContainerColor by animateColorAsState(
                                                targetValue = if (isSelected) colors.primary else colors.surfaceContainerHighest,
                                                label = "gainModeContainer"
                                            )
                                            val animatedContentColor by animateColorAsState(
                                                targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                                                label = "gainModeContent"
                                            )

                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = animatedContainerColor,
                                                modifier = Modifier
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { viewModel.setReplayGainMode(modeKey) }
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = modeLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = animatedContentColor,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    val crossfadeEnabled by viewModel.crossfadeEnabled.collectAsState()
                    val crossfadeDuration by viewModel.crossfadeDurationSeconds.collectAsState()
                    val audioFadeOnPlayPause by viewModel.audioFadeOnPlayPause.collectAsState()
                    val showQueueHistory by viewModel.showQueueHistory.collectAsState()

                    var crossfadeDurationDraft by remember(crossfadeDuration) {
                        mutableStateOf(crossfadeDuration.toFloat())
                    }

                    val crossfadeSecondsTemplate = stringResource(Res.string.common_duration_s, 999)
SettingsSubsection(title = stringResource(Res.string.settings_section_queue_transitions)) {
                        val crossfadeShape = when {
                            crossfadeEnabled -> getGroupShape(0, 4)
                            else -> getGroupShape(0, 3)
                        }

                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_crossfade_title),
                            subtitle = stringResource(Res.string.settings_crossfade_subtitle),
                            checked = crossfadeEnabled,
                            onCheckedChange = { viewModel.setCrossfadeEnabled(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_align_justify_space_even), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = crossfadeShape
                        )

                        AnimatedVisibility(
                            visible = crossfadeEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            ExpressiveSliderSettingsRow(
                                title = stringResource(Res.string.settings_crossfade_duration_title),
                                value = crossfadeDurationDraft,
                                valueRange = 1f..12f,
                                steps = 10,
                                onValueChange = { crossfadeDurationDraft = it },
                                onValueChangeFinished = {
                                    val selected = crossfadeDurationDraft.roundToInt()
                                    if (selected != crossfadeDuration) {
                                        viewModel.setCrossfadeDurationSeconds(selected)
                                    }
                                },
                                valueText = { value -> crossfadeSecondsTemplate.replace("999", "${value.roundToInt()}") },
                                shape = getGroupShape(1, 4)
                            )
                        }

                        val audioFadeShape = when {
                            crossfadeEnabled -> getGroupShape(2, 4)
                            else -> getGroupShape(1, 3)
                        }

                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_audio_fade_title),
                            subtitle = stringResource(Res.string.settings_audio_fade_subtitle),
                            checked = audioFadeOnPlayPause,
                            onCheckedChange = { viewModel.setAudioFadeOnPlayPause(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_automirrored_rounded_volume_up), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = audioFadeShape
                        )

                        val queueHistoryShape = when {
                            crossfadeEnabled -> getGroupShape(3, 4)
                            else -> getGroupShape(2, 3)
                        }

                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_show_queue_history_title),
                            subtitle = stringResource(Res.string.settings_show_queue_history_subtitle),
                            checked = showQueueHistory,
                            onCheckedChange = { viewModel.setShowQueueHistory(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_automirrored_rounded_queue_music), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = queueHistoryShape
                        )
                    }
                }

                item {
                    val savedSpeedsCount by viewModel.savedSongSpeedsCount.collectAsState()
                    var showClearConfirmDialog by remember { mutableStateOf(false) }

                    SettingsSubsection(title = stringResource(Res.string.settings_section_playback_speed)) {
                        val windowInfo = LocalWindowInfo.current
                        val density = LocalDensity.current
                        val isSmallScreen = with(density) { windowInfo.containerSize.width.toDp() } < 800.dp

                        Surface(
                            shape = getGroupShape(0, 1),
                            color = colors.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                val isCompact = isSmallScreen || maxWidth < 640.dp

                                if (isCompact) {
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier.size(24.dp).padding(top = 2.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.ic_rounded_speed),
                                                    contentDescription = null,
                                                    tint = colors.secondary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(16.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(Res.string.settings_saved_speeds_title),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = if (savedSpeedsCount > 0) {
                                                        if (savedSpeedsCount == 1) stringResource(Res.string.settings_saved_speeds_one, savedSpeedsCount) else stringResource(Res.string.settings_saved_speeds_other, savedSpeedsCount)
                                                    } else {
                                                        stringResource(Res.string.settings_saved_speeds_none)
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }

                                        if (savedSpeedsCount > 0) {
                                            FilledTonalButton(
                                                onClick = { showClearConfirmDialog = true },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = colors.errorContainer,
                                                    contentColor = colors.onErrorContainer
                                                )
                                            ) {
                                                Text(stringResource(Res.string.settings_clear_all))
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f).padding(end = 16.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.size(24.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.ic_rounded_speed),
                                                    contentDescription = null,
                                                    tint = colors.secondary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(16.dp))

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.settings_saved_speeds_title),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onSurface
                                                )
                                                Text(
                                                    text = if (savedSpeedsCount > 0) {
                                                        if (savedSpeedsCount == 1) stringResource(Res.string.settings_saved_speeds_one, savedSpeedsCount) else stringResource(Res.string.settings_saved_speeds_other, savedSpeedsCount)
                                                    } else {
                                                        stringResource(Res.string.settings_saved_speeds_none)
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }

                                        if (savedSpeedsCount > 0) {
                                            FilledTonalButton(
                                                onClick = { showClearConfirmDialog = true },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = colors.errorContainer,
                                                    contentColor = colors.onErrorContainer
                                                )
                                            ) {
                                                Text(stringResource(Res.string.settings_clear_all))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showClearConfirmDialog) {
                            AlertDialog(
                                onDismissRequest = { showClearConfirmDialog = false },
                                title = { Text(stringResource(Res.string.settings_clear_speeds_title)) },
                                text = { Text(stringResource(Res.string.settings_clear_speeds_message, savedSpeedsCount)) },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            viewModel.clearAllSavedSongSpeeds()
                                            showClearConfirmDialog = false
                                        }
                                    ) {
                                        Text(stringResource(Res.string.action_clear), color = colors.error)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showClearConfirmDialog = false }) {
                                        Text(stringResource(Res.string.action_cancel))
                                    }
                                }
                            )
                        }
                    }
                }

                item {
                    val closeToTray by viewModel.closeToTray.collectAsState()

                    SettingsSubsection(title = stringResource(Res.string.settings_section_background_playback)) {
                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_close_to_tray_title),
                            subtitle = stringResource(Res.string.settings_close_to_tray_subtitle),
                            checked = closeToTray,
                            onCheckedChange = { viewModel.setCloseToTray(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_layers), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(0, 1)
                        )
                    }
                }
}
