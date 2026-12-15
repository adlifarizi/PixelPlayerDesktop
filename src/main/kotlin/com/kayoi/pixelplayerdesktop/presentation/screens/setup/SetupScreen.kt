// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.setup

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_close
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_dark_mode
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_folder
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_light_mode
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.WindowControls
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.windowDragArea
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.library.countAudioFilesDeep
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.RoundedSans
import com.kayoi.pixelplayerdesktop.utils.system.DesktopPathProvider
import com.kayoi.pixelplayerdesktop.utils.system.DirectoryPicker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

private enum class SetupStep(val index: Int, val titleRes: StringResource) {
    WELCOME(0, Res.string.setup_step_welcome),
    FOLDERS(1, Res.string.settings_music_folders_title),
    PREFERENCES(2, Res.string.setup_step_preferences),
    ALL_SET(3, Res.string.setup_step_ready)
}

@Composable
fun SetupScreen(
    viewModel: PlayerViewModel,
    onSetupComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var currentStep by remember { mutableStateOf(SetupStep.WELCOME) }

    val savedDirectories by viewModel.musicDirectories.collectAsState()
    val isDarkTheme by viewModel.isDarkMode.collectAsState()
    val fetchDeezerImages by viewModel.fetchDeezerArtistImages.collectAsState()
    val fetchOnlineLyrics by viewModel.fetchOnlineLyrics.collectAsState()

    val configuredDirectories = remember {
        mutableStateListOf<String>().apply {
            if (savedDirectories.isNotEmpty()) {
                addAll(savedDirectories)
            } else {
                DesktopPathProvider.defaultMusicDirectories.forEach { defDir ->
                    val file = File(defDir)
                    if (file.exists() && file.isDirectory) {
                        add(file.absolutePath)
                    }
                }
            }
        }
    }

    val backgroundBrush = Brush.radialGradient(
        colors = listOf(
            colors.primary.copy(alpha = 0.08f),
            colors.surfaceContainerLowest
        ),
        radius = 1200f
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceContainerLowest)
            .background(backgroundBrush)
    ) {
        // The wizard draws no top bar, so this row carries the window's own furniture: it is
        // the drag handle and the place the reduce/maximize/close controls live.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .windowDragArea(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_app_logo),
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "PixelPlayer",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.outline
                    )
                    Text(
                        text = stringResource(Res.string.setup_wizard_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            WindowControls(compact = true)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = maxWidth.coerceAtMost(880.dp)
            val cardHeight = maxHeight.coerceAtMost(650.dp)

            Card(
                modifier = Modifier
                    .width(cardWidth)
                    .height(cardHeight),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.surfaceContainer
                ),
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SetupStepProgressIndicator(
                        currentStep = currentStep,
                        onStepClick = { targetStep ->
                            if (targetStep.index < currentStep.index) {
                                currentStep = targetStep
                            }
                        }
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 12.dp)
                    ) {
                        AnimatedContent(
                            targetState = currentStep,
                            transitionSpec = {
                                if (targetState.index > initialState.index) {
                                    (slideInHorizontally { width -> width / 3 } + fadeIn(tween(250)))
                                        .togetherWith(slideOutHorizontally { width -> -width / 3 } + fadeOut(tween(200)))
                                } else {
                                    (slideInHorizontally { width -> -width / 3 } + fadeIn(tween(250)))
                                        .togetherWith(slideOutHorizontally { width -> width / 3 } + fadeOut(tween(200)))
                                }
                            },
                            label = "SetupStepTransition"
                        ) { step ->
                            when (step) {
                                SetupStep.WELCOME -> WelcomeStepContent()
                                SetupStep.FOLDERS -> FoldersStepContent(
                                    directories = configuredDirectories,
                                    onAddDirectory = { dir ->
                                        val abs = dir.absolutePath
                                        if (!configuredDirectories.contains(abs)) {
                                            configuredDirectories.add(abs)
                                        }
                                    },
                                    onRemoveDirectory = { dir ->
                                        configuredDirectories.remove(dir)
                                    }
                                )
                                SetupStep.PREFERENCES -> PreferencesStepContent(
                                    isDarkTheme = isDarkTheme,
                                    onToggleDarkTheme = { viewModel.toggleDarkMode() },
                                    fetchDeezerImages = fetchDeezerImages,
                                    onToggleDeezerImages = { viewModel.setFetchDeezerArtistImages(it) },
                                    fetchOnlineLyrics = fetchOnlineLyrics,
                                    onToggleOnlineLyrics = { viewModel.setFetchOnlineLyrics(it) }
                                )
                                SetupStep.ALL_SET -> AllSetStepContent()
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentStep.index > 0) {
                            OutlinedButton(
                                onClick = {
                                    val previous = SetupStep.entries.getOrNull(currentStep.index - 1)
                                    if (previous != null) currentStep = previous
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(painterResource(Res.drawable.ic_automirrored_rounded_arrow_back), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(Res.string.setup_action_back))
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Button(
                            onClick = {
                                if (currentStep == SetupStep.ALL_SET) {
                                    savedDirectories.filter { !configuredDirectories.contains(it) }.forEach {
                                        viewModel.removeMusicDirectory(it)
                                    }
                                    configuredDirectories.forEach {
                                        if (!savedDirectories.contains(it)) {
                                            viewModel.addMusicDirectory(it)
                                        }
                                    }
                                    onSetupComplete()
                                } else {
                                    val next = SetupStep.entries.getOrNull(currentStep.index + 1)
                                    if (next != null) currentStep = next
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            modifier = Modifier.height(44.dp)
                        ) {
                            if (currentStep == SetupStep.ALL_SET) {
                                Icon(painterResource(Res.drawable.ic_rounded_check), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(Res.string.setup_action_start_playing), fontWeight = FontWeight.Bold)
                            } else {
                                Text(if (currentStep == SetupStep.WELCOME) stringResource(Res.string.setup_action_get_started) else stringResource(Res.string.setup_action_continue), fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(painterResource(Res.drawable.ic_automirrored_rounded_arrow_forward), contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupStepProgressIndicator(
    currentStep: SetupStep,
    onStepClick: (SetupStep) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SetupStep.entries.forEach { step ->
                val isActive = step == currentStep
                val isCompleted = step.index < currentStep.index

                val containerColor by animateColorAsState(
                    targetValue = when {
                        isActive -> colors.primary
                        isCompleted -> colors.secondaryContainer
                        else -> Color.Transparent
                    },
                    animationSpec = tween(220),
                    label = "stepPillContainer"
                )

                val contentColor by animateColorAsState(
                    targetValue = when {
                        isActive -> colors.onPrimary
                        isCompleted -> colors.onSecondaryContainer
                        else -> colors.onSurfaceVariant.copy(alpha = 0.7f)
                    },
                    animationSpec = tween(220),
                    label = "stepPillContent"
                )

                Surface(
                    shape = CircleShape,
                    color = containerColor,
                    contentColor = contentColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = isCompleted) { onStepClick(step) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isCompleted) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_check),
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) colors.onPrimary.copy(alpha = 0.25f) else colors.surfaceContainerHighest,
                                modifier = Modifier.size(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${step.index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isActive) colors.onPrimary else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(step.titleRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

