// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.BuildConfig
import com.kayoi.pixelplayerdesktop.data.database.MusicDao
import com.kayoi.pixelplayerdesktop.domain.repository.JellyfinRepository
import com.kayoi.pixelplayerdesktop.domain.repository.ListenBrainzRepository
import com.kayoi.pixelplayerdesktop.domain.repository.NavidromeRepository
import com.kayoi.pixelplayerdesktop.domain.repository.SettingsRepository
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramAuthState
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramRepository
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_automirrored_rounded_logout
import com.kayoi.pixelplayerdesktop.generated.resources.ic_jellyfin
import com.kayoi.pixelplayerdesktop.generated.resources.ic_navidrome
import com.kayoi.pixelplayerdesktop.generated.resources.ic_telegram
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.JellyfinLoginDialog
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.ListenBrainzCard
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.ListenBrainzLoginDialog
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.NavidromeLoginDialog
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.ServerAccountCard
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts.TelegramLoginDialog
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlaybackStateHolder
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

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
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(Res.string.accounts_section_streaming),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ServerAccountCard(
            title = stringResource(Res.string.account_navidrome_title),
            subtitle = if (isNavidromeLoggedIn) {
                stringResource(Res.string.account_user_at_server, settings.navidromeUsername ?: "", settings.navidromeServerUrl ?: "")
            } else {
                stringResource(Res.string.account_navidrome_subtitle)
            },
            icon = Res.drawable.ic_navidrome,
            isConnected = isNavidromeLoggedIn,
            syncedSongCount = streamSongCounts.first,
            syncProgress = navidromeSyncProgress,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
            onConnectClick = { showNavidromeDialog = true },
            onDisconnectClick = { disconnectConfirmTarget = "Navidrome" },
            onSyncClick = { coroutineScope.launch { navidromeRepository.syncLibrary() } }
        )

        ServerAccountCard(
            title = stringResource(Res.string.account_jellyfin_title),
            subtitle = if (isJellyfinLoggedIn) {
                stringResource(Res.string.account_user_at_server, settings.jellyfinUsername ?: "", settings.jellyfinServerUrl ?: "")
            } else {
                stringResource(Res.string.account_jellyfin_subtitle)
            },
            icon = Res.drawable.ic_jellyfin,
            isConnected = isJellyfinLoggedIn,
            syncedSongCount = streamSongCounts.second,
            syncProgress = jellyfinSyncProgress,
            shape = RoundedCornerShape(6.dp),
            onConnectClick = { showJellyfinDialog = true },
            onDisconnectClick = { disconnectConfirmTarget = "Jellyfin" },
            onSyncClick = { coroutineScope.launch { jellyfinRepository.syncLibrary() } }
        )

        ServerAccountCard(
            title = stringResource(Res.string.account_telegram_title),
            subtitle = when (val state = telegramAuthState) {
                is TelegramAuthState.Ready -> stringResource(Res.string.account_telegram_connected_as, state.displayName)
                else -> stringResource(Res.string.account_telegram_subtitle)
            },
            icon = Res.drawable.ic_telegram,
            isConnected = isTelegramLoggedIn,
            syncedSongCount = streamSongCounts.third,
            syncProgress = telegramSyncProgress,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
            onConnectClick = {
                if (BuildConfig.TELEGRAM_API_ID != 0 && BuildConfig.TELEGRAM_API_HASH.isNotBlank()) {
                    telegramRepository.startAuth(BuildConfig.TELEGRAM_API_ID, BuildConfig.TELEGRAM_API_HASH)
                }
                showTelegramDialog = true
            },
            onDisconnectClick = { disconnectConfirmTarget = "Telegram" },
            onSyncClick = onOpenTelegramSync
        )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(Res.string.accounts_section_scrobbling),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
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
                    text = stringResource(Res.string.account_disconnect_title, target),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (isStreamingServer) {
                        stringResource(Res.string.account_disconnect_server_message, target)
                    } else {
                        stringResource(Res.string.account_disconnect_scrobble_message, target)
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
                    Text(stringResource(Res.string.account_disconnect_action), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { disconnectConfirmTarget = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            }
        )
    }
}

