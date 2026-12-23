// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.chrome

import androidx.compose.animation.animateColorAsState
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_close
import com.kayoi.pixelplayerdesktop.generated.resources.ic_window_maximize
import com.kayoi.pixelplayerdesktop.generated.resources.ic_window_minimize
import com.kayoi.pixelplayerdesktop.generated.resources.ic_window_restore
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlHeight
import com.kayoi.pixelplayerdesktop.presentation.components.HeaderControlIconSize
import com.kayoi.pixelplayerdesktop.utils.window.CaptionButton
import com.kayoi.pixelplayerdesktop.utils.window.CaptionHitAreas
import com.kayoi.pixelplayerdesktop.utils.window.WINDOW_CONTROLS_WIDTH_DP
import com.kayoi.pixelplayerdesktop.utils.window.DragStart
import com.kayoi.pixelplayerdesktop.utils.window.WindowDrag
import org.jetbrains.compose.resources.painterResource
import androidx.compose.runtime.compositionLocalOf

/**
 * The window frame's own furniture, exposed to whichever bar is on screen.
 *
 * The app draws its own title bar, so the window is undecorated and everything the OS frame
 * used to own — minimize, maximize/restore, close and moving the window — is driven from
 * Compose. Screens that sit at the top of the window (the main top bar, the setup wizard,
 * the expanded player) read this local to place [WindowControls] and to turn empty space
 * into a drag area with [windowDragArea].
 *
 * The default value is inert, so a screen composed on its own — in a preview or a test —
 * simply draws no window controls.
 */
class WindowChrome(
    /** `true` when the window is owned by the app chrome rather than the OS frame. */
    val isAvailable: Boolean = false,
    val isMaximized: Boolean = false,
    val isFullscreen: Boolean = false,
    val onMinimize: () -> Unit = {},
    val onToggleMaximize: () -> Unit = {},
    val onClose: () -> Unit = {},
    /** `null` when the window cannot be dragged, which hides every drag affordance. */
    val drag: WindowDrag? = null,
    /**
     * Where this window's caption buttons are, when the platform can treat them as real ones.
     * `null` keeps them client-drawn: clickable, but invisible to the shell.
     */
    val captionAreas: CaptionHitAreas? = null
)

val LocalWindowChrome = compositionLocalOf { WindowChrome() }

/**
 * Which bar is publishing the window's furniture right now.
 *
 * More than one bar in a window can know how to be a title bar: the main top bar and the
 * expanded player's header both draw window controls, and the expanded player is drawn over the
 * window, bar included. The one registered last owns the caption, which is why the expanded
 * player provides its own token instead of inheriting the main chrome's — otherwise the bar
 * underneath it would keep answering hit tests for pixels it no longer has.
 *
 * The default is a single shared token, so every bar that does not override it still groups
 * into one surface: the top bar, the sidebar's brand pill and the setup header are one chrome.
 */
val LocalCaptionOwner = compositionLocalOf<Any> { MainCaptionOwner }

private object MainCaptionOwner

/**
 * Turns the modified area into a window drag surface.
 *
 * The gesture only starts on space that nothing interactive has claimed: a down that a child
 * consumed (a button, the search field, the queue pill) is ignored, so clicks still land
 * where the user aimed them. Because the check is on the consumed flag rather than on the
 * child, the plain title text stays draggable. A double-click toggles maximize, matching what
 * a native title bar does.
 */
