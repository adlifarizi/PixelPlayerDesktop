// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_graphic_eq
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_speaker
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_speed
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_timer
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_tune
import com.kayoi.pixelplayerdesktop.generated.resources.player_audio_output_device
import com.kayoi.pixelplayerdesktop.generated.resources.player_equalizer
import com.kayoi.pixelplayerdesktop.generated.resources.player_sleep_timer
import com.kayoi.pixelplayerdesktop.generated.resources.player_sleep_timer_active
import com.kayoi.pixelplayerdesktop.generated.resources.player_speed_active
import com.kayoi.pixelplayerdesktop.generated.resources.player_speed_label
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlButton
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlIconSize

@Composable
internal fun PlayerTuneButton(
    equalizerEnabled: Boolean,
    playbackSpeed: Float,
    isSleepTimerActive: Boolean,
    onOpenEqualizer: () -> Unit,
    onOpenAudioDevice: () -> Unit,
    onOpenPlaybackSpeed: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var showTuneMenu by remember { mutableStateOf(false) }
    val anyAudioTweakActive = equalizerEnabled || playbackSpeed != 1.0f || isSleepTimerActive
    val tuneContainerColor = if (anyAudioTweakActive) colors.primary else colors.surfaceContainerHighest
    val tuneContentColor = if (anyAudioTweakActive) colors.onPrimary else colors.onSurface

    Box(modifier = modifier) {
        AppTooltip(
            text = stringResource(Res.string.player_equalizer) + " / " +
                stringResource(Res.string.player_speed_label) + " / " +
                stringResource(Res.string.player_sleep_timer),
            alignment = Alignment.BottomCenter,
            offset = DpOffset(0.dp, 6.dp)
        ) {
            HeaderControlButton(
                onClick = { showTuneMenu = true },
                shape = shape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = tuneContainerColor,
                    contentColor = tuneContentColor
                ),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_tune),
                    contentDescription = stringResource(Res.string.player_equalizer),
                    modifier = Modifier.size(HeaderControlIconSize)
                )
            }
        }

        DropdownMenu(
            expanded = showTuneMenu,
            onDismissRequest = { showTuneMenu = false },
            offset = DpOffset(0.dp, 8.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = colors.surfaceContainerHigh
        ) {
            TuneMenuItem(
                label = stringResource(Res.string.player_equalizer),
                icon = Res.drawable.ic_rounded_graphic_eq,
                active = equalizerEnabled,
                onClick = {
                    showTuneMenu = false
                    onOpenEqualizer()
                }
            )
            TuneMenuItem(
                label = stringResource(Res.string.player_audio_output_device),
                icon = Res.drawable.ic_rounded_speaker,
                onClick = {
                    showTuneMenu = false
                    onOpenAudioDevice()
                }
            )
            TuneMenuItem(
                label = if (playbackSpeed != 1.0f) {
                    stringResource(Res.string.player_speed_active, playbackSpeed.toString())
                } else {
                    stringResource(Res.string.player_speed_label)
                },
                icon = Res.drawable.ic_rounded_speed,
                active = playbackSpeed != 1.0f,
                onClick = {
                    showTuneMenu = false
                    onOpenPlaybackSpeed()
                }
            )
            TuneMenuItem(
                label = if (isSleepTimerActive) {
                    stringResource(Res.string.player_sleep_timer_active)
                } else {
                    stringResource(Res.string.player_sleep_timer)
                },
                icon = Res.drawable.ic_rounded_timer,
                active = isSleepTimerActive,
                onClick = {
                    showTuneMenu = false
                    onOpenSleepTimer()
                }
            )
        }
    }
}

@Composable
private fun TuneMenuItem(
    label: String,
    icon: DrawableResource,
    onClick: () -> Unit,
    active: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (active) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = if (active) {
            {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                )
            }
        } else null,
        onClick = onClick
    )
}
