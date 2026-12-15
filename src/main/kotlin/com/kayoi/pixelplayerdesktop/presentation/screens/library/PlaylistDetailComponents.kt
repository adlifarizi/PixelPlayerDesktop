// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.library

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

import com.kayoi.pixelplayerdesktop.data.model.QuickAccessType
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_outlined_file_upload
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_add
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_delete
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_drag_indicator
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_edit
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_more_vert
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_play_arrow
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_push_pin
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_remove_circle_outline
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_shuffle
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AddSongsToPlaylistDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.CreatePlaylistDialog
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveScrollBar
import com.kayoi.pixelplayerdesktop.presentation.components.PlaylistCover
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.components.library.EnhancedSongListItem
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.utils.system.DirectoryPicker


@Composable
internal fun formatDurationHuman(durationMs: Long): String {
    if (durationMs <= 0) return ""
    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 -> stringResource(Res.string.common_duration_hm, hours, minutes)
        minutes > 0 -> stringResource(Res.string.common_duration_ms, minutes, seconds)
        else -> stringResource(Res.string.common_duration_s, seconds)
    }
}

@Composable
internal fun PlaylistHeaderActions(
    localSongs: List<Song>,
    isRemoveModeEnabled: Boolean,
    onToggleRemoveMode: () -> Unit,
    isReorderModeEnabled: Boolean,
    onToggleReorderMode: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onAddSongs: () -> Unit,
    onEditPlaylist: () -> Unit = {},
    onRename: () -> Unit,
    onExport: () -> Unit = {},
    onDelete: () -> Unit,
    isWide: Boolean = true,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var isMenuExpanded by remember { mutableStateOf(false) }

    val playCornerTL = 28.dp
    val playCornerBL = 28.dp
    val playCornerTR = 8.dp
    val playCornerBR = 8.dp

    val shuffleCornerTL = 8.dp
    val shuffleCornerBL = 8.dp
    val shuffleCornerTR = 28.dp
    val shuffleCornerBR = 28.dp

    val heroHeight = if (isWide) 42.dp else 46.dp
    val chipHeight = 36.dp

    val removeBtnBg by animateColorAsState(
        targetValue = if (isRemoveModeEnabled) colors.tertiary else colors.surfaceContainerHigh,
        label = "removeBtnBg"
    )
    val removeBtnContent by animateColorAsState(
        targetValue = if (isRemoveModeEnabled) colors.onTertiary else colors.onSurface,
        label = "removeBtnContent"
    )
    val removeCorner by animateDpAsState(
        targetValue = if (isRemoveModeEnabled) 18.dp else 12.dp,
        label = "removeCorner"
    )

    val reorderBtnBg by animateColorAsState(
        targetValue = if (isReorderModeEnabled) colors.tertiary else colors.surfaceContainerHigh,
        label = "reorderBtnBg"
    )
    val reorderBtnContent by animateColorAsState(
        targetValue = if (isReorderModeEnabled) colors.onTertiary else colors.onSurface,
        label = "reorderBtnContent"
    )
    val reorderCorner by animateDpAsState(
        targetValue = if (isReorderModeEnabled) 18.dp else 12.dp,
        label = "reorderCorner"
    )

    Column(
        modifier = if (isWide) modifier.width(IntrinsicSize.Max) else modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        if (localSongs.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(
                        topStart = playCornerTL,
                        bottomStart = playCornerBL,
                        topEnd = playCornerTR,
                        bottomEnd = playCornerBR
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 4.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.weight(1f).height(heroHeight)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_play_arrow),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.action_play), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                FilledTonalButton(
                    onClick = onShuffle,
                    shape = RoundedCornerShape(
                        topStart = shuffleCornerTL,
                        bottomStart = shuffleCornerBL,
                        topEnd = shuffleCornerTR,
                        bottomEnd = shuffleCornerBR
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 3.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.weight(1f).height(heroHeight)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_shuffle),
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.action_shuffle), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }

        Row(
            modifier = if (isWide) Modifier else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onAddSongs,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.tertiaryContainer,
                    contentColor = colors.onTertiaryContainer
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 3.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(chipHeight)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_add),
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(stringResource(Res.string.playlist_add_songs), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }

            if (localSongs.isNotEmpty()) {
                FilledTonalButton(
                    onClick = onToggleReorderMode,
                    shape = RoundedCornerShape(reorderCorner),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = reorderBtnBg,
                        contentColor = reorderBtnContent
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 3.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(chipHeight)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_drag_indicator),
                        contentDescription = stringResource(Res.string.playlist_toggle_reorder_cd),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(Res.string.playlist_reorder), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }

                FilledTonalButton(
                    onClick = onToggleRemoveMode,
                    shape = RoundedCornerShape(removeCorner),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = removeBtnBg,
                        contentColor = removeBtnContent
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 3.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(chipHeight)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_remove_circle_outline),
                        contentDescription = stringResource(Res.string.playlist_toggle_remove_cd),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(Res.string.action_remove), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            FilledTonalButton(
                onClick = onEditPlaylist,
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surfaceContainerHigh,
                    contentColor = colors.onSurface
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 3.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(chipHeight)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_edit),
                    contentDescription = stringResource(Res.string.playlist_edit_title),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(stringResource(Res.string.action_edit), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }

            Box {
                FilledTonalIconButton(
                    onClick = { isMenuExpanded = true },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceVariant
                    ),
                    modifier = Modifier.size(chipHeight)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_more_vert),
                        contentDescription = stringResource(Res.string.action_options),
                        modifier = Modifier.size(18.dp)
                    )
                }

                MaterialTheme(
                    shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(20.dp))
                ) {
                    DropdownMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false },
                        offset = DpOffset(0.dp, 8.dp),
                        modifier = Modifier
                            .width(200.dp)
                            .background(colors.surfaceContainerHigh, RoundedCornerShape(20.dp))
                            .border(1.dp, colors.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.playlist_edit_title), fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_edit), contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            onClick = {
                                isMenuExpanded = false
                                onEditPlaylist()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.playlist_rename_title), fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_edit), contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            onClick = {
                                isMenuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.playlist_export_m3u), fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_outlined_file_upload), contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            onClick = {
                                isMenuExpanded = false
                                onExport()
                            }
                        )
                        if (onTogglePin != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isPinned) stringResource(Res.string.action_unpin_quick_access) else stringResource(Res.string.action_pin_quick_access),
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_rounded_push_pin),
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                onClick = {
                                    isMenuExpanded = false
                                    onTogglePin()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.playlist_delete_title), fontWeight = FontWeight.Medium, color = colors.error) },
                            leadingIcon = {
                                Icon(painterResource(Res.drawable.ic_rounded_delete), contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            onClick = {
                                isMenuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}