@Composable
fun Modifier.windowDragArea(
    nativeCaption: Boolean = false,
    owner: Any = LocalCaptionOwner.current
): Modifier {
    val chrome = LocalWindowChrome.current
    val drag = chrome.drag ?: return this
    val areas = chrome.captionAreas
    val onDoubleClick by rememberUpdatedState(chrome.onToggleMaximize)

    // On a window whose frame answers non-client hit tests, the drag belongs to the shell: the
    // region is published, the procedure reports it as a caption, and Windows runs the move
    // loop — snap previews, layouts flyout and double-click maximize included. Compose never
    // sees those points, so there is no gesture to install.
    if (nativeCaption && areas != null) {
        val key = remember { Any() }
        DisposableEffect(owner, key) {
            onDispose { areas.removeDragRegion(owner, key) }
        }
        return this.onGloballyPositioned { areas.setDragRegion(owner, key, it.boundsInWindow()) }
    }

    return this.pointerInput(drag) {
        var lastTapUptime = 0L
        var lastTapPosition = Offset.Zero
        awaitPointerEventScope {
            while (true) {
                val down = awaitFirstDown(requireUnconsumed = true)
                var travelled = Offset.Zero
                var isDragging = false

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break

                    if (change.pressed) {
                        travelled += change.positionChange()
                        if (!isDragging) {
                            if (travelled.getDistance() <= viewConfiguration.touchSlop) continue
                            when (drag.begin()) {
                                // A fullscreen window stays pinned; the double-click below is
                                // how it gets restored.
                                DragStart.Refused -> break

                                // The window manager owns the pointer grab for the rest of the
                                // gesture and consumes the release, so stop following this
                                // pointer and wait for the next press instead of waiting for a
                                // release that will never arrive.
                                DragStart.Native -> {
                                    drag.end()
                                    lastTapUptime = 0L
                                    change.consume()
                                    break
                                }

                                DragStart.Managed -> isDragging = true
                            }
                        }
                        change.consume()
                        drag.update()
                    } else {
                        if (isDragging) {
                            change.consume()
                            drag.end()
                        } else {
                            val uptime = change.uptimeMillis
                            val isDoubleTap =
                                lastTapUptime != 0L &&
                                    uptime - lastTapUptime <= viewConfiguration.doubleTapTimeoutMillis &&
                                    (down.position - lastTapPosition).getDistance() <= viewConfiguration.touchSlop * 2f
                            if (isDoubleTap) {
                                lastTapUptime = 0L
                                onDoubleClick()
                            } else {
                                lastTapUptime = uptime
                                lastTapPosition = down.position
                            }
                        }
                        break
                    }
                }
            }
        }
    }
}

/**
 * Marks a control that sits inside a drag region and must keep its own clicks.
 *
 * The shell decides from geometry alone, so a search field drawn on top of the caption row
 * would be swallowed by it. Publishing the control's bounds carves it back out.
 */
@Composable
fun Modifier.windowInteractiveArea(owner: Any = LocalCaptionOwner.current): Modifier {
    val areas = LocalWindowChrome.current.captionAreas ?: return this
    val key = remember { Any() }
    DisposableEffect(owner, key) {
        onDispose { areas.removeExclusion(owner, key) }
    }
    return this.onGloballyPositioned { areas.setExclusion(owner, key, it.boundsInWindow()) }
}

/**
 * The colours a [WindowControls] pill draws with.
 *
 * Two presets exist because the pill appears in two very different places: on a normal bar it
 * is theme furniture and has to follow the Material palette, while over album art it has to
 * stay legible against a colour it knows nothing about. The second case therefore uses a dark
 * scrim and white glyphs instead of theme tokens, which is what keeps it readable on any
 * artwork rather than turning grey on top of it.
 */
private class ControlPalette(
    val shell: Color,
    val hover: Color,
    val glyph: Color,
    val glyphActive: Color,
    val destructiveHover: Color,
    val destructiveGlyph: Color
)

private fun themeControlPalette(colors: ColorScheme) = ControlPalette(
    shell = colors.surfaceContainerHighest.copy(alpha = 0.55f),
    hover = colors.onSurface.copy(alpha = 0.10f),
    glyph = colors.onSurfaceVariant,
    glyphActive = colors.onSurface,
    destructiveHover = colors.error,
    destructiveGlyph = colors.onError
)

private val mediaControlPalette = ControlPalette(
    shell = Color.Black.copy(alpha = 0.42f),
    hover = Color.White.copy(alpha = 0.20f),
    glyph = Color.White.copy(alpha = 0.90f),
    glyphActive = Color.White,
    destructiveHover = Color(0xFFC93C3C),
    destructiveGlyph = Color.White
)

private val WindowControlPillPadding = 3.dp
private val WindowControlGap = 2.dp
private val WindowControlButtonSize = HeaderControlHeight - WindowControlPillPadding * 2

/**
 * Minimize / close, and maximize where the window has a maximized state.
 *
 * The pill groups the actions on a tonal container so they read as window furniture rather
 * than as another app action, and their state is expressed with M3 state layers: reduce and
 * maximize tint on `onSurface` over a translucent surface layer, close becomes a solid error
 * container. Hidden while the window is fullscreen, where the frame has no bounds to control.
 *
 * @param includeMaximize `false` for a window that cannot be maximized — the mini player. A
 *        restore button there would be a control with no state to act on, which is worse than
 *        not drawing it at all.
 * @param onMedia draws the pill over album art with the scrim palette instead of the theme's.
 */
