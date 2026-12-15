// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.chrome

import com.kayoi.pixelplayerdesktop.presentation.components.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopNavDestination
import com.kayoi.pixelplayerdesktop.utils.window.topBarSearchWidth

/**
 * The main window's top bar.
 *
 * It doubles as the window's title bar — the app draws its own frame — so the empty space
 * around the navigation, the search field and the queue pill is a drag area, and the window
 * controls sit at the trailing edge. The search field is the middle of a three-part row so
 * it stays centred on the window: the two side slots always share the leftover width
 * equally, which is why the field's width is capped to leave both slots their minimum.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    currentDestination: DesktopNavDestination,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    showQueueToggle: Boolean = true,
    isQueueOpen: Boolean = false,
    queueCount: Int = 0,
    onToggleQueue: () -> Unit = {},
    searchFocusRequester: FocusRequester = remember { FocusRequester() },
    onSearchFocusChange: (Boolean) -> Unit = {},
    canGoBack: Boolean = false,
    canGoForward: Boolean = false,
    onGoBack: () -> Unit = {},
    onGoForward: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var isSearchFocused by remember { mutableStateOf(false) }
    val windowChrome = LocalWindowChrome.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .windowDragArea(nativeCaption = true)
    ) {
        val availableWidth = maxWidth
        val isNarrow = availableWidth < 780.dp
        val isCompactQueue = availableWidth < 800.dp
        val horizontalPadding = if (isNarrow) 12.dp else 20.dp

        val controlsVisible = windowChrome.isAvailable && !windowChrome.isFullscreen
        val controlsWidth = if (controlsVisible) windowChrome.controlsWidth else 0.dp
        val queueWidth = if (showQueueToggle && queueCount > 0) {
            if (isCompactQueue) QUEUE_ICON_ONLY_WIDTH else QUEUE_LABELLED_WIDTH
        } else {
            0.dp
        }
        val trailingMinWidth = trailingSlotMinWidth(queueWidth, controlsWidth)

        val searchBarWidth = topBarSearchWidth(
            availableWidthDp = availableWidth.value,
            horizontalPaddingDp = horizontalPadding.value,
            leadingMinWidthDp = LEADING_SLOT_MIN_WIDTH.value,
            trailingMinWidthDp = trailingMinWidth.value
        ).dp

        val targetName = when (currentDestination) {
            DesktopNavDestination.HOME -> if (searchBarWidth >= 420.dp) stringResource(Res.string.topbar_search_home_wide) else stringResource(Res.string.topbar_search_home_narrow)
            DesktopNavDestination.SONGS -> stringResource(Res.string.library_count_songs)
            DesktopNavDestination.ALBUMS -> stringResource(Res.string.library_count_albums)
            DesktopNavDestination.ARTISTS -> stringResource(Res.string.library_count_artists)
            DesktopNavDestination.PLAYLISTS -> stringResource(Res.string.library_count_playlists)
            DesktopNavDestination.FOLDERS -> stringResource(Res.string.library_count_folders)
            DesktopNavDestination.LIKED -> stringResource(Res.string.library_count_liked_songs)
            DesktopNavDestination.SETTINGS -> stringResource(Res.string.topbar_search_settings)
        }

        val placeholder = when {
            searchBarWidth >= 260.dp -> stringResource(Res.string.topbar_search_placeholder_hotkey, targetName)
            searchBarWidth >= 180.dp -> stringResource(Res.string.topbar_search_placeholder, targetName)
            else -> stringResource(Res.string.topbar_search_placeholder_short)
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.windowInteractiveArea()) {
                    AppTooltip(
                        text = stringResource(Res.string.topbar_back_tooltip),
                        alignment = Alignment.BottomCenter,
                        offset = DpOffset(0.dp, 6.dp)
                    ) {
                        IconButton(
                            onClick = onGoBack,
                            enabled = canGoBack,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_automirrored_rounded_arrow_back),
                                contentDescription = stringResource(Res.string.topbar_back_tooltip),
                                tint = if (canGoBack) colors.onSurface else colors.onSurface.copy(alpha = 0.25f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.windowInteractiveArea()) {
                    AppTooltip(
                        text = stringResource(Res.string.topbar_forward_tooltip),
                        alignment = Alignment.BottomCenter,
                        offset = DpOffset(0.dp, 6.dp)
                    ) {
                        IconButton(
                            onClick = onGoForward,
                            enabled = canGoForward,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_automirrored_rounded_arrow_forward),
                                contentDescription = stringResource(Res.string.topbar_forward_tooltip),
                                tint = if (canGoForward) colors.onSurface else colors.onSurface.copy(alpha = 0.25f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = stringResource(currentDestination.title),
                    style = if (isNarrow) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            if (searchBarWidth > 0.dp) {
                Box(modifier = Modifier.windowInteractiveArea()) {
                    TopBarSearchField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        placeholder = placeholder,
                        width = searchBarWidth,
                        focusRequester = searchFocusRequester,
                        onFocusChange = { isFocused ->
                            isSearchFocused = isFocused
                            onSearchFocusChange(isFocused)
                        },
                        isFocused = isSearchFocused
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.windowInteractiveArea()) {
                    QueueToggleButton(
                        visible = showQueueToggle && queueCount > 0,
                        isQueueOpen = isQueueOpen,
                        queueCount = queueCount,
                        onClick = onToggleQueue,
                        showLabel = !isCompactQueue
                    )
                }

                if (controlsVisible) {
                    Spacer(modifier = Modifier.width(if (queueWidth > 0.dp) 8.dp else 0.dp))
                    Box(modifier = Modifier.windowInteractiveArea()) {
                        WindowControls(
                            compact = availableWidth < 900.dp,
                            chrome = windowChrome
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBarSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    width: Dp,
    focusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    isFocused: Boolean
) {
    val colors = MaterialTheme.colorScheme

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) colors.primary else colors.outlineVariant.copy(alpha = 0.25f),
        animationSpec = tween(150)
    )
    val backgroundColor by animateColorAsState(
        targetValue = if (isFocused) colors.surfaceContainerHighest else colors.surfaceContainerHighest.copy(alpha = 0.6f),
        animationSpec = tween(150)
    )

    Surface(
        modifier = Modifier
            .width(width)
            .height(42.dp),
        shape = RoundedCornerShape(21.dp),
        color = backgroundColor,
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_search),
                contentDescription = stringResource(Res.string.action_search),
                tint = if (isFocused) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { state -> onFocusChange(state.isFocused) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.onSurface,
                        fontSize = 13.5.sp
                    ),
                    cursorBrush = SolidColor(colors.primary)
                )
            }

            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_close),
                        contentDescription = stringResource(Res.string.action_clear_search),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/** Back/forward buttons, the gap after them and enough room for a few characters of title. */
private val LEADING_SLOT_MIN_WIDTH: Dp = 96.dp

/** Queue pill with its label, at its widest. */
private val QUEUE_LABELLED_WIDTH: Dp = 124.dp

/** Queue pill with only the icon and its badge. */
private val QUEUE_ICON_ONLY_WIDTH: Dp = 72.dp

/**
 * What the trailing slot needs before the queue pill and the window controls start to
 * collide, plus the gap that separates them when both are present.
 */
private fun trailingSlotMinWidth(queueWidth: Dp, controlsWidth: Dp): Dp {
    if (queueWidth <= 0.dp && controlsWidth <= 0.dp) return 0.dp
    val gap = if (queueWidth > 0.dp && controlsWidth > 0.dp) 8.dp else 0.dp
    return queueWidth + controlsWidth + gap
}
