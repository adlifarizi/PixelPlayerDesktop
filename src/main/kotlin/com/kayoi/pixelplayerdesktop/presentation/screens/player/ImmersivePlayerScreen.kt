// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kayoi.pixelplayerdesktop.data.model.Album
import com.kayoi.pixelplayerdesktop.data.model.Artist
import com.kayoi.pixelplayerdesktop.data.model.ArtistRef
import com.kayoi.pixelplayerdesktop.data.model.Lyrics
import com.kayoi.pixelplayerdesktop.data.model.PlayerInfo
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.preferences.FullscreenBackdropMode
import com.kayoi.pixelplayerdesktop.generated.resources.*
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_volume_down
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_volume_off
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_volume_up
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_cloud
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_favorite
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_favorite_border
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_fullscreen
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_image
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_keyboard_arrow_down
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_more_vert
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_pause
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_play_arrow
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_repeat
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_repeat_one
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_search
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_shuffle
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_skip_next
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_skip_previous
import com.kayoi.pixelplayerdesktop.presentation.components.ArtworkCacheKey
import com.kayoi.pixelplayerdesktop.presentation.components.ArtworkLoader
import com.kayoi.pixelplayerdesktop.presentation.components.ArtworkSize
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlButton
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlHeight
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlIconSize
import com.kayoi.pixelplayerdesktop.presentation.components.PlaybackCurrentTimeText
import com.kayoi.pixelplayerdesktop.presentation.components.WavySliderExpressive
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.components.QueueSidePanel
import com.kayoi.pixelplayerdesktop.presentation.components.QueueToggleButton
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.LocalWindowActive
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.WindowControls
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.windowDragArea
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.windowInteractiveArea
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.AudioDeviceSelectorDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.LyricsSearchDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.PlayerLayoutIntroDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.PlaybackSpeedDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.SaveLyricsDialog
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.SleepTimerDialog
import com.kayoi.pixelplayerdesktop.presentation.components.formatTime
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopBackHandler
import com.kayoi.pixelplayerdesktop.presentation.navigation.LocalBackDispatcher
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.equalizer.EqualizerDialog
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.PixelPlayerTheme
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.DynamicColorProcessor
import com.kayoi.pixelplayerdesktop.utils.lyrics.MultiLangRomanizer
import com.kayoi.pixelplayerdesktop.utils.system.DirectoryPicker
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Bitmap as SkiaBitmap
import org.jetbrains.skia.Canvas as SkiaCanvas
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect as SkiaRect
import org.jetbrains.skia.SamplingMode
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** How long the chrome (exit pill + transport) stays up after the last interaction. */
private const val CHROME_AUTO_HIDE_MS = 3200L

/** Space reserved under the artwork / above the bottom edge for the auto-hiding transport. */
private val WideTransportReserve = 196.dp
private val CompactTransportReserve = 166.dp
private val CompactTransportReserveShort = 122.dp

/**
 * The fullscreen "stage" player: the whole window becomes the now-playing view.
 *
 * The visual language is Material You rather than Spicy Lyrics' neon glass: the album artwork
 * is blurred into an ambient backdrop, tinted with the same dynamic palette the rest of the
 * app uses, and the karaoke lyrics are drawn in the scheme's primary/onSurface roles. Motion
 * comes from the lyrics themselves (word-by-word fill, interludes, auto-hiding chrome).
 */
internal data class ImmersivePlayerActions(
    val onExit: () -> Unit = {},
    val onSeekToMs: (Long) -> Unit = {},
    val onSeekFraction: (Float) -> Unit = {},
    val onTogglePlayPause: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onToggleShuffle: () -> Unit = {},
    val onCycleRepeat: () -> Unit = {},
    val onToggleFavorite: () -> Unit = {},
    val onToggleMute: () -> Unit = {},
    val onSetVolume: (Float) -> Unit = {},
    val onSearchLyrics: () -> Unit = {},
    val onAlignmentChange: (String) -> Unit = {},
    val onTextSizeChange: (String) -> Unit = {},
    val onToggleRomanization: () -> Unit = {},
    val onSyncOffsetChange: (Int) -> Unit = {},
    val onSaveLyrics: () -> Unit = {},
    val onResetLyrics: () -> Unit = {},
    val onEnterFullscreen: () -> Unit = {},
    val onOpenEqualizer: () -> Unit = {},
    val onOpenAudioDevice: () -> Unit = {},
    val onOpenPlaybackSpeed: () -> Unit = {},
    val onOpenSleepTimer: () -> Unit = {},
    val onToggleQueue: () -> Unit = {},
    val onArtistClick: ((ArtistRef) -> Unit)? = null,
    val onAlbumClick: (() -> Unit)? = null
)

@Composable
private fun rememberDisplayedSongScheme(
    viewModel: PlayerViewModel,
    song: Song,
    isDarkTheme: Boolean
): ColorScheme? {
    val isDynamicColor by viewModel.isDynamicColorEnabled.collectAsState()
    val paletteStyle by viewModel.albumArtPaletteStyle.collectAsState()
    val colorAccuracy by viewModel.albumArtColorAccuracy.collectAsState()
    // Keep showing the previous song's palette while the new artwork is being extracted, then
    // let ImmersivePlayerContent animate between the two schemes. Without holding the old scheme
    // the stage would snap to the app theme and then jump to the album palette.
    var displayedSongScheme by remember {
        mutableStateOf(
            if (isDynamicColor && song.albumArtUriString != null) {
                DynamicColorProcessor.getCachedColorScheme(
                    pathOrUri = song.albumArtUriString,
                    paletteStyle = paletteStyle,
                    colorAccuracyLevel = colorAccuracy
                )?.let { if (isDarkTheme) it.dark else it.light }
            } else null
        )
    }
    LaunchedEffect(song.albumArtUriString, isDarkTheme, isDynamicColor, paletteStyle, colorAccuracy) {
        val artUri = song.albumArtUriString
        if (!isDynamicColor || artUri == null) {
            displayedSongScheme = null
            return@LaunchedEffect
        }
        val cached = DynamicColorProcessor.getCachedColorScheme(
            pathOrUri = artUri,
            paletteStyle = paletteStyle,
            colorAccuracyLevel = colorAccuracy
        )
        if (cached != null) {
            displayedSongScheme = if (isDarkTheme) cached.dark else cached.light
            return@LaunchedEffect
        }
        val pair = withContext(Dispatchers.Default) {
            DynamicColorProcessor.extractColorScheme(
                pathOrUri = artUri,
                paletteStyle = paletteStyle,
                colorAccuracyLevel = colorAccuracy
            )
        }
        if (pair != null) {
            displayedSongScheme = if (isDarkTheme) pair.dark else pair.light
        } else {
            displayedSongScheme = null
        }
    }
    return displayedSongScheme
}

internal fun <T> State<PlayerInfo>.selectPlayerInfo(selector: (PlayerInfo) -> T): State<T> =
    derivedStateOf { selector(value) }

