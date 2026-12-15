// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.library

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.pluralStringResource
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

fun LazyListScope.librarySettingsContent(
    viewModel: PlayerViewModel,
    colors: ColorScheme,
    onRescanLibrary: () -> Unit,
    onOpenFoldersDetail: () -> Unit,
    onOpenArtistsDetail: () -> Unit,
    onOpenDuplicatesDetail: () -> Unit
) {
                item {
                    val musicDirectories by viewModel.musicDirectories.collectAsState()
                    val excludedDirectories by viewModel.excludedDirectories.collectAsState()
                    val artistDelimiters by viewModel.artistDelimiters.collectAsState()
                    val wordDelimiters by viewModel.wordDelimiters.collectAsState()

                    val folderSubtitle = when {
                        musicDirectories.isEmpty() -> stringResource(Res.string.settings_music_folders_none)
                        excludedDirectories.isEmpty() -> pluralStringResource(Res.plurals.settings_music_folders, musicDirectories.size, musicDirectories.size)
                        else -> stringResource(Res.string.settings_music_folders_excluded, musicDirectories.size, excludedDirectories.size)
                    }

                    val artistSubtitle = pluralStringResource(Res.plurals.settings_artists_subtitle, wordDelimiters.size, artistDelimiters.joinToString(" "), wordDelimiters.size)

                    SettingsSubsection(title = stringResource(Res.string.settings_section_library_structure)) {
                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.settings_music_folders_title),
                            subtitle = folderSubtitle,
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_outlined_folder), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(0, 2),
                            onClick = onOpenFoldersDetail
                        )

                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.settings_artists_title),
                            subtitle = artistSubtitle,
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_outlined_person), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(1, 2),
                            onClick = onOpenArtistsDetail
                        )
                    }
                }

                item {
                    val minSongDuration by viewModel.minSongDurationMs.collectAsState()
                    val minTracksPerAlbum by viewModel.minTracksPerAlbum.collectAsState()
                    val albumArtCacheLimitMb by viewModel.albumArtCacheLimitMb.collectAsState()

                    var minSongDurationDraft by remember(minSongDuration) {
                        mutableStateOf(minSongDuration.toFloat())
                    }
                    var minTracksPerAlbumDraft by remember(minTracksPerAlbum) {
                        mutableStateOf(minTracksPerAlbum.toFloat())
                    }
                    var albumArtCacheLimitDraft by remember(albumArtCacheLimitMb) {
                        mutableStateOf(albumArtCacheLimitMb.toFloat())
                    }

                    val secondsTemplate = stringResource(Res.string.common_duration_s, 999)
val mbTemplate = stringResource(Res.string.settings_value_mb, 999)
SettingsSubsection(title = stringResource(Res.string.settings_section_filtering)) {
                        ExpressiveSliderSettingsRow(
                            title = stringResource(Res.string.settings_min_song_duration_title),
                            value = minSongDurationDraft,
                            valueRange = 0f..120000f,
                            steps = 23,
                            onValueChange = { minSongDurationDraft = it },
                            onValueChangeFinished = {
                                val selected = minSongDurationDraft.roundToInt()
                                if (selected != minSongDuration) {
                                    viewModel.setMinSongDuration(selected)
                                }
                            },
                            valueText = { value -> secondsTemplate.replace("999", "${(value / 1000).toInt()}") },
                            shape = getGroupShape(0, 3)
                        )

                        ExpressiveSliderSettingsRow(
                            title = stringResource(Res.string.settings_min_tracks_album_title),
                            value = minTracksPerAlbumDraft,
                            valueRange = 1f..5f,
                            steps = 3,
                            onValueChange = { minTracksPerAlbumDraft = it },
                            onValueChangeFinished = {
                                val selected = minTracksPerAlbumDraft.roundToInt()
                                if (selected != minTracksPerAlbum) {
                                    viewModel.setMinTracksPerAlbum(selected)
                                }
                            },
                            valueText = { value -> "${value.roundToInt()}" },
                            shape = getGroupShape(1, 3)
                        )

                        ExpressiveSliderSettingsRow(
                            title = stringResource(Res.string.settings_album_art_cache_title),
                            value = albumArtCacheLimitDraft,
                            valueRange = 50f..1500f,
                            steps = 28,
                            onValueChange = { albumArtCacheLimitDraft = it },
                            onValueChangeFinished = {
                                val selected = albumArtCacheLimitDraft.roundToInt()
                                if (selected != albumArtCacheLimitMb) {
                                    viewModel.setAlbumArtCacheLimitMb(selected)
                                }
                            },
                            valueText = { value -> mbTemplate.replace("999", "${value.roundToInt()}") },
                            shape = getGroupShape(2, 3)
                        )
                    }
                }

                item {
                    val scanProgress by viewModel.scanProgress.collectAsState()
                    val isScanning = scanProgress is ScanProgress.Scanning
                    val autoScanLrcFiles by viewModel.autoScanLrcFiles.collectAsState()
                    var showRebuildDialog by remember { mutableStateOf(false) }

                    if (showRebuildDialog) {
                        TrackDialogInput()
                        AlertDialog(
                            onDismissRequest = { showRebuildDialog = false },
                            icon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_outlined_delete_forever),
                                    contentDescription = null,
                                    tint = colors.error
                                )
                            },
                            title = {
                                Text(
                                    text = stringResource(Res.string.settings_rebuild_db_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(Res.string.settings_rebuild_db_message),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showRebuildDialog = false
                                        viewModel.rebuildDatabase()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.error,
                                        contentColor = colors.onError
                                    )
                                ) {
                                    Text(stringResource(Res.string.settings_rebuild_action))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRebuildDialog = false }) {
                                    Text(stringResource(Res.string.action_cancel))
                                }
                            }
                        )
                    }

                    SettingsSubsection(title = stringResource(Res.string.settings_section_sync_scanning)) {
                        Surface(
                            shape = getGroupShape(0, 3),
                            color = colors.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(painterResource(Res.drawable.ic_outlined_sync), null, tint = colors.secondary, modifier = Modifier.size(22.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(Res.string.settings_refresh_library_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = stringResource(Res.string.settings_refresh_library_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }

                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val isStacked = maxWidth < 400.dp

                                    if (isStacked) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = onRescanLibrary,
                                                enabled = !isScanning,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth().height(42.dp)
                                            ) {
                                                Icon(painterResource(Res.drawable.ic_rounded_refresh), contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(Res.string.settings_full_rescan), textAlign = TextAlign.Center)
                                            }

                                            OutlinedButton(
                                                onClick = { showRebuildDialog = true },
                                                enabled = !isScanning,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = colors.error
                                                ),
                                                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                                                modifier = Modifier.fillMaxWidth().height(42.dp)
                                            ) {
                                                Icon(painterResource(Res.drawable.ic_outlined_delete_forever), contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(Res.string.settings_rebuild_database), textAlign = TextAlign.Center)
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = onRescanLibrary,
                                                enabled = !isScanning,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.weight(1f).height(42.dp)
                                            ) {
                                                Icon(painterResource(Res.drawable.ic_rounded_refresh), contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(Res.string.settings_full_rescan), textAlign = TextAlign.Center)
                                            }

                                            OutlinedButton(
                                                onClick = { showRebuildDialog = true },
                                                enabled = !isScanning,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = colors.error
                                                ),
                                                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                                                modifier = Modifier.weight(1f).height(42.dp)
                                            ) {
                                                Icon(painterResource(Res.drawable.ic_outlined_delete_forever), contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(Res.string.settings_rebuild_database), textAlign = TextAlign.Center)
                                            }
                                        }
                                    }
                                }

                                if (isScanning) {
                                    val progress = scanProgress as ScanProgress.Scanning
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (progress.totalDiscovered > 0) {
                                        LinearProgressIndicator(
                                            progress = { progress.scannedCount.toFloat() / progress.totalDiscovered.coerceAtLeast(1) },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                            strokeCap = StrokeCap.Round,
                                            gapSize = 4.dp,
                                            trackColor = colors.surfaceContainerHighest
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                            strokeCap = StrokeCap.Round,
                                            gapSize = 4.dp,
                                            trackColor = colors.surfaceContainerHighest
                                        )
                                    }
                                    Text(
                                        text = stringResource(Res.string.settings_scanning_progress, progress.scannedCount, progress.totalDiscovered),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_auto_scan_lyrics_title),
                            subtitle = stringResource(Res.string.settings_auto_scan_lyrics_subtitle),
                            checked = autoScanLrcFiles,
                            onCheckedChange = { viewModel.setAutoScanLrcFiles(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_outlined_folder), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(1, 3)
                        )

                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.settings_find_duplicates_title),
                            subtitle = stringResource(Res.string.settings_find_duplicates_subtitle),
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_outlined_content_copy), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(2, 3),
                            onClick = onOpenDuplicatesDetail
                        )
                    }
                }

                item {
                    val fetchDeezerImages by viewModel.fetchDeezerArtistImages.collectAsState()
                    val fetchOnlineLyrics by viewModel.fetchOnlineLyrics.collectAsState()

                    SettingsSubsection(title = stringResource(Res.string.settings_section_online_services)) {
                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_deezer_portraits_title),
                            subtitle = stringResource(Res.string.settings_deezer_portraits_subtitle),
                            checked = fetchDeezerImages,
                            onCheckedChange = { viewModel.setFetchDeezerArtistImages(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_outlined_person), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(0, 2)
                        )

                        ExpressiveSwitchRow(
                            title = stringResource(Res.string.settings_lrclib_title),
                            subtitle = stringResource(Res.string.settings_lrclib_subtitle),
                            checked = fetchOnlineLyrics,
                            onCheckedChange = { viewModel.setFetchOnlineLyrics(it) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_outlined_sync), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(1, 2)
                        )
                    }
                }

                item {
                    val currentLyricsPriority by viewModel.lyricsSourcePreference.collectAsState()
                    var showResetLyricsDialog by remember { mutableStateOf(false) }

                    if (showResetLyricsDialog) {
                        TrackDialogInput()
                        AlertDialog(
                            onDismissRequest = { showResetLyricsDialog = false },
                            icon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_outlined_clear_all),
                                    contentDescription = null,
                                    tint = colors.error
                                )
                            },
                            title = {
                                Text(
                                    text = stringResource(Res.string.settings_reset_lyrics_confirm_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(Res.string.settings_reset_lyrics_confirm_message),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showResetLyricsDialog = false
                                        viewModel.resetAllLyrics()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.error,
                                        contentColor = colors.onError
                                    )
                                ) {
                                    Text(stringResource(Res.string.action_reset))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showResetLyricsDialog = false }) {
                                    Text(stringResource(Res.string.action_cancel))
                                }
                            }
                        )
                    }

                    SettingsSubsection(title = stringResource(Res.string.settings_section_lyrics_management)) {
                        Surface(
                            shape = getGroupShape(0, 2),
                            color = colors.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_lyrics),
                                        contentDescription = null,
                                        tint = colors.secondary,
                                        modifier = Modifier.size(22.dp)
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(Res.string.settings_lyrics_priority_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = stringResource(Res.string.settings_lyrics_priority_subtitle),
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
                                    LyricsSourcePreference.entries.forEach { preference ->
                                        val isSelected = preference == currentLyricsPriority
                                        val animatedContainerColor by animateColorAsState(
                                            targetValue = if (isSelected) colors.primary else colors.surfaceContainerHighest,
                                            label = "lyricsPriorityContainer"
                                        )
                                        val animatedContentColor by animateColorAsState(
                                            targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                                            label = "lyricsPriorityContent"
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = animatedContainerColor,
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { viewModel.setLyricsSourcePreference(preference) }
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = stringResource(preference.labelRes),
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

                        ExpressiveSettingsRow(
                            title = stringResource(Res.string.settings_reset_lyrics_title),
                            subtitle = stringResource(Res.string.settings_reset_lyrics_subtitle),
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_outlined_clear_all), null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_chevron_right), null, tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
                            },
                            shape = getGroupShape(1, 2),
                            onClick = { showResetLyricsDialog = true }
                        )
                    }
                }
}
