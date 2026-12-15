// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_queue_music
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_delete_sweep
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_drag_indicator
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_my_location
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_repeat
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_repeat_one
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_shuffle
import org.jetbrains.compose.resources.painterResource
import kotlin.math.abs
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.components.library.EnhancedSongListItem

private val outerCorner = 26.dp
private val innerCorner = 4.dp
private val buttonGap = 2.dp

private data class QueueUiItem(val stableKey: String, val song: Song)

@Composable
fun QueueSidePanel(
    queue: List<Song>,
    currentSong: Song?,
    currentQueueIndex: Int = -1,
    isPlaying: Boolean,
    isShuffleOn: Boolean,
    repeatMode: Int = 0,
    showQueueHistory: Boolean = true,
    onSongClick: (Song, Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit = {},
    onClearQueue: () -> Unit = {},
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    onRemoveItem: ((Int) -> Unit)? = null,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onDelete: ((Song) -> Unit)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onEditMetadata: ((Song) -> Unit)? = null,
    favoriteSongIds: Set<String> = emptySet(),
    isFullPanel: Boolean = false,
    itemContainerColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showClearDialog by remember { mutableStateOf(false) }

    var keyCounter by remember { mutableStateOf(0L) }
    var localQueue by remember { mutableStateOf<List<QueueUiItem>>(emptyList()) }

    val currentSongIndex = remember(localQueue, currentQueueIndex, currentSong) {
        if (currentQueueIndex in localQueue.indices) {
            currentQueueIndex
        } else if (currentSong == null) {
            -1
        } else {
            localQueue.indexOfFirst { it.song.id == currentSong.id }
        }
    }

    val queueIndexOffset = remember(localQueue, currentSongIndex, showQueueHistory) {
        if (showQueueHistory || currentSongIndex < 0) 0 else currentSongIndex
    }

    val displayedQueue = remember(localQueue, queueIndexOffset) {
        if (queueIndexOffset == 0) localQueue else localQueue.drop(queueIndexOffset)
    }

    val currentSongDisplayIndex = remember(currentSongIndex, queueIndexOffset) {
        if (currentSongIndex < 0) -1 else currentSongIndex - queueIndexOffset
    }

    val reorderableState = rememberReorderableLazyListState(
        lazyListState = listState,
        onMove = { from, to ->
            val actualFrom = from.index + queueIndexOffset
            val actualTo = to.index + queueIndexOffset
            localQueue = localQueue.toMutableList().apply {
                add(actualTo, removeAt(actualFrom))
            }
            onMoveItem(actualFrom, actualTo)
        }
    )

    LaunchedEffect(queue) {
        if (!reorderableState.isAnyItemDragging) {
            val oldBuckets = HashMap<String, ArrayDeque<QueueUiItem>>(localQueue.size)
            for (item in localQueue) {
                oldBuckets.getOrPut(item.song.id) { ArrayDeque() }.add(item)
            }
            val newItems = ArrayList<QueueUiItem>(queue.size)
            for (song in queue) {
                val matched = oldBuckets[song.id]?.removeFirstOrNull()
                if (matched != null) {
                    newItems.add(matched.copy(song = song))
                } else {
                    newItems.add(QueueUiItem(stableKey = "q_${keyCounter++}_${song.id}", song = song))
                }
            }
            localQueue = newItems
        }
    }

    // Keep currently playing song in view when not user-dragging
    LaunchedEffect(currentSongDisplayIndex) {
        if (!reorderableState.isAnyItemDragging && currentSongDisplayIndex >= 0 && currentSongDisplayIndex < displayedQueue.size) {
            val visibleItems = listState.layoutInfo.visibleItemsInfo
            val isVisible = visibleItems.any { it.index == currentSongDisplayIndex }
            if (!isVisible) {
                val firstVisible = listState.firstVisibleItemIndex
                val distance = abs(currentSongDisplayIndex - firstVisible)
                if (distance > 15) {
                    val preScrollIndex = if (currentSongDisplayIndex > firstVisible) {
                        (currentSongDisplayIndex - 8).coerceAtLeast(0)
                    } else {
                        (currentSongDisplayIndex + 8).coerceAtMost(displayedQueue.size - 1)
                    }
                    listState.scrollToItem(preScrollIndex)
                }
                listState.animateScrollToItem(currentSongDisplayIndex)
            }
        }
    }

    val isCurrentSongVisible by remember(currentSongDisplayIndex, listState) {
        derivedStateOf {
            if (currentSongDisplayIndex < 0) true
            else {
                val visible = listState.layoutInfo.visibleItemsInfo
                if (visible.isEmpty()) true
                else currentSongDisplayIndex in visible.first().index..visible.last().index
            }
        }
    }

    val showLocateButton = !isCurrentSongVisible && currentSongDisplayIndex >= 0

    val shuffleStartCorner by animateDpAsState(
        targetValue = if (showLocateButton) innerCorner else outerCorner,
        label = "ShuffleStartCorner"
    )

    val gapBetweenLocateAndNext by animateDpAsState(
        targetValue = if (showLocateButton) buttonGap else 0.dp,
        label = "GapBetweenLocateAndNext"
    )

    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val screenWidth = with(density) { windowInfo.containerSize.width.toDp() }
    val panelWidth = if (screenWidth < 960.dp) 320.dp else 360.dp

    Row(
        modifier = modifier
            .fillMaxHeight()
            .then(if (isFullPanel) Modifier.fillMaxWidth() else Modifier.width(panelWidth))
    ) {

        VerticalDivider(
            color = colors.outlineVariant.copy(alpha = 0.25f),
            thickness = 1.dp,
            modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 8.dp)
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.primaryContainer.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_automirrored_rounded_queue_music),
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = stringResource(Res.string.queue_next_up),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = if (queueIndexOffset > 0) {
    pluralStringResource(Res.plurals.queue_count_of_total, queue.size, displayedQueue.size, queue.size)
} else {
    pluralStringResource(Res.plurals.common_song_count, queue.size, queue.size)
},
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = showLocateButton,
                        enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
                        exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut()
                    ) {
                        AppTooltip(stringResource(Res.string.library_locate_playing_tooltip)) {
                            FilledTonalIconButton(
                                onClick = {
                                    if (currentSongDisplayIndex >= 0) {
                                        coroutineScope.launch {
                                            val firstVisible = listState.firstVisibleItemIndex
                                            val distance = abs(currentSongDisplayIndex - firstVisible)
                                            if (distance > 15) {
                                                val preScrollIndex = if (currentSongDisplayIndex > firstVisible) {
                                                    (currentSongDisplayIndex - 8).coerceAtLeast(0)
                                                } else {
                                                    (currentSongDisplayIndex + 8).coerceAtMost(displayedQueue.size - 1)
                                                }
                                                listState.scrollToItem(preScrollIndex)
                                            }
                                            listState.animateScrollToItem(currentSongDisplayIndex)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(
                                    topStart = outerCorner,
                                    bottomStart = outerCorner,
                                    topEnd = innerCorner,
                                    bottomEnd = innerCorner
                                ),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colors.surfaceContainerHighest.copy(alpha = 0.6f),
                                    contentColor = colors.primary
                                ),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_my_location),
                                    contentDescription = stringResource(Res.string.library_locate_playing_tooltip),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(gapBetweenLocateAndNext))

                    val shuffleContainerColor = if (isShuffleOn) colors.primary else colors.surfaceContainerHighest.copy(alpha = 0.6f)
                    val shuffleContentColor = if (isShuffleOn) colors.onPrimary else colors.onSurfaceVariant

                    AppTooltip(if (isShuffleOn) stringResource(Res.string.player_shuffle_on) else stringResource(Res.string.player_shuffle_off)) {
                        FilledIconButton(
                            onClick = onToggleShuffle,
                            shape = RoundedCornerShape(
                                topStart = shuffleStartCorner,
                                bottomStart = shuffleStartCorner,
                                topEnd = innerCorner,
                                bottomEnd = innerCorner
                            ),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = shuffleContainerColor,
                                contentColor = shuffleContentColor
                            ),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_shuffle),
                                contentDescription = stringResource(Res.string.queue_toggle_shuffle_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(buttonGap))

                    val repeatContainerColor = if (repeatMode > 0) colors.primary else colors.surfaceContainerHighest.copy(alpha = 0.6f)
                    val repeatContentColor = if (repeatMode > 0) colors.onPrimary else colors.onSurfaceVariant
                    val repeatIcon = if (repeatMode == 2) Res.drawable.ic_rounded_repeat_one else Res.drawable.ic_rounded_repeat
                    val repeatLabel = when (repeatMode) {
                        1 -> stringResource(Res.string.player_repeat_all)
                        2 -> stringResource(Res.string.player_repeat_one)
                        else -> stringResource(Res.string.player_repeat_off)
                    }

                    AppTooltip(repeatLabel) {
                        FilledIconButton(
                            onClick = onCycleRepeat,
                            shape = RoundedCornerShape(
                                topStart = innerCorner,
                                bottomStart = innerCorner,
                                topEnd = innerCorner,
                                bottomEnd = innerCorner
                            ),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = repeatContainerColor,
                                contentColor = repeatContentColor
                            ),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(repeatIcon),
                                contentDescription = stringResource(Res.string.queue_repeat_mode_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(buttonGap))

                    AppTooltip(stringResource(Res.string.queue_clear)) {
                        FilledIconButton(
                            onClick = { showClearDialog = true },
                            enabled = queue.isNotEmpty(),
                            shape = RoundedCornerShape(
                                topStart = innerCorner,
                                bottomStart = innerCorner,
                                topEnd = outerCorner,
                                bottomEnd = outerCorner
                            ),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = colors.surfaceContainerHighest.copy(alpha = 0.6f),
                                contentColor = colors.onSurfaceVariant,
                                disabledContainerColor = colors.surfaceContainerHighest.copy(alpha = 0.25f),
                                disabledContentColor = colors.onSurfaceVariant.copy(alpha = 0.38f)
                            ),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_delete_sweep),
                                contentDescription = stringResource(Res.string.queue_clear),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_automirrored_rounded_queue_music),
                            contentDescription = null,
                            tint = colors.onSurfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = stringResource(Res.string.queue_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                val isReordering = reorderableState.isAnyItemDragging
                val canScroll by remember {
                    derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
                }
                val animatedEndPadding by animateDpAsState(
                    targetValue = if (canScroll) 32.dp else 14.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "queueEndPadding"
                )

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 14.dp, end = animatedEndPadding, top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            count = displayedQueue.size,
                            key = { index -> displayedQueue[index].stableKey },
                            contentType = { "queue_song" }
                        ) { index ->
                            val song = displayedQueue[index].song
                            val actualIndex = index + queueIndexOffset
                            val isSelected = actualIndex == currentSongIndex && (currentSong == null || currentSong.id == song.id)

                            ReorderableItem(
                                state = reorderableState,
                                key = displayedQueue[index].stableKey,
                                animateItemModifier = if (isReordering) {
                                    Modifier.animateItem(
                                        placementSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                } else {
                                    Modifier
                                }
                            ) { isDragging ->
                                val scale by animateFloatAsState(
                                    targetValue = if (isDragging) 1.025f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "scaleAnimation"
                                )

                                val onPlayNextCallback = remember(song, onPlayNext) { onPlayNext?.let { { it(song) } } }
                                val onAddToPlaylistCallback = remember(song, onAddToPlaylist) { onAddToPlaylist?.let { { it(song) } } }
                                val onToggleFavoriteCallback = remember(song, onToggleFavorite) { onToggleFavorite?.let { { it(song) } } }
                                val onEditMetadataCallback = remember(song, onEditMetadata) { onEditMetadata?.let { { it(song) } } }
                                val onRemoveCallback = remember(actualIndex, onRemoveItem) { onRemoveItem?.let { { it(actualIndex) } } }
                                val onDeleteCallback = remember(song, onDelete) { onDelete?.let { { it(song) } } }
                                val onClickCallback = remember(song, actualIndex, onSongClick) { { onSongClick(song, actualIndex) } }

                                EnhancedSongListItem(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        },
                                    song = song,
                                    isCurrentSong = isSelected,
                                    isPlaying = isPlaying && isSelected,
                                    showDuration = false,
                                    containerColorOverride = itemContainerColor,
                                    isDragging = isDragging,
                                    isDragHandleVisible = true,
                                    dragHandle = {
                                        Box(
                                            modifier = Modifier
                                                .draggableHandle()
                                                .size(32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_drag_indicator),
                                                contentDescription = stringResource(Res.string.playlist_reorder_song_cd),
                                                tint = if (isSelected || isDragging) colors.onPrimaryContainer.copy(alpha = 0.85f) else colors.onSurfaceVariant.copy(alpha = 0.45f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    },
                                    isFavorite = if (favoriteSongIds.isNotEmpty()) favoriteSongIds.contains(song.id) else song.isFavorite,
                                    onPlayNext = onPlayNextCallback,
                                    onAddToPlaylist = onAddToPlaylistCallback,
                                    onToggleFavorite = onToggleFavoriteCallback,
                                    onEditMetadata = onEditMetadataCallback,
                                    onRemoveFromQueue = onRemoveCallback,
                                    onDelete = onDeleteCallback,
                                    onClick = onClickCallback
                                )
                            }
                        }
                    }

                    ExpressiveScrollBar(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 14.dp, top = 4.dp, bottom = 16.dp),
                        listState = listState,
                        paddingEnd = 0.dp
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        TrackDialogInput()
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            icon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_delete_sweep),
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(Res.string.queue_clear_confirm_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = pluralStringResource(Res.plurals.queue_clear_confirm_message, queue.size, queue.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearQueue()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                ) {
                    Text(stringResource(Res.string.action_clear), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            }
        )
    }
}
