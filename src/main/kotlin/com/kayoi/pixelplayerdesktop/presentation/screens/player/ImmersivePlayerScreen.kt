// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.kayoi.pixelplayerdesktop.data.model.Lyrics
import com.kayoi.pixelplayerdesktop.data.model.PlayerInfo
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.SyncedLine
import com.kayoi.pixelplayerdesktop.data.model.SyncedWord
import com.kayoi.pixelplayerdesktop.data.preferences.FullscreenBackdropMode
import com.kayoi.pixelplayerdesktop.generated.resources.*
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_volume_down
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_volume_off
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_volume_up
import com.kayoi.pixelplayerdesktop.generated.resources.ic_lyrics
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_favorite
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_favorite_border
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_image
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_keyboard_arrow_down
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
import com.kayoi.pixelplayerdesktop.presentation.components.PlaybackCurrentTimeText
import com.kayoi.pixelplayerdesktop.presentation.components.WavySliderExpressive
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.components.dialogs.LyricsSearchDialog
import com.kayoi.pixelplayerdesktop.presentation.components.formatTime
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopBackHandler
import com.kayoi.pixelplayerdesktop.presentation.navigation.LocalBackDispatcher
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.PixelPlayerTheme
import com.kayoi.pixelplayerdesktop.ui.theme.ShapeCache
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.DynamicColorProcessor
import com.kayoi.pixelplayerdesktop.utils.lyrics.MultiLangRomanizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect as SkiaRect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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
    val onSearchLyrics: () -> Unit = {}
)

@Composable
fun ImmersivePlayerScreen(
    viewModel: PlayerViewModel,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerInfo by viewModel.playerInfo.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isDarkTheme by viewModel.isDarkMode.collectAsState()
    val isDynamicColor by viewModel.isDynamicColorEnabled.collectAsState()
    val paletteStyle by viewModel.albumArtPaletteStyle.collectAsState()
    val colorAccuracy by viewModel.albumArtColorAccuracy.collectAsState()
    val showRomanization by viewModel.showLyricsRomanization.collectAsState()
    val lyricsTextSize by viewModel.lyricsTextSize.collectAsState()
    val lyricsAlignment by viewModel.lyricsAlignment.collectAsState()
    val wakeChromeTick by viewModel.immersiveInteractionTick.collectAsState()
    val lyricsSearchRequestTick by viewModel.immersiveLyricsSearchTick.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()
    val backdropMode by viewModel.fullscreenBackdropMode.collectAsState()
    val queue by viewModel.queue.collectAsState()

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

    // Warm the next track's blurred artwork so the crossfade can start immediately.
    val nextArtworkUri = remember(queue, song.id) {
        val index = queue.indexOfFirst { it.id == song.id }
        if (index >= 0) queue.getOrNull(index + 1)?.albumArtUriString else queue.firstOrNull()?.albumArtUriString
    }

    var showLyricsSearch by remember { mutableStateOf(false) }
    var focusRequestTick by remember { mutableIntStateOf(0) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    val lyricsSearchUiState by viewModel.lyricsSearchUiState.collectAsState()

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

    val actions = remember(viewModel, onExit) {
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
            onSearchLyrics = { showLyricsSearch = true }
        )
    }

    ImmersivePlayerContent(
        isDarkTheme = isDarkTheme,
        song = song,
        playerInfo = playerInfo,
        currentPositionFlow = viewModel.currentPositionMs,
        showRomanization = showRomanization,
        lyricsTextSize = lyricsTextSize,
        lyricsAlignment = lyricsAlignment,
        playbackSpeed = playbackSpeed,
        colorSchemeOverride = displayedSongScheme,
        backdropMode = backdropMode,
        onCycleBackdrop = { viewModel.cycleFullscreenBackdropMode() },
        nextArtworkUri = nextArtworkUri,
        actions = actions,
        wakeChromeTick = wakeChromeTick,
        chromePaused = showLyricsSearch,
        focusRequestTick = focusRequestTick,
        playbackError = playbackError,
        modifier = modifier
    )

    if (showLyricsSearch) {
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
}

/** Shared duration for the artwork blur and palette crossfades between tracks. */
private const val STAGE_PALETTE_TRANSITION_MS = 900

/** Crossfade when switching Ambient / Split / Plain; content colours animate on the same clock. */
private const val STAGE_MODE_TRANSITION_MS = 600

/** Frame "breathing" when the chrome hides: the top inset relaxes down to the bottom margin. */
private const val STAGE_FRAME_TRANSITION_MS = 260

/** Where the active lyric line sits in the (chrome-visible) lyrics viewport. */
private const val LYRIC_ANCHOR_FRACTION = 0.37f

@Composable
private fun animateStageColor(
    target: Color,
    spec: AnimationSpec<Color>,
    label: String
): Color = animateColorAsState(
    targetValue = target,
    animationSpec = spec,
    label = label
).value

/**
 * Crossfades the stage's Material colour roles when the album palette changes, so the backdrop
 * tint, lyric accents and surfaces move together instead of snapping. Only the roles the stage
 * paints are interpolated; the rest come from the target scheme.
 */
@Composable
private fun rememberAnimatedColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = STAGE_PALETTE_TRANSITION_MS, easing = FastOutSlowInEasing)
    val primary = animateStageColor(target.primary, spec, "stagePrimary")
    val onPrimary = animateStageColor(target.onPrimary, spec, "stageOnPrimary")
    val primaryContainer = animateStageColor(target.primaryContainer, spec, "stagePrimaryContainer")
    val onPrimaryContainer = animateStageColor(target.onPrimaryContainer, spec, "stageOnPrimaryContainer")
    val secondary = animateStageColor(target.secondary, spec, "stageSecondary")
    val onSecondary = animateStageColor(target.onSecondary, spec, "stageOnSecondary")
    val secondaryContainer = animateStageColor(target.secondaryContainer, spec, "stageSecondaryContainer")
    val onSecondaryContainer = animateStageColor(target.onSecondaryContainer, spec, "stageOnSecondaryContainer")
    val tertiary = animateStageColor(target.tertiary, spec, "stageTertiary")
    val onTertiary = animateStageColor(target.onTertiary, spec, "stageOnTertiary")
    val surface = animateStageColor(target.surface, spec, "stageSurface")
    val onSurface = animateStageColor(target.onSurface, spec, "stageOnSurface")
    val surfaceVariant = animateStageColor(target.surfaceVariant, spec, "stageSurfaceVariant")
    val onSurfaceVariant = animateStageColor(target.onSurfaceVariant, spec, "stageOnSurfaceVariant")
    val surfaceContainerLow = animateStageColor(target.surfaceContainerLow, spec, "stageSurfaceContainerLow")
    val surfaceContainer = animateStageColor(target.surfaceContainer, spec, "stageSurfaceContainer")
    val surfaceContainerHigh = animateStageColor(target.surfaceContainerHigh, spec, "stageSurfaceContainerHigh")
    val surfaceContainerHighest = animateStageColor(target.surfaceContainerHighest, spec, "stageSurfaceContainerHighest")
    val errorContainer = animateStageColor(target.errorContainer, spec, "stageErrorContainer")
    val onErrorContainer = animateStageColor(target.onErrorContainer, spec, "stageOnErrorContainer")
    val outline = animateStageColor(target.outline, spec, "stageOutline")
    val outlineVariant = animateStageColor(target.outlineVariant, spec, "stageOutlineVariant")
    val inverseSurface = animateStageColor(target.inverseSurface, spec, "stageInverseSurface")
    val inverseOnSurface = animateStageColor(target.inverseOnSurface, spec, "stageInverseOnSurface")
    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface
    )
}