@Composable
fun ImmersivePlayerScreen(
    viewModel: PlayerViewModel,
    onExit: () -> Unit,
    isFullscreen: Boolean = true,
    onEditMetadata: ((Song) -> Unit)? = null,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    onDelete: ((Song) -> Unit)? = null,
    onNavigateToArtist: ((Artist) -> Unit)? = null,
    onNavigateToAlbum: ((Album) -> Unit)? = null,
    onOpenPlayerLayoutSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val playerInfoState = viewModel.playerInfo.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isDarkTheme by viewModel.isDarkMode.collectAsState()
    val showRomanization by viewModel.showLyricsRomanization.collectAsState()
    val showPlayerFileInfo by viewModel.showPlayerFileInfo.collectAsState()
    val lyricsTextSize by viewModel.lyricsTextSize.collectAsState()
    val lyricsAlignment by viewModel.lyricsAlignment.collectAsState()
    val wakeChromeTick by viewModel.immersiveInteractionTick.collectAsState()
    val lyricsSearchRequestTick by viewModel.immersiveLyricsSearchTick.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()
    val backdropMode by viewModel.fullscreenBackdropMode.collectAsState()
    val queue by viewModel.queue.collectAsState()
    val equalizerEnabled by viewModel.equalizerEnabled.collectAsState()
    val isEndOfTrackActive by viewModel.isEndOfTrackTimerActive.collectAsState()
    val activeDurationMinutes by viewModel.activeTimerDurationMinutes.collectAsState()
    val sleepTimerPlayCount by viewModel.sleepTimerPlayCount.collectAsState()
    val isSleepTimerActive = isEndOfTrackActive || activeDurationMinutes != null || sleepTimerPlayCount > 1f
    val captionOwner = remember { Any() }

    val backDispatcher = LocalBackDispatcher.current
    DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
        onExit()
        true
    }

    val song = currentSong
    if (song == null) {
        LaunchedEffect(Unit) { onExit() }
        return
    }

    // Release per-song native caches on track change so old artwork and blurred backdrops
    // don't accumulate across hundreds of songs.
    LaunchedEffect(song.id) {
        ArtworkLoader.memoryCache.clear()
        BackdropBlurCache.clear()
    }

    val displayedSongScheme = rememberDisplayedSongScheme(viewModel, song, isDarkTheme)

    // Warm the next track's blurred artwork so the crossfade can start immediately.
    val nextArtworkUri = remember(queue, song.id) {
        val index = queue.indexOfFirst { it.id == song.id }
        if (index >= 0) queue.getOrNull(index + 1)?.albumArtUriString else queue.firstOrNull()?.albumArtUriString
    }

    val coroutineScope = rememberCoroutineScope()
    var showLyricsSearch by remember { mutableStateOf(false) }
    var showLyricsMenu by remember { mutableStateOf(false) }
    var showLyricsSyncControls by remember { mutableStateOf(false) }
    var showSaveLyricsDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var showAudioDeviceDialog by remember { mutableStateOf(false) }
    var showPlaybackSpeedDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var isQueueExpanded by remember { mutableStateOf(false) }
    var lyricsStatusMessage by remember { mutableStateOf<String?>(null) }
    var focusRequestTick by remember { mutableIntStateOf(0) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    val hasSeenPlayerLayoutIntro by viewModel.hasSeenPlayerLayoutIntro.collectAsState()
    var playerLayoutIntroDismissed by remember { mutableStateOf(false) }
    val showPlayerLayoutIntro = !hasSeenPlayerLayoutIntro && !playerLayoutIntroDismissed

    LaunchedEffect(lyricsStatusMessage) {
        if (lyricsStatusMessage != null) {
            delay(2800)
            lyricsStatusMessage = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.playbackErrorEvents.collect { message -> playbackError = message }
    }
    LaunchedEffect(playbackError) {
        if (playbackError != null) {
            delay(4500)
            playbackError = null
        }
    }
    // Ctrl+K while the stage is open asks for the lyrics search dialog (the shell's search
    // field is hidden behind the stage).
    LaunchedEffect(lyricsSearchRequestTick) {
        if (lyricsSearchRequestTick > 0) showLyricsSearch = true
    }

    val unknownAlbum = stringResource(Res.string.common_unknown_album)
    val actions = remember(viewModel, onExit, song.id, onNavigateToArtist, onNavigateToAlbum, unknownAlbum) {
        ImmersivePlayerActions(
            onExit = onExit,
            onSeekToMs = { viewModel.seekTo(it) },
            onSeekFraction = { fraction ->
                viewModel.seekTo((fraction * viewModel.playerInfo.value.totalDurationMs).toLong())
            },
            onTogglePlayPause = { viewModel.togglePlayPause() },
            onPrevious = { viewModel.playPrevious() },
            onNext = { viewModel.playNext() },
            onToggleShuffle = { viewModel.toggleShuffle() },
            onCycleRepeat = { viewModel.cycleRepeatMode() },
            onToggleFavorite = { viewModel.toggleFavoriteCurrentSong() },
            onToggleMute = { viewModel.toggleMute() },
            onSetVolume = { viewModel.setVolume(it) },
            onSearchLyrics = { showLyricsSearch = true },
            onAlignmentChange = { viewModel.setLyricsAlignment(it) },
            onTextSizeChange = { viewModel.setLyricsTextSize(it) },
            onToggleRomanization = { viewModel.setShowLyricsRomanization(!viewModel.showLyricsRomanization.value) },
            onSyncOffsetChange = { viewModel.setLyricsSyncOffset(it) },
            onSaveLyrics = { showSaveLyricsDialog = true },
            onResetLyrics = { showResetConfirmDialog = true },
            onEnterFullscreen = { viewModel.enterImmersivePlayer() },
            onOpenEqualizer = { showEqualizerDialog = true },
            onOpenAudioDevice = { showAudioDeviceDialog = true },
            onOpenPlaybackSpeed = { showPlaybackSpeedDialog = true },
            onOpenSleepTimer = { showSleepTimerDialog = true },
            onToggleQueue = { isQueueExpanded = !isQueueExpanded },
            onArtistClick = if (onNavigateToArtist != null) {
                { artistRef ->
                    val targetArtist = viewModel.artists.value.firstOrNull {
                        it.id == artistRef.id || it.name.equals(artistRef.name, ignoreCase = true)
                    } ?: Artist(id = artistRef.id, name = artistRef.name)
                    onExit()
                    onNavigateToArtist(targetArtist)
                }
            } else null,
            onAlbumClick = if (onNavigateToAlbum != null && song.album.isNotBlank()) {
                {
                    val targetAlbum = viewModel.albums.value.firstOrNull {
                        it.id == song.albumId || it.title.equals(song.album, ignoreCase = true)
                    } ?: Album(
                        id = song.albumId,
                        title = song.album.ifBlank { unknownAlbum },
                        artist = song.artist,
                        albumArtUriString = song.albumArtUriString
                    )
                    onExit()
                    onNavigateToAlbum(targetAlbum)
                }
            } else null
        )
    }

    val anyDialogOpen = showLyricsSearch || showLyricsMenu || showSaveLyricsDialog ||
        showResetConfirmDialog || showEqualizerDialog || showAudioDeviceDialog ||
        showPlaybackSpeedDialog || showSleepTimerDialog || showPlayerLayoutIntro

    ImmersivePlayerContent(
        isDarkTheme = isDarkTheme,
        song = song,
        playerInfoState = playerInfoState,
        currentPositionFlow = viewModel.currentPositionMs,
        showRomanization = showRomanization,
        showPlayerFileInfo = showPlayerFileInfo,
        lyricsTextSize = lyricsTextSize,
        lyricsAlignment = lyricsAlignment,
        playbackSpeed = playbackSpeed,
        colorSchemeOverride = displayedSongScheme,
        backdropMode = backdropMode,
        onCycleBackdrop = { viewModel.cycleFullscreenBackdropMode() },
        nextArtworkUri = nextArtworkUri,
        actions = actions,
        isFullscreen = isFullscreen,
        captionOwner = captionOwner,
        equalizerEnabled = equalizerEnabled,
        isSleepTimerActive = isSleepTimerActive,
        isQueueExpanded = isQueueExpanded,
        queueCount = queue.size,
        queuePanelContent = if (!isFullscreen) {
            {
                val playerInfo by playerInfoState
                val currentQueueIndex by viewModel.currentQueueIndex.collectAsState()
                val favoriteSongs by viewModel.favoriteSongs.collectAsState()
                val favoriteSongIds = remember(favoriteSongs) { favoriteSongs.map { it.id }.toSet() }
                QueueSidePanel(
                    queue = queue,
                    currentSong = song,
                    currentQueueIndex = currentQueueIndex,
                    isPlaying = playerInfo.isPlaying,
                    isShuffleOn = playerInfo.isShuffleEnabled,
                    repeatMode = playerInfo.repeatMode,
                    onSongClick = { _, index -> viewModel.playSongAtIndex(index) },
                    onToggleShuffle = { viewModel.toggleShuffle() },
                    onCycleRepeat = { viewModel.cycleRepeatMode() },
                    onClearQueue = { viewModel.clearQueue() },
                    onMoveItem = { from, to -> viewModel.moveQueueItem(from, to) },
                    onRemoveItem = { index -> viewModel.removeFromQueue(index) },
                    onPlayNext = { target -> viewModel.playSongNext(target) },
                    onAddToPlaylist = onAddToPlaylist,
                    onDelete = onDelete,
                    onEditMetadata = onEditMetadata,
                    onToggleFavorite = { target -> viewModel.toggleFavorite(target) },
                    favoriteSongIds = favoriteSongIds,
                    itemContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else null,
        wakeChromeTick = wakeChromeTick,
        chromePaused = anyDialogOpen,
        showLyricsMenu = showLyricsMenu,
        onShowLyricsMenuChange = { showLyricsMenu = it },
        showLyricsSyncControls = showLyricsSyncControls,
        onToggleSyncControls = { showLyricsSyncControls = !showLyricsSyncControls },
        lyricsStatusMessage = lyricsStatusMessage,
        focusRequestTick = focusRequestTick,
        playbackError = playbackError,
        modifier = modifier
    )

    if (showPlayerLayoutIntro) {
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

    if (showLyricsSearch) {
        val lyricsSearchUiState by viewModel.lyricsSearchUiState.collectAsState()
        // Registered while the dialog is open so Esc closes the dialog first, not the stage.
        DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
            showLyricsSearch = false
            viewModel.resetLyricsSearchState()
            focusRequestTick += 1
            true
        }
        LyricsSearchDialog(
            currentSong = song,
            uiState = lyricsSearchUiState,
            onSearch = { viewModel.searchLyrics(it) },
            onSelectLyrics = { lyrics ->
                viewModel.applyLyrics(lyrics)
                showLyricsSearch = false
                focusRequestTick += 1
            },
            onImportFile = { file ->
                viewModel.importLyricsFromFile(file)
                showLyricsSearch = false
                focusRequestTick += 1
            },
            onDismiss = {
                showLyricsSearch = false
                viewModel.resetLyricsSearchState()
                focusRequestTick += 1
            }
        )
    }

    if (showSaveLyricsDialog) {
        DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
            showSaveLyricsDialog = false
            focusRequestTick += 1
            true
        }
        SaveLyricsDialog(
            song = song,
            onSaveToSongFolder = {
                showSaveLyricsDialog = false
                val saved = viewModel.saveLyricsBesideCurrentSong()
                coroutineScope.launch {
                    lyricsStatusMessage = if (saved != null) getString(Res.string.lyrics_saved, saved.name) else getString(Res.string.lyrics_save_failed)
                }
                focusRequestTick += 1
            },
            onExportFile = {
                showSaveLyricsDialog = false
                val defaultName = File(song.path).nameWithoutExtension
                val initialDir = File(song.path).parentFile
                DirectoryPicker.saveLrcFile(
                    defaultFileName = defaultName,
                    initialDir = initialDir
                ) { file ->
                    val ok = viewModel.exportLyricsToFile(file)
                    coroutineScope.launch {
                        lyricsStatusMessage = if (ok) getString(Res.string.lyrics_exported, file.name) else getString(Res.string.lyrics_export_failed)
                    }
                }
                focusRequestTick += 1
            },
            onEmbedToAudioFile = {
                showSaveLyricsDialog = false
                coroutineScope.launch {
                    val ok = viewModel.saveLyricsToEmbeddedMetadata()
                    lyricsStatusMessage = if (ok) getString(Res.string.lyrics_embedded) else getString(Res.string.lyrics_embed_failed)
                }
                focusRequestTick += 1
            },
            onDismiss = {
                showSaveLyricsDialog = false
                focusRequestTick += 1
            }
        )
    }

    if (showResetConfirmDialog) {
        TrackDialogInput()
        DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
            showResetConfirmDialog = false
            focusRequestTick += 1
            true
        }
        AlertDialog(
            onDismissRequest = {
                showResetConfirmDialog = false
                focusRequestTick += 1
            },
            title = { Text(stringResource(Res.string.lyrics_reset_title)) },
            text = { Text(stringResource(Res.string.lyrics_reset_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirmDialog = false
                        viewModel.resetCurrentSongLyrics()
                        coroutineScope.launch { lyricsStatusMessage = getString(Res.string.lyrics_reset_done) }
                        focusRequestTick += 1
                    }
                ) {
                    Text(stringResource(Res.string.action_reset), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showResetConfirmDialog = false
                        focusRequestTick += 1
                    }
                ) {
                    Text(stringResource(Res.string.action_cancel))
                }
            }
        )
    }

    if (showEqualizerDialog) {
        DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
            showEqualizerDialog = false
            focusRequestTick += 1
            true
        }
        EqualizerDialog(
            viewModel = viewModel,
            onDismiss = {
                showEqualizerDialog = false
                focusRequestTick += 1
            }
        )
    }

    if (showAudioDeviceDialog) {
        val selectedAudioDevice by viewModel.selectedAudioDevice.collectAsState()
        val availableAudioDevices by viewModel.availableAudioDevices.collectAsState()
        DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
            showAudioDeviceDialog = false
            focusRequestTick += 1
            true
        }
        AudioDeviceSelectorDialog(
            selectedDevice = selectedAudioDevice,
            availableDevices = availableAudioDevices,
            onSelectDevice = { viewModel.setSelectedAudioDevice(it) },
            onRefreshDevices = { viewModel.refreshAudioDevices() },
            onDismiss = {
                showAudioDeviceDialog = false
                focusRequestTick += 1
            }
        )
    }

    if (showPlaybackSpeedDialog) {
        val isCurrentSongSpeedSaved by viewModel.isCurrentSongSpeedSaved.collectAsState()
        DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
            showPlaybackSpeedDialog = false
            focusRequestTick += 1
            true
        }
        PlaybackSpeedDialog(
            currentSpeed = playbackSpeed,
            isSpeedSavedForThisSong = isCurrentSongSpeedSaved,
            onSpeedChange = { viewModel.setPlaybackSpeed(it, persist = false) },
            onSpeedChangeFinished = { viewModel.setPlaybackSpeed(it, persist = true) },
            onResetSpeed = { viewModel.resetPlaybackSpeed() },
            onRememberSpeedToggle = { viewModel.setRememberSpeedForCurrentSong(it) },
            onDismiss = {
                showPlaybackSpeedDialog = false
                focusRequestTick += 1
            }
        )
    }

    if (showSleepTimerDialog) {
        DesktopBackHandler(enabled = true, dispatcher = backDispatcher) {
            showSleepTimerDialog = false
            focusRequestTick += 1
            true
        }
        SleepTimerDialog(
            viewModel = viewModel,
            onDismiss = {
                showSleepTimerDialog = false
                focusRequestTick += 1
            }
        )
    }
}

/** Shared duration for the artwork blur and palette crossfades between tracks. */
private const val STAGE_PALETTE_TRANSITION_MS = 900

/** Crossfade when switching Ambient / Split / Plain; content colours animate on the same clock. */
private const val STAGE_MODE_TRANSITION_MS = 600

private const val REPEAT_MODE_ONE = 2

/** Frame "breathing" when the chrome hides: the top inset relaxes down to the bottom margin. */
private const val STAGE_FRAME_TRANSITION_MS = 260

private data class StagePalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHighest: Color,
    val tertiary: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color
)

