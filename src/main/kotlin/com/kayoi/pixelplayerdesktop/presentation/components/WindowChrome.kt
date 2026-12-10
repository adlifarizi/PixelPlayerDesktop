package com.kayoi.pixelplayerdesktop.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_close
import com.kayoi.pixelplayerdesktop.generated.resources.ic_window_maximize
import com.kayoi.pixelplayerdesktop.generated.resources.ic_window_minimize
import com.kayoi.pixelplayerdesktop.generated.resources.ic_window_restore
import com.kayoi.pixelplayerdesktop.presentation.components.subcomps.AppTooltip
import com.kayoi.pixelplayerdesktop.utils.WINDOW_CONTROLS_WIDTH_DP
import com.kayoi.pixelplayerdesktop.utils.DragStart
import com.kayoi.pixelplayerdesktop.utils.WindowDrag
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
    val drag: WindowDrag? = null
)

val LocalWindowChrome = compositionLocalOf { WindowChrome() }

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
fun Modifier.windowDragArea(): Modifier {
    val chrome = LocalWindowChrome.current
    val drag = chrome.drag ?: return this
    val onDoubleClick by rememberUpdatedState(chrome.onToggleMaximize)

    return this.pointerInput(drag) {
        var lastTapUptime = 0L
        var lastTapPosition = Offset.Zero
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            var travelled = Offset.Zero
            var isDragging = false
            var isNativeDragging = false

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break

                if (change.pressed) {
                    if (isNativeDragging) continue
                    travelled += change.positionChange()
                    if (!isDragging) {
                        if (travelled.getDistance() <= viewConfiguration.touchSlop) continue
                        when (drag.begin()) {
                            // A fullscreen window stays pinned; the double-click below is how
                            // it gets restored.
                            DragStart.Refused -> break

                            // The window manager ran the drag itself, snap previews included,
                            // and returned once the button was released. Wait for that release
                            // so the gesture ends the way every other one does.
                            DragStart.Native -> {
                                drag.end()
                                isNativeDragging = true
                                continue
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
                    } else if (!isNativeDragging) {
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

/**
 * Minimize / maximize / close, drawn as a Material 3 expressive pill.
 *
 * The pill groups the three actions on a tonal container so they read as window furniture
 * rather than as another app action, and their state is expressed with M3 state layers:
 * reduce and maximize tint on `onSurface` over a translucent surface layer, close becomes a
 * solid error container. Hidden while the window is fullscreen, where the frame has no
 * bounds to control.
 */
@Composable
fun WindowControls(
    modifier: Modifier = Modifier,
    chrome: WindowChrome = LocalWindowChrome.current,
    compact: Boolean = false
) {
    if (!chrome.isAvailable || chrome.isFullscreen) return

    val colors = MaterialTheme.colorScheme
    val buttonSize = if (compact) 28.dp else 30.dp
    val glyphSize = if (compact) 14.dp else 15.dp

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.surfaceContainerHighest.copy(alpha = 0.55f),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WindowControlButton(
                painter = painterResource(Res.drawable.ic_window_minimize),
                contentDescription = "Minimize",
                buttonSize = buttonSize,
                glyphSize = glyphSize,
                onClick = chrome.onMinimize
            )
            WindowControlButton(
                painter = painterResource(
                    if (chrome.isMaximized) Res.drawable.ic_window_restore else Res.drawable.ic_window_maximize
                ),
                contentDescription = if (chrome.isMaximized) "Restore" else "Maximize",
                buttonSize = buttonSize,
                glyphSize = glyphSize,
                onClick = chrome.onToggleMaximize
            )
            WindowControlButton(
                painter = painterResource(Res.drawable.ic_rounded_close),
                contentDescription = "Close",
                buttonSize = buttonSize,
                glyphSize = glyphSize,
                onClick = chrome.onClose,
                destructive = true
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
    destructive: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isActive = isHovered || isPressed

    val containerColor by animateColorAsState(
        targetValue = when {
            destructive && isActive -> colors.error
            isActive -> colors.onSurface.copy(alpha = 0.10f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 140),
        label = "windowControlContainer"
    )
    val glyphColor by animateColorAsState(
        targetValue = when {
            destructive && isActive -> colors.onError
            isActive -> colors.onSurface
            else -> colors.onSurfaceVariant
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