/**
 * The stateless fullscreen stage. [ImmersivePlayerScreen] wires it to the view model; previews
 * and tests render it directly with sample data.
 */
@Composable
internal fun ImmersivePlayerContent(
    isDarkTheme: Boolean,
    song: Song,
    playerInfo: PlayerInfo,
    currentPositionFlow: StateFlow<Long>?,
    showRomanization: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    playbackSpeed: Float = 1f,
    colorSchemeOverride: ColorScheme?,
    actions: ImmersivePlayerActions,
    backdropMode: FullscreenBackdropMode = FullscreenBackdropMode.AMBIENT,
    onCycleBackdrop: () -> Unit = {},
    nextArtworkUri: String? = null,
    wakeChromeTick: Int = 0,
    chromePaused: Boolean = false,
    focusRequestTick: Int = 0,
    playbackError: String? = null,
    modifier: Modifier = Modifier
) {
    val targetColorScheme = colorSchemeOverride ?: MaterialTheme.colorScheme
    val activeColorScheme = rememberAnimatedColorScheme(targetColorScheme)
    PixelPlayerTheme(
        darkTheme = isDarkTheme,
        colorSchemeOverride = activeColorScheme
    ) {
        ImmersiveStage(
            song = song,
            playerInfo = playerInfo,
            currentPositionFlow = currentPositionFlow,
            isDarkTheme = isDarkTheme,
            showRomanization = showRomanization,
            lyricsTextSize = lyricsTextSize,
            lyricsAlignment = lyricsAlignment,
            playbackSpeed = playbackSpeed,
            actions = actions,
            backdropMode = backdropMode,
            onCycleBackdrop = onCycleBackdrop,
            nextArtworkUri = nextArtworkUri,
            wakeChromeTick = wakeChromeTick,
            chromePaused = chromePaused,
            focusRequestTick = focusRequestTick,
            playbackError = playbackError,
            modifier = modifier
        )
    }
}

@Composable
private fun ImmersiveStage(
    song: Song,
    playerInfo: PlayerInfo,
    currentPositionFlow: StateFlow<Long>?,
    isDarkTheme: Boolean,
    showRomanization: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    playbackSpeed: Float,
    actions: ImmersivePlayerActions,
    backdropMode: FullscreenBackdropMode,
    onCycleBackdrop: () -> Unit,
    nextArtworkUri: String?,
    wakeChromeTick: Int,
    chromePaused: Boolean,
    focusRequestTick: Int,
    playbackError: String?,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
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

    // Idle timer: paused while the pointer rests on the chrome (including while dragging the
    // seek bar) or while a dialog owns the screen.
    LaunchedEffect(interactionTick, chromeHovered, chromePaused) {
        if (chromePaused || chromeHovered) {
            controlsVisible = true
            return@LaunchedEffect
        }
        delay(CHROME_AUTO_HIDE_MS)
        controlsVisible = false
    }

    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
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
            .background(colors.surface)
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
        val isCompact = maxWidth < 960.dp || maxHeight < 600.dp
        val isTiny = maxHeight < 520.dp

        // Warm the current cover while in Split/Plain so switching back to Ambient can crossfade
        // straight into the image, and prefetch the next track in every mode.
        LaunchedEffect(backdropMode, song.albumArtUriString) {
            if (backdropMode == FullscreenBackdropMode.AMBIENT) return@LaunchedEffect
            val uri = song.albumArtUriString?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
            delay(700L)
            if (!BackdropBlurCache.contains(uri)) loadBlurredBackdrop(uri)
        }
        LaunchedEffect(nextArtworkUri) {
            val next = nextArtworkUri?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
            if (next == song.albumArtUriString) return@LaunchedEffect
            delay(900L)
            if (!BackdropBlurCache.contains(next)) loadBlurredBackdrop(next)
        }

        // All modes share the same floating-card layout, so only the background crossfades here;
        // the cards and their on-accent colours animate in place, which keeps the lyric column and
        // controls single-instance (no ghosted text) while the mode switches.
        Crossfade(
            targetState = backdropMode,
            animationSpec = tween(durationMillis = STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
            label = "stageBackdropMode"
        ) { mode ->
            when (mode) {
                FullscreenBackdropMode.AMBIENT -> ImmersiveBackdrop(
                    artworkUri = song.albumArtUriString,
                    isDark = isDarkTheme,
                    modifier = Modifier.fillMaxSize()
                )

                FullscreenBackdropMode.SPLIT,
                FullscreenBackdropMode.PLAIN -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface)
                )
            }
        }

        if (isCompact) {
            CompactStage(
                actions = actions,
                song = song,
                playerInfo = playerInfo,
                currentPositionFlow = currentPositionFlow,
                controlsVisible = controlsVisible,
                showRomanization = showRomanization,
                lyricsTextSize = lyricsTextSize,
                lyricsAlignment = lyricsAlignment,
                playbackSpeed = playbackSpeed,
                isTiny = isTiny,
                backdropMode = backdropMode,
                onChromeHoverChanged = { chromeHovered = it }
            )
        } else {
            WideStage(
                actions = actions,
                song = song,
                playerInfo = playerInfo,
                currentPositionFlow = currentPositionFlow,
                controlsVisible = controlsVisible,
                showRomanization = showRomanization,
                lyricsTextSize = lyricsTextSize,
                lyricsAlignment = lyricsAlignment,
                playbackSpeed = playbackSpeed,
                backdropMode = backdropMode,
                onChromeHoverChanged = { chromeHovered = it }
            )
        }

        ImmersiveTopBar(
            visible = controlsVisible,
            compact = isCompact,
            backdropMode = backdropMode,
            onCycleBackdrop = onCycleBackdrop,
            onExit = actions.onExit,
            onSearchLyrics = actions.onSearchLyrics,
            onChromeHoverChanged = { chromeHovered = it },
            modifier = Modifier.align(Alignment.TopCenter)
        )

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
    playerInfo: PlayerInfo,
    currentPositionFlow: StateFlow<Long>?,
    controlsVisible: Boolean,
    showRomanization: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    playbackSpeed: Float,
    backdropMode: FullscreenBackdropMode,
    onChromeHoverChanged: (Boolean) -> Unit
) {
    CardWideStage(
        actions = actions,
        song = song,
        playerInfo = playerInfo,
        currentPositionFlow = currentPositionFlow,
        controlsVisible = controlsVisible,
        showRomanization = showRomanization,
        lyricsTextSize = lyricsTextSize,
        lyricsAlignment = lyricsAlignment,
        playbackSpeed = playbackSpeed,
        backdropMode = backdropMode,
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
    playerInfo: PlayerInfo,
    currentPositionFlow: StateFlow<Long>?,
    controlsVisible: Boolean,
    showRomanization: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    playbackSpeed: Float,
    backdropMode: FullscreenBackdropMode,
    onChromeHoverChanged: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // Only Split shows the floating card containers. Ambient/Plain keep the same content
    // positions (the card geometry is still the layout frame) but with transparent cards, so
    // they stay borderless and nothing moves when switching modes.
    val accented = backdropMode == FullscreenBackdropMode.SPLIT
    val splitFraction by animateFloatAsState(
        targetValue = if (accented) 1f else 0f,
        animationSpec = tween(STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "stageSplitCards"
    )
    val songCard = colors.primaryContainer.copy(alpha = splitFraction)
    val lyricsCard = colors.surfaceContainerLow.copy(alpha = splitFraction)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val outerHorizontal = if (maxWidth < 1100.dp) 20.dp else 26.dp
        val chromeTopInset = if (maxHeight < 720.dp) 64.dp else 76.dp
        val outerBottom = if (maxHeight < 720.dp) 20.dp else 24.dp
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
        val referenceCardHeight = maxHeight - chromeTopInset - outerBottom
        val cardGap = if (maxWidth < 1100.dp) 16.dp else 20.dp
        val cardShape = RoundedCornerShape(if (maxWidth < 1100.dp) 24.dp else 28.dp)
        val lyricsHorizontalPadding = if (maxWidth < 1100.dp) 18.dp else 26.dp
        val lyricsVerticalPadding = if (maxHeight < 720.dp) 12.dp else 16.dp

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
                    .weight(0.40f)
                    .fillMaxHeight()
                    .clip(cardShape)
                    .background(songCard)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val horizontalPadding = if (maxWidth < 420.dp) 20.dp else 30.dp
                    val verticalPadding = if (referenceCardHeight < 620.dp) 16.dp else 22.dp
                    val artSide = minOf(
                        (maxWidth - horizontalPadding * 2).coerceAtLeast(120.dp),
                        (referenceCardHeight - verticalPadding * 2 - WideTransportReserve - 150.dp).coerceAtLeast(120.dp),
                        460.dp
                    )
                    val panelWidth = (maxWidth - horizontalPadding * 2).coerceAtLeast(1.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        NowPlayingPanel(
                            actions = actions,
                            song = song,
                            playerInfo = playerInfo,
                            currentPositionFlow = currentPositionFlow,
                            artSide = artSide,
                            controlsVisible = controlsVisible,
                            onAccent = accented,
                            onChromeHoverChanged = onChromeHoverChanged,
                            modifier = Modifier.width(panelWidth)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight()
                    .clip(cardShape)
                    .background(lyricsCard)
            ) {
                LyricsStage(
                    lyrics = playerInfo.lyrics,
                    isLoading = playerInfo.isLoadingLyrics,
                    currentPositionFlow = currentPositionFlow,
                    isPlaying = playerInfo.isPlaying,
                    syncOffsetMs = playerInfo.lyricsSyncOffsetMs,
                    showRomanization = showRomanization,
                    textSize = lyricsTextSize,
                    alignment = lyricsAlignment,
                    playbackSpeed = playbackSpeed,
                    compact = false,
                    dense = false,
                    frameGrowth = frameGrowth,
                    onSeekToMs = actions.onSeekToMs,
                    onSearchLyrics = actions.onSearchLyrics,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = lyricsHorizontalPadding,
                            vertical = lyricsVerticalPadding
                        )
                )
            }
        }
    }
}