private fun ColorScheme.toStagePalette() = StagePalette(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    surface = surface,
    onSurface = onSurface,
    onSurfaceVariant = onSurfaceVariant,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainer = surfaceContainer,
    surfaceContainerHighest = surfaceContainerHighest,
    tertiary = tertiary,
    error = error,
    errorContainer = errorContainer,
    onErrorContainer = onErrorContainer
)

private fun lerpStagePalette(from: StagePalette, to: StagePalette, fraction: Float) = StagePalette(
    primary = lerp(from.primary, to.primary, fraction),
    onPrimary = lerp(from.onPrimary, to.onPrimary, fraction),
    primaryContainer = lerp(from.primaryContainer, to.primaryContainer, fraction),
    onPrimaryContainer = lerp(from.onPrimaryContainer, to.onPrimaryContainer, fraction),
    surface = lerp(from.surface, to.surface, fraction),
    onSurface = lerp(from.onSurface, to.onSurface, fraction),
    onSurfaceVariant = lerp(from.onSurfaceVariant, to.onSurfaceVariant, fraction),
    surfaceContainerLow = lerp(from.surfaceContainerLow, to.surfaceContainerLow, fraction),
    surfaceContainer = lerp(from.surfaceContainer, to.surfaceContainer, fraction),
    surfaceContainerHighest = lerp(from.surfaceContainerHighest, to.surfaceContainerHighest, fraction),
    tertiary = lerp(from.tertiary, to.tertiary, fraction),
    error = lerp(from.error, to.error, fraction),
    errorContainer = lerp(from.errorContainer, to.errorContainer, fraction),
    onErrorContainer = lerp(from.onErrorContainer, to.onErrorContainer, fraction)
)

private fun StagePalette.applyTo(scheme: ColorScheme) = scheme.copy(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    surface = surface,
    onSurface = onSurface,
    onSurfaceVariant = onSurfaceVariant,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainer = surfaceContainer,
    surfaceContainerHighest = surfaceContainerHighest,
    tertiary = tertiary,
    error = error,
    errorContainer = errorContainer,
    onErrorContainer = onErrorContainer
)

private data class StagePaletteTransition(
    val fromPalette: StagePalette,
    val toPalette: StagePalette,
    val progress: State<Float>,
    val scheme: ColorScheme
)

/**
 * Runs one crossfade clock for a palette change. The backdrop reads [StagePaletteTransition.progress]
 * in the draw phase, so only the theme swap at the halfway point invalidates composition.
 */
@Composable
private fun rememberStagePaletteTransition(target: ColorScheme): StagePaletteTransition {
    val targetPalette = remember(target) { target.toStagePalette() }
    val fromPalette = remember { mutableStateOf(targetPalette) }
    val toPalette = remember { mutableStateOf(targetPalette) }
    val fromScheme = remember { mutableStateOf(target) }
    val toScheme = remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    val progressState = remember(progress) { progress.asState() }

    val activeScheme by remember {
        derivedStateOf {
            if (progressState.value < 0.5f) fromScheme.value else toScheme.value
        }
    }

    LaunchedEffect(target) {
        val newPalette = targetPalette
        if (newPalette == toPalette.value) {
            if (progress.value >= 1f) {
                fromPalette.value = newPalette
                toPalette.value = newPalette
                fromScheme.value = target
                toScheme.value = target
            }
            return@LaunchedEffect
        }
        val currentPalette = if (progress.value >= 1f) {
            toPalette.value
        } else {
            lerpStagePalette(fromPalette.value, toPalette.value, progress.value)
        }
        fromPalette.value = currentPalette
        toPalette.value = newPalette
        fromScheme.value = currentPalette.applyTo(target)
        toScheme.value = target
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(STAGE_PALETTE_TRANSITION_MS, easing = FastOutSlowInEasing)
        )
    }

    return remember(fromPalette.value, toPalette.value, progressState, activeScheme) {
        StagePaletteTransition(
            fromPalette = fromPalette.value,
            toPalette = toPalette.value,
            progress = progressState,
            scheme = activeScheme
        )
    }
}

/**
 * The stateless fullscreen stage. [ImmersivePlayerScreen] wires it to the view model; previews
 * and tests render it directly with sample data.
 */
@Composable
internal fun ImmersivePlayerContent(
    isDarkTheme: Boolean,
    song: Song,
    playerInfoState: State<PlayerInfo>,
    currentPositionFlow: StateFlow<Long>?,
    showRomanization: Boolean,
    showPlayerFileInfo: Boolean = false,
    lyricsTextSize: String,
    lyricsAlignment: String,
    playbackSpeed: Float = 1f,
    colorSchemeOverride: ColorScheme?,
    actions: ImmersivePlayerActions,
    backdropMode: FullscreenBackdropMode = FullscreenBackdropMode.AMBIENT,
    onCycleBackdrop: () -> Unit = {},
    nextArtworkUri: String? = null,
    isFullscreen: Boolean = true,
    captionOwner: Any = remember { Any() },
    equalizerEnabled: Boolean = false,
    isSleepTimerActive: Boolean = false,
    isQueueExpanded: Boolean = false,
    queueCount: Int = 0,
    queuePanelContent: (@Composable () -> Unit)? = null,
    wakeChromeTick: Int = 0,
    chromePaused: Boolean = false,
    showLyricsMenu: Boolean = false,
    onShowLyricsMenuChange: (Boolean) -> Unit = {},
    showLyricsSyncControls: Boolean = false,
    onToggleSyncControls: () -> Unit = {},
    lyricsStatusMessage: String? = null,
    focusRequestTick: Int = 0,
    playbackError: String? = null,
    modifier: Modifier = Modifier
) {
    val targetColorScheme = colorSchemeOverride ?: MaterialTheme.colorScheme
    val paletteTransition = rememberStagePaletteTransition(targetColorScheme)
    PixelPlayerTheme(
        darkTheme = isDarkTheme,
        colorSchemeOverride = paletteTransition.scheme
    ) {
        ImmersiveStage(
            song = song,
            playerInfoState = playerInfoState,
            currentPositionFlow = currentPositionFlow,
            isDarkTheme = isDarkTheme,
            showRomanization = showRomanization,
            showPlayerFileInfo = showPlayerFileInfo,
            lyricsTextSize = lyricsTextSize,
            lyricsAlignment = lyricsAlignment,
            playbackSpeed = playbackSpeed,
            actions = actions,
            backdropMode = backdropMode,
            onCycleBackdrop = onCycleBackdrop,
            nextArtworkUri = nextArtworkUri,
            isFullscreen = isFullscreen,
            captionOwner = captionOwner,
            equalizerEnabled = equalizerEnabled,
            isSleepTimerActive = isSleepTimerActive,
            isQueueExpanded = isQueueExpanded,
            queueCount = queueCount,
            queuePanelContent = queuePanelContent,
            wakeChromeTick = wakeChromeTick,
            chromePaused = chromePaused,
            showLyricsMenu = showLyricsMenu,
            onShowLyricsMenuChange = onShowLyricsMenuChange,
            showLyricsSyncControls = showLyricsSyncControls,
            onToggleSyncControls = onToggleSyncControls,
            lyricsStatusMessage = lyricsStatusMessage,
            focusRequestTick = focusRequestTick,
            playbackError = playbackError,
            paletteTransition = paletteTransition,
            modifier = modifier
        )
    }
}

