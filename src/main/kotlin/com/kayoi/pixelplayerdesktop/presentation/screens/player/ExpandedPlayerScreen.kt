// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import java.io.File

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import com.kayoi.pixelplayerdesktop.data.model.Album
import com.kayoi.pixelplayerdesktop.data.model.Artist
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AudioDeviceSelectorDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.LyricsSearchDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.PlayerLayoutIntroDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.PlaybackSpeedDialog
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlButton
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlHeight
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlIconSize
import com.kayoi.pixelplayerdesktop.presentation.components.QueueSidePanel
import com.kayoi.pixelplayerdesktop.presentation.components.QueueToggleButton
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.SaveLyricsDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.SleepTimerDialog
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.WindowControls
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.windowDragArea
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.windowInteractiveArea
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.screens.player.LyricsOptionsMenu
import com.kayoi.pixelplayerdesktop.presentation.screens.player.LyricsSyncControls
import com.kayoi.pixelplayerdesktop.presentation.screens.player.DesktopLandscapeHeroPlayer
import com.kayoi.pixelplayerdesktop.presentation.screens.player.LyricsView
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopBackHandler
import com.kayoi.pixelplayerdesktop.presentation.navigation.LocalBackDispatcher
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.equalizer.EqualizerDialog
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.PixelPlayerTheme
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.DynamicColorProcessor
import com.kayoi.pixelplayerdesktop.utils.system.DirectoryPicker
import com.kayoi.pixelplayerdesktop.utils.lyrics.MultiLangRomanizer

private val outerCorner = 26.dp
private val innerCorner = 4.dp
private val buttonGap = 4.dp

enum class ExpandedTab {
    LYRICS,
    QUEUE
}