@Composable
private fun CompactStage(
    actions: ImmersivePlayerActions,
    song: Song,
    playerInfo: PlayerInfo,
    currentPositionFlow: StateFlow<Long>?,
    controlsVisible: Boolean,
    showRomanization: Boolean,
    lyricsTextSize: String,
    lyricsAlignment: String,
    playbackSpeed: Float,
    isTiny: Boolean,
    backdropMode: FullscreenBackdropMode,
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
    // Only Split shows the floating card containers; Ambient/Plain keep the same frame with
    // transparent cards and the normal onSurface roles.
    val accented = backdropMode == FullscreenBackdropMode.SPLIT
    val splitFraction by animateFloatAsState(
        targetValue = if (accented) 1f else 0f,
        animationSpec = tween(STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "compactSplitCards"
    )
    val headerCard = colors.primaryContainer.copy(alpha = splitFraction)
    val lyricsCard = colors.surfaceContainerLow.copy(alpha = splitFraction)
    val accentAmount by animateFloatAsState(
        targetValue = if (accented) 1f else 0f,
        animationSpec = tween(STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "compactAccent"
    )
    val headerContent = lerp(colors.onSurface, colors.onPrimaryContainer, accentAmount)
    val headerPlaceholderContent = colors.onPrimaryContainer
    // Opaque blend (not an alpha-tinted fill) so the placeholder stays a single clean card even
    // while a cover is loading, or when a track has no cover at all.
    val accentPlaceholder = lerp(colors.primaryContainer, colors.onPrimaryContainer, 0.12f)
    val headerPlaceholder = lerp(colors.primaryContainer, accentPlaceholder, accentAmount)
    val headerShadow = lerp(colors.primary, colors.onPrimaryContainer, accentAmount)
    val hasArtwork = !song.albumArtUriString.isNullOrBlank()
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Draw the song card behind the header instead of padding the row, so the card
                // geometry is identical across Split / Ambient / Plain.
                .drawBehind {
                    val h = (if (isTiny) 10.dp else 12.dp).toPx()
                    val v = (if (isTiny) 6.dp else 10.dp).toPx()
                    drawRoundRect(
                        color = headerCard,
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
                contentColor = headerPlaceholderContent,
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
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = if (isTiny) 12.sp else 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = headerContent.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

        Spacer(Modifier.height(if (isTiny) 8.dp else 12.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (isTiny) 16.dp else 22.dp))
                .background(lyricsCard)
        ) {
            LyricsStage(
                lyrics = playerInfo.lyrics,
                isLoading = playerInfo.isLoadingLyrics,
                currentPositionFlow = currentPositionFlow,
                isPlaying = playerInfo.isPlaying,
                syncOffsetMs = playerInfo.lyricsSyncOffsetMs,
                showRomanization = showRomanization,
                textSize = lyricsTextSize,
                alignment = lyricsAlignment,
                playbackSpeed = playbackSpeed,
                compact = true,
                dense = isTiny,
                frameGrowth = frameGrowth,
                onSeekToMs = actions.onSeekToMs,
                onSearchLyrics = actions.onSearchLyrics,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isTiny) 8.dp else 14.dp,
                        vertical = if (isTiny) 4.dp else 8.dp
                    )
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
                    playerInfo = playerInfo,
                    currentPositionFlow = currentPositionFlow,
                    compact = true,
                    showSecondary = !isTiny,
                    onChromeHoverChanged = onChromeHoverChanged
                )
            }
        }
    }
}