@Composable
private fun ImmersiveStage(
    song: Song,
    playerInfoState: State<PlayerInfo>,
    currentPositionFlow: StateFlow<Long>?,
    isDarkTheme: Boolean,
    showRomanization: Boolean,
    showPlayerFileInfo: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    playbackSpeed: Float,
    actions: ImmersivePlayerActions,
    backdropMode: FullscreenBackdropMode,
    onCycleBackdrop: () -> Unit,
    nextArtworkUri: String?,
    isFullscreen: Boolean,
    captionOwner: Any,
    equalizerEnabled: Boolean,
    isSleepTimerActive: Boolean,
    isQueueExpanded: Boolean,
    queueCount: Int,
    queuePanelContent: (@Composable () -> Unit)?,
    wakeChromeTick: Int,
    chromePaused: Boolean,
    showLyricsMenu: Boolean,
    onShowLyricsMenuChange: (Boolean) -> Unit,
    showLyricsSyncControls: Boolean,
    onToggleSyncControls: () -> Unit,
    lyricsStatusMessage: String?,
    focusRequestTick: Int,
    playbackError: String?,
    paletteTransition: StagePaletteTransition,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val accentProgress = animateFloatAsState(
        targetValue = if (backdropMode == FullscreenBackdropMode.SPLIT) 1f else 0f,
        animationSpec = tween(STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "stageAccent"
    )
    val focusRequester = remember { FocusRequester() }
    val rootInteraction = remember { MutableInteractionSource() }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var chromeHovered by remember { mutableStateOf(false) }
    var cursorHidden by remember { mutableStateOf(false) }
    val lastInteractionAtMs = remember { longArrayOf(0L) }

    LaunchedEffect(song.id, focusRequestTick) {
        runCatching { focusRequester.requestFocus() }
    }

    // Any pointer movement brings the chrome back and restarts the idle timer.
    val markInteraction: () -> Unit = {
        val now = System.currentTimeMillis()
        if (!controlsVisible || now - lastInteractionAtMs[0] > 350L) {
            lastInteractionAtMs[0] = now
            interactionTick += 1
            controlsVisible = true
        }
    }
    val forceInteraction: () -> Unit = {
        lastInteractionAtMs[0] = System.currentTimeMillis()
        interactionTick += 1
        controlsVisible = true
    }
    val currentMarkInteraction by rememberUpdatedState(markInteraction)
    val currentForceInteraction by rememberUpdatedState(forceInteraction)

    // Keyboard input (main window key handler) wakes the chrome too.
    LaunchedEffect(wakeChromeTick) {
        if (wakeChromeTick > 0) currentForceInteraction()
    }

    // Auto-hide only runs in fullscreen; windowed mode keeps chrome and pointer always visible.
    LaunchedEffect(isFullscreen, interactionTick, chromeHovered, chromePaused) {
        if (!isFullscreen || chromePaused || chromeHovered) {
            controlsVisible = true
            return@LaunchedEffect
        }
        delay(CHROME_AUTO_HIDE_MS)
        controlsVisible = false
    }

    LaunchedEffect(isFullscreen, controlsVisible) {
        if (!isFullscreen || controlsVisible) {
            cursorHidden = false
        } else {
            // Wait for the fade-out before hiding the pointer, so the buttons are never "ghost"
            // clickable with an invisible cursor.
            delay(300)
            cursorHidden = true
        }
    }

    val hiddenCursor = remember { createHiddenPointerIcon() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val fraction = paletteTransition.progress.value
                drawRect(
                    lerp(
                        paletteTransition.fromPalette.surface,
                        paletteTransition.toPalette.surface,
                        fraction
                    )
                )
            }
            .focusRequester(focusRequester)
            .focusable()
            .clickable(
                interactionSource = rootInteraction,
                indication = null
            ) { runCatching { focusRequester.requestFocus() } }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var lastPointerPosition: Offset? = null
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val position = event.changes.firstOrNull()?.position
                        when (event.type) {
                            PointerEventType.Press,
                            PointerEventType.Scroll -> currentMarkInteraction()
                            PointerEventType.Move,
                            PointerEventType.Enter -> {
                                // Compose can dispatch synthetic enter/move events when the content
                                // under a stationary pointer changes (e.g. the active lyric line
                                // advancing). Only a real pointer move should wake the chrome.
                                if (position != null && position != lastPointerPosition) {
                                    currentMarkInteraction()
                                }
                            }
                            else -> Unit
                        }
                        if (position != null) lastPointerPosition = position
                    }
                }
            }
            .pointerHoverIcon(
                if (cursorHidden && hiddenCursor != null) hiddenCursor else PointerIcon.Default
            )
    ) {
        // Read LocalDensity directly so dp breakpoints re-evaluate on app scale changes even
        // when the window's pixel constraints stay identical.
        val density = LocalDensity.current
        val stageWidth = with(density) { constraints.maxWidth.toDp() }
        val stageHeight = with(density) { constraints.maxHeight.toDp() }
        val isCompact = stageWidth < 800.dp || stageHeight < 600.dp
        val isTiny = stageHeight < 520.dp

        BackdropPrefetcher(
            backdropMode = backdropMode,
            currentArtworkUri = song.albumArtUriString,
            nextArtworkUri = nextArtworkUri,
            playerInfoState = playerInfoState
        )

        // All modes share the same floating-card layout, so only the background crossfades here;
        // the cards and their on-accent colours animate in place, which keeps the lyric column and
        // controls single-instance (no ghosted text) while the mode switches. Split and Plain draw
        // the same surface, so they share one state and don't animate when switching between them.
        Crossfade(
            targetState = backdropMode == FullscreenBackdropMode.AMBIENT,
            animationSpec = tween(durationMillis = STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
            label = "stageBackdropMode"
        ) { isAmbient ->
            if (isAmbient) {
                ImmersiveBackdrop(
                    artworkUri = song.albumArtUriString,
                    isDark = isDarkTheme,
                    fromPalette = paletteTransition.fromPalette,
                    toPalette = paletteTransition.toPalette,
                    paletteProgress = paletteTransition.progress,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val fraction = paletteTransition.progress.value
                            drawRect(
                                lerp(
                                    paletteTransition.fromPalette.surface,
                                    paletteTransition.toPalette.surface,
                                    fraction
                                )
                            )
                        }
                )
            }
        }

        if (isCompact) {
            CompactStage(
                actions = actions,
                song = song,
                playerInfoState = playerInfoState,
                currentPositionFlow = currentPositionFlow,
                playbackSpeed = playbackSpeed,
                controlsVisible = controlsVisible,
                showRomanization = showRomanization,
                showPlayerFileInfo = showPlayerFileInfo,
                lyricsTextSize = lyricsTextSize,
                lyricsAlignment = lyricsAlignment,
                showLyricsMenu = showLyricsMenu,
                onShowLyricsMenuChange = onShowLyricsMenuChange,
                showLyricsSyncControls = showLyricsSyncControls,
                onCloseSyncControls = onToggleSyncControls,
                lyricsStatusMessage = lyricsStatusMessage,
                isTiny = isTiny,
                accentProgress = accentProgress,
                onChromeHoverChanged = { chromeHovered = it }
            )
        } else {
            WideStage(
                actions = actions,
                song = song,
                playerInfoState = playerInfoState,
                currentPositionFlow = currentPositionFlow,
                playbackSpeed = playbackSpeed,
                controlsVisible = controlsVisible,
                showRomanization = showRomanization,
                showPlayerFileInfo = showPlayerFileInfo,
                lyricsTextSize = lyricsTextSize,
                lyricsAlignment = lyricsAlignment,
                showLyricsMenu = showLyricsMenu,
                onShowLyricsMenuChange = onShowLyricsMenuChange,
                showLyricsSyncControls = showLyricsSyncControls,
                onCloseSyncControls = onToggleSyncControls,
                lyricsStatusMessage = lyricsStatusMessage,
                accentProgress = accentProgress,
                onChromeHoverChanged = { chromeHovered = it }
            )
        }

        ImmersiveTopBar(
            visible = if (isFullscreen) controlsVisible else true,
            compact = isCompact,
            isFullscreen = isFullscreen,
            captionOwner = captionOwner,
            song = song,
            backdropMode = backdropMode,
            equalizerEnabled = equalizerEnabled,
            playbackSpeed = playbackSpeed,
            isSleepTimerActive = isSleepTimerActive,
            isQueueExpanded = isQueueExpanded,
            queueCount = queueCount,
            actions = actions,
            onCycleBackdrop = onCycleBackdrop,
            onExit = actions.onExit,
            onChromeHoverChanged = { chromeHovered = it },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (!isFullscreen && queuePanelContent != null) {
            AnimatedVisibility(
                visible = isQueueExpanded,
                enter = slideInHorizontally(animationSpec = tween(320)) { it } + fadeIn(tween(200)),
                exit = slideOutHorizontally(animationSpec = tween(260)) { it } + fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(
                        top = if (isCompact) 62.dp else 72.dp,
                        bottom = if (isCompact) 14.dp else 24.dp,
                        end = if (isCompact) 14.dp else 24.dp,
                        start = if (isCompact) 14.dp else 0.dp
                    )
                    .then(
                        if (isCompact) Modifier.fillMaxSize()
                        else Modifier.fillMaxHeight().width(if (stageWidth < 1100.dp) 320.dp else 360.dp)
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(if (isCompact) 22.dp else 26.dp),
                    color = colors.surfaceContainerLow,
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    queuePanelContent()
                }
            }
        }

        if (!playbackError.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isCompact) 62.dp else 78.dp, start = 16.dp, end = 16.dp),
                shape = RoundedCornerShape(50),
                color = colors.errorContainer,
                contentColor = colors.onErrorContainer
            ) {
                Text(
                    text = playbackError,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun WideStage(
    actions: ImmersivePlayerActions,
    song: Song,
    playerInfoState: State<PlayerInfo>,
    currentPositionFlow: StateFlow<Long>?,
    playbackSpeed: Float,
    controlsVisible: Boolean,
    showRomanization: Boolean,
    showPlayerFileInfo: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    showLyricsMenu: Boolean,
    onShowLyricsMenuChange: (Boolean) -> Unit,
    showLyricsSyncControls: Boolean,
    onCloseSyncControls: () -> Unit,
    lyricsStatusMessage: String?,
    accentProgress: State<Float>,
    onChromeHoverChanged: (Boolean) -> Unit
) {
    CardWideStage(
        actions = actions,
        song = song,
        playerInfoState = playerInfoState,
        currentPositionFlow = currentPositionFlow,
        playbackSpeed = playbackSpeed,
        controlsVisible = controlsVisible,
        showRomanization = showRomanization,
        showPlayerFileInfo = showPlayerFileInfo,
        lyricsTextSize = lyricsTextSize,
        lyricsAlignment = lyricsAlignment,
        showLyricsMenu = showLyricsMenu,
        onShowLyricsMenuChange = onShowLyricsMenuChange,
        showLyricsSyncControls = showLyricsSyncControls,
        onCloseSyncControls = onCloseSyncControls,
        lyricsStatusMessage = lyricsStatusMessage,
        accentProgress = accentProgress,
        onChromeHoverChanged = onChromeHoverChanged
    )
}

/**
 * One shared layout frame for every backdrop mode so switching between Split / Ambient / Plain
 * never moves the artwork, text or controls:
 * - Split draws the floating cards (accent song card + low-surface lyrics card) like the expanded
 *   Now Playing screen and uses the on-accent colour roles.
 * - Ambient and Plain make the card backgrounds transparent (the frame keeps its spacing, so the
 *   content floats at the same positions) on the blurred backdrop / plain surface respectively.
 */
@Composable
private fun CardWideStage(
    actions: ImmersivePlayerActions,
    song: Song,
    playerInfoState: State<PlayerInfo>,
    currentPositionFlow: StateFlow<Long>?,
    playbackSpeed: Float,
    controlsVisible: Boolean,
    showRomanization: Boolean,
    showPlayerFileInfo: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    showLyricsMenu: Boolean,
    onShowLyricsMenuChange: (Boolean) -> Unit,
    showLyricsSyncControls: Boolean,
    onCloseSyncControls: () -> Unit,
    lyricsStatusMessage: String?,
    accentProgress: State<Float>,
    onChromeHoverChanged: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val availableWidth = with(density) { constraints.maxWidth.toDp() }
        val availableHeight = with(density) { constraints.maxHeight.toDp() }
        val outerHorizontal = if (availableWidth < 1100.dp) 20.dp else 26.dp
        val chromeTopInset = if (availableHeight < 720.dp) 64.dp else 76.dp
        val outerBottom = if (availableHeight < 720.dp) 20.dp else 24.dp
        // With the chrome up the top inset makes room for it; when the chrome hides it relaxes
        // down to the bottom margin so the cards grow upward instead of leaving a dead strip.
        // Both cards (and Ambient/Plain, which share this frame) use the same animated inset.
        val topInset by animateDpAsState(
            targetValue = if (controlsVisible) chromeTopInset else outerBottom,
            animationSpec = tween(STAGE_FRAME_TRANSITION_MS, easing = FastOutSlowInEasing),
            label = "stageFrameTopInset"
        )
        val frameGrowth = chromeTopInset - topInset
        // Keep the artwork sized for the chrome-visible frame so only the frame breathes; the
        // content re-centres in the taller card instead of growing.
        val referenceCardHeight = availableHeight - chromeTopInset - outerBottom
        val cardGap = if (availableWidth < 1100.dp) 16.dp else 20.dp
        val cardShape = RoundedCornerShape(if (availableWidth < 1100.dp) 24.dp else 28.dp)
        val lyricsVerticalPadding = if (availableHeight < 720.dp) 12.dp else 16.dp
        val rowContentWidth = availableWidth - outerHorizontal * 2 - cardGap
        // Keep the player wide enough for the full transport row plus card padding.
        val playerPanelWidth = (rowContentWidth * 0.42f).coerceIn(380.dp, 560.dp)
        val horizontalPadding = if (playerPanelWidth < 420.dp) 20.dp else 30.dp
        val verticalPadding = if (referenceCardHeight < 620.dp) 16.dp else 22.dp
        val artSide = minOf(
            (playerPanelWidth - horizontalPadding * 2).coerceAtLeast(120.dp),
            (referenceCardHeight - verticalPadding * 2 - WideTransportReserve - 150.dp).coerceAtLeast(120.dp),
            460.dp
        )
        val panelWidth = (playerPanelWidth - horizontalPadding * 2).coerceAtLeast(1.dp)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = outerHorizontal,
                    end = outerHorizontal,
                    top = topInset,
                    bottom = outerBottom
                ),
            horizontalArrangement = Arrangement.spacedBy(cardGap)
        ) {
            Box(
                modifier = Modifier
                    .width(playerPanelWidth)
                    .fillMaxHeight()
                    .clip(cardShape)
                    .drawBehind {
                        drawRect(colors.primaryContainer.copy(alpha = accentProgress.value))
                    }
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                contentAlignment = Alignment.Center
            ) {
                NowPlayingPanel(
                    actions = actions,
                    song = song,
                    playerInfoState = playerInfoState,
                    currentPositionFlow = currentPositionFlow,
                    artSide = artSide,
                    controlsVisible = controlsVisible,
                    showPlayerFileInfo = showPlayerFileInfo,
                    accentProgress = accentProgress,
                    onChromeHoverChanged = onChromeHoverChanged,
                    modifier = Modifier.width(panelWidth)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(cardShape)
                    .drawBehind {
                        drawRect(colors.surfaceContainerLow.copy(alpha = accentProgress.value))
                    }
            ) {
                StageLyricsPane(
                    playerInfoState = playerInfoState,
                    currentPositionFlow = currentPositionFlow,
                    playbackSpeed = playbackSpeed,
                    showRomanization = showRomanization,
                    textSize = lyricsTextSize,
                    alignment = lyricsAlignment,
                    controlsVisible = controlsVisible,
                    showLyricsMenu = showLyricsMenu,
                    onShowLyricsMenuChange = onShowLyricsMenuChange,
                    showSyncControls = showLyricsSyncControls,
                    lyricsStatusMessage = lyricsStatusMessage,
                    onAlignmentChange = actions.onAlignmentChange,
                    onTextSizeChange = actions.onTextSizeChange,
                    onToggleRomanization = actions.onToggleRomanization,
                    onSyncOffsetChange = actions.onSyncOffsetChange,
                    onCloseSyncControls = onCloseSyncControls,
                    onSaveLyrics = actions.onSaveLyrics,
                    onResetLyrics = actions.onResetLyrics,
                    onSeekToMs = actions.onSeekToMs,
                    onSearchLyrics = actions.onSearchLyrics,
                    onChromeHoverChanged = onChromeHoverChanged,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = lyricsVerticalPadding)
                )
            }
        }
    }
}

