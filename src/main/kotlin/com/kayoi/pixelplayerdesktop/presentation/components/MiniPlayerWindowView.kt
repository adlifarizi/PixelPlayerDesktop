package com.kayoi.pixelplayerdesktop.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource

import com.kayoi.pixelplayerdesktop.data.model.PlayerInfo
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_open_in_new
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_favorite
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_favorite_border
import com.kayoi.pixelplayerdesktop.generated.resources.ic_lyrics
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_music_note
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_pause
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_play_arrow
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_push_pin
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_repeat
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_repeat_one
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_shuffle
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_skip_next
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_skip_previous
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_close
import com.kayoi.pixelplayerdesktop.generated.resources.ic_window_minimize
import com.kayoi.pixelplayerdesktop.presentation.components.subcomps.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.screens.player.LyricsView
import com.kayoi.pixelplayerdesktop.presentation.screens.player.PlaybackControlsRow
import com.kayoi.pixelplayerdesktop.presentation.screens.player.VerticalVolumeBar
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.LocalPixelPlayerDarkTheme
import com.kayoi.pixelplayerdesktop.ui.theme.PixelPlayerTheme
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.DynamicColorProcessor
import com.kayoi.pixelplayerdesktop.utils.AudioMetaUtils
import com.kayoi.pixelplayerdesktop.utils.drawerRevealHeightPx