@Composable
private fun NowPlayingPanel(
    actions: ImmersivePlayerActions,
    song: Song,
    playerInfo: PlayerInfo,
    currentPositionFlow: StateFlow<Long>?,
    artSide: Dp,
    controlsVisible: Boolean,
    onAccent: Boolean = false,
    onChromeHoverChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val accentAmount by animateFloatAsState(
        targetValue = if (onAccent) 1f else 0f,
        animationSpec = tween(STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "panelAccent"
    )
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
    Box(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))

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
                    .size(artSide)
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

            Text(
                text = song.artist,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = contentColor.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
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
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(controlsReserve))
            Spacer(Modifier.weight(1f))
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
                    playerInfo = playerInfo,
                    currentPositionFlow = currentPositionFlow,
                    compact = false,
                    showSecondary = true,
                    onAccent = onAccent,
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
    backdropMode: FullscreenBackdropMode,
    onCycleBackdrop: () -> Unit,
    onExit: () -> Unit,
    onSearchLyrics: () -> Unit,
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
    val searchInteraction = remember { MutableInteractionSource() }
    val searchScale = rememberPressScale(searchInteraction, pressedScale = 0.88f)
    val backdropInteraction = remember { MutableInteractionSource() }
    val backdropScale = rememberPressScale(backdropInteraction, pressedScale = 0.92f)
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val pillBackground = colors.surfaceContainerHighest.copy(alpha = 0.72f)
    val pillContent = colors.onSurface
    val pillHint = colors.onSurface.copy(alpha = 0.55f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .hoverable(hoverSource)
            .padding(
                horizontal = if (compact) 18.dp else 26.dp,
                vertical = if (compact) 10.dp else 20.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The exit pill is part of the auto-hiding chrome: it fades out after the idle delay (and
        // while the window is not focused), leaving pure content for karaoke / second-screen use.
        // Moving the mouse or pressing any key wakes it; Esc / F11 always exits.
        AnimatedVisibility(
            visible = visible && windowFocused,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260))
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(RoundedCornerShape(50))
                    .background(pillBackground)
                    .clickable(
                        interactionSource = pillInteraction,
                        indication = LocalIndication.current,
                        onClick = onExit
                    )
                    .padding(start = 12.dp, end = 16.dp, top = 9.dp, bottom = 9.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_keyboard_arrow_down),
                        contentDescription = null,
                        tint = pillContent,
                        modifier = Modifier.size(20.dp)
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
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!compact) {
                    Text(
                        text = stringResource(Res.string.stage_shortcut_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface.copy(alpha = 0.45f)
                    )
                    Spacer(Modifier.width(14.dp))
                }
                val backdropLabel = backdropModeLabel(backdropMode)
                AppTooltip(stringResource(Res.string.stage_backdrop_tooltip, backdropLabel)) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = backdropScale
                                scaleY = backdropScale
                            }
                            .clip(RoundedCornerShape(50))
                            .background(colors.surfaceContainerHighest.copy(alpha = 0.62f))
                            .clickable(
                                interactionSource = backdropInteraction,
                                indication = LocalIndication.current,
                                onClick = onCycleBackdrop
                            )
                            .padding(
                                horizontal = if (compact) 8.dp else 10.dp,
                                vertical = 7.dp
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_image),
                                contentDescription = stringResource(Res.string.stage_backdrop_cd, backdropLabel),
                                tint = colors.onSurface.copy(alpha = 0.74f),
                                modifier = Modifier.size(18.dp)
                            )
                            if (!compact) {
                                Text(
                                    text = backdropLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.onSurface.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                AppTooltip(stringResource(Res.string.lyrics_search_tooltip)) {
                    IconButton(
                        onClick = onSearchLyrics,
                        interactionSource = searchInteraction,
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                scaleX = searchScale
                                scaleY = searchScale
                            }
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lyrics),
                            contentDescription = stringResource(Res.string.lyrics_search_cd),
                            tint = colors.onSurface.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "PixelPlayer",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp
                    ),
                    color = colors.onSurface.copy(alpha = 0.6f)
                )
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
    playerInfo: PlayerInfo,
    currentPositionFlow: StateFlow<Long>?,
    compact: Boolean,
    showSecondary: Boolean,
    onAccent: Boolean = false,
    onChromeHoverChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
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
    val accentAmount by animateFloatAsState(
        targetValue = if (onAccent) 1f else 0f,
        animationSpec = tween(STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "controlsAccent"
    )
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
            positionFlow = currentPositionFlow,
            totalDurationMs = playerInfo.totalDurationMs,
            isPlaying = playerInfo.isPlaying,
            compact = compact,
            onAccent = onAccent,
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
                    if (playerInfo.isShuffleEnabled) Res.string.player_shuffle_on else Res.string.player_shuffle_off
                ),
                active = playerInfo.isShuffleEnabled,
                size = small,
                onAccent = onAccent,
                onClick = actions.onToggleShuffle
            )
            Spacer(Modifier.width(spacing))
            TransportIconButton(
                icon = Res.drawable.ic_rounded_skip_previous,
                description = stringResource(Res.string.stage_previous_tooltip),
                size = side,
                onAccent = onAccent,
                onClick = actions.onPrevious
            )
            Spacer(Modifier.width(spacing))
            AppTooltip(
                stringResource(
                    if (playerInfo.isPlaying) Res.string.stage_pause_tooltip else Res.string.stage_play_tooltip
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
                        playerInfo.isBuffering -> 0
                        playerInfo.isPlaying -> 1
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
                onAccent = onAccent,
                onClick = actions.onNext
            )
            Spacer(Modifier.width(spacing))
            TransportIconButton(
                icon = if (playerInfo.repeatMode == 2) Res.drawable.ic_rounded_repeat_one else Res.drawable.ic_rounded_repeat,
                description = stringResource(
                    when (playerInfo.repeatMode) {
                        1 -> Res.string.player_repeat_all
                        2 -> Res.string.player_repeat_one
                        else -> Res.string.player_repeat_off
                    }
                ),
                active = playerInfo.repeatMode != 0,
                size = small,
                onAccent = onAccent,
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
                    icon = if (playerInfo.isFavorite) Res.drawable.ic_rounded_favorite else Res.drawable.ic_rounded_favorite_border,
                    description = stringResource(
                        if (playerInfo.isFavorite) Res.string.stage_favorite_remove_tooltip else Res.string.stage_favorite_add_tooltip
                    ),
                    active = playerInfo.isFavorite,
                    size = if (compact) 38.dp else 42.dp,
                    onAccent = onAccent,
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
                        playerInfo.isMuted || playerInfo.volume <= 0f -> Res.drawable.ic_automirrored_rounded_volume_off
                        playerInfo.volume < 0.5f -> Res.drawable.ic_automirrored_rounded_volume_down
                        else -> Res.drawable.ic_automirrored_rounded_volume_up
                    }
                    Icon(
                        painter = painterResource(volumeIcon),
                        contentDescription = stringResource(
                            if (playerInfo.isMuted) Res.string.player_unmute else Res.string.player_mute
                        ),
                        tint = controlContent.copy(alpha = 0.82f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Slider(
                    value = if (playerInfo.isMuted) 0f else playerInfo.volume,
                    onValueChange = { value ->
                        if (playerInfo.isMuted && value > 0.001f) actions.onToggleMute()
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
    positionFlow: StateFlow<Long>?,
    totalDurationMs: Long,
    isPlaying: Boolean,
    compact: Boolean,
    onAccent: Boolean = false,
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
    val accentAmount by animateFloatAsState(
        targetValue = if (onAccent) 1f else 0f,
        animationSpec = tween(STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "progressAccent"
    )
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
    onAccent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val accentAmount by animateFloatAsState(
        targetValue = if (onAccent) 1f else 0f,
        animationSpec = tween(STAGE_MODE_TRANSITION_MS, easing = FastOutSlowInEasing),
        label = "transportAccent"
    )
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
private fun LyricsStage(
    lyrics: Lyrics?,
    isLoading: Boolean,
    currentPositionFlow: StateFlow<Long>?,
    isPlaying: Boolean,
    syncOffsetMs: Int,
    showRomanization: Boolean,
    textSize: String,
    alignment: String,
    playbackSpeed: Float,
    compact: Boolean,
    dense: Boolean,
    frameGrowth: Dp = 0.dp,
    onSeekToMs: (Long) -> Unit,
    onSearchLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val synced = lyrics?.synced.orEmpty()
    val plain = lyrics?.plain.orEmpty()
    val hasSungLines = synced.any { it.line.isNotBlank() || !it.background?.text.isNullOrBlank() }
    val hasAnyLyrics = (synced.isNotEmpty() && hasSungLines) || plain.isNotEmpty()

    when {
        isLoading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(Res.string.lyrics_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface.copy(alpha = 0.68f)
                    )
                }
            }
        }

        !hasAnyLyrics -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 360.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_lyrics),
                        contentDescription = null,
                        tint = colors.onSurface.copy(alpha = 0.38f),
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(Res.string.lyrics_not_found),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface.copy(alpha = 0.86f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(Res.string.stage_no_lyrics_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface.copy(alpha = 0.64f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    FilledTonalButton(
                        onClick = onSearchLyrics,
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_search),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.stage_search_lyrics))
                    }
                }
            }
        }

        synced.isNotEmpty() && hasSungLines -> {
            SyncedLyricsStage(
                synced = synced,
                currentPositionFlow = currentPositionFlow,
                isPlaying = isPlaying,
                syncOffsetMs = syncOffsetMs,
                showRomanization = showRomanization,
                textSize = textSize,
                alignment = alignment,
                playbackSpeed = playbackSpeed,
                compact = compact,
                dense = dense,
                frameGrowth = frameGrowth,
                onSeekToMs = onSeekToMs,
                modifier = modifier
            )
        }

        else -> {
            PlainLyricsStage(
                plain = plain,
                showRomanization = showRomanization,
                fontSize = stageLyricFontSize(textSize, compact, dense),
                alignment = alignment,
                compact = compact,
                modifier = modifier
            )
        }
    }
}