@Composable
private fun CompactStage(
    actions: ImmersivePlayerActions,
    song: Song,
    playerInfoState: State<PlayerInfo>,
    currentPositionFlow: StateFlow<Long>?,
    playbackSpeed: Float,
    controlsVisible: Boolean,
    showRomanization: Boolean,
    showPlayerFileInfo: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    showLyricsMenu: Boolean,
    onShowLyricsMenuChange: (Boolean) -> Unit,
    showLyricsSyncControls: Boolean,
    onCloseSyncControls: () -> Unit,
    lyricsStatusMessage: String?,
    isTiny: Boolean,
    accentProgress: State<Float>,
    onChromeHoverChanged: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val artSize = if (isTiny) 56.dp else 84.dp
    val chromeTopInset = if (isTiny) 54.dp else 68.dp
    val bottomInset = if (isTiny) 8.dp else 14.dp
    // Same breathing frame as the wide layout: when the chrome hides, the header/lyrics move up
    // to the bottom margin so there is no empty top strip. Ambient and Plain share this frame.
    val topInset by animateDpAsState(
        targetValue = if (controlsVisible) chromeTopInset else bottomInset,
        animationSpec = tween(STAGE_FRAME_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "compactFrameTopInset"
    )
    val frameGrowth = chromeTopInset - topInset
    // Both cards are drawn past their content bounds by the same amount, so their outer edges
    // line up even though the header and the lyrics pane pad their contents differently.
    val cardBleedH = if (isTiny) 10.dp else 12.dp
    val cardBleedV = if (isTiny) 6.dp else 10.dp
    val cardGap = cardBleedV * 2 + 8.dp
    val lyricsCardRadius = if (isTiny) 16.dp else 22.dp
    val lyricsCardShape = RoundedCornerShape(lyricsCardRadius)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = if (isTiny) 16.dp else 26.dp,
                end = if (isTiny) 16.dp else 26.dp,
                top = topInset,
                bottom = bottomInset
            )
    ) {
        CompactStageHeader(
            song = song,
            isTiny = isTiny,
            artSize = artSize,
            cardBleedH = cardBleedH,
            cardBleedV = cardBleedV,
            accentProgress = accentProgress,
            onArtistClick = actions.onArtistClick
        )

        Spacer(Modifier.height(cardGap))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .drawBehind {
                    val h = cardBleedH.toPx()
                    val v = cardBleedV.toPx()
                    drawRoundRect(
                        color = colors.surfaceContainerLow.copy(alpha = accentProgress.value),
                        topLeft = Offset(-h, -v),
                        size = Size(size.width + h * 2, size.height + v * 2),
                        cornerRadius = CornerRadius(lyricsCardRadius.toPx())
                    )
                }
                .clip(lyricsCardShape)
        ) {
            StageLyricsPane(
                playerInfoState = playerInfoState,
                currentPositionFlow = currentPositionFlow,
                playbackSpeed = playbackSpeed,
                showRomanization = showRomanization,
                textSize = lyricsTextSize,
                alignment = lyricsAlignment,
                controlsVisible = controlsVisible,
                showLyricsMenu = showLyricsMenu,
                onShowLyricsMenuChange = onShowLyricsMenuChange,
                showSyncControls = showLyricsSyncControls,
                lyricsStatusMessage = lyricsStatusMessage,
                onAlignmentChange = actions.onAlignmentChange,
                onTextSizeChange = actions.onTextSizeChange,
                onToggleRomanization = actions.onToggleRomanization,
                onSyncOffsetChange = actions.onSyncOffsetChange,
                onCloseSyncControls = onCloseSyncControls,
                onSaveLyrics = actions.onSaveLyrics,
                onResetLyrics = actions.onResetLyrics,
                onSeekToMs = actions.onSeekToMs,
                onSearchLyrics = actions.onSearchLyrics,
                onChromeHoverChanged = onChromeHoverChanged,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = if (isTiny) 4.dp else 8.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTiny) CompactTransportReserveShort else CompactTransportReserve),
            contentAlignment = Alignment.BottomCenter
        ) {
            FadeVisibility(visible = controlsVisible) {
                ImmersiveControls(
                    actions = actions,
                    song = song,
                    playerInfoState = playerInfoState,
                    currentPositionFlow = currentPositionFlow,
                    compact = true,
                    showSecondary = !isTiny,
                    showPlayerFileInfo = showPlayerFileInfo,
                    accentProgress = null,
                    onChromeHoverChanged = onChromeHoverChanged
                )
            }
        }
    }
}

