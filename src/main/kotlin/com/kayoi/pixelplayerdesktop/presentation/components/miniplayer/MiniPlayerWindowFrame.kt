// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.miniplayer

import com.kayoi.pixelplayerdesktop.presentation.components.chrome.LocalWindowActive
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.LocalWindowChrome
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.LocalWindowMinimized
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.WindowChrome
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.WindowControls
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.windowDragArea

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.utils.window.MINI_PLAYER_CLOSED_HEIGHT_DP
import com.kayoi.pixelplayerdesktop.utils.window.MINI_PLAYER_WINDOW_CONTROLS_MARGIN_DP
import com.kayoi.pixelplayerdesktop.utils.window.miniPlayerDragStripHeightDp
import com.kayoi.pixelplayerdesktop.utils.window.miniPlayerWindowControlsFit

/**
 * The mini player window's own frame, wrapped around [MiniPlayerWindowView].
 *
 * The mini window can drop its OS decoration the same way the main window did, but it has no
 * title bar to turn into one: the bar fills the window from its first dp. So the frame adds the
 * two pieces of window furniture the bar cannot hold, both as overlays on the bar's top edge:
 *
 *  - a slim drag strip, so the whole window can be moved from its top edge, and
 *  - the [WindowControls] pill at the top-end, revealed once the pointer is over the
 *    window (or a control inside it has focus) and only where the bar has no buttons of its
 *    own at that edge.
 *
 * Both are drawn over the content, never above it: the frame adds no height, so the size
 * contract in `MiniPlayerWindowMetrics` — the closed height, the drawer height, the bar's
 * content height — keeps meaning exactly what it meant before. The mini player's own buttons
 * (lyrics, always-on-top) and its reduce/close are untouched and stay where the bar puts them.
 *
 * Wiring, from the mini window's content:
 * ```
 * Window(..., decoration = WindowDecoration.Undecorated(resizerThickness = 6.dp)) {
 *     CompositionLocalProvider(
 *         LocalWindowChrome provides miniWindowChrome,   // minimize / close / drag
 *         LocalWindowMinimized provides miniWindowState.isMinimized,
 *         LocalWindowActive provides isMiniWindowActive
 *     ) {
 *         MiniPlayerWindowFrame(
 *             barHeight = barHeightDp.dp,
 *             barHasTrailingActions = !isArtworkTier
 *         ) {
 *             MiniPlayerWindowView(...)
 *         }
 *     }
 * }
 * ```
 *
 * @param barHeight the height of the bar the strip overlays, in the same units the size
 *        contract uses ([com.kayoi.pixelplayerdesktop.utils.miniPlayerBarContentHeightDp]).
 * @param barHasTrailingActions `true` when the content already draws its own buttons in the
 *        bar's top row — the standard and wide tiers do (favorite, lyrics, always-on-top, and
 *        the window's own reduce/close). The frame then leaves that edge alone instead of
 *        covering them; the artwork tier has an empty top edge, so it keeps the default.
 * @param chrome the mini window's own frame actions. Defaults to [LocalWindowChrome], which the
 *        mini window's composition has to provide: the default value is inert and draws nothing.
 */
@Composable
fun MiniPlayerWindowFrame(
    modifier: Modifier = Modifier,
    barHeight: Dp = MINI_PLAYER_CLOSED_HEIGHT_DP.dp,
    barHasTrailingActions: Boolean = false,
    chrome: WindowChrome = LocalWindowChrome.current,
    content: @Composable () -> Unit
) {
    val isMinimized = LocalWindowMinimized.current
    val isWindowActive = LocalWindowActive.current

    // Hover is tracked on the frame rather than on the controls: the pill sits on the bar's top
    // edge, so moving the pointer up there has to reveal it before it can be hovered. Focus is
    // tracked on the pill itself, not on the frame: everything in the bar is focusable, so a
    // frame-wide check would pin the controls open after any click anywhere in the window.
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    var isControlsFocused by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .hoverable(hoverSource)
    ) {
        content()

        val stripHeight = miniPlayerDragStripHeightDp(barHeight.value).dp
        // The pill is an affordance, not furniture: it appears while the pointer is on the
        // window (or a control in it holds focus) and leaves the artwork alone the rest of the
        // time. Leaving it always drawn put a grey capsule over the cover, which is both noise
        // and — since it used the app palette — the wrong colour for the artwork under it.
        val controlsAvailable = chrome.isAvailable &&
            !chrome.isFullscreen &&
            miniPlayerWindowControlsFit(
                windowWidthDp = maxWidth.value,
                barHasTrailingActions = barHasTrailingActions
            )
        val isEngaged = isHovered || isControlsFocused
        val controlsVisible = controlsAvailable && isEngaged

        // A sibling of the content, not a row inside it: it lies over the bar's top edge and
        // takes no height from the window. A press that starts here is a window drag (or a
        // double-click, which also toggles maximize), which is why the band must not be used
        // for anything underneath it.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stripHeight)
                .windowDragArea()
        )

        MiniPlayerDragHint(
            isMinimized = isMinimized,
            isWindowActive = isWindowActive,
            isHovered = isHovered,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Composed after the strip so the pill is the topmost thing on the edge: pressing a
        // window control must not start a drag.
        MiniPlayerWindowControlsReveal(
            visible = controlsVisible,
            chrome = chrome,
            onFocusWithinChange = { isControlsFocused = it },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    top = MINI_PLAYER_WINDOW_CONTROLS_MARGIN_DP.dp,
                    end = MINI_PLAYER_WINDOW_CONTROLS_MARGIN_DP.dp
                )
        )
    }
}

