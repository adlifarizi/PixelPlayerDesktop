// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.data.network.listenbrainz.model.ListenBrainzAccountState
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_logout
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_graphic_eq
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_refresh
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_warning
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun ListenBrainzCard(
    accountState: ListenBrainzAccountState,
    enabled: Boolean,
    scrobbleLocal: Boolean,
    scrobbleNavidrome: Boolean,
    scrobbleJellyfin: Boolean,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onFlushClick: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleLocal: (Boolean) -> Unit,
    onToggleNavidrome: (Boolean) -> Unit,
    onToggleJellyfin: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isConnected = accountState.isConnected

    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val isSmallScreen = with(density) { windowInfo.containerSize.width.toDp() } < 800.dp

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isCompact = isSmallScreen || maxWidth < 640.dp

                if (isCompact) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp).padding(top = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_graphic_eq),
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Res.string.listenbrainz_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(isConnected = isConnected)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isConnected) {
                                        val pendingPart = if (accountState.pendingCount > 0) pluralStringResource(Res.plurals.listenbrainz_pending_suffix, accountState.pendingCount, accountState.pendingCount) else ""
                                        stringResource(Res.string.listenbrainz_connected_as, accountState.userName ?: stringResource(Res.string.listenbrainz_default_user), pendingPart)
                                    } else {
                                        stringResource(Res.string.listenbrainz_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        ListenBrainzActionButtons(
                            isConnected = isConnected,
                            pendingCount = accountState.pendingCount,
                            onConnectClick = onConnectClick,
                            onDisconnectClick = onDisconnectClick,
                            onFlushClick = onFlushClick,
                            isVertical = true
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_graphic_eq),
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(Res.string.listenbrainz_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusBadge(isConnected = isConnected)
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isConnected) {
                                        val pendingPart = if (accountState.pendingCount > 0) pluralStringResource(Res.plurals.listenbrainz_pending_suffix, accountState.pendingCount, accountState.pendingCount) else ""
                                        stringResource(Res.string.listenbrainz_connected_as, accountState.userName ?: stringResource(Res.string.listenbrainz_default_user), pendingPart)
                                    } else {
                                        stringResource(Res.string.listenbrainz_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ListenBrainzActionButtons(
                                isConnected = isConnected,
                                pendingCount = accountState.pendingCount,
                                onConnectClick = onConnectClick,
                                onDisconnectClick = onDisconnectClick,
                                onFlushClick = onFlushClick
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isConnected && accountState.lastError != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.errorContainer,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_warning),
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = accountState.lastError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onErrorContainer
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isConnected,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ScrobbleToggleRow(
                        title = stringResource(Res.string.listenbrainz_enable_title),
                        subtitle = stringResource(Res.string.listenbrainz_enable_subtitle),
                        checked = enabled,
                        onCheckedChange = onToggleEnabled
                    )
                    ScrobbleToggleRow(
                        title = stringResource(Res.string.listenbrainz_local_title),
                        subtitle = stringResource(Res.string.listenbrainz_local_subtitle),
                        checked = scrobbleLocal,
                        onCheckedChange = onToggleLocal
                    )
                    ScrobbleToggleRow(
                        title = stringResource(Res.string.listenbrainz_subsonic_title),
                        subtitle = stringResource(Res.string.listenbrainz_subsonic_subtitle),
                        checked = scrobbleNavidrome,
                        onCheckedChange = onToggleNavidrome
                    )
                    ScrobbleToggleRow(
                        title = stringResource(Res.string.listenbrainz_jellyfin_title),
                        subtitle = stringResource(Res.string.listenbrainz_jellyfin_subtitle),
                        checked = scrobbleJellyfin,
                        onCheckedChange = onToggleJellyfin
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(Res.string.listenbrainz_duplicate_warning),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ListenBrainzActionButtons(
    isConnected: Boolean,
    pendingCount: Int,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onFlushClick: () -> Unit,
    isVertical: Boolean = false
) {
    if (isConnected) {
        if (isVertical) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onFlushClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(painter = painterResource(Res.drawable.ic_rounded_refresh), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (pendingCount > 0) stringResource(Res.string.listenbrainz_flush_queue_count, pendingCount) else stringResource(Res.string.listenbrainz_flush_queue))
                }
                OutlinedButton(
                    onClick = onDisconnectClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(painter = painterResource(Res.drawable.ic_automirrored_rounded_logout), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.account_disconnect_action))
                }
            }
        } else {
            OutlinedButton(
                onClick = onDisconnectClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(painter = painterResource(Res.drawable.ic_automirrored_rounded_logout), contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(Res.string.account_disconnect_action))
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onFlushClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(painter = painterResource(Res.drawable.ic_rounded_refresh), contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (pendingCount > 0) stringResource(Res.string.listenbrainz_flush_queue_count, pendingCount) else stringResource(Res.string.listenbrainz_flush_queue))
            }
        }
    } else {
        Button(
            onClick = onConnectClick,
            shape = RoundedCornerShape(12.dp),
            modifier = if (isVertical) Modifier.fillMaxWidth() else Modifier
        ) {
            Text(stringResource(Res.string.listenbrainz_connect))
        }
    }
}


@Composable
internal fun ScrobbleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