@Composable
fun ExpandedPlayerScreen(
    viewModel: PlayerViewModel,
    initialTab: ExpandedTab = ExpandedTab.LYRICS,
    onClose: () -> Unit,
    onEditMetadata: ((Song) -> Unit)? = null,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onDelete: ((Song) -> Unit)? = null,
    onNavigateToArtist: ((Artist) -> Unit)? = null,
    onNavigateToAlbum: ((Album) -> Unit)? = null,
    onOpenPlayerLayoutSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val playerInfo by viewModel.playerInfo.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val queue by viewModel.queue.collectAsState()
    val currentQueueIndex by viewModel.currentQueueIndex.collectAsState()
    val allArtists by viewModel.artists.collectAsState()
    val allAlbums by viewModel.albums.collectAsState()
    val favoriteSongs by viewModel.favoriteSongs.collectAsState()
    val isDarkTheme by viewModel.isDarkMode.collectAsState()
    val isDynamicColor by viewModel.isDynamicColorEnabled.collectAsState()
    val paletteStyle by viewModel.albumArtPaletteStyle.collectAsState()
    val colorAccuracy by viewModel.albumArtColorAccuracy.collectAsState()
    val showPlayerFileInfo by viewModel.showPlayerFileInfo.collectAsState()
    val lyricsAlignment by viewModel.lyricsAlignment.collectAsState()
    val lyricsTextSize by viewModel.lyricsTextSize.collectAsState()
    val showLyricsRomanization by viewModel.showLyricsRomanization.collectAsState()
    val equalizerEnabled by viewModel.equalizerEnabled.collectAsState()
    val selectedAudioDevice by viewModel.selectedAudioDevice.collectAsState()
    val availableAudioDevices by viewModel.availableAudioDevices.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()
    val isCurrentSongSpeedSaved by viewModel.isCurrentSongSpeedSaved.collectAsState()
    val isEndOfTrackActive by viewModel.isEndOfTrackTimerActive.collectAsState()
    val activeDurationMinutes by viewModel.activeTimerDurationMinutes.collectAsState()
    val sleepTimerPlayCount by viewModel.sleepTimerPlayCount.collectAsState()
    val isSleepTimerActive = isEndOfTrackActive || activeDurationMinutes != null || sleepTimerPlayCount > 1f
    val coroutineScope = rememberCoroutineScope()
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var showAudioDeviceDialog by remember { mutableStateOf(false) }
    var showPlaybackSpeedDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showLyricsSearchDialog by remember { mutableStateOf(false) }
    var showSaveLyricsDialog by remember { mutableStateOf(false) }
    var showLyricsMenu by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showLyricsSyncControls by remember { mutableStateOf(false) }
    var lyricsStatusMessage by remember { mutableStateOf<String?>(null) }
    var isQueueExpanded by remember { mutableStateOf(false) }
    val hasSeenPlayerLayoutIntro by viewModel.hasSeenPlayerLayoutIntro.collectAsState()
    var playerLayoutIntroDismissed by remember { mutableStateOf(false) }
    val showPlayerLayoutIntro = !hasSeenPlayerLayoutIntro && !playerLayoutIntroDismissed

    LaunchedEffect(lyricsStatusMessage) {
        if (lyricsStatusMessage != null) {
            delay(2800)
            lyricsStatusMessage = null
        }
    }

    val songColorScheme by produceState<ColorScheme?>(
        initialValue = if (isDynamicColor && currentSong?.albumArtUriString != null) {
            DynamicColorProcessor.getCachedColorScheme(
                pathOrUri = currentSong?.albumArtUriString,
                paletteStyle = paletteStyle,
                colorAccuracyLevel = colorAccuracy
            )?.let { if (isDarkTheme) it.dark else it.light }
        } else null,
        currentSong?.albumArtUriString,
        isDarkTheme,
        isDynamicColor,
        paletteStyle,
        colorAccuracy
    ) {
        if (!isDynamicColor || currentSong?.albumArtUriString == null) {
            value = null
            return@produceState
        }
        val scheme = withContext(Dispatchers.Default) {
            val pair = DynamicColorProcessor.extractColorScheme(
                pathOrUri = currentSong?.albumArtUriString,
                paletteStyle = paletteStyle,
                colorAccuracyLevel = colorAccuracy
            )
            if (isDarkTheme) pair?.dark else pair?.light
        }
        value = scheme
    }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(currentSong?.id, queue.size) {
        focusRequester.requestFocus()
    }

    if (currentSong == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val activePlayerColorScheme = songColorScheme ?: MaterialTheme.colorScheme
    // The expanded player covers the whole window, top bar included, so it is the caption while
    // it is open. Its own token makes its bar the one the frame hit-tests, instead of the top
    // bar still answering for pixels it no longer has.
    val captionOwner = remember { Any() }
    PixelPlayerTheme(
        darkTheme = isDarkTheme,
        colorSchemeOverride = activePlayerColorScheme
    ) {
        val colors = MaterialTheme.colorScheme
        val windowInfo = LocalWindowInfo.current
        val density = LocalDensity.current
        val screenWidth = with(density) { windowInfo.containerSize.width.toDp() }
        val isCompactLayout = screenWidth < 800.dp
        val isFullPanelQueue = isCompactLayout && isQueueExpanded

        // On compact widths the queue panel starts collapsed so the player and
        // lyrics keep the whole content area.
        LaunchedEffect(isCompactLayout) {
            if (isCompactLayout) {
                isQueueExpanded = false
            }
        }

        Surface(
            modifier = modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { focusRequester.requestFocus() },
            color = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
            ) {
                // The expanded player covers the whole window, including the top bar, so the
                // header carries the window controls and doubles as the title bar here. The
                // caption starts above the header's own padding, so the band along the top edge
                // — where a title bar is normally grabbed — moves the window too.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowDragArea(nativeCaption = true, owner = captionOwner)
                        .padding(top = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isCloudSong = currentSong?.let { song ->
                        song.navidromeId != null ||
                            song.jellyfinId != null ||
                            song.path.startsWith("telegram://")
                    } == true
                    val collapseHover = remember { MutableInteractionSource() }
                    val collapseHovered by collapseHover.collectIsHoveredAsState()

                    // The whole collapse cluster — not just the 42 dp circle — is the hit target,
                    // and it hides while the window is unfocused so the player is pure content in
                    // the background. The header drag area still starts outside this group.
                    AnimatedVisibility(
                        visible = windowInfo.isWindowFocused,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(200))
                    ) {
                        AppTooltip(
                            text = stringResource(Res.string.player_collapse_tooltip),
                            alignment = Alignment.BottomCenter,
                            offset = DpOffset(0.dp, 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .windowInteractiveArea(captionOwner)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        colors.surfaceContainerHighest.copy(
                                            alpha = if (collapseHovered) 0.45f else 0f
                                        )
                                    )
                                    .hoverable(collapseHover)
                                    .clickable(
                                        interactionSource = collapseHover,
                                        indication = LocalIndication.current,
                                        onClick = onClose
                                    )
                                    .padding(end = if (isCompactLayout) 0.dp else 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(HeaderControlHeight)
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_rounded_keyboard_arrow_down),
                                        contentDescription = stringResource(Res.string.player_collapse_tooltip),
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(HeaderControlIconSize)
                                    )
                                }
                                if (!isCompactLayout) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(Res.string.player_now_playing),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface
                                    )
                                    if (isCloudSong) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_rounded_cloud),
                                            contentDescription = stringResource(Res.string.player_cloud_song_cd),
                                            tint = colors.primary,
                                            modifier = Modifier.size(HeaderControlIconSize)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // This cluster is the one place in the header that is not a title bar: every
                    // control in it keeps its own clicks, so a press lands instead of dragging.
                    Row(
                        modifier = Modifier.windowInteractiveArea(captionOwner),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppTooltip(
                            text = stringResource(Res.string.player_fullscreen_tooltip),
                            alignment = Alignment.BottomCenter,
                            offset = DpOffset(0.dp, 6.dp)
                        ) {
                            HeaderControlButton(
                                onClick = { viewModel.enterImmersivePlayer() },
                                shape = RoundedCornerShape(
                                    topStart = outerCorner,
                                    bottomStart = outerCorner,
                                    topEnd = innerCorner,
                                    bottomEnd = innerCorner
                                ),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = colors.surfaceContainerHighest,
                                    contentColor = colors.onSurface
                                ),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_fullscreen),
                                    contentDescription = stringResource(Res.string.player_fullscreen_cd),
                                    modifier = Modifier.size(HeaderControlIconSize)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(buttonGap))

                        if (isCompactLayout) {
                            PlayerTuneButton(
                                equalizerEnabled = equalizerEnabled,
                                playbackSpeed = playbackSpeed,
                                isSleepTimerActive = isSleepTimerActive,
                                onOpenEqualizer = { showEqualizerDialog = true },
                                onOpenAudioDevice = { showAudioDeviceDialog = true },
                                onOpenPlaybackSpeed = { showPlaybackSpeedDialog = true },
                                onOpenSleepTimer = { showSleepTimerDialog = true },
                                shape = RoundedCornerShape(
                                    topStart = innerCorner,
                                    bottomStart = innerCorner,
                                    topEnd = innerCorner,
                                    bottomEnd = innerCorner
                                )
                            )
                        } else {
                            val equalizerContainerColor = if (equalizerEnabled) colors.primary else colors.surfaceContainerHighest
                            val equalizerContentColor = if (equalizerEnabled) colors.onPrimary else colors.onSurface

                            AppTooltip(
                                text = stringResource(Res.string.player_equalizer),
                                alignment = Alignment.BottomCenter,
                                offset = DpOffset(0.dp, 6.dp)
                            ) {
                                HeaderControlButton(
                                    onClick = { showEqualizerDialog = true },
                                    shape = RoundedCornerShape(
                                        topStart = innerCorner,
                                        bottomStart = innerCorner,
                                        topEnd = innerCorner,
                                        bottomEnd = innerCorner
                                    ),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = equalizerContainerColor,
                                        contentColor = equalizerContentColor
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_rounded_graphic_eq),
                                        contentDescription = stringResource(Res.string.player_equalizer),
                                        modifier = Modifier.size(HeaderControlIconSize)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(buttonGap))

                            AppTooltip(
                                text = stringResource(Res.string.player_audio_output_device),
                                alignment = Alignment.BottomCenter,
                                offset = DpOffset(0.dp, 6.dp)
                            ) {
                                HeaderControlButton(
                                    onClick = { showAudioDeviceDialog = true },
                                    shape = RoundedCornerShape(
                                        topStart = innerCorner,
                                        bottomStart = innerCorner,
                                        topEnd = innerCorner,
                                        bottomEnd = innerCorner
                                    ),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = colors.surfaceContainerHighest,
                                        contentColor = colors.onSurface
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_rounded_speaker),
                                        contentDescription = stringResource(Res.string.player_audio_output_device),
                                        modifier = Modifier.size(HeaderControlIconSize)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(buttonGap))

                            val speedContainerColor = if (playbackSpeed != 1.0f) colors.primary else colors.surfaceContainerHighest
                            val speedContentColor = if (playbackSpeed != 1.0f) colors.onPrimary else colors.onSurface

                            AppTooltip(
                                text = if (playbackSpeed != 1.0f) stringResource(Res.string.player_speed_active, playbackSpeed.toString()) else stringResource(Res.string.player_speed_label),
                                alignment = Alignment.BottomCenter,
                                offset = DpOffset(0.dp, 6.dp)
                            ) {
                                HeaderControlButton(
                                    onClick = { showPlaybackSpeedDialog = true },
                                    shape = RoundedCornerShape(
                                        topStart = innerCorner,
                                        bottomStart = innerCorner,
                                        topEnd = innerCorner,
                                        bottomEnd = innerCorner
                                    ),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = speedContainerColor,
                                        contentColor = speedContentColor
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_rounded_speed),
                                        contentDescription = stringResource(Res.string.player_speed_label),
                                        modifier = Modifier.size(HeaderControlIconSize)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(buttonGap))

                            val sleepTimerContainerColor = if (isSleepTimerActive) colors.primary else colors.surfaceContainerHighest
                            val sleepTimerContentColor = if (isSleepTimerActive) colors.onPrimary else colors.onSurface

                            AppTooltip(
                                text = if (isSleepTimerActive) stringResource(Res.string.player_sleep_timer_active) else stringResource(Res.string.player_sleep_timer),
                                alignment = Alignment.BottomCenter,
                                offset = DpOffset(0.dp, 6.dp)
                            ) {
                                HeaderControlButton(
                                    onClick = { showSleepTimerDialog = true },
                                    shape = RoundedCornerShape(
                                        topStart = innerCorner,
                                        bottomStart = innerCorner,
                                        topEnd = outerCorner,
                                        bottomEnd = outerCorner
                                    ),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = sleepTimerContainerColor,
                                        contentColor = sleepTimerContentColor
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_rounded_timer),
                                        contentDescription = stringResource(Res.string.player_sleep_timer),
                                        modifier = Modifier.size(HeaderControlIconSize)
                                    )
                                }
                            }
                        }

                        if (isCompactLayout) {
                            Spacer(modifier = Modifier.width(buttonGap))
                        }

                        QueueToggleButton(
                            visible = isCompactLayout,
                            isQueueOpen = isQueueExpanded,
                            queueCount = queue.size,
                            onClick = { isQueueExpanded = !isQueueExpanded },
                            showLabel = !isCompactLayout,
                            shape = RoundedCornerShape(
                                topStart = innerCorner,
                                bottomStart = innerCorner,
                                topEnd = outerCorner,
                                bottomEnd = outerCorner
                            ),
                            containerColor = colors.surfaceContainerHighest,
                            contentColor = colors.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    WindowControls(owner = captionOwner)
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .clipToBounds()
                ) {
                    val queueWidth = if (screenWidth < 960.dp) 320.dp else 360.dp
                    val paneGap = if (screenWidth < 900.dp) 12.dp else 20.dp
                    val heroRadius = if (screenWidth < 900.dp) 22.dp else 28.dp
                    val lyricsPaddingH = if (screenWidth < 900.dp) 16.dp else 22.dp
                    val lyricsPaddingV = if (screenWidth < 900.dp) 10.dp else 14.dp

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(paneGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(paneGap)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(heroRadius),
                                color = colors.primaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                            ) {
                                val unknownAlbum = stringResource(Res.string.common_unknown_album)
                                DesktopLandscapeHeroPlayer(
                                    song = currentSong!!,
                                    isPlaying = playerInfo.isPlaying,
                                    isBuffering = playerInfo.isBuffering,
                                    totalDurationMs = playerInfo.totalDurationMs,
                                    currentPositionFlow = viewModel.currentPositionMs,
                                    controlActionFlow = viewModel.controlActionEvent,
                                    isShuffle = playerInfo.isShuffleEnabled,
                                    repeatMode = playerInfo.repeatMode,
                                    isFavorite = playerInfo.isFavorite,
                                    volume = playerInfo.volume,
                                    isMuted = playerInfo.isMuted,
                                    onPlayPause = { viewModel.togglePlayPause() },
                                    onPrev = { viewModel.playPrevious() },
                                    onNext = { viewModel.playNext() },
                                    onSeek = { fraction ->
                                        val targetMs = (fraction * playerInfo.totalDurationMs).toLong()
                                        viewModel.seekTo(targetMs)
                                    },
                                    onToggleShuffle = { viewModel.toggleShuffle() },
                                    onCycleRepeat = { viewModel.cycleRepeatMode() },
                                    onToggleFavorite = { viewModel.toggleFavoriteCurrentSong() },
                                    onVolumeChange = { viewModel.setVolume(it) },
                                    onToggleMute = { viewModel.toggleMute() },
                                    onArtistClick = if (onNavigateToArtist != null) {
                                        { artistRef ->
                                            val targetArtist = allArtists.firstOrNull { it.id == artistRef.id || it.name.equals(artistRef.name, ignoreCase = true) }
                                                ?: Artist(id = artistRef.id, name = artistRef.name)
                                            onClose()
                                            onNavigateToArtist(targetArtist)
                                        }
                                    } else null,
                                    onAlbumClick = if (onNavigateToAlbum != null) {
                                        {
                                            val song = currentSong
                                            if (song != null) {
                                                val targetAlbum = allAlbums.firstOrNull { it.id == song.albumId || it.title.equals(song.album, ignoreCase = true) }
                                                    ?: Album(
                                                        id = song.albumId,
                                                        title = song.album.ifBlank { unknownAlbum },
                                                        artist = song.artist,
                                                        albumArtUriString = song.albumArtUriString
                                                    )
                                                onClose()
                                                onNavigateToAlbum(targetAlbum)
                                            }
                                        }
                                    } else null,
                                    showPlayerFileInfo = showPlayerFileInfo,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                color = colors.surfaceContainerLow,
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                horizontal = lyricsPaddingH,
                                                vertical = lyricsPaddingV
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_lyrics),
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = stringResource(Res.string.player_lyrics),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = colors.onSurface
                                            )

                                            AnimatedVisibility(
                                                visible = lyricsStatusMessage != null,
                                                enter = fadeIn() + expandHorizontally(),
                                                exit = fadeOut() + shrinkHorizontally()
                                            ) {
                                                Surface(
                                                    color = colors.primaryContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = lyricsStatusMessage.orEmpty(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            AppTooltip(stringResource(Res.string.lyrics_search_tooltip)) {
                                                IconButton(
                                                    onClick = { showLyricsSearchDialog = true },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        painter = painterResource(Res.drawable.ic_rounded_search),
                                                        contentDescription = stringResource(Res.string.lyrics_search_cd),
                                                        tint = colors.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }

                                            Box {
                                                AppTooltip(stringResource(Res.string.lyrics_options_cd)) {
                                                    IconButton(
                                                        onClick = { showLyricsMenu = true },
                                                        modifier = Modifier.size(40.dp)
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(Res.drawable.ic_rounded_more_vert),
                                                            contentDescription = stringResource(Res.string.lyrics_options_cd),
                                                            tint = colors.onSurfaceVariant,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }

                                                val hasSyncedLyrics = !playerInfo.lyrics?.synced.isNullOrEmpty()
                                                val hasLyrics = playerInfo.lyrics != null &&
                                                    (hasSyncedLyrics || !playerInfo.lyrics!!.plain.isNullOrEmpty())
                                                val hasRomanizedLyrics = remember(playerInfo.lyrics) {
                                                    val synced = playerInfo.lyrics?.synced?.any { line ->
                                                        !line.romanization.isNullOrBlank() || MultiLangRomanizer.isScriptThatNeedsRomanization(line.line)
                                                    } == true
                                                    val plain = playerInfo.lyrics?.plain?.any { line ->
                                                        MultiLangRomanizer.isScriptThatNeedsRomanization(line.substringBefore("\n"))
                                                    } == true
                                                    synced || plain
                                                }

                                                LyricsOptionsMenu(
                                                    expanded = showLyricsMenu,
                                                    onDismissRequest = { showLyricsMenu = false },
                                                    currentAlignment = lyricsAlignment,
                                                    onAlignmentChange = { viewModel.setLyricsAlignment(it) },
                                                    currentTextSize = lyricsTextSize,
                                                    onTextSizeChange = { viewModel.setLyricsTextSize(it) },
                                                    hasLyrics = hasLyrics,
                                                    hasSyncedLyrics = hasSyncedLyrics,
                                                    hasRomanizedLyrics = hasRomanizedLyrics,
                                                    showRomanization = showLyricsRomanization,
                                                    onToggleRomanization = { viewModel.setShowLyricsRomanization(!showLyricsRomanization) },
                                                    showSyncControls = showLyricsSyncControls,
                                                    onToggleSyncControls = { showLyricsSyncControls = !showLyricsSyncControls },
                                                    onSaveLyrics = {
                                                        showSaveLyricsDialog = true
                                                    },
                                                    onResetLyrics = {
                                                        showResetConfirmDialog = true
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = colors.outlineVariant.copy(alpha = 0.25f)
                                    )

                                    val hasSyncedLyrics = !playerInfo.lyrics?.synced.isNullOrEmpty()
                                    AnimatedVisibility(
                                        visible = showLyricsSyncControls && hasSyncedLyrics,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            LyricsSyncControls(
                                                offsetMillis = playerInfo.lyricsSyncOffsetMs,
                                                onOffsetChange = { viewModel.setLyricsSyncOffset(it) },
                                                onClose = { showLyricsSyncControls = false },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .widthIn(max = 520.dp)
                                            )
                                        }
                                    }

                                    LyricsView(
                                        lyrics = playerInfo.lyrics,
                                        isLoading = playerInfo.isLoadingLyrics,
                                        currentPositionFlow = viewModel.currentPositionMs,
                                        isPlaying = playerInfo.isPlaying,
                                        alignment = lyricsAlignment,
                                        textSize = lyricsTextSize,
                                        syncOffsetMs = playerInfo.lyricsSyncOffsetMs,
                                        showRomanization = showLyricsRomanization,
                                        onSeekToMs = { viewModel.seekTo(it) },
                                        onSearchLyrics = { showLyricsSearchDialog = true }
                                    )
                                }
                            }
                        }

                        if (!isCompactLayout) {
                            Surface(
                                modifier = Modifier
                                    .width(queueWidth)
                                    .fillMaxHeight(),
                                color = colors.surfaceContainerLow,
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                QueueSidePanel(
                                    queue = queue,
                                    currentSong = currentSong,
                                    currentQueueIndex = currentQueueIndex,
                                    isPlaying = playerInfo.isPlaying,
                                    isShuffleOn = playerInfo.isShuffleEnabled,
                                    repeatMode = playerInfo.repeatMode,
                                    onSongClick = { _, index ->
                                        viewModel.playSongAtIndex(index)
                                    },
                                    onToggleShuffle = {
                                        viewModel.toggleShuffle()
                                    },
                                    onCycleRepeat = {
                                        viewModel.cycleRepeatMode()
                                    },
                                    onClearQueue = {
                                        viewModel.clearQueue()
                                    },
                                    onMoveItem = { from, to ->
                                        viewModel.moveQueueItem(from, to)
                                    },
                                    onRemoveItem = { index ->
                                        viewModel.removeFromQueue(index)
                                    },
                                    onPlayNext = { song ->
                                        viewModel.playSongNext(song)
                                    },
                                    onAddToPlaylist = onAddToPlaylist,
                                    onDelete = onDelete,
                                    onEditMetadata = onEditMetadata,
                                    onToggleFavorite = { song ->
                                        viewModel.toggleFavorite(song)
                                    },
                                    favoriteSongIds = remember(favoriteSongs) { favoriteSongs.map { it.id }.toSet() },
                                    itemContainerColor = colors.surfaceContainer,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isFullPanelQueue,
                        enter = slideInHorizontally(animationSpec = tween(320)) { it } + fadeIn(tween(200)),
                        exit = slideOutHorizontally(animationSpec = tween(260)) { it } + fadeOut(tween(180)),
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.surface)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = colors.surfaceContainerLow,
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            QueueSidePanel(
                                queue = queue,
                                currentSong = currentSong,
                                currentQueueIndex = currentQueueIndex,
                                isPlaying = playerInfo.isPlaying,
                                isShuffleOn = playerInfo.isShuffleEnabled,
                                repeatMode = playerInfo.repeatMode,
                                onSongClick = { _, index ->
                                    viewModel.playSongAtIndex(index)
                                },
                                onToggleShuffle = {
                                    viewModel.toggleShuffle()
                                },
                                onCycleRepeat = {
                                    viewModel.cycleRepeatMode()
                                },
                                onClearQueue = {
                                    viewModel.clearQueue()
                                },
                                onMoveItem = { from, to ->
                                    viewModel.moveQueueItem(from, to)
                                },
                                onRemoveItem = { index ->
                                    viewModel.removeFromQueue(index)
                                },
                                onPlayNext = { song ->
                                    viewModel.playSongNext(song)
                                },
                                onAddToPlaylist = onAddToPlaylist,
                                onDelete = onDelete,
                                onEditMetadata = onEditMetadata,
                                onToggleFavorite = { song ->
                                    viewModel.toggleFavorite(song)
                                },
                                favoriteSongIds = remember(favoriteSongs) { favoriteSongs.map { it.id }.toSet() },
                                isFullPanel = true,
                                itemContainerColor = colors.surfaceContainer,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        if (showPlayerLayoutIntro) {
            val backDispatcher = LocalBackDispatcher.current
            val dismissPlayerLayoutIntro: () -> Unit = {
                playerLayoutIntroDismissed = true
                viewModel.setHasSeenPlayerLayoutIntro(true)
            }
            DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
                dismissPlayerLayoutIntro()
                true
            }
            PlayerLayoutIntroDialog(
                onDismiss = dismissPlayerLayoutIntro,
                onChangeLayout = onOpenPlayerLayoutSettings?.let { openSettings ->
                    {
                        dismissPlayerLayoutIntro()
                        openSettings()
                    }
                }
            )
        }

        if (showLyricsSearchDialog) {
            val lyricsSearchUiState by viewModel.lyricsSearchUiState.collectAsState()
            LyricsSearchDialog(
                currentSong = currentSong,
                uiState = lyricsSearchUiState,
                onSearch = { viewModel.searchLyrics(it) },
                onSelectLyrics = {
                    viewModel.applyLyrics(it)
                    showLyricsSearchDialog = false
                },
                onImportFile = {
                    viewModel.importLyricsFromFile(it)
                    showLyricsSearchDialog = false
                },
                onDismiss = {
                    showLyricsSearchDialog = false
                    viewModel.resetLyricsSearchState()
                }
            )
        }

        if (showSaveLyricsDialog && currentSong != null) {
            SaveLyricsDialog(
                song = currentSong!!,
                onSaveToSongFolder = {
                    showSaveLyricsDialog = false
                    val saved = viewModel.saveLyricsBesideCurrentSong()
                    coroutineScope.launch {
                        lyricsStatusMessage = if (saved != null) getString(Res.string.lyrics_saved, saved.name) else getString(Res.string.lyrics_save_failed)
                    }
                },
                onExportFile = {
                    showSaveLyricsDialog = false
                    val current = currentSong
                    val defaultName = current?.let { File(it.path).nameWithoutExtension } ?: "lyrics"
                    val initialDir = current?.let { File(it.path).parentFile }
                    DirectoryPicker.saveLrcFile(
                        defaultFileName = defaultName,
                        initialDir = initialDir
                    ) { file ->
                        val ok = viewModel.exportLyricsToFile(file)
                        coroutineScope.launch {
                            lyricsStatusMessage = if (ok) getString(Res.string.lyrics_exported, file.name) else getString(Res.string.lyrics_export_failed)
                        }
                    }
                },
                onEmbedToAudioFile = {
                    showSaveLyricsDialog = false
                    coroutineScope.launch {
                        val ok = viewModel.saveLyricsToEmbeddedMetadata()
                        lyricsStatusMessage = if (ok) getString(Res.string.lyrics_embedded) else getString(Res.string.lyrics_embed_failed)
                    }
                },
                onDismiss = {
                    showSaveLyricsDialog = false
                }
            )
        }

        if (showResetConfirmDialog) {
            TrackDialogInput()
            AlertDialog(
                onDismissRequest = { showResetConfirmDialog = false },
                title = { Text(stringResource(Res.string.lyrics_reset_title)) },
                text = { Text(stringResource(Res.string.lyrics_reset_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showResetConfirmDialog = false
                            viewModel.resetCurrentSongLyrics()
                            coroutineScope.launch { lyricsStatusMessage = getString(Res.string.lyrics_reset_done) }
                        }
                    ) {
                        Text(stringResource(Res.string.action_reset), color = colors.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirmDialog = false }) {
                        Text(stringResource(Res.string.action_cancel))
                    }
                }
            )
        }

        if (showEqualizerDialog) {
            EqualizerDialog(
                viewModel = viewModel,
                onDismiss = { showEqualizerDialog = false }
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

        if (showPlaybackSpeedDialog) {
            PlaybackSpeedDialog(
                currentSpeed = playbackSpeed,
                isSpeedSavedForThisSong = isCurrentSongSpeedSaved,
                onSpeedChange = { viewModel.setPlaybackSpeed(it, persist = false) },
                onSpeedChangeFinished = { viewModel.setPlaybackSpeed(it, persist = true) },
                onResetSpeed = { viewModel.resetPlaybackSpeed() },
                onRememberSpeedToggle = { viewModel.setRememberSpeedForCurrentSong(it) },
                onDismiss = { showPlaybackSpeedDialog = false }
            )
        }

        if (showSleepTimerDialog) {
            SleepTimerDialog(
                viewModel = viewModel,
                onDismiss = { showSleepTimerDialog = false }
            )
        }
    }
}
