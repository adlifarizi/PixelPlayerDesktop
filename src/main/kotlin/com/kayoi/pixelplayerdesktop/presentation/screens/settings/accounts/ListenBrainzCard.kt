package com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts

import com.kayoi.pixelplayerdesktop.generated.resources.ic_jellyfin
import com.kayoi.pixelplayerdesktop.generated.resources.ic_navidrome
import com.kayoi.pixelplayerdesktop.generated.resources.ic_telegram
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_logout
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_graphic_eq
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_refresh
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_sync
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_warning
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.BuildConfig
import com.kayoi.pixelplayerdesktop.data.network.listenbrainz.model.ListenBrainzAccountState
import com.kayoi.pixelplayerdesktop.domain.repository.JellyfinRepository
import com.kayoi.pixelplayerdesktop.domain.repository.ListenBrainzRepository
import com.kayoi.pixelplayerdesktop.domain.repository.NavidromeRepository
import com.kayoi.pixelplayerdesktop.domain.repository.SettingsRepository
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramAuthState
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramRepository
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveCircularProgressIndicator
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.components.trackInputFocus
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlaybackStateHolder
import kotlinx.coroutines.launch
import org.koin.compose.koinInject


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
                                    text = "ListenBrainz",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(isConnected = isConnected)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isConnected) {
                                        val pendingPart = if (accountState.pendingCount > 0) " • ${accountState.pendingCount} pending" else ""
                                        "Connected as @${accountState.userName ?: "User"}$pendingPart"
                                    } else {
                                        "Scrobble your listening history to ListenBrainz or custom Maloja"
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
                                        text = "ListenBrainz",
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
                                        val pendingPart = if (accountState.pendingCount > 0) " • ${accountState.pendingCount} pending" else ""
                                        "Connected as @${accountState.userName ?: "User"}$pendingPart"
                                    } else {
                                        "Scrobble your listening history to ListenBrainz or custom Maloja"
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
                        title = "Enable Scrobbling",
                        subtitle = "Submit playback sessions to your ListenBrainz account",
                        checked = enabled,
                        onCheckedChange = onToggleEnabled
                    )
                    ScrobbleToggleRow(
                        title = "Scrobble local files",
                        subtitle = "Record listens from your local music collection",
                        checked = scrobbleLocal,
                        onCheckedChange = onToggleLocal
                    )
                    ScrobbleToggleRow(
                        title = "Scrobble Subsonic streaming",
                        subtitle = "Record listens streamed from Navidrome/Subsonic",
                        checked = scrobbleNavidrome,
                        onCheckedChange = onToggleNavidrome
                    )
                    ScrobbleToggleRow(
                        title = "Scrobble Jellyfin streaming",
                        subtitle = "Record listens streamed from Jellyfin",
                        checked = scrobbleJellyfin,
                        onCheckedChange = onToggleJellyfin
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "If your server already scrobbles to ListenBrainz, turn that source off here to avoid duplicate listens.",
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
                    Text(if (pendingCount > 0) "Flush Queue ($pendingCount)" else "Flush Queue")
                }
                OutlinedButton(
                    onClick = onDisconnectClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(painter = painterResource(Res.drawable.ic_automirrored_rounded_logout), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Disconnect")
                }
            }
        } else {
            OutlinedButton(
                onClick = onDisconnectClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(painter = painterResource(Res.drawable.ic_automirrored_rounded_logout), contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Disconnect")
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onFlushClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(painter = painterResource(Res.drawable.ic_rounded_refresh), contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (pendingCount > 0) "Flush Queue ($pendingCount)" else "Flush Queue")
            }
        }
    } else {
        Button(
            onClick = onConnectClick,
            shape = RoundedCornerShape(12.dp),
            modifier = if (isVertical) Modifier.fillMaxWidth() else Modifier
        ) {
            Text("Connect ListenBrainz")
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