@Composable
fun WindowControls(
    modifier: Modifier = Modifier,
    chrome: WindowChrome = LocalWindowChrome.current,
    includeMaximize: Boolean = true,
    onMedia: Boolean = false,
    owner: Any = LocalCaptionOwner.current
) {
    if (!chrome.isAvailable || chrome.isFullscreen) return

    val palette = if (onMedia) mediaControlPalette else themeControlPalette(MaterialTheme.colorScheme)
    val areas = chrome.captionAreas

    // The rects belong to whoever draws the bar: once this one leaves the composition (another
    // screen took the top edge, or the window closed) its points must stop answering as caption.
    // Only this bar's buttons are dropped — the bar underneath may be publishing its own, and a
    // blanket clear would take those with it.
    DisposableEffect(areas, owner) {
        onDispose { areas?.removeButtons(owner) }
    }

    Surface(
        modifier = modifier.height(HeaderControlHeight),
        shape = CircleShape,
        color = palette.shell,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(WindowControlPillPadding),
            horizontalArrangement = Arrangement.spacedBy(WindowControlGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WindowControlButton(
                painter = painterResource(Res.drawable.ic_window_minimize),
                contentDescription = stringResource(Res.string.action_minimize),
                buttonSize = WindowControlButtonSize,
                glyphSize = HeaderControlIconSize,
                onClick = chrome.onMinimize,
                palette = palette,
                captionButton = CaptionButton.Minimize,
                areas = areas,
                owner = owner
            )
            if (includeMaximize) {
                WindowControlButton(
                    painter = painterResource(
                        if (chrome.isMaximized) Res.drawable.ic_window_restore else Res.drawable.ic_window_maximize
                    ),
                    contentDescription = if (chrome.isMaximized) stringResource(Res.string.window_restore_cd) else stringResource(Res.string.window_maximize_cd),
                    buttonSize = WindowControlButtonSize,
                    glyphSize = HeaderControlIconSize,
                    onClick = chrome.onToggleMaximize,
                    palette = palette,
                    captionButton = CaptionButton.Maximize,
                    areas = areas,
                    owner = owner
                )
            }
            WindowControlButton(
                painter = painterResource(Res.drawable.ic_rounded_close),
                contentDescription = stringResource(Res.string.action_close),
                buttonSize = WindowControlButtonSize,
                glyphSize = HeaderControlIconSize,
                onClick = chrome.onClose,
                destructive = true,
                palette = palette,
                captionButton = CaptionButton.Close,
                areas = areas,
                owner = owner
            )
        }
    }
}

@Composable
private fun WindowControlButton(
    painter: Painter,
    contentDescription: String,
    buttonSize: Dp,
    glyphSize: Dp,
    onClick: () -> Unit,
    palette: ControlPalette,
    destructive: Boolean = false,
    captionButton: CaptionButton? = null,
    areas: CaptionHitAreas? = null,
    owner: Any = LocalCaptionOwner.current
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    // A point on a caption button is non-client to the shell, so Compose never sees the
    // pointer there; the window procedure publishes the hover instead.
    val isNativeHovered = captionButton != null && areas?.hovered == captionButton
    val isActive = isHovered || isPressed || isNativeHovered

    val containerColor by animateColorAsState(
        targetValue = when {
            destructive && isActive -> palette.destructiveHover
            isActive -> palette.hover
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 140),
        label = "windowControlContainer"
    )
    val glyphColor by animateColorAsState(
        targetValue = when {
            destructive && isActive -> palette.destructiveGlyph
            isActive -> palette.glyphActive
            else -> palette.glyph
        },
        animationSpec = tween(durationMillis = 140),
        label = "windowControlGlyph"
    )

    AppTooltip(
        text = contentDescription,
        alignment = Alignment.BottomCenter,
        offset = DpOffset(0.dp, 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(buttonSize)
                .onGloballyPositioned { coordinates ->
                    if (captionButton != null) areas?.set(owner, captionButton, coordinates.boundsInWindow())
                }
                .clip(CircleShape)
                .background(containerColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                tint = glyphColor,
                modifier = Modifier.size(glyphSize)
            )
        }
    }
}

/** Width the top bar has to reserve for [WindowControls], or `0.dp` when it is not drawn. */
val WindowChrome.controlsWidth: Dp
    get() = if (isAvailable && !isFullscreen) WINDOW_CONTROLS_WIDTH_DP.dp else 0.dp
