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
internal fun ServerAccountCard(
    title: String,
    subtitle: String,
    icon: DrawableResource,
    isConnected: Boolean,
    syncedSongCount: Int? = null,
    syncProgress: Pair<Float, String>?,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onSyncClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val displaySubtitle = if (isConnected && syncedSongCount != null && syncedSongCount > 0) {
        "$subtitle • $syncedSongCount songs synced"
    } else {
        subtitle
    }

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
                                    painter = painterResource(icon),
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(isConnected = isConnected)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = displaySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        ServerActionButtons(
                            isConnected = isConnected,
                            syncProgress = syncProgress,
                            onConnectClick = onConnectClick,
                            onDisconnectClick = onDisconnectClick,
                            onSyncClick = onSyncClick,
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
                                    painter = painterResource(icon),
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusBadge(isConnected = isConnected)
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = displaySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ServerActionButtons(
                                isConnected = isConnected,
                                syncProgress = syncProgress,
                                onConnectClick = onConnectClick,
                                onDisconnectClick = onDisconnectClick,
                                onSyncClick = onSyncClick
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = syncProgress != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                if (syncProgress != null) {
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        LinearProgressIndicator(
                            progress = { syncProgress.first },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            strokeCap = StrokeCap.Round,
                            gapSize = 4.dp,
                            trackColor = colors.surfaceContainerHighest
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = syncProgress.second,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ServerActionButtons(
    isConnected: Boolean,
    syncedSongCount: Int? = null,
    syncProgress: Pair<Float, String>?,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onSyncClick: () -> Unit,
    isVertical: Boolean = false
) {
    if (isConnected) {
        if (isVertical) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSyncClick,
                    enabled = syncProgress == null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (syncProgress != null) {
                        ExpressiveCircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(painter = painterResource(Res.drawable.ic_rounded_sync), contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (syncProgress != null) "Syncing…" else "Sync Library")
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
            Button(
                onClick = onSyncClick,
                enabled = syncProgress == null,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (syncProgress != null) {
                    ExpressiveCircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(painter = painterResource(Res.drawable.ic_rounded_sync), contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (syncProgress != null) "Syncing…" else "Sync Library")
            }
        }
    } else {
        Button(
            onClick = onConnectClick,
            shape = RoundedCornerShape(12.dp),
            modifier = if (isVertical) Modifier.fillMaxWidth() else Modifier
        ) {
            Text("Connect Server")
        }
    }
}

@Composable
internal fun StatusBadge(isConnected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val bgColor = if (isConnected) colors.primaryContainer else colors.surfaceContainerHighest
    val textColor = if (isConnected) colors.onPrimaryContainer else colors.onSurfaceVariant

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (isConnected) "Connected" else "Disconnected",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