@Composable
fun MiniPlayerWindowView(
    viewModel: PlayerViewModel,
    isAlwaysOnTop: Boolean,
    onToggleAlwaysOnTop: () -> Unit,
    onRestoreMainWindow: () -> Unit,
    hasLyrics: Boolean,
    isLyricsOpen: Boolean,
    windowWidthDp: Float,
    windowHeightDp: Float,
    barHeight: Dp,
    lyricsPanelHeight: Dp,
    revealFraction: () -> Float,
    onToggleLyrics: () -> Unit,
    onBackgroundColor: (Color) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isDynamicColor by viewModel.isDynamicColorEnabled.collectAsState()
    val paletteStyle by viewModel.albumArtPaletteStyle.collectAsState()
    val colorAccuracy by viewModel.albumArtColorAccuracy.collectAsState()
    val isDarkTheme = LocalPixelPlayerDarkTheme.current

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

    val colors = songColorScheme ?: MaterialTheme.colorScheme
    // The window's own background has to be the colour that will end up at its bottom edge,
    // because that is the strip AWT exposes while the frame is growing.
    SideEffect { onBackgroundColor(colors.surfaceContainerLow) }
    val playerInfo by viewModel.playerInfo.collectAsState()
    val currentPositionMs by viewModel.currentPositionMs.collectAsState()
    val favoriteSongs by viewModel.favoriteSongs.collectAsState()

    val isFavorite = remember(favoriteSongs, currentSong) {
        currentSong != null && favoriteSongs.any { it.id == currentSong?.id }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.surfaceContainerLow
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // Resolved from the window's own size, not the content box: the frame is ~30 dp
            // taller than its content, and measuring the content made a 200 dp window unable
            // to reach the wide tier at all.
            val tier = resolveMiniPlayerTier(windowWidthDp, windowHeightDp)
            // The artwork tier already fills whatever height it is given, so the drawer only
            // exists for the two bar layouts.
            val showLyricsPanel = lyricsPanelHeight > 0.dp && tier != MiniPlayerTier.ARTWORK
            val panelFullPx = with(LocalDensity.current) { lyricsPanelHeight.roundToPx() }
            val effectiveBarHeight = if (showLyricsPanel) barHeight.coerceAtMost(maxHeight) else maxHeight

            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                if (showLyricsPanel) {
                    // Measured at full height once; only the revealed part is reported.
                    MiniPlayerLyricsPanel(
                        viewModel = viewModel,
                        playerInfo = playerInfo,
                        colors = colors,
                        fullHeightPx = panelFullPx,
                        revealFraction = revealFraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = effectiveBarHeight)
                            .reveal(panelFullPx, revealFraction)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(effectiveBarHeight)
                        .background(colors.primaryContainer)
                        .zIndex(1f)
                ) {
                    // Cross-fade between tiers so a threshold crossing reads as a transition
                    // rather than the layout snapping to a new composition.
                    AnimatedContent(
                        targetState = tier,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                                .togetherWith(
                                    fadeOut(tween(160)) + scaleOut(targetScale = 1.02f, animationSpec = tween(160))
                                )
                                .using(SizeTransform(clip = false))
                        },
                        label = "miniPlayerTier",
                        modifier = Modifier.fillMaxSize()
                    ) { activeTier ->
                        when (activeTier) {
                            MiniPlayerTier.ARTWORK -> MiniPlayerArtworkTier(
                                song = currentSong,
                                colors = colors,
                                playerInfo = playerInfo,
                                currentPositionMs = currentPositionMs,
                                onPlayPause = { viewModel.togglePlayPause() },
                                onPrevious = { viewModel.playPrevious() },
                                onNext = { viewModel.playNext() },
                                onSeek = { viewModel.seekTo(it) }
                            )

                            MiniPlayerTier.STANDARD -> MiniPlayerStandardTier(
                                song = currentSong,
                                colors = colors,
                                playerInfo = playerInfo,
                                isFavorite = isFavorite,
                                currentPositionMs = currentPositionMs,
                                hasLyrics = hasLyrics,
                                isLyricsOpen = isLyricsOpen,
                                onToggleLyrics = onToggleLyrics,
                                onPlayPause = { viewModel.togglePlayPause() },
                                onPrevious = { viewModel.playPrevious() },
                                onNext = { viewModel.playNext() },
                                onSeek = { viewModel.seekTo(it) },
                                onToggleShuffle = { viewModel.toggleShuffle() },
                                onCycleRepeat = { viewModel.cycleRepeatMode() },
                                onToggleFavorite = { viewModel.toggleFavoriteCurrentSong() },
                                onRestoreMainWindow = onRestoreMainWindow,
                                onToggleAlwaysOnTop = onToggleAlwaysOnTop,
                                isAlwaysOnTop = isAlwaysOnTop
                            )

                            MiniPlayerTier.WIDE -> MiniPlayerWideTier(
                                song = currentSong,
                                colors = colors,
                                playerInfo = playerInfo,
                                isFavorite = isFavorite,
                                currentPositionMs = currentPositionMs,
                                hasLyrics = hasLyrics,
                                isLyricsOpen = isLyricsOpen,
                                onToggleLyrics = onToggleLyrics,
                                onPlayPause = { viewModel.togglePlayPause() },
                                onPrevious = { viewModel.playPrevious() },
                                onNext = { viewModel.playNext() },
                                onSeek = { viewModel.seekTo(it) },
                                onToggleShuffle = { viewModel.toggleShuffle() },
                                onCycleRepeat = { viewModel.cycleRepeatMode() },
                                onToggleFavorite = { viewModel.toggleFavoriteCurrentSong() },
                                onVolumeChange = { viewModel.setVolume(it) },
                                onToggleMute = { viewModel.toggleMute() },
                                onRestoreMainWindow = onRestoreMainWindow,
                                onToggleAlwaysOnTop = onToggleAlwaysOnTop,
                                isAlwaysOnTop = isAlwaysOnTop
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Measures the child at its full height once and reports only the revealed part, so the
 * lyrics panel never re-lays out while the drawer opens. Reading [fraction] inside the
 * layout block keeps the animation in the layout phase: only this node is re-measured,
 * and nothing inside the panel recomposes.
 */
private fun Modifier.reveal(fullHeightPx: Int, fraction: () -> Float): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(
            constraints.copy(minHeight = fullHeightPx, maxHeight = fullHeightPx)
        )
        val revealed = drawerRevealHeightPx(fullHeightPx, fraction())
        layout(placeable.width, revealed) {
            placeable.place(0, 0)
        }
    }.clipToBounds()

/**
 * Everything below the bar is this panel. It is composed at its full height and clipped by
 * the window, so the lines do not re-lay out or re-scroll while the drawer is opened; only
 * the visible part changes.
 */
@Composable
private fun MiniPlayerLyricsPanel(
    viewModel: PlayerViewModel,
    playerInfo: PlayerInfo,
    colors: ColorScheme,
    fullHeightPx: Int,
    revealFraction: () -> Float,
    modifier: Modifier = Modifier
) {
    val alignment by viewModel.lyricsAlignment.collectAsState()
    val lyricsTextSize by viewModel.lyricsTextSize.collectAsState()
    val showRomanization by viewModel.showLyricsRomanization.collectAsState()

    Surface(color = colors.surfaceContainerLow, modifier = modifier) {
        PixelPlayerTheme(
            darkTheme = LocalPixelPlayerDarkTheme.current,
            colorSchemeOverride = colors
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.onPrimaryContainer.copy(alpha = 0.12f))
                )

                LyricsView(
                    lyrics = playerInfo.lyrics,
                    isLoading = playerInfo.isLoadingLyrics,
                    currentPositionFlow = viewModel.currentPositionMs,
                    isPlaying = playerInfo.isPlaying,
                    syncOffsetMs = playerInfo.lyricsSyncOffsetMs,
                    alignment = alignment,
                    textSize = lyricsTextSize,
                    textScale = 1.4f,
                    visibleHeightPx = { (fullHeightPx * revealFraction()).toInt() },
                    showRomanization = showRomanization,
                    onSeekToMs = { viewModel.seekTo(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

private class MiniPlayerProgress(
    val totalDurationMs: Long,
    val positionMs: Long,
    val scrubFraction: Float?
) {
    val effectiveDuration: Long = totalDurationMs.coerceAtLeast(1L)
    val progress: Float
        get() = scrubFraction ?: (positionMs.toFloat() / effectiveDuration).coerceIn(0f, 1f)
    val displayPositionMs: Long
        get() = if (scrubFraction != null) (scrubFraction * effectiveDuration).toLong() else positionMs
}

private fun onScrimContainer(colors: ColorScheme): Color = Color.White.copy(alpha = 0.22f)

/**
 * The scrim role is neutral tone 0 (black) in both light and dark schemes, so anything
 * drawn on top of it must be light. Using `surface` here read as near-black in dark mode.
 */
private val onScrimContent: Color = Color.White

@Composable
private fun rememberMiniPlayerProgress(
    playerInfo: PlayerInfo,
    currentPositionMs: Long,
    scrubFraction: Float?
): MiniPlayerProgress = remember(playerInfo.totalDurationMs, currentPositionMs, scrubFraction) {
    MiniPlayerProgress(playerInfo.totalDurationMs, currentPositionMs, scrubFraction)
}

@Composable
private fun MiniPlayerArtworkTier(
    song: Song?,
    colors: ColorScheme,
    playerInfo: PlayerInfo,
    currentPositionMs: Long,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit
) {
    // Hover must be tracked on the outer box: the overlay sits above the artwork, so
    // tracking it on the image caused a hover-enter/hover-exit loop that flickered.
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()

    val overlayAlpha by animateFloatAsState(
        targetValue = if (isHovered) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "miniWindowArtworkOverlay"
    )

    val duration = playerInfo.totalDurationMs.coerceAtLeast(1L)
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val progress = scrubFraction ?: (currentPositionMs.toFloat() / duration).coerceIn(0f, 1f)

    var lastPressed by remember { mutableStateOf<MiniPlayerArtworkAction?>(null) }
    val prevScale by animateFloatAsState(
        targetValue = artworkPressScale(lastPressed, MiniPlayerArtworkAction.PREVIOUS),
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "miniWindowArtworkPrevPress"
    )
    val playScale by animateFloatAsState(
        targetValue = artworkPressScale(lastPressed, MiniPlayerArtworkAction.PLAY_PAUSE),
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "miniWindowArtworkPlayPress"
    )
    val nextScale by animateFloatAsState(
        targetValue = artworkPressScale(lastPressed, MiniPlayerArtworkAction.NEXT),
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "miniWindowArtworkNextPress"
    )

    LaunchedEffect(lastPressed) {
        if (lastPressed != null) {
            kotlinx.coroutines.delay(220L)
            lastPressed = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(hoverSource)
            .clickable(
                interactionSource = hoverSource,
                indication = null,
                onClick = onPlayPause
            )
    ) {
        // Fill behind the art so a non-square window reads as letterboxing rather than
        // the cover being cropped at its sides.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.primaryContainer)
        )

        AsyncArtworkImage(
            artworkUri = song?.albumArtUriString,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            placeholderIcon = Res.drawable.ic_rounded_music_note,
            placeholderIconSize = 48.dp,
            containerColor = colors.onPrimaryContainer.copy(alpha = 0.12f),
            contentColor = colors.onPrimaryContainer.copy(alpha = 0.75f),
            contentDescription = song?.title ?: "No artwork"
        )

        // Always-present bottom scrim so the title stays legible without hovering.
        // Uses the neutral scrim role rather than a tint of the album colour: tinting with
        // a bright cover's own hue washed the text out on light artwork. Three stops keep
        // the fade soft instead of a hard edge across busy artwork.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(104.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to colors.scrim.copy(alpha = 0.34f),
                        1f to colors.scrim.copy(alpha = 0.92f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(2f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            if (song != null) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f
                        )
                    ),
                    fontWeight = FontWeight.Bold,
                    color = onScrimContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.labelSmall.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f
                        )
                    ),
                    color = onScrimContent.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            WavySliderExpressive(
                value = progress,
                onValueChange = { scrubFraction = it },
                onValueChangeFinished = { fraction ->
                    onSeek((fraction * duration).toLong())
                    scrubFraction = null
                },
                isPlaying = playerInfo.isPlaying,
                activeTrackColor = colors.primary,
                inactiveTrackColor = onScrimContent.copy(alpha = 0.35f),
                thumbColor = colors.primary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Dimming overlay is drawn before the title column so the title and the wavy bar
        // stay in front of it. Previously the overlay painted over them and the scrim
        // washed the title out on hover.
        AnimatedVisibility(
            visible = isHovered,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.96f, animationSpec = tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.scrim.copy(alpha = 0.45f * overlayAlpha),
                                colors.scrim.copy(alpha = 0.80f * overlayAlpha)
                            )
                        )
                    )
                    .graphicsLayer { alpha = overlayAlpha },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTooltip("Previous") {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    scaleX = prevScale
                                    scaleY = prevScale
                                }
                                .clip(CircleShape)
                                .background(onScrimContainer(colors))
                                .clickable {
                                    lastPressed = MiniPlayerArtworkAction.PREVIOUS
                                    onPrevious()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_skip_previous),
                                contentDescription = "Previous",
                                tint = onScrimContent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    AppTooltip(if (playerInfo.isBuffering) "Buffering…" else if (playerInfo.isPlaying) "Pause" else "Play") {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .clip(CircleShape)
                                .background(colors.primary)
                                .clickable {
                                    lastPressed = MiniPlayerArtworkAction.PLAY_PAUSE
                                    onPlayPause()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (playerInfo.isBuffering) {
                                ExpressiveCircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    color = colors.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    painter = painterResource(if (playerInfo.isPlaying) Res.drawable.ic_rounded_pause else Res.drawable.ic_rounded_play_arrow),
                                    contentDescription = if (playerInfo.isPlaying) "Pause" else "Play",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    AppTooltip("Next") {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    scaleX = nextScale
                                    scaleY = nextScale
                                }
                                .clip(CircleShape)
                                .background(onScrimContainer(colors))
                                .clickable {
                                    lastPressed = MiniPlayerArtworkAction.NEXT
                                    onNext()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_skip_next),
                                contentDescription = "Next",
                                tint = onScrimContent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerProgressSection(
    playerInfo: PlayerInfo,
    progress: MiniPlayerProgress,
    colors: ColorScheme,
    onSeek: (Long) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    inactiveTrackAlpha: Float = 0.20f
) {
    WavySliderExpressive(
        value = progress.progress,
        onValueChange = onScrub,
        onValueChangeFinished = { fraction ->
            onSeek((fraction * progress.effectiveDuration).toLong())
            onScrubFinished()
        },
        isPlaying = playerInfo.isPlaying,
        activeTrackColor = colors.primary,
        inactiveTrackColor = colors.onPrimaryContainer.copy(alpha = inactiveTrackAlpha),
        thumbColor = colors.primary,
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * The mini window's own reduce/close, for the tiers whose action row already owns the bar's
 * top edge.
 *
 * The frame draws a floating controls pill only where that edge is free (the artwork tier).
 * Everywhere else these two live at the end of the row that is already there, so the window
 * furniture stays reachable without covering the player actions.
 */
@Composable
private fun MiniPlayerWindowActions(contentColor: Color) {
    val chrome = LocalWindowChrome.current
    if (!chrome.isAvailable || chrome.isFullscreen) return

    AppTooltip("Minimize") {
        IconButton(onClick = chrome.onMinimize, modifier = Modifier.size(30.dp)) {
            Icon(
                painter = painterResource(Res.drawable.ic_window_minimize),
                contentDescription = "Minimize",
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    AppTooltip("Close Mini Player") {
        IconButton(onClick = chrome.onClose, modifier = Modifier.size(30.dp)) {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_close),
                contentDescription = "Close Mini Player",
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MiniPlayerStandardTier(
    song: Song?,
    colors: ColorScheme,
    playerInfo: PlayerInfo,
    isFavorite: Boolean,
    currentPositionMs: Long,
    hasLyrics: Boolean,
    isLyricsOpen: Boolean,
    onToggleLyrics: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRestoreMainWindow: () -> Unit,
    onToggleAlwaysOnTop: () -> Unit,
    isAlwaysOnTop: Boolean
) {
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val progress = rememberMiniPlayerProgress(playerInfo, currentPositionMs, scrubFraction)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AsyncArtworkImage(
                artworkUri = song?.albumArtUriString,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp)),
                placeholderIcon = Res.drawable.ic_rounded_music_note,
                placeholderIconSize = 22.dp,
                containerColor = colors.onPrimaryContainer.copy(alpha = 0.12f),
                contentColor = colors.onPrimaryContainer.copy(alpha = 0.75f),
                contentDescription = song?.title ?: "No artwork"
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    text = song?.title ?: "No Track Playing",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee()
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = song?.artist ?: "PixelPlayer",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            AppTooltip(if (isFavorite) "Remove Favorite" else "Add Favorite") {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(30.dp),
                    enabled = song != null
                ) {
                    Icon(
                        painter = painterResource(if (isFavorite) Res.drawable.ic_rounded_favorite else Res.drawable.ic_rounded_favorite_border),
                        contentDescription = "Favorite",
                        tint = if (isFavorite) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (hasLyrics) {
                AppTooltip(if (isLyricsOpen) "Hide Lyrics" else "Show Lyrics") {
                    IconButton(onClick = onToggleLyrics, modifier = Modifier.size(30.dp)) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lyrics),
                            contentDescription = "Lyrics",
                            tint = if (isLyricsOpen) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AppTooltip(if (isAlwaysOnTop) "Always on Top: ON" else "Always on Top: OFF") {
                IconButton(onClick = onToggleAlwaysOnTop, modifier = Modifier.size(30.dp)) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_push_pin),
                        contentDescription = "Always on Top",
                        tint = if (isAlwaysOnTop) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AppTooltip("Restore Full Player") {
                IconButton(onClick = onRestoreMainWindow, modifier = Modifier.size(30.dp)) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_automirrored_rounded_open_in_new),
                        contentDescription = "Restore Full Player",
                        tint = colors.onPrimaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // The standard tier owns the bar's top edge, so the frame's floating controls stay
            // out of its way and the window's own reduce/close sit in this row instead.
            MiniPlayerWindowActions(contentColor = colors.onPrimaryContainer.copy(alpha = 0.75f))
        }

        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            MiniPlayerProgressSection(
                playerInfo = playerInfo,
                progress = progress,
                colors = colors,
                onSeek = onSeek,
                onScrub = { scrubFraction = it },
                onScrubFinished = { scrubFraction = null }
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(progress.displayPositionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.75f)
                )
                Text(
                    text = formatTime(progress.effectiveDuration),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
        }

        PlaybackControlsRow(
            isPlaying = playerInfo.isPlaying,
            isBuffering = playerInfo.isBuffering,
            isShuffle = playerInfo.isShuffleEnabled,
            repeatMode = playerInfo.repeatMode,
            onPlayPause = onPlayPause,
            onPrev = onPrevious,
            onNext = onNext,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            buttonHeight = 38.dp,
            shuffleRepeatSize = 34.dp,
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MiniPlayerWideTier(
    song: Song?,
    colors: ColorScheme,
    playerInfo: PlayerInfo,
    isFavorite: Boolean,
    currentPositionMs: Long,
    hasLyrics: Boolean,
    isLyricsOpen: Boolean,
    onToggleLyrics: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onRestoreMainWindow: () -> Unit,
    onToggleAlwaysOnTop: () -> Unit,
    isAlwaysOnTop: Boolean
) {
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val progress = rememberMiniPlayerProgress(playerInfo, currentPositionMs, scrubFraction)

    val playPauseCorner by animateDpAsState(
        targetValue = if (playerInfo.isPlaying) 22.dp else 38.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "MiniPlayerWindowWidePlayCorner"
    )

    val metaLabel = remember(song) {
        song?.let { AudioMetaUtils.formatAudioMetaLabel(it) }.orEmpty()
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AsyncArtworkImage(
            artworkUri = song?.albumArtUriString,
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(18.dp)),
            placeholderIcon = Res.drawable.ic_rounded_music_note,
            placeholderIconSize = 40.dp,
            containerColor = colors.onPrimaryContainer.copy(alpha = 0.12f),
            contentColor = colors.onPrimaryContainer.copy(alpha = 0.75f),
            contentDescription = song?.title ?: "No artwork"
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .wrapContentHeight(),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "No Track Playing",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee()
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = song?.artist ?: "PixelPlayer",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AppTooltip(if (isFavorite) "Remove from favorites" else "Add to favorites") {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(30.dp)) {
                        Icon(
                            painter = painterResource(if (isFavorite) Res.drawable.ic_rounded_favorite else Res.drawable.ic_rounded_favorite_border),
                            contentDescription = "Favorite",
                            tint = if (isFavorite) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (hasLyrics) {
                    AppTooltip(if (isLyricsOpen) "Hide Lyrics" else "Show Lyrics") {
                        IconButton(onClick = onToggleLyrics, modifier = Modifier.size(30.dp)) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_lyrics),
                                contentDescription = "Lyrics",
                                tint = if (isLyricsOpen) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                AppTooltip(if (isAlwaysOnTop) "Always on Top: ON" else "Always on Top: OFF") {
                    IconButton(onClick = onToggleAlwaysOnTop, modifier = Modifier.size(30.dp)) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_push_pin),
                            contentDescription = "Always on Top",
                            tint = if (isAlwaysOnTop) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AppTooltip("Restore Full Player") {
                    IconButton(onClick = onRestoreMainWindow, modifier = Modifier.size(30.dp)) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_automirrored_rounded_open_in_new),
                            contentDescription = "Restore Full Player",
                            tint = colors.onPrimaryContainer.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                MiniPlayerWindowActions(contentColor = colors.onPrimaryContainer.copy(alpha = 0.75f))
            }

            Spacer(modifier = Modifier.height(8.dp))

            MiniPlayerProgressSection(
                playerInfo = playerInfo,
                progress = progress,
                colors = colors,
                onSeek = onSeek,
                onScrub = { scrubFraction = it },
                onScrubFinished = { scrubFraction = null },
                inactiveTrackAlpha = 0.22f
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTime(progress.displayPositionMs),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                )

                if (metaLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.onPrimaryContainer.copy(alpha = 0.15f),
                        contentColor = colors.onPrimaryContainer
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

                Text(
                    text = formatTime(progress.effectiveDuration),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlaybackControlsRow(
                    isPlaying = playerInfo.isPlaying,
                    isBuffering = playerInfo.isBuffering,
                    isShuffle = playerInfo.isShuffleEnabled,
                    repeatMode = playerInfo.repeatMode,
                    onPlayPause = onPlayPause,
                    onPrev = onPrevious,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    buttonHeight = 46.dp,
                    shuffleRepeatSize = 38.dp,
                    colors = colors,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        VerticalVolumeBar(
            volume = playerInfo.volume,
            isMuted = playerInfo.isMuted,
            onVolumeChange = onVolumeChange,
            onToggleMute = onToggleMute,
            colors = colors,
            modifier = Modifier.height(150.dp)
        )
    }
}