@Composable
private fun CompactStageHeader(
    song: Song,
    isTiny: Boolean,
    artSize: Dp,
    cardBleedH: Dp,
    cardBleedV: Dp,
    accentProgress: State<Float>,
    onArtistClick: ((ArtistRef) -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val accentAmount by accentProgress
    val headerContent = lerp(colors.onSurface, colors.onPrimaryContainer, accentAmount)
    // Opaque blend (not an alpha-tinted fill) so the placeholder stays a single clean card even
    // while a cover is loading, or when a track has no cover at all.
    val accentPlaceholder = lerp(colors.primaryContainer, colors.onPrimaryContainer, 0.12f)
    val headerPlaceholder = lerp(colors.primaryContainer, accentPlaceholder, accentAmount)
    val headerShadow = lerp(colors.primary, colors.onPrimaryContainer, accentAmount)
    val hasArtwork = !song.albumArtUriString.isNullOrBlank()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Draw the song card behind the header instead of padding the row, so the card
            // geometry is identical across Split / Ambient / Plain.
            .drawBehind {
                val h = cardBleedH.toPx()
                val v = cardBleedV.toPx()
                drawRoundRect(
                    color = colors.primaryContainer.copy(alpha = accentProgress.value),
                    topLeft = Offset(-h, -v),
                    size = Size(size.width + h * 2, size.height + v * 2),
                    cornerRadius = CornerRadius(28.dp.toPx())
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncArtworkImage(
            artworkUri = song.albumArtUriString,
            targetSize = ArtworkSize.LARGE,
            shape = ShapeCache.Large,
            placeholderIcon = Res.drawable.ic_rounded_music_note,
            placeholderIconSize = if (isTiny) 22.dp else 28.dp,
            containerColor = headerPlaceholder,
            contentColor = colors.onPrimaryContainer,
            contentDescription = stringResource(Res.string.player_artwork_cd, song.title),
            modifier = Modifier
                .size(artSize)
                .then(
                    if (hasArtwork) {
                        Modifier.shadow(
                            elevation = if (isTiny) 10.dp else 16.dp,
                            shape = ShapeCache.Large,
                            clip = false,
                            ambientColor = headerShadow.copy(alpha = 0.35f),
                            spotColor = headerShadow.copy(alpha = 0.45f)
                        )
                    } else {
                        Modifier
                    }
                )
        )
        Spacer(Modifier.width(if (isTiny) 12.dp else 16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = if (isTiny) 16.sp else 19.sp,
                    lineHeight = if (isTiny) 19.sp else 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp
                ),
                color = headerContent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            InteractiveArtistNames(
                song = song,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = if (isTiny) 12.sp else 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = headerContent.copy(alpha = 0.76f),
                onArtistClick = onArtistClick
            )
            if (!isTiny && song.album.isNotBlank()) {
                Text(
                    text = song.album,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = headerContent.copy(alpha = 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NowPlayingPanel(
    actions: ImmersivePlayerActions,
    song: Song,
    playerInfoState: State<PlayerInfo>,
    currentPositionFlow: StateFlow<Long>?,
    artSide: Dp,
    controlsVisible: Boolean,
    showPlayerFileInfo: Boolean = false,
    accentProgress: State<Float>,
    onChromeHoverChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val accentAmount by accentProgress
    val contentColor = lerp(colors.onSurface, colors.onPrimaryContainer, accentAmount)
    // Opaque blend (not an alpha-tinted fill) so the placeholder stays a single clean card even
    // while a cover is loading, or when a track has no cover at all.
    val accentPlaceholder = lerp(colors.primaryContainer, colors.onPrimaryContainer, 0.12f)
    val placeholderContainer = lerp(colors.primaryContainer, accentPlaceholder, accentAmount)
    val shadowColor = lerp(colors.primary, colors.onPrimaryContainer, accentAmount)
    val hasArtwork = !song.albumArtUriString.isNullOrBlank()
    // With the transport hidden, the artwork + metadata stay centred in the stage. When the
    // transport fades in, the extra spacer below the metadata lifts that group up by half the
    // reserve, so the controls feel revealed rather than permanently pushing the art upwards.
    // Material 3 Expressive default spatial spring.
    val controlsReserve by animateDpAsState(
        targetValue = if (controlsVisible) WideTransportReserve else 0.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "stageControlsReserve"
    )
    // The underdamped spring overshoots past zero when the controls hide; padding rejects
    // negative values, so clamp the animated reserve instead of letting the frame crash.
    val safeControlsReserve = controlsReserve.coerceAtLeast(0.dp)
    Box(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = safeControlsReserve),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AsyncArtworkImage(
                artworkUri = song.albumArtUriString,
                targetSize = ArtworkSize.LARGE,
                shape = ShapeCache.ExtraLarge,
                placeholderIcon = Res.drawable.ic_rounded_music_note,
                placeholderIconSize = 56.dp,
                containerColor = placeholderContainer,
                contentColor = colors.onPrimaryContainer,
                contentDescription = stringResource(Res.string.player_artwork_cd, song.title),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .sizeIn(maxWidth = artSide, maxHeight = artSide)
                    .aspectRatio(1f)
                    .then(
                        if (hasArtwork) {
                            Modifier.shadow(
                                elevation = 36.dp,
                                shape = ShapeCache.ExtraLarge,
                                clip = false,
                                ambientColor = shadowColor.copy(alpha = 0.35f),
                                spotColor = shadowColor.copy(alpha = 0.45f)
                            )
                        } else {
                            Modifier
                        }
                    )
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = song.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 28.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                ),
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))

            InteractiveArtistNames(
                song = song,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                ),
                color = contentColor.copy(alpha = 0.78f),
                onArtistClick = actions.onArtistClick,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )

            if (song.album.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = song.album,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = contentColor.copy(alpha = 0.56f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (actions.onAlbumClick != null) {
                                Modifier
                                    .clickable(onClick = actions.onAlbumClick)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            } else {
                                Modifier
                            }
                        )
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(WideTransportReserve),
            contentAlignment = Alignment.BottomCenter
        ) {
            FadeVisibility(visible = controlsVisible) {
                ImmersiveControls(
                    actions = actions,
                    song = song,
                    playerInfoState = playerInfoState,
                    currentPositionFlow = currentPositionFlow,
                    compact = false,
                    showSecondary = true,
                    showPlayerFileInfo = showPlayerFileInfo,
                    accentProgress = accentProgress,
                    onChromeHoverChanged = onChromeHoverChanged
                )
            }
        }
    }
}

/** The backdrop mode names are UI copy, so the enum itself stays free of user-facing strings. */
@Composable
private fun backdropModeLabel(mode: FullscreenBackdropMode): String = stringResource(
    when (mode) {
        FullscreenBackdropMode.SPLIT -> Res.string.stage_backdrop_split
        FullscreenBackdropMode.AMBIENT -> Res.string.stage_backdrop_ambient
        FullscreenBackdropMode.PLAIN -> Res.string.stage_backdrop_plain
    }
)

@Composable
private fun ImmersiveTopBar(
    visible: Boolean,
    compact: Boolean,
    isFullscreen: Boolean,
    captionOwner: Any,
    song: Song,
    backdropMode: FullscreenBackdropMode,
    equalizerEnabled: Boolean,
    playbackSpeed: Float,
    isSleepTimerActive: Boolean,
    isQueueExpanded: Boolean,
    queueCount: Int,
    actions: ImmersivePlayerActions,
    onCycleBackdrop: () -> Unit,
    onExit: () -> Unit,
    onChromeHoverChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    LaunchedEffect(hovered) { onChromeHoverChanged(hovered) }
    DisposableEffect(Unit) { onDispose { onChromeHoverChanged(false) } }
    val pillInteraction = remember { MutableInteractionSource() }
    val pillScale = rememberPressScale(pillInteraction, pressedScale = 0.96f)
    val backdropInteraction = remember { MutableInteractionSource() }
    val backdropScale = rememberPressScale(backdropInteraction, pressedScale = 0.92f)
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val isCloudSong = song.navidromeId != null ||
        song.jellyfinId != null ||
        song.path.startsWith("telegram://")
    val pillBackground = colors.surfaceContainerHighest.copy(alpha = if (isFullscreen) 0.72f else 0.90f)
    val pillContent = colors.onSurface
    val pillHint = colors.onSurface.copy(alpha = 0.55f)
    val outerCorner = 26.dp
    val innerCorner = 4.dp
    val buttonGap = 4.dp

    val barModifier = if (!isFullscreen) {
        modifier
            .fillMaxWidth()
            .windowDragArea(nativeCaption = true, owner = captionOwner)
            .hoverable(hoverSource)
            .padding(
                horizontal = if (compact) 18.dp else 24.dp,
                vertical = if (compact) 10.dp else 16.dp
            )
    } else {
        modifier
            .fillMaxWidth()
            .hoverable(hoverSource)
            .padding(
                horizontal = if (compact) 18.dp else 26.dp,
                vertical = if (compact) 10.dp else 20.dp
            )
    }

    Row(
        modifier = barModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = visible && windowFocused,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260))
        ) {
            if (isFullscreen) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .height(HeaderControlHeight)
                        .clip(RoundedCornerShape(50))
                        .background(pillBackground)
                        .clickable(
                            interactionSource = pillInteraction,
                            indication = LocalIndication.current,
                            onClick = onExit
                        )
                        .padding(start = 12.dp, end = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_keyboard_arrow_down),
                            contentDescription = null,
                            tint = pillContent,
                            modifier = Modifier.size(HeaderControlIconSize)
                        )
                        Text(
                            text = stringResource(Res.string.stage_exit_fullscreen),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = pillContent
                        )
                        Text(
                            text = stringResource(Res.string.stage_exit_shortcut_hint),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = pillHint
                        )
                    }
                }
            } else {
                val collapseHovered by pillInteraction.collectIsHoveredAsState()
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
                            .hoverable(pillInteraction)
                            .clickable(
                                interactionSource = pillInteraction,
                                indication = LocalIndication.current,
                                onClick = onExit
                            )
                            .padding(end = if (compact) 0.dp else 12.dp),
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
                        if (!compact) {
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
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = if (!isFullscreen) Modifier.windowInteractiveArea(captionOwner) else Modifier
            ) {
                val backdropLabel = backdropModeLabel(backdropMode)
                AppTooltip(
                    text = stringResource(Res.string.stage_backdrop_tooltip, backdropLabel),
                    alignment = Alignment.BottomCenter,
                    offset = DpOffset(0.dp, 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = backdropScale
                                scaleY = backdropScale
                            }
                            .height(HeaderControlHeight)
                            .clip(RoundedCornerShape(50))
                            .background(colors.surfaceContainerHighest.copy(alpha = if (isFullscreen) 0.62f else 0.90f))
                            .clickable(
                                interactionSource = backdropInteraction,
                                indication = LocalIndication.current,
                                onClick = onCycleBackdrop
                            )
                            .padding(horizontal = if (compact) 8.dp else 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_image),
                                contentDescription = stringResource(Res.string.stage_backdrop_cd, backdropLabel),
                                tint = colors.onSurface.copy(alpha = 0.78f),
                                modifier = Modifier.size(HeaderControlIconSize)
                            )
                            if (!compact) {
                                Text(
                                    text = backdropLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.onSurface.copy(alpha = 0.86f)
                                )
                            }
                        }
                    }
                }

                if (!isFullscreen) {
                    Spacer(Modifier.width(8.dp))

                    AppTooltip(
                        text = stringResource(Res.string.player_fullscreen_tooltip),
                        alignment = Alignment.BottomCenter,
                        offset = DpOffset(0.dp, 6.dp)
                    ) {
                        HeaderControlButton(
                            onClick = actions.onEnterFullscreen,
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

                    PlayerTuneButton(
                        equalizerEnabled = equalizerEnabled,
                        playbackSpeed = playbackSpeed,
                        isSleepTimerActive = isSleepTimerActive,
                        onOpenEqualizer = actions.onOpenEqualizer,
                        onOpenAudioDevice = actions.onOpenAudioDevice,
                        onOpenPlaybackSpeed = actions.onOpenPlaybackSpeed,
                        onOpenSleepTimer = actions.onOpenSleepTimer,
                        shape = RoundedCornerShape(innerCorner)
                    )

                    Spacer(modifier = Modifier.width(buttonGap))

                    QueueToggleButton(
                        visible = true,
                        isQueueOpen = isQueueExpanded,
                        queueCount = queueCount,
                        onClick = actions.onToggleQueue,
                        showLabel = !compact,
                        shape = RoundedCornerShape(
                            topStart = innerCorner,
                            bottomStart = innerCorner,
                            topEnd = outerCorner,
                            bottomEnd = outerCorner
                        ),
                        containerColor = colors.surfaceContainerHighest,
                        contentColor = colors.onSurface
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    WindowControls(owner = captionOwner)
                }
            }
        }
    }
}

/**
 * Fade + scale wrapper for the transport. The cluster rises out of the bottom edge while the
 * artwork lifts; the scale/spring pair is Material 3 Expressive motion. Keeps the top-level
 * [AnimatedVisibility] out of Column/Row scopes.
 */
@Composable
private fun FadeVisibility(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + scaleIn(
            initialScale = 0.94f,
            transformOrigin = TransformOrigin(0.5f, 1f),
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f)
        ),
        exit = fadeOut(tween(160)) + scaleOut(
            targetScale = 0.96f,
            transformOrigin = TransformOrigin(0.5f, 1f),
            animationSpec = tween(160)
        )
    ) {
        content()
    }
}