/**
 * Synced lyrics as a measured column translated so the active entry sits at ~37% of the stage
 * height. Deliberately not a LazyColumn: lyric lists are short, and translating one column gives
 * exact, animation-friendly anchoring for variable-height lines (multi-line wraps, translations,
 * interludes) without relying on lazy-list scroll-offset arithmetic.
 */
@Composable
private fun SyncedLyricsStage(
    synced: List<SyncedLine>,
    currentPositionFlow: StateFlow<Long>?,
    isPlaying: Boolean,
    syncOffsetMs: Int,
    showRomanization: Boolean,
    textSize: String,
    alignment: String,
    playbackSpeed: Float,
    compact: Boolean,
    dense: Boolean,
    frameGrowth: Dp = 0.dp,
    onSeekToMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val positionState = currentPositionFlow?.collectAsState()
    val rawPosition = (positionState?.value ?: 0L) + syncOffsetMs
    val positionMs = rememberInterpolatedPlaybackPosition(
        sampledPositionMs = rawPosition,
        isPlaying = isPlaying,
        enabled = true,
        playbackSpeed = playbackSpeed
    )
    val entries = remember(synced) { buildLyricStageEntries(synced) }
    val activeEntryIndex = activeStageEntryIndex(entries, positionMs)
    val hasKana = remember(synced) {
        synced.any { line -> line.line.any { it in '\u3040'..'\u309F' || it in '\u30A0'..'\u30FF' } }
    }
    val fontSize = stageLyricFontSize(textSize, compact, dense)
    val secondaryFontSize = fontSize * 0.6f

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Soft edges: lines scrolling under the header / transport fade out instead of
                // being sliced mid-glyph.
                val fadePx = 64.dp.toPx().coerceAtMost(size.height * 0.2f)
                if (fadePx > 0f && size.height > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            fadePx / size.height to Color.Black,
                            (size.height - fadePx) / size.height to Color.Black,
                            1f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
    ) {
        val density = LocalDensity.current
        // The anchor is measured against the chrome-visible viewport and then offset by the
        // frame's growth, so the active line holds its screen position while the card grows
        // upward behind it. The lyric column does not shift when the chrome fades.
        val referenceHeight = (maxHeight - frameGrowth).coerceAtLeast(0.dp)
        val anchorPx = with(density) { (referenceHeight * LYRIC_ANCHOR_FRACTION).roundToPx() }
        val frameGrowthPx = with(density) { frameGrowth.toPx() }
        val bottomSpacerHeight = maxHeight * 0.62f
        val entryTops = remember(entries) { mutableStateMapOf<Int, Int>() }
        val translation = remember(entries) { Animatable(0f) }
        var positioned by remember(entries) { mutableStateOf(false) }

        val measuredTop = entryTops[activeEntryIndex]
            ?: entryTops.entries.minByOrNull { it.key }?.value
            ?: 0
        val targetTop = anchorPx - measuredTop
        val jumpThresholdPx = with(density) { (maxHeight * 0.9f).toPx() }

        LaunchedEffect(activeEntryIndex, measuredTop, positioned, anchorPx) {
            if (entryTops.isEmpty()) return@LaunchedEffect
            val target = targetTop.toFloat()
            val delta = target - translation.value
            when {
                !positioned || abs(delta) > jumpThresholdPx -> {
                    translation.snapTo(target)
                    positioned = true
                }
                abs(delta) > 1f -> {
                    translation.animateTo(
                        targetValue = target,
                        // Material 3 Expressive slow spatial spring.
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = translation.value + frameGrowthPx
                    alpha = if (positioned) 1f else 0f
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .padding(horizontal = if (compact) 4.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 18.dp)
            ) {
                entries.forEachIndexed { index, entry ->
                    key(
                        when (entry) {
                            is LyricStageEntry.Line -> "line-${entry.lineIndex}-${entry.line.time}"
                            is LyricStageEntry.Interlude -> "interlude-$index-${entry.startMs}"
                        }
                    ) {
                        val isActive = index == activeEntryIndex
                        val isPast = index < activeEntryIndex
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    val top = coordinates.positionInParent().y.roundToInt()
                                    if (entryTops[index] != top) entryTops[index] = top
                                }
                        ) {
                            when (entry) {
                                is LyricStageEntry.Line -> StageLyricLine(
                                    line = entry.line,
                                    isActive = isActive,
                                    isPast = isPast,
                                    positionMs = if (isActive) positionMs else 0L,
                                    nextLineStartMs = synced.getOrNull(entry.lineIndex + 1)?.time ?: 0,
                                    showRomanization = showRomanization,
                                    hasKana = hasKana,
                                    fontSize = fontSize,
                                    secondaryFontSize = secondaryFontSize,
                                    alignment = alignment,
                                    compact = compact,
                                    onSeek = {
                                        onSeekToMs((entry.line.time - syncOffsetMs).toLong().coerceAtLeast(0L))
                                    }
                                )

                                is LyricStageEntry.Interlude -> InterludeDots(
                                    active = isActive,
                                    isPlaying = isPlaying,
                                    alignment = alignment,
                                    compact = compact
                                )
                            }
                        }
                    }
                }
                // Lets the last lines reach the anchor with room below them.
                Spacer(Modifier.height(bottomSpacerHeight))
            }
        }
    }
}

