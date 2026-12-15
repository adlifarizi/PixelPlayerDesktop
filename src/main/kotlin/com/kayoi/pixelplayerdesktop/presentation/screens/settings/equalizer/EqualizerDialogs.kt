// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.equalizer

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.components.trackInputFocus
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kayoi.pixelplayerdesktop.data.model.EqualizerPreset
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveSwitchRow
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import kotlin.math.roundToInt


@Composable
fun EqualizerDialog(
    viewModel: PlayerViewModel,
    onDismiss: () -> Unit
) {
    TrackDialogInput()
    val colors = MaterialTheme.colorScheme

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .widthIn(min = 600.dp, max = 800.dp)
                .fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(painterResource(Res.drawable.ic_rounded_graphic_eq), null, tint = colors.onPrimaryContainer, modifier = Modifier.size(22.dp))
                            }
                        }
                        Text(
                            text = stringResource(Res.string.eq_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(painterResource(Res.drawable.ic_rounded_close), contentDescription = stringResource(Res.string.action_close))
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = colors.outlineVariant.copy(alpha = 0.5f))

                Box(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    EqualizerContent(viewModel = viewModel, isDialogMode = true)
                }
            }
        }
    }
}

@Composable
internal fun SavePresetDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    TrackDialogInput()
    var presetName by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.eq_save_custom_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.eq_save_custom_prompt))
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text(stringResource(Res.string.eq_preset_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().trackInputFocus()
                )
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = { if (presetName.isNotBlank()) onSave(presetName.trim()) },
                enabled = presetName.isNotBlank()
            ) {
                Text(stringResource(Res.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        }
    )
}

@Composable
internal fun ManagePresetsDialog(
    customPresets: List<EqualizerPreset>,
    pinnedNames: List<String>,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var renamingTarget by remember { mutableStateOf<EqualizerPreset?>(null) }
    var newName by remember { mutableStateOf("") }

    if (renamingTarget != null) {
        TrackDialogInput()
        AlertDialog(
            onDismissRequest = { renamingTarget = null },
            title = { Text(stringResource(Res.string.eq_rename_preset_title)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(Res.string.eq_new_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().trackInputFocus()
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        val target = renamingTarget ?: return@FilledTonalButton
                        if (newName.isNotBlank()) {
                            onRename(target.name, newName.trim())
                            renamingTarget = null
                        }
                    },
                    enabled = newName.isNotBlank()
                ) {
                    Text(stringResource(Res.string.eq_rename_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTarget = null }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    TrackDialogInput()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.eq_manage_presets_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (customPresets.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(Res.string.eq_no_custom_presets), color = colors.onSurfaceVariant)
                    }
                } else {
                    customPresets.forEach { preset ->
                        val isPinned = pinnedNames.contains(preset.name)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preset.displayName,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f)
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(onClick = { onTogglePin(preset.name) }) {
                                        Icon(painterResource(Res.drawable.ic_rounded_push_pin),
                                            contentDescription = stringResource(Res.string.eq_pin_cd),
                                            tint = if (isPinned) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                    IconButton(onClick = {
                                        renamingTarget = preset
                                        newName = preset.displayName
                                    }) {
                                        Icon(painterResource(Res.drawable.ic_rounded_edit), contentDescription = stringResource(Res.string.eq_rename_action), tint = colors.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDelete(preset.name) }) {
                                        Icon(painterResource(Res.drawable.ic_rounded_delete), contentDescription = stringResource(Res.string.action_delete), tint = colors.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_done))
            }
        }
    )
}