@Composable
private fun ImmersiveControls(
    actions: ImmersivePlayerActions,
    song: Song,
    playerInfoState: State<PlayerInfo>,
    currentPositionFlow: StateFlow<Long>?,
    compact: Boolean,
    showSecondary: Boolean,
    showPlayerFileInfo: Boolean = false,
    accentProgress: State<Float>? = null,
    onChromeHoverChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val totalDurationMs by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.totalDurationMs } }
    val isPlaying by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.isPlaying } }
    val isBuffering by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.isBuffering } }
    val isShuffleEnabled by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.isShuffleEnabled } }
    val repeatMode by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.repeatMode } }
    val isFavorite by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.isFavorite } }
    val isMuted by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.isMuted } }
    val volume by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.volume } }
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    LaunchedEffect(hovered) { onChromeHoverChanged(hovered) }
    DisposableEffect(Unit) { onDispose { onChromeHoverChanged(false) } }

    val small = if (compact) 38.dp else 44.dp
    val side = if (compact) 46.dp else 54.dp
    val play = if (compact) 58.dp else 72.dp
    val spacing = if (compact) 6.dp else 12.dp
    val playInteraction = remember { MutableInteractionSource() }
    val playScale = rememberPressScale(playInteraction, pressedScale = 0.90f)
    val muteInteraction = remember { MutableInteractionSource() }
    val muteScale = rememberPressScale(muteInteraction, pressedScale = 0.88f)
    val accentAmount = accentProgress?.value ?: 0f
    val controlContent = lerp(colors.onSurface, colors.onPrimaryContainer, accentAmount)
    val playContainer = lerp(colors.primary, colors.onPrimaryContainer, accentAmount)
    val playContent = lerp(colors.onPrimary, colors.primaryContainer, accentAmount)
    val sliderActive = lerp(colors.primary, colors.onPrimaryContainer, accentAmount)
    val sliderInactive = lerp(
        colors.onSurface.copy(alpha = 0.18f),
        colors.onPrimaryContainer.copy(alpha = 0.24f),
        accentAmount
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .hoverable(hoverSource),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ImmersiveProgress(
            song = song,
            positionFlow = currentPositionFlow,
            totalDurationMs = totalDurationMs,
            isPlaying = isPlaying,
            compact = compact,
            showPlayerFileInfo = showPlayerFileInfo,
            accentProgress = accentProgress,
            onSeek = actions.onSeekFraction
        )

        Spacer(Modifier.height(if (compact) 4.dp else 8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransportIconButton(
                icon = Res.drawable.ic_rounded_shuffle,
                description = stringResource(
                    if (isShuffleEnabled) Res.string.player_shuffle_on else Res.string.player_shuffle_off
                ),
                active = isShuffleEnabled,
                size = small,
                accentProgress = accentProgress,
                onClick = actions.onToggleShuffle
            )
            Spacer(Modifier.width(spacing))
            TransportIconButton(
                icon = Res.drawable.ic_rounded_skip_previous,
                description = stringResource(Res.string.stage_previous_tooltip),
                size = side,
                accentProgress = accentProgress,
                onClick = actions.onPrevious
            )
            Spacer(Modifier.width(spacing))
            AppTooltip(
                stringResource(
                    if (isPlaying) Res.string.stage_pause_tooltip else Res.string.stage_play_tooltip
                )
            ) {
                Box(
                    modifier = Modifier
                        .size(play)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .clip(CircleShape)
                        .background(playContainer)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = LocalIndication.current,
                            onClick = actions.onTogglePlayPause
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val playState = when {
                        isBuffering -> 0
                        isPlaying -> 1
                        else -> 2
                    }
                    AnimatedContent(
                        targetState = playState,
                        contentAlignment = Alignment.Center,
                        transitionSpec = {
                            (fadeIn(tween(140)) + scaleIn(
                                initialScale = 0.6f,
                                animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f)
                            )).togetherWith(
                                fadeOut(tween(100)) + scaleOut(targetScale = 0.6f, animationSpec = tween(100))
                            )
                        },
                        label = "playPauseIcon"
                    ) { state ->
                        when (state) {
                            0 -> CircularProgressIndicator(
                                modifier = Modifier.size(play * 0.42f),
                                color = playContent,
                                strokeWidth = 3.dp
                            )
                            1 -> Icon(
                                painter = painterResource(Res.drawable.ic_rounded_pause),
                                contentDescription = stringResource(Res.string.player_pause),
                                tint = playContent,
                                modifier = Modifier.size(30.dp)
                            )
                            else -> Icon(
                                painter = painterResource(Res.drawable.ic_rounded_play_arrow),
                                contentDescription = stringResource(Res.string.stage_play),
                                tint = playContent,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(spacing))
            TransportIconButton(
                icon = Res.drawable.ic_rounded_skip_next,
                description = stringResource(Res.string.stage_next_tooltip),
                size = side,
                accentProgress = accentProgress,
                onClick = actions.onNext
            )
            Spacer(Modifier.width(spacing))
            TransportIconButton(
                icon = if (repeatMode == 2) Res.drawable.ic_rounded_repeat_one else Res.drawable.ic_rounded_repeat,
                description = stringResource(
                    when (repeatMode) {
                        1 -> Res.string.player_repeat_all
                        2 -> Res.string.player_repeat_one
                        else -> Res.string.player_repeat_off
                    }
                ),
                active = repeatMode != 0,
                size = small,
                accentProgress = accentProgress,
                onClick = actions.onCycleRepeat
            )
        }

        if (showSecondary) {
            Spacer(Modifier.height(if (compact) 4.dp else 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportIconButton(
                    icon = if (isFavorite) Res.drawable.ic_rounded_favorite else Res.drawable.ic_rounded_favorite_border,
                    description = stringResource(
                        if (isFavorite) Res.string.stage_favorite_remove_tooltip else Res.string.stage_favorite_add_tooltip
                    ),
                    active = isFavorite,
                    size = if (compact) 38.dp else 42.dp,
                    accentProgress = accentProgress,
                    onClick = actions.onToggleFavorite
                )
                Spacer(Modifier.width(if (compact) 10.dp else 16.dp))
                IconButton(
                    onClick = actions.onToggleMute,
                    interactionSource = muteInteraction,
                    modifier = Modifier
                        .size(if (compact) 36.dp else 40.dp)
                        .graphicsLayer {
                            scaleX = muteScale
                            scaleY = muteScale
                        }
                ) {
                    val volumeIcon = when {
                        isMuted || volume <= 0f -> Res.drawable.ic_automirrored_rounded_volume_off
                        volume < 0.5f -> Res.drawable.ic_automirrored_rounded_volume_down
                        else -> Res.drawable.ic_automirrored_rounded_volume_up
                    }
                    Icon(
                        painter = painterResource(volumeIcon),
                        contentDescription = stringResource(
                            if (isMuted) Res.string.player_unmute else Res.string.player_mute
                        ),
                        tint = controlContent.copy(alpha = 0.82f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Slider(
                    value = if (isMuted) 0f else volume,
                    onValueChange = { value ->
                        if (isMuted && value > 0.001f) actions.onToggleMute()
                        actions.onSetVolume(value)
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.width(if (compact) 110.dp else 140.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = sliderActive,
                        activeTrackColor = sliderActive,
                        inactiveTrackColor = sliderInactive
                    )
                )
            }
        }
    }
}

@Composable
private fun ImmersiveProgress(
    song: Song,
    positionFlow: StateFlow<Long>?,
    totalDurationMs: Long,
    isPlaying: Boolean,
    compact: Boolean,
    showPlayerFileInfo: Boolean = false,
    accentProgress: State<Float>? = null,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val positionState = positionFlow?.collectAsState()
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val duration = totalDurationMs.coerceAtLeast(0L)
    val position = positionState?.value ?: 0L
    val progress = if (duration > 0L) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    val currentTimeProvider = {
        val fraction = scrubFraction
        if (fraction != null && duration > 0L) (fraction * duration).toLong() else position
    }
    val timeStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = if (compact) 11.sp else 12.sp,
        fontWeight = FontWeight.SemiBold
    )
    val accentAmount = accentProgress?.value ?: 0f
    val activeColor = lerp(colors.primary, colors.onPrimaryContainer, accentAmount)
    val inactiveColor = lerp(
        colors.onSurface.copy(alpha = 0.20f),
        colors.onPrimaryContainer.copy(alpha = 0.24f),
        accentAmount
    )
    val timeColor = lerp(
        colors.onSurface.copy(alpha = 0.70f),
        colors.onPrimaryContainer.copy(alpha = 0.76f),
        accentAmount
    )

    Column(modifier = modifier.fillMaxWidth()) {
        WavySliderExpressive(
            value = scrubFraction ?: progress,
            onValueChange = { scrubFraction = it },
            onValueChangeFinished = { fraction ->
                scrubFraction = null
                onSeek(fraction)
            },
            isPlaying = isPlaying,
            activeTrackColor = activeColor,
            inactiveTrackColor = inactiveColor,
            thumbColor = activeColor,
            waveAmplitude = 2.5.dp,
            wavelength = 26.dp,
            strokeWidth = 4.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlaybackCurrentTimeText(
                    positionProvider = currentTimeProvider,
                    style = timeStyle,
                    color = timeColor
                )
                Text(
                    text = formatTime(duration),
                    style = timeStyle,
                    color = timeColor
                )
            }
            val metaLabel = formatAudioMetaLabel(song)
            if (showPlayerFileInfo && !compact && metaLabel.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = timeColor.copy(alpha = 0.16f),
                    contentColor = timeColor
                ) {
                    Text(
                        text = metaLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Material 3 Expressive fast-spatial press feedback: buttons dip on press and spring back.
 * Matches the mini player's transport buttons so every player surface feels the same.
 */
@Composable
private fun rememberPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "stageButtonPress"
    )
    return scale
}

@Composable
private fun TransportIconButton(
    icon: DrawableResource,
    description: String,
    onClick: () -> Unit,
    size: Dp,
    active: Boolean = false,
    accentProgress: State<Float>? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val accentAmount = accentProgress?.value ?: 0f
    val container = if (active) {
        lerp(colors.primary, colors.onPrimaryContainer, accentAmount)
    } else {
        lerp(
            colors.surfaceContainerHighest.copy(alpha = 0.62f),
            colors.onPrimaryContainer.copy(alpha = 0.12f),
            accentAmount
        )
    }
    val content = if (active) {
        lerp(colors.onPrimary, colors.primaryContainer, accentAmount)
    } else {
        lerp(
            colors.onSurface.copy(alpha = 0.84f),
            colors.onPrimaryContainer.copy(alpha = 0.88f),
            accentAmount
        )
    }
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.88f)
    AppTooltip(description) {
        Box(
            modifier = modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(container)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = description,
                tint = content,
                modifier = Modifier.size(size * 0.46f)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Lyrics stage
// ---------------------------------------------------------------------------------------------

@Composable
private fun StageLyricsPane(
    playerInfoState: State<PlayerInfo>,
    currentPositionFlow: StateFlow<Long>?,
    playbackSpeed: Float,
    showRomanization: Boolean,
    textSize: String,
    alignment: String,
    controlsVisible: Boolean,
    showLyricsMenu: Boolean,
    onShowLyricsMenuChange: (Boolean) -> Unit,
    showSyncControls: Boolean,
    lyricsStatusMessage: String?,
    onAlignmentChange: (String) -> Unit,
    onTextSizeChange: (String) -> Unit,
    onToggleRomanization: () -> Unit,
    onSyncOffsetChange: (Int) -> Unit,
    onCloseSyncControls: () -> Unit,
    onSaveLyrics: () -> Unit,
    onResetLyrics: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onSearchLyrics: () -> Unit,
    onChromeHoverChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val lyrics by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.lyrics } }
    val isLoadingLyrics by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.isLoadingLyrics } }
    val isPlaying by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.isPlaying } }
    val lyricsSyncOffsetMs by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.lyricsSyncOffsetMs } }
    LyricsPane(
        lyrics = lyrics,
        isLoading = isLoadingLyrics,
        currentPositionFlow = currentPositionFlow,
        playbackSpeed = playbackSpeed,
        isPlaying = isPlaying,
        syncOffsetMs = lyricsSyncOffsetMs,
        showRomanization = showRomanization,
        textSize = textSize,
        alignment = alignment,
        controlsVisible = controlsVisible,
        showLyricsMenu = showLyricsMenu,
        onShowLyricsMenuChange = onShowLyricsMenuChange,
        showSyncControls = showSyncControls,
        lyricsStatusMessage = lyricsStatusMessage,
        onAlignmentChange = onAlignmentChange,
        onTextSizeChange = onTextSizeChange,
        onToggleRomanization = onToggleRomanization,
        onSyncOffsetChange = onSyncOffsetChange,
        onCloseSyncControls = onCloseSyncControls,
        onSaveLyrics = onSaveLyrics,
        onResetLyrics = onResetLyrics,
        onSeekToMs = onSeekToMs,
        onSearchLyrics = onSearchLyrics,
        onChromeHoverChanged = onChromeHoverChanged,
        modifier = modifier
    )
}

@Composable
private fun LyricsPane(
    lyrics: Lyrics?,
    isLoading: Boolean,
    currentPositionFlow: StateFlow<Long>?,
    playbackSpeed: Float,
    isPlaying: Boolean,
    syncOffsetMs: Int,
    showRomanization: Boolean,
    textSize: String,
    alignment: String,
    controlsVisible: Boolean,
    showLyricsMenu: Boolean,
    onShowLyricsMenuChange: (Boolean) -> Unit,
    showSyncControls: Boolean,
    lyricsStatusMessage: String?,
    onAlignmentChange: (String) -> Unit,
    onTextSizeChange: (String) -> Unit,
    onToggleRomanization: () -> Unit,
    onSyncOffsetChange: (Int) -> Unit,
    onCloseSyncControls: () -> Unit,
    onSaveLyrics: () -> Unit,
    onResetLyrics: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onSearchLyrics: () -> Unit,
    onChromeHoverChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val hasSyncedLyrics = !lyrics?.synced.isNullOrEmpty()
    val hasLyrics = lyrics != null && (hasSyncedLyrics || !lyrics.plain.isNullOrEmpty())
    val hasRomanizedLyrics = remember(lyrics) {
        val synced = lyrics?.synced?.any { line ->
            !line.romanization.isNullOrBlank() || MultiLangRomanizer.isScriptThatNeedsRomanization(line.line)
        } == true
        val plain = lyrics?.plain?.any { line ->
            MultiLangRomanizer.isScriptThatNeedsRomanization(line.substringBefore("\n"))
        } == true
        synced || plain
    }
    val overlayHover = remember { MutableInteractionSource() }
    val overlayHovered by overlayHover.collectIsHoveredAsState()
    LaunchedEffect(overlayHovered, showSyncControls) {
        onChromeHoverChanged(overlayHovered)
    }
    DisposableEffect(Unit) { onDispose { onChromeHoverChanged(false) } }

    Box(modifier = modifier.fillMaxSize()) {
        LyricsView(
            lyrics = lyrics,
            isLoading = isLoading,
            currentPositionFlow = currentPositionFlow,
            isPlaying = isPlaying,
            playbackSpeed = playbackSpeed,
            alignment = alignment,
            textSize = textSize,
            syncOffsetMs = syncOffsetMs,
            showRomanization = showRomanization,
            onSeekToMs = onSeekToMs,
            onSearchLyrics = onSearchLyrics,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = lyricsStatusMessage != null,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surfaceContainerHighest.copy(alpha = 0.88f),
                    contentColor = colors.onSurface,
                    tonalElevation = 4.dp
                ) {
                    Text(
                        text = lyricsStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.hoverable(overlayHover)
            ) {
                AnimatedVisibility(
                    visible = showSyncControls && hasSyncedLyrics,
                    enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.96f),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainerHighest.copy(alpha = 0.88f),
                        contentColor = colors.onSurface,
                        tonalElevation = 6.dp,
                        modifier = Modifier.widthIn(max = 460.dp)
                    ) {
                        LyricsSyncControls(
                            offsetMillis = syncOffsetMs,
                            onOffsetChange = onSyncOffsetChange,
                            onClose = onCloseSyncControls,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = controlsVisible || showLyricsMenu || showSyncControls,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(220))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppTooltip(stringResource(Res.string.lyrics_search_tooltip)) {
                            FilledIconButton(
                                onClick = onSearchLyrics,
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = colors.surfaceContainerHighest.copy(alpha = 0.88f),
                                    contentColor = colors.onSurface
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_search),
                                    contentDescription = stringResource(Res.string.lyrics_search_cd),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Box {
                            AppTooltip(stringResource(Res.string.lyrics_options_cd)) {
                                FilledIconButton(
                                    onClick = { onShowLyricsMenuChange(true) },
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = colors.surfaceContainerHighest.copy(alpha = 0.88f),
                                        contentColor = colors.onSurface
                                    ),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_rounded_more_vert),
                                        contentDescription = stringResource(Res.string.lyrics_options_cd),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            LyricsOptionsMenu(
                                expanded = showLyricsMenu,
                                onDismissRequest = { onShowLyricsMenuChange(false) },
                                currentAlignment = alignment,
                                onAlignmentChange = onAlignmentChange,
                                currentTextSize = textSize,
                                onTextSizeChange = onTextSizeChange,
                                hasLyrics = hasLyrics,
                                hasSyncedLyrics = hasSyncedLyrics,
                                hasRomanizedLyrics = hasRomanizedLyrics,
                                showRomanization = showRomanization,
                                onToggleRomanization = onToggleRomanization,
                                showSyncControls = showSyncControls,
                                onToggleSyncControls = onCloseSyncControls,
                                onSaveLyrics = onSaveLyrics,
                                onResetLyrics = onResetLyrics
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Backdrop
// ---------------------------------------------------------------------------------------------

/**
 * Equality compares the URI and bitmap identity so assigning the same cached image again
 * doesn't restart the crossfade; comparing [ImageBitmap] contents would be expensive.
 */
private class BackdropFrame(
    val uri: String?,
    val bitmap: ImageBitmap?
) {
    override fun equals(other: Any?): Boolean =
        this === other || other is BackdropFrame && uri == other.uri && bitmap === other.bitmap

    override fun hashCode(): Int = 31 * (uri?.hashCode() ?: 0) + System.identityHashCode(bitmap)
}

@Composable
private fun BackdropPrefetcher(
    backdropMode: FullscreenBackdropMode,
    currentArtworkUri: String?,
    nextArtworkUri: String?,
    playerInfoState: State<PlayerInfo>
) {
    val isWindowActive = LocalWindowActive.current
    val isPlaying by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.isPlaying } }
    val repeatMode by remember(playerInfoState) { playerInfoState.selectPlayerInfo { it.repeatMode } }

    // Warm the current cover while in Split/Plain so switching back to Ambient can crossfade
    // straight into the image.
    LaunchedEffect(backdropMode, currentArtworkUri, isWindowActive) {
        if (!isWindowActive || backdropMode == FullscreenBackdropMode.AMBIENT) return@LaunchedEffect
        val uri = currentArtworkUri?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        delay(700L)
        loadBlurredBackdrop(uri)
    }
    LaunchedEffect(nextArtworkUri, currentArtworkUri, isPlaying, repeatMode, isWindowActive) {
        if (!isPlaying || !isWindowActive || repeatMode == REPEAT_MODE_ONE) return@LaunchedEffect
        val next = nextArtworkUri?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (next == currentArtworkUri) return@LaunchedEffect
        delay(900L)
        loadBlurredBackdrop(next)
    }
}

/**
 * Small LRU of pre-blurred backdrop bitmaps (~320 px, a few hundred KB each) keyed by artwork
 * URI. Keeping the previous and prefetched next cover here means track changes never fade
 * through an empty surface and switching backdrop modes doesn't re-blur.
 */
private object BackdropBlurCache {
    private const val MAX_ENTRIES = 6
    private val entries = object : LinkedHashMap<String, ImageBitmap?>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap?>?): Boolean =
            size > MAX_ENTRIES
    }
    private val blurScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val inFlight = mutableMapOf<String, CompletableDeferred<ImageBitmap?>>()

    @Synchronized
    fun get(uri: String): ImageBitmap? = entries[uri]

    @Synchronized
    fun put(uri: String, bitmap: ImageBitmap?) {
        entries[uri] = bitmap
    }

    @Synchronized
    fun load(uri: String): CompletableDeferred<ImageBitmap?> {
        entries[uri]?.let { return CompletableDeferred(it) }
        inFlight[uri]?.let { return it }
        val deferred = CompletableDeferred<ImageBitmap?>()
        inFlight[uri] = deferred
        // Run the blur in a cache-owned scope so cancelling a prefetch effect doesn't drop work
        // that another caller is waiting on.
        blurScope.launch {
            val result = runCatching { decodeAndBlurBackdrop(uri) }.getOrNull()
            // Don't cache failures: a transient remote-artwork error should be retried if the
            // track comes around again.
            if (result != null) put(uri, result)
            synchronized(this@BackdropBlurCache) {
                if (inFlight[uri] === deferred) inFlight.remove(uri)
            }
            deferred.complete(result)
        }
        return deferred
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }
}

private suspend fun loadBlurredBackdrop(uri: String): ImageBitmap? {
    BackdropBlurCache.get(uri)?.let { return it }
    return BackdropBlurCache.load(uri).await()
}

private suspend fun decodeAndBlurBackdrop(uri: String): ImageBitmap? {
    val source = runCatching {
        ArtworkLoader.loadArtwork(ArtworkCacheKey(uri, ArtworkSize.LARGE, 512), 512)
    }.getOrNull() ?: return null
    return withContext(Dispatchers.Default) { blurBackdropBitmap(source) }
}

@Composable
private fun ImmersiveBackdrop(
    artworkUri: String?,
    isDark: Boolean,
    fromPalette: StagePalette,
    toPalette: StagePalette,
    paletteProgress: State<Float>,
    modifier: Modifier = Modifier
) {
    // When switching back from Split/Plain the cover has usually been warmed into the cache;
    // start with it already present so the mode crossfade blends Straight into the image instead
    // of fading through an empty layer first.
    var frame by remember {
        mutableStateOf(
            artworkUri?.takeIf { it.isNotBlank() }?.let { uri ->
                BackdropBlurCache.get(uri)?.let { BackdropFrame(uri, it) }
            }
        )
    }

    // Keep the old frame on screen until the new blurred bitmap is ready, then let Crossfade
    // blend bitmap -> bitmap. The old implementation keyed Crossfade on the URI while the
    // incoming backdrop started empty, so a track change faded through the plain surface and
    // the new artwork popped in afterwards.
    LaunchedEffect(artworkUri) {
        val uri = artworkUri?.takeIf { it.isNotBlank() }
        if (uri == null) {
            frame = null
            return@LaunchedEffect
        }
        if (frame?.uri == uri && frame?.bitmap != null) return@LaunchedEffect
        frame = BackdropFrame(uri, BackdropBlurCache.get(uri) ?: loadBlurredBackdrop(uri))
    }

    Box(
        modifier = modifier.drawWithContent {
            val fraction = paletteProgress.value
            val primary = lerp(fromPalette.primary, toPalette.primary, fraction)
            val tertiary = lerp(fromPalette.tertiary, toPalette.tertiary, fraction)
            val surface = lerp(fromPalette.surface, toPalette.surface, fraction)
            val width = size.width
            val height = size.height

            drawRect(surface)
            drawContent()
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isDark) 0.20f else 0.14f),
                        Color.Transparent,
                        tertiary.copy(alpha = if (isDark) 0.16f else 0.10f)
                    )
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    0f to surface.copy(alpha = if (isDark) 0.50f else 0.46f),
                    0.55f to surface.copy(alpha = if (isDark) 0.68f else 0.64f),
                    1f to surface.copy(alpha = if (isDark) 0.88f else 0.86f)
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isDark) 0.30f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(x = width * 0.80f, y = height * 0.16f),
                    radius = size.minDimension * 0.85f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiary.copy(alpha = if (isDark) 0.24f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(x = width * 0.12f, y = height * 0.86f),
                    radius = size.minDimension * 0.9f
                )
            )
        }
    ) {
        Crossfade(
            targetState = frame,
            animationSpec = tween(durationMillis = STAGE_PALETTE_TRANSITION_MS, easing = FastOutSlowInEasing),
            label = "stageBackdrop"
        ) { current ->
            val bitmap = current?.bitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Static, slightly oversized crop: no per-frame full-window redraw.
                            scaleX = 1.16f
                            scaleY = 1.16f
                            alpha = if (isDark) 0.86f else 0.72f
                        }
                )
            }
        }
    }
}

