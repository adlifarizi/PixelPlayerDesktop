package com.kayoi.pixelplayerdesktop.presentation.screens.settings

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
import com.kayoi.pixelplayerdesktop.data.database.MusicDao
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

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.JellyfinLoginDialog
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.ListenBrainzCard
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.ListenBrainzLoginDialog
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.NavidromeLoginDialog
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.ServerAccountCard
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.TelegramLoginDialog

@Composable
fun AccountsSectionContent(
    modifier: Modifier = Modifier,
    onOpenTelegramSync: () -> Unit = {},
    navidromeRepository: NavidromeRepository = koinInject(),
    jellyfinRepository: JellyfinRepository = koinInject(),
    telegramRepository: TelegramRepository = koinInject(),
    listenBrainzRepository: ListenBrainzRepository = koinInject(),
    settingsRepository: SettingsRepository = koinInject(),
    playbackStateHolder: PlaybackStateHolder = koinInject(),
    musicDao: MusicDao = koinInject()
) {
    val coroutineScope = rememberCoroutineScope()
    val settings by settingsRepository.settingsFlow.collectAsState()

    val isNavidromeLoggedIn by navidromeRepository.isLoggedInFlow.collectAsState()
    val navidromeSyncProgress by navidromeRepository.syncProgressFlow.collectAsState()

    val isJellyfinLoggedIn by jellyfinRepository.isLoggedInFlow.collectAsState()
    val isTelegramLoggedIn by telegramRepository.isLoggedInFlow.collectAsState()
    val telegramAuthState by telegramRepository.authStateFlow.collectAsState()
    val telegramSyncProgress by telegramRepository.syncProgressFlow.collectAsState()

    LaunchedEffect(Unit) {
        if (!isTelegramLoggedIn && BuildConfig.TELEGRAM_API_ID != 0 && BuildConfig.TELEGRAM_API_HASH.isNotBlank()) {
            telegramRepository.startAuth(BuildConfig.TELEGRAM_API_ID, BuildConfig.TELEGRAM_API_HASH)
        }
    }
    val jellyfinSyncProgress by jellyfinRepository.syncProgressFlow.collectAsState()

    val lbAccountState by listenBrainzRepository.accountState.collectAsState()

    var showNavidromeDialog by remember { mutableStateOf(false) }
    var showJellyfinDialog by remember { mutableStateOf(false) }
    var showTelegramDialog by remember { mutableStateOf(false) }
    var streamSongCounts by remember { mutableStateOf(Triple(0, 0, 0)) }

    LaunchedEffect(
        isNavidromeLoggedIn,
        isJellyfinLoggedIn,
        isTelegramLoggedIn,
        navidromeSyncProgress,
        jellyfinSyncProgress,
        telegramSyncProgress
    ) {
        streamSongCounts = musicDao.getStreamSongCounts()
    }
    var showListenBrainzDialog by remember { mutableStateOf(false) }
    var disconnectConfirmTarget by remember { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ServerAccountCard(
            title = "Subsonic / Navidrome",
            subtitle = if (isNavidromeLoggedIn) {
                "${settings.navidromeUsername} @ ${settings.navidromeServerUrl}"
            } else {
                "Connect to your self-hosted music server"
            },
            icon = Res.drawable.ic_navidrome,
            isConnected = isNavidromeLoggedIn,
            syncedSongCount = streamSongCounts.first,
            syncProgress = navidromeSyncProgress,
            onConnectClick = { showNavidromeDialog = true },
            onDisconnectClick = { disconnectConfirmTarget = "Navidrome" },
            onSyncClick = { coroutineScope.launch { navidromeRepository.syncLibrary() } }
        )

        ServerAccountCard(
            title = "Jellyfin",
            subtitle = if (isJellyfinLoggedIn) {
                "${settings.jellyfinUsername} @ ${settings.jellyfinServerUrl}"
            } else {
                "Connect to your Jellyfin media server"
            },
            icon = Res.drawable.ic_jellyfin,
            isConnected = isJellyfinLoggedIn,
            syncedSongCount = streamSongCounts.second,
            syncProgress = jellyfinSyncProgress,
            onConnectClick = { showJellyfinDialog = true },
            onDisconnectClick = { disconnectConfirmTarget = "Jellyfin" },
            onSyncClick = { coroutineScope.launch { jellyfinRepository.syncLibrary() } }
        )

        ServerAccountCard(
            title = "Telegram",
            subtitle = when (val state = telegramAuthState) {
                is TelegramAuthState.Ready -> "Connected as ${state.displayName}"
                else -> "Stream audio from Saved Messages or channels"
            },
            icon = Res.drawable.ic_telegram,
            isConnected = isTelegramLoggedIn,
            syncedSongCount = streamSongCounts.third,
            syncProgress = telegramSyncProgress,
            onConnectClick = {
                if (BuildConfig.TELEGRAM_API_ID != 0 && BuildConfig.TELEGRAM_API_HASH.isNotBlank()) {
                    telegramRepository.startAuth(BuildConfig.TELEGRAM_API_ID, BuildConfig.TELEGRAM_API_HASH)
                }
                showTelegramDialog = true
            },
            onDisconnectClick = { disconnectConfirmTarget = "Telegram" },
            onSyncClick = onOpenTelegramSync
        )

        ListenBrainzCard(
            accountState = lbAccountState,
            enabled = settings.listenBrainzEnabled,
            scrobbleLocal = settings.listenBrainzScrobbleLocal,
            scrobbleNavidrome = settings.listenBrainzScrobbleNavidrome,
            scrobbleJellyfin = settings.listenBrainzScrobbleJellyfin,
            onConnectClick = { showListenBrainzDialog = true },
            onDisconnectClick = { disconnectConfirmTarget = "ListenBrainz" },
            onFlushClick = { coroutineScope.launch { listenBrainzRepository.flushQueue() } },
            onToggleEnabled = { enabled ->
                coroutineScope.launch { settingsRepository.updateSettings { it.copy(listenBrainzEnabled = enabled) } }
            },
            onToggleLocal = { enabled ->
                coroutineScope.launch { settingsRepository.updateSettings { it.copy(listenBrainzScrobbleLocal = enabled) } }
            },
            onToggleNavidrome = { enabled ->
                coroutineScope.launch { settingsRepository.updateSettings { it.copy(listenBrainzScrobbleNavidrome = enabled) } }
            },
            onToggleJellyfin = { enabled ->
                coroutineScope.launch { settingsRepository.updateSettings { it.copy(listenBrainzScrobbleJellyfin = enabled) } }
            }
        )
    }

    if (showNavidromeDialog) {
        NavidromeLoginDialog(
            initialServerUrl = settings.navidromeServerUrl ?: "",
            initialUsername = settings.navidromeUsername ?: "",
            onDismiss = { showNavidromeDialog = false },
            onLogin = { url, user, pass ->
                val result = navidromeRepository.login(url, user, pass)
                if (result.isSuccess) {
                    coroutineScope.launch {
                        navidromeRepository.syncLibrary()
                    }
                }
                result
            }
        )
    }

    if (showTelegramDialog) {
        TelegramLoginDialog(
            authState = telegramAuthState,
            onDismiss = { showTelegramDialog = false },
            onStartAuth = { apiId, apiHash -> telegramRepository.startAuth(apiId, apiHash) },
            onSubmitPhone = { phone -> telegramRepository.submitPhoneNumber(phone) },
            onSubmitCode = { code -> telegramRepository.submitCode(code) },
            onSubmitPassword = { pass -> telegramRepository.submitPassword(pass) }
        )
    }

    if (showJellyfinDialog) {
        JellyfinLoginDialog(
            initialServerUrl = settings.jellyfinServerUrl ?: "",
            initialUsername = settings.jellyfinUsername ?: "",
            onDismiss = { showJellyfinDialog = false },
            onLogin = { url, user, pass ->
                val result = jellyfinRepository.login(url, user, pass)
                if (result.isSuccess) {
                    coroutineScope.launch {
                        jellyfinRepository.syncLibrary()
                    }
                }
                result
            }
        )
    }

    if (showListenBrainzDialog) {
        ListenBrainzLoginDialog(
            initialToken = settings.listenBrainzToken ?: "",
            initialServerUrl = settings.listenBrainzServerUrl ?: "",
            onDismiss = { showListenBrainzDialog = false },
            onConnect = { token, serverUrl ->
                listenBrainzRepository.connect(token, serverUrl)
            }
        )
    }

    if (disconnectConfirmTarget != null) {
        TrackDialogInput()
        val target = disconnectConfirmTarget!!
        val isStreamingServer = target == "Navidrome" || target == "Jellyfin" || target == "Telegram"
        AlertDialog(
            onDismissRequest = { disconnectConfirmTarget = null },
            icon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_automirrored_rounded_logout),
                    contentDescription = null,
                    tint = colors.error
                )
            },
            title = {
                Text(
                    text = "Disconnect $target",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (isStreamingServer) {
                        "Are you sure you want to disconnect from $target? All synced cloud songs and playlists will be removed from your library."
                    } else {
                        "Are you sure you want to disconnect from $target? Your scrobbles will no longer be submitted."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toDisconnect = target
                        disconnectConfirmTarget = null
                        coroutineScope.launch {
                            when (toDisconnect) {
                                "Navidrome" -> {
                                    if (playbackStateHolder.currentSong.value?.path?.startsWith("navidrome://") == true) {
                                        playbackStateHolder.stopPlayback()
                                    }
                                    navidromeRepository.logout()
                                }
                                "Jellyfin" -> {
                                    if (playbackStateHolder.currentSong.value?.path?.startsWith("jellyfin://") == true) {
                                        playbackStateHolder.stopPlayback()
                                    }
                                    jellyfinRepository.logout()
                                }
                                "Telegram" -> {
                                    if (playbackStateHolder.currentSong.value?.path?.startsWith("telegram://") == true) {
                                        playbackStateHolder.stopPlayback()
                                    }
                                    telegramRepository.logout()
                                }
                                "ListenBrainz" -> {
                                    listenBrainzRepository.disconnect()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error)
                ) {
                    Text("Disconnect", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { disconnectConfirmTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