@Composable
private fun StageLyricLine(
    line: SyncedLine,
    isActive: Boolean,
    isPast: Boolean,
    positionMs: Long,
    nextLineStartMs: Int,
    showRomanization: Boolean,
    hasKana: Boolean,
    fontSize: TextUnit,
    secondaryFontSize: TextUnit,
    alignment: String,
    compact: Boolean,
    onSeek: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val textAlign = when (alignment.lowercase()) {
        "center" -> TextAlign.Center
        "right" -> TextAlign.End
        else -> TextAlign.Start
    }
    val horizontalArrangement = when (alignment.lowercase()) {
        "center" -> Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        "right" -> Arrangement.spacedBy(4.dp, Alignment.End)
        else -> Arrangement.spacedBy(4.dp, Alignment.Start)
    }
    val columnAlignment = when (alignment.lowercase()) {
        "center" -> Alignment.CenterHorizontally
        "right" -> Alignment.End
        else -> Alignment.Start
    }
    val transformOrigin = when (alignment.lowercase()) {
        "center" -> TransformOrigin(0.5f, 0.5f)
        "right" -> TransformOrigin(1f, 0.5f)
        else -> TransformOrigin(0f, 0.5f)
    }

    val lineEndMs = remember(line, nextLineStartMs) { resolveLineEndTimeMs(line, nextLineStartMs) }
    val fontFamily: FontFamily? = MaterialTheme.typography.bodyLarge.fontFamily
    val baseStyle = TextStyle(
        fontSize = fontSize,
        lineHeight = fontSize * 1.28f,
        fontWeight = FontWeight.Bold,
        fontFamily = fontFamily,
        letterSpacing = (-0.2).sp,
        textAlign = textAlign
    )

    // The active line stays at its natural size while its neighbours shrink away, so the current
    // line owns the stage without the active line ever growing past the stage edge (which clipped
    // long lyrics). Scaling happens in graphicsLayer, so line spacing never reflows. The spring is
    // Material 3 Expressive's default spatial spec.
    val lineScale by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.84f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "stageLineScale"
    )

    val sungColor = colors.primary
    val unsungColor = colors.onSurface.copy(alpha = 0.34f)
    val pastColor = colors.onSurface.copy(alpha = 0.72f)
    val futureColor = colors.onSurface.copy(alpha = 0.46f)
    val lineInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            // No ripple/hover band on lyric rows: they are a reading surface, and the default
            // indication painted a full-width highlight under a parked pointer.
            .clickable(
                interactionSource = lineInteraction,
                indication = null,
                onClick = onSeek
            )
            .graphicsLayer {
                scaleX = lineScale
                scaleY = lineScale
                this.transformOrigin = transformOrigin
            }
            .padding(vertical = if (compact) 2.dp else 3.dp),
        horizontalAlignment = columnAlignment
    ) {
        val words = line.words
        when {
            isActive && !words.isNullOrEmpty() -> {
                KaraokeWordLine(
                    line = line,
                    words = words,
                    positionMs = positionMs,
                    lineEndMs = lineEndMs,
                    style = baseStyle,
                    unsungColor = unsungColor,
                    sungColor = sungColor,
                    horizontalArrangement = horizontalArrangement,
                    compact = compact
                )
            }

            isActive -> {
                KaraokeWipeText(
                    text = line.line,
                    style = baseStyle,
                    baseColor = unsungColor,
                    fillColor = sungColor,
                    progress = karaokeLineFill(positionMs, line.time.toLong(), lineEndMs)
                )
            }

            else -> {
                Text(
                    text = line.line,
                    style = baseStyle,
                    color = if (isPast) pastColor else futureColor,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        val backgroundVocals = line.background?.text
        if (!backgroundVocals.isNullOrBlank()) {
            Text(
                text = backgroundVocals,
                style = baseStyle.copy(
                    fontSize = secondaryFontSize,
                    lineHeight = secondaryFontSize * 1.3f,
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic
                ),
                color = when {
                    isActive -> colors.onSurface.copy(alpha = 0.86f)
                    isPast -> colors.onSurface.copy(alpha = 0.62f)
                    else -> colors.onSurface.copy(alpha = 0.42f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (line.line.isBlank()) 0.dp else 4.dp)
            )
        }

        val translation = line.translation?.takeIf { it.isNotBlank() }
        if (translation != null) {
            Text(
                text = translation,
                style = baseStyle.copy(
                    fontSize = secondaryFontSize,
                    lineHeight = secondaryFontSize * 1.32f,
                    fontWeight = FontWeight.Medium
                ),
                color = when {
                    isActive -> colors.onSurface.copy(alpha = 0.84f)
                    isPast -> colors.onSurface.copy(alpha = 0.60f)
                    else -> colors.onSurface.copy(alpha = 0.42f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp)
            )
        }

        val romanization = remember(line, hasKana, showRomanization) {
            if (!showRomanization) {
                null
            } else {
                line.romanization?.takeIf { it.isNotBlank() }
                    ?: if (MultiLangRomanizer.isScriptThatNeedsRomanization(line.line)) {
                        MultiLangRomanizer.romanizeText(line.line, hasKana)
                    } else null
            }
        }
        if (showRomanization && !romanization.isNullOrBlank()) {
            Text(
                text = romanization,
                style = baseStyle.copy(
                    fontSize = secondaryFontSize,
                    lineHeight = secondaryFontSize * 1.3f,
                    fontWeight = FontWeight.Normal
                ),
                color = when {
                    isActive -> colors.onSurface.copy(alpha = 0.72f)
                    isPast -> colors.onSurface.copy(alpha = 0.52f)
                    else -> colors.onSurface.copy(alpha = 0.38f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun KaraokeWordLine(
    line: SyncedLine,
    words: List<SyncedWord>,
    positionMs: Long,
    lineEndMs: Long,
    style: TextStyle,
    unsungColor: Color,
    sungColor: Color,
    horizontalArrangement: Arrangement.Horizontal,
    compact: Boolean
) {
    val clusters = remember(words) { clusterKaraokeWords(words) }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        clusters.forEach { cluster ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                cluster.words.forEachIndexed { clusterOffset, word ->
                    val wordIndex = cluster.startIndex + clusterOffset
                    val nextWordStartMs = words.getOrNull(wordIndex + 1)?.time?.toLong()
                    val fill = karaokeWordFill(
                        word = word,
                        nextWordStartMs = nextWordStartMs,
                        lineEndMs = lineEndMs,
                        positionMs = positionMs
                    )
                    key("${line.time}_${word.time}_${word.word}_$wordIndex") {
                        KaraokeWord(
                            text = word.word,
                            style = style,
                            unsungColor = unsungColor,
                            sungColor = sungColor,
                            fill = fill
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KaraokeWord(
    text: String,
    style: TextStyle,
    unsungColor: Color,
    sungColor: Color,
    fill: Float
) {
    val safeFill = fill.coerceIn(0f, 1f)
    Box(contentAlignment = Alignment.CenterStart) {
        Text(
            text = text,
            style = style.copy(color = unsungColor),
            maxLines = 1,
            softWrap = false
        )
        if (safeFill > 0f) {
            Text(
                text = text,
                style = style.copy(color = sungColor),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.drawWithContent {
                    if (safeFill >= 1f) {
                        drawContent()
                    } else {
                        clipRect(right = size.width * safeFill) {
                            this@drawWithContent.drawContent()
                        }
                    }
                }
            )
        }
    }
}

/**
 * Line-synced karaoke: paints the full line in the dim "unsung" colour, then draws the same
 * text in the bright colour clipped by how much of the line has been sung. For wrapped lines
 * the fill advances per visual line (left to right, top to bottom) instead of wiping the whole
 * block at once; RTL lines fill from the right.
 */
@Composable
private fun KaraokeWipeText(
    text: String,
    style: TextStyle,
    baseColor: Color,
    fillColor: Color,
    progress: Float,
    modifier: Modifier = Modifier
) {
    var layoutResult by remember(text, style) { mutableStateOf<TextLayoutResult?>(null) }
    val safeProgress = progress.coerceIn(0f, 1f)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(modifier = modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = style.copy(color = baseColor),
            modifier = Modifier.fillMaxWidth(),
            onTextLayout = { layoutResult = it }
        )
        Text(
            text = text,
            style = style.copy(color = fillColor),
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    if (safeProgress >= 1f) {
                        drawContent()
                        return@drawWithContent
                    }
                    if (safeProgress <= 0f) return@drawWithContent
                    val layout = layoutResult ?: return@drawWithContent
                    val totalChars = layout.layoutInput.text.length.coerceAtLeast(1)
                    val frontier = safeProgress * totalChars
                    for (lineIndex in 0 until layout.lineCount) {
                        val lineStart = layout.getLineStart(lineIndex)
                        val lineEnd = layout.getLineEnd(lineIndex)
                        val lineChars = (lineEnd - lineStart).coerceAtLeast(1)
                        val sungChars = (frontier - lineStart).coerceIn(0f, lineChars.toFloat())
                        if (sungChars <= 0f) continue
                        val fraction = sungChars / lineChars
                        val rawLeft = layout.getLineLeft(lineIndex)
                        val rawRight = layout.getLineRight(lineIndex)
                        val left = min(rawLeft, rawRight)
                        val right = max(rawLeft, rawRight)
                        val width = right - left
                        if (width <= 0f) continue
                        val top = layout.getLineTop(lineIndex)
                        val bottom = layout.getLineBottom(lineIndex)
                        if (isRtl) {
                            clipRect(
                                left = right - width * fraction,
                                top = top,
                                right = right,
                                bottom = bottom
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            clipRect(
                                left = left,
                                top = top,
                                right = left + width * fraction,
                                bottom = bottom
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
                }
        )
    }
}

@Composable
private fun InterludeDots(
    active: Boolean,
    isPlaying: Boolean,
    alignment: String,
    compact: Boolean
) {
    val colors = MaterialTheme.colorScheme
    // Only the active interlude animates; every other interlude stays static so a lyric sheet
    // with several breaks does not keep N infinite animations/redraws alive.
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active, isPlaying) {
        if (!active || !isPlaying) {
            phase = 0f
            return@LaunchedEffect
        }
        var lastNanos = System.nanoTime()
        while (true) {
            delay(33L)
            val now = System.nanoTime()
            val elapsedSeconds = (now - lastNanos) / 1_000_000_000f
            lastNanos = now
            phase = (phase + elapsedSeconds / 1.5f) % 1f
        }
    }
    val arrangement = when (alignment.lowercase()) {
        "center" -> Arrangement.Center
        "right" -> Arrangement.End
        else -> Arrangement.Start
    }
    val dotSize = if (compact) 7.dp else 9.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (compact) 6.dp else 10.dp),
        horizontalArrangement = arrangement,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val localPhase = (phase + index / 3f) % 1f
            val pulse = if (active && isPlaying) sin(localPhase * PI.toFloat()).coerceAtLeast(0f) else 0f
            // Paused-but-active dots hold a calm, readable state.
            val dotAlpha = when {
                active && isPlaying -> 0.5f + 0.5f * pulse
                active -> 0.7f
                else -> 0.24f
            }
            val scale = 1f + 0.5f * pulse
            Box(
                modifier = Modifier
                    .padding(horizontal = 5.dp)
                    .size(dotSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = dotAlpha
                    }
                    .clip(CircleShape)
                    .background(if (active) colors.primary else colors.onSurface)
            )
        }
    }
}

@Composable
private fun PlainLyricsStage(
    plain: List<String>,
    showRomanization: Boolean,
    fontSize: TextUnit,
    alignment: String,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val textAlign = when (alignment.lowercase()) {
        "center" -> TextAlign.Center
        "right" -> TextAlign.End
        else -> TextAlign.Start
    }
    val columnAlignment = when (alignment.lowercase()) {
        "center" -> Alignment.CenterHorizontally
        "right" -> Alignment.End
        else -> Alignment.Start
    }
    val hasKana = remember(plain) {
        plain.any { line -> line.any { it in '\u3040'..'\u309F' || it in '\u30A0'..'\u30FF' } }
    }
    val fontFamily = MaterialTheme.typography.bodyLarge.fontFamily
    val mainStyle = TextStyle(
        fontSize = fontSize * 0.82f,
        lineHeight = fontSize * 1.2f,
        fontWeight = FontWeight.SemiBold,
        fontFamily = fontFamily,
        textAlign = textAlign
    )
    val romanStyle = TextStyle(
        fontSize = fontSize * 0.5f,
        lineHeight = fontSize * 0.72f,
        fontWeight = FontWeight.Normal,
        fontFamily = fontFamily,
        textAlign = textAlign
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .padding(horizontal = if (compact) 6.dp else 10.dp)
            .padding(top = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp)
    ) {
        plain.forEachIndexed { index, rawLine ->
            key("plain-$index") {
                val parts = remember(rawLine) { rawLine.split("\n") }
                val primary = parts.firstOrNull().orEmpty()
                val romanization = remember(rawLine, primary, hasKana) {
                    if (parts.size > 1 && MultiLangRomanizer.isScriptThatNeedsRomanization(primary)) {
                        parts[1]
                    } else if (MultiLangRomanizer.isScriptThatNeedsRomanization(primary)) {
                        MultiLangRomanizer.romanizeText(primary, hasKana)
                    } else null
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = columnAlignment
                ) {
                    Text(
                        text = primary,
                        style = mainStyle,
                        color = colors.onSurface.copy(alpha = 0.86f),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (showRomanization && !romanization.isNullOrBlank()) {
                        Text(
                            text = romanization,
                            style = romanStyle,
                            color = colors.onSurface.copy(alpha = 0.58f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun stageLyricFontSize(textSize: String, compact: Boolean, dense: Boolean): TextUnit {
    val base = when (textSize.lowercase()) {
        "small" -> 22f
        "large" -> 38f
        else -> 30f
    }
    val adjusted = when {
        dense -> base - 6f
        compact -> base - 3f
        else -> base
    }
    return adjusted.coerceAtLeast(16f).sp
}

// ---------------------------------------------------------------------------------------------
// Backdrop
// ---------------------------------------------------------------------------------------------

/**
 * Identity-equality on purpose: Crossfade only needs to know a new frame object was produced,
 * and comparing [ImageBitmap] contents would be expensive.
 */
private class BackdropFrame(
    val uri: String?,
    val bitmap: ImageBitmap?
)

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

    @Synchronized
    fun contains(uri: String): Boolean = entries.containsKey(uri)

    @Synchronized
    fun get(uri: String): ImageBitmap? = entries[uri]

    @Synchronized
    fun put(uri: String, bitmap: ImageBitmap?) {
        entries[uri] = bitmap
    }
}

private suspend fun loadBlurredBackdrop(uri: String): ImageBitmap? {
    if (BackdropBlurCache.contains(uri)) return BackdropBlurCache.get(uri)
    val source = runCatching {
        ArtworkLoader.loadArtwork(ArtworkCacheKey(uri, ArtworkSize.LARGE), 512)
    }.getOrNull()
    val blurred = if (source == null) {
        null
    } else {
        withContext(Dispatchers.Default) { blurBackdropBitmap(source) }
    }
    // Don't cache failures: a transient remote-artwork error should be retried if the track
    // comes around again.
    if (blurred != null) BackdropBlurCache.put(uri, blurred)
    return blurred
}

@Composable
private fun ImmersiveBackdrop(
    artworkUri: String?,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    // When switching back from Split/Plain the cover has usually been warmed into the cache;
    // start with it already present so the mode crossfade blends Straight into the image instead
    // of fading through an empty layer first.
    var frame by remember {
        mutableStateOf(
            artworkUri?.takeIf { it.isNotBlank() }?.let { uri ->
                if (BackdropBlurCache.contains(uri)) BackdropFrame(uri, BackdropBlurCache.get(uri)) else null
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
            frame = BackdropFrame(uri = null, bitmap = null)
            return@LaunchedEffect
        }
        if (frame?.uri == uri && frame?.bitmap != null) return@LaunchedEffect
        if (BackdropBlurCache.contains(uri)) {
            frame = BackdropFrame(uri, BackdropBlurCache.get(uri))
            return@LaunchedEffect
        }
        frame = BackdropFrame(uri, loadBlurredBackdrop(uri))
    }

    Box(modifier.background(colors.surface)) {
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

        // A Material You tint wash: the palette's primary/tertiary roles over the artwork.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = if (isDark) 0.20f else 0.14f),
                            Color.Transparent,
                            colors.tertiary.copy(alpha = if (isDark) 0.16f else 0.10f)
                        )
                    )
                )
        )

        // Legibility scrim so the palette's onSurface/primary roles keep their contrast.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.surface.copy(alpha = if (isDark) 0.50f else 0.46f),
                        0.55f to colors.surface.copy(alpha = if (isDark) 0.68f else 0.64f),
                        1f to colors.surface.copy(alpha = if (isDark) 0.88f else 0.86f)
                    )
                )
        )

        // Two soft ambient blobs in palette colours. Painted once; the stage would otherwise
        // repaint a full-window layer on every frame (very costly under software rendering).
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val primaryCenter = Offset(
                x = width * 0.80f,
                y = height * 0.16f
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.primary.copy(alpha = if (isDark) 0.30f else 0.18f),
                        Color.Transparent
                    ),
                    center = primaryCenter,
                    radius = size.minDimension * 0.85f
                )
            )
            val tertiaryCenter = Offset(
                x = width * 0.12f,
                y = height * 0.86f
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.tertiary.copy(alpha = if (isDark) 0.24f else 0.14f),
                        Color.Transparent
                    ),
                    center = tertiaryCenter,
                    radius = size.minDimension * 0.9f
                )
            )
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
    var surface: Surface? = null
    var blurPaint: Paint? = null
    var snapshot: SkiaImage? = null
    return try {
        val skiaBitmap = source.asSkiaBitmap()
        val srcWidth = skiaBitmap.width
        val srcHeight = skiaBitmap.height
        if (srcWidth <= 0 || srcHeight <= 0) return null
        val scale = targetSize.toFloat() / min(srcWidth, srcHeight).coerceAtLeast(1)
        val dstWidth = (srcWidth * scale).roundToInt().coerceAtLeast(1)
        val dstHeight = (srcHeight * scale).roundToInt().coerceAtLeast(1)

        val image = SkiaImage.makeFromBitmap(skiaBitmap).also { skiaImage = it }
        val raster = Surface.makeRasterN32Premul(dstWidth, dstHeight).also { surface = it }
        val paint = Paint().apply {
            imageFilter = ImageFilter.makeBlur(sigma, sigma, FilterTileMode.CLAMP)
        }.also { blurPaint = it }
        raster.canvas.saveLayer(null, paint)
        raster.canvas.drawImageRect(
            image,
            SkiaRect.makeWH(srcWidth.toFloat(), srcHeight.toFloat()),
            SkiaRect.makeWH(dstWidth.toFloat(), dstHeight.toFloat()),
            SamplingMode.LINEAR,
            null,
            true
        )
        raster.canvas.restore()
        val snap = raster.makeImageSnapshot().also { snapshot = it }
        snap.toComposeImageBitmap()
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { snapshot?.close() }
        runCatching { blurPaint?.close() }
        runCatching { surface?.close() }
        runCatching { skiaImage?.close() }
    }
}

/** A transparent cursor for when the chrome is hidden; null keeps the default cursor. */
private fun createHiddenPointerIcon(): PointerIcon? = runCatching {
    val blank = BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)
    val cursor = Toolkit.getDefaultToolkit().createCustomCursor(blank, Point(0, 0), "pixelplayer-hidden-cursor")
    PointerIcon(cursor)
}.getOrNull()
