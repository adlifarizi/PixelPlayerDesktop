// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.miniplayer

import com.kayoi.pixelplayerdesktop.presentation.components.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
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
import com.kayoi.pixelplayerdesktop.generated.resources.ic_lyrics
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_favorite
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_favorite_border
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
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.screens.player.LyricsView
import com.kayoi.pixelplayerdesktop.presentation.screens.player.PlaybackControlsRow
import com.kayoi.pixelplayerdesktop.presentation.screens.player.VerticalVolumeBar
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.LocalPixelPlayerDarkTheme
import com.kayoi.pixelplayerdesktop.ui.theme.PixelPlayerTheme
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.DynamicColorProcessor
import com.kayoi.pixelplayerdesktop.utils.audio.AudioMetaUtils
import com.kayoi.pixelplayerdesktop.utils.window.drawerRevealHeightPx

@Composable
fun MiniPlayerWindowView(
    viewModel: PlayerViewModel,
    isAlwaysOnTop: Boolean,
    onToggleAlwaysOnTop: () -> Unit,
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
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()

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
                    playbackSpeed = playbackSpeed,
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

internal class MiniPlayerProgress(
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


@Composable
internal fun rememberMiniPlayerProgress(
    playerInfo: PlayerInfo,
    currentPositionMs: Long,
    scrubFraction: Float?
): MiniPlayerProgress = remember(playerInfo.totalDurationMs, currentPositionMs, scrubFraction) {
    MiniPlayerProgress(playerInfo.totalDurationMs, currentPositionMs, scrubFraction)
}