/**
 * Blurs the album artwork once (off the UI thread) so the stage can paint it as a backdrop
 * without paying for a live blur on every frame. Uses Skia directly because the Compose
 * `Modifier.blur` is a render-effect that would re-run each draw for a full-window image.
 */
private fun blurBackdropBitmap(
    source: ImageBitmap,
    targetSize: Int = 320,
    sigma: Float = 32f
): ImageBitmap? {
    var skiaImage: SkiaImage? = null
    var output: SkiaBitmap? = null
    var canvas: SkiaCanvas? = null
    var blurPaint: Paint? = null
    var completed = false
    return try {
        val skiaBitmap = source.asSkiaBitmap()
        val srcWidth = skiaBitmap.width
        val srcHeight = skiaBitmap.height
        if (srcWidth <= 0 || srcHeight <= 0) return null
        val scale = targetSize.toFloat() / min(srcWidth, srcHeight).coerceAtLeast(1)
        val dstWidth = (srcWidth * scale).roundToInt().coerceAtLeast(1)
        val dstHeight = (srcHeight * scale).roundToInt().coerceAtLeast(1)

        val image = SkiaImage.makeFromBitmap(skiaBitmap).also { skiaImage = it }
        val bitmap = SkiaBitmap()
        if (!bitmap.allocN32Pixels(dstWidth, dstHeight, false)) {
            bitmap.close()
            return null
        }
        output = bitmap
        val targetCanvas = SkiaCanvas(bitmap).also { canvas = it }
        val paint = Paint().apply {
            imageFilter = ImageFilter.makeBlur(sigma, sigma, FilterTileMode.CLAMP)
        }.also { blurPaint = it }
        targetCanvas.saveLayer(null, paint)
        targetCanvas.drawImageRect(
            image,
            SkiaRect.makeWH(srcWidth.toFloat(), srcHeight.toFloat()),
            SkiaRect.makeWH(dstWidth.toFloat(), dstHeight.toFloat()),
            SamplingMode.LINEAR,
            null,
            true
        )
        targetCanvas.restore()
        bitmap.setImmutable()
        // asComposeImageBitmap wraps the bitmap we own, so it stays alive with the cached result.
        val result = bitmap.asComposeImageBitmap()
        completed = true
        result
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { canvas?.close() }
        runCatching { blurPaint?.close() }
        runCatching { skiaImage?.close() }
        if (!completed) runCatching { output?.close() }
    }
}

/** A transparent cursor for when the chrome is hidden; null keeps the default cursor. */
private fun createHiddenPointerIcon(): PointerIcon? = runCatching {
    val blank = BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)
    val cursor = Toolkit.getDefaultToolkit().createCustomCursor(blank, Point(0, 0), "pixelplayer-hidden-cursor")
    PointerIcon(cursor)
}.getOrNull()