/**
 * The frame's only idle animation: a slow breath on the grab handle, so a bar with no title
 * text still says it can be dragged.
 *
 * The breath pauses while the window is inactive or minimized — nothing is on screen to hint at,
 * and the rest of the app's idle animations pause the same way — and fades out while the pointer
 * is over the window, where the revealed window controls are the better affordance for the same
 * edge.
 */
@Composable
private fun MiniPlayerDragHint(
    isMinimized: Boolean,
    isWindowActive: Boolean,
    isHovered: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shouldBreathe = isWindowActive && !isMinimized && !isHovered
    var breathe by remember { mutableFloatStateOf(DRAG_HINT_ALPHA_PEAK) }

    LaunchedEffect(shouldBreathe) {
        if (!shouldBreathe) return@LaunchedEffect
        val speed = (DRAG_HINT_ALPHA_PEAK - DRAG_HINT_ALPHA_RESTING) /
            DRAG_HINT_BREATHE_MS.toFloat()
        var direction = -1f
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val dtMs = (frameNanos - lastFrameNanos) / 1_000_000f
            lastFrameNanos = frameNanos
            val next = breathe + direction * speed * dtMs
            when {
                next <= DRAG_HINT_ALPHA_RESTING -> {
                    breathe = DRAG_HINT_ALPHA_RESTING
                    direction = 1f
                }
                next >= DRAG_HINT_ALPHA_PEAK -> {
                    breathe = DRAG_HINT_ALPHA_PEAK
                    direction = -1f
                }
                else -> breathe = next
            }
        }
    }

    val hintAlpha by animateFloatAsState(
        targetValue = if (isHovered || isMinimized) 0f else breathe,
        animationSpec = tween(durationMillis = REVEAL_MS, easing = FastOutSlowInEasing),
        label = "miniPlayerDragHintAlpha"
    )

    Box(
        modifier = modifier
            .padding(top = DRAG_HINT_TOP_PADDING)
            .size(width = DRAG_HINT_WIDTH, height = DRAG_HINT_HEIGHT)
            .alpha(hintAlpha)
            .clip(RoundedCornerShape(percent = 50))
            // The bar is painted with primaryContainer, so its on-colour is what reads on it in
            // either palette. Taken from the theme rather than from the album-art scheme the bar
            // may override, so the frame follows the Material You palette it is composed in.
            .background(colors.onPrimaryContainer.copy(alpha = DRAG_HINT_ALPHA_ON_BAR))
    )
}

/**
 * Fades and scales the compact window controls in on the bar's top edge.
 *
 * The motion is the app's tooltip motion ([com.kayoi.pixelplayerdesktop.presentation.components.library.AppTooltip]):
 * a short tween plus a small scale, in a little faster than it leaves, so the pill reads as a
 * layer on the artwork rather than as a layout change. Nothing is composed while it is hidden,
 * so the edge underneath keeps receiving its own clicks.
 *
 * The pill carries only reduce and close: the mini window has no maximized state, so the
 * restore button the main window's pill draws would be a control with nothing to act on.
 *
 * [onFocusWithinChange] reports whether a control inside the pill holds focus, which keeps it
 * revealed for a keyboard user after the pointer has moved away. It is reset on dispose,
 * because leaving the composition is the one way focus can leave the pill without an event.
 */
@Composable
private fun MiniPlayerWindowControlsReveal(
    visible: Boolean,
    chrome: WindowChrome,
    onFocusWithinChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(REVEAL_MS)) +
            scaleIn(
                initialScale = 0.92f,
                animationSpec = tween(REVEAL_MS, easing = FastOutSlowInEasing)
            ),
        exit = fadeOut(tween(HIDE_MS)) +
            scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(HIDE_MS, easing = FastOutSlowInEasing)
            ),
        label = "miniPlayerWindowControls"
    ) {
        val onFocusChange by rememberUpdatedState(onFocusWithinChange)
        DisposableEffect(Unit) {
            onDispose { onFocusChange(false) }
        }

        Box(modifier = Modifier.onFocusChanged { onFocusChange(it.hasFocus) }) {
            // On the artwork palette: with minimize and close only, the pill is 68 dp wide
            // rather than the 100 dp the fit check budgets for, which over-reserves space.
            WindowControls(includeMaximize = false, onMedia = true, chrome = chrome)
        }
    }
}

/** Reveal duration, matching the app's tooltip fade in. */
private const val REVEAL_MS = 160

/** Dismiss duration, matching the app's tooltip fade out. */
private const val HIDE_MS = 140

private val DRAG_HINT_WIDTH = 28.dp
private val DRAG_HINT_HEIGHT = 3.dp
private val DRAG_HINT_TOP_PADDING = 6.dp

/** How opaque the handle is at the bottom and the top of its breath. */
private const val DRAG_HINT_ALPHA_RESTING = 0.28f
private const val DRAG_HINT_ALPHA_PEAK = 0.55f

/** Alpha of the handle's own colour on the bar; the breath modulates the layer above it. */
private const val DRAG_HINT_ALPHA_ON_BAR = 0.85f

private const val DRAG_HINT_BREATHE_MS = 1800
