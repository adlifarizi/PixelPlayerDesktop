// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts

import com.kayoi.pixelplayerdesktop.presentation.screens.settings.*

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.domain.repository.SettingsRepository
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramRepository
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_add
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_delete
import com.kayoi.pixelplayerdesktop.generated.resources.ic_rounded_sync
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveCircularProgressIndicator
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import com.kayoi.pixelplayerdesktop.presentation.components.trackInputFocus
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.SettingsHeader
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

@Composable
fun TelegramSyncDetailScreen(
    telegramRepository: TelegramRepository = koinInject(),
    settingsRepository: SettingsRepository = koinInject()
) {
    val scope = rememberCoroutineScope()
    val syncProgress by telegramRepository.syncProgressFlow.collectAsState()
    val settings by settingsRepository.settingsFlow.collectAsState()
    val isSyncing = syncProgress != null

    var channelInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val channels = settings.telegramChannels
    var savedMessagesCount by remember { mutableStateOf(0) }
    var channelCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    LaunchedEffect(channels, syncProgress) {
        savedMessagesCount = telegramRepository.getSavedMessagesSongCount()
        channelCounts = channels.associateWith { telegramRepository.getChannelSongCount(it) }
    }

    val spacesError = stringResource(Res.string.telegram_channel_spaces_error)
    fun addChannel() {
        val raw = channelInput.trim()
        if (raw.isEmpty() || isSyncing) return
        if (raw.contains(" ")) {
            errorMessage = spacesError
            return
        }
        val clean = raw
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("t.me/")
            .removePrefix("telegram.me/")
            .removePrefix("@")
            .substringBefore("?")
            .trimEnd('/')
        if (clean.isEmpty()) return
        val normalized = "@$clean"
        if (normalized in channels) return
        errorMessage = null
        scope.launch {
            telegramRepository.syncChannel(normalized)
                .onSuccess {
                    settingsRepository.updateSettings {
                        if (normalized !in it.telegramChannels) {
                            it.copy(telegramChannels = it.telegramChannels + normalized)
                        } else {
                            it
                        }
                    }
                    channelInput = ""
                }
                .onFailure {
                    errorMessage = it.message ?: getString(Res.string.telegram_channel_not_found)
                }
        }
    }

    val colors = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalPadding = if (maxWidth < 540.dp) 16.dp else 28.dp

        Column(modifier = Modifier.fillMaxSize()) {
            SettingsHeader(
                title = stringResource(Res.string.telegram_sync_title),
                subtitle = stringResource(Res.string.telegram_sync_subtitle),
                horizontalPadding = horizontalPadding
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

        syncProgress?.let { progress ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveCircularProgressIndicator(modifier = Modifier.size(18.dp))
                    Text(
                        text = progress.second.ifBlank { stringResource(Res.string.telegram_syncing_audio) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        errorMessage?.let { error ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                val isCompact = maxWidth < 520.dp
                val savedInfo: @Composable (Modifier) -> Unit = { infoModifier ->
                    Column(modifier = infoModifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(Res.string.telegram_saved_messages_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (savedMessagesCount > 0) {
                                pluralStringResource(Res.plurals.telegram_saved_messages_synced, savedMessagesCount, savedMessagesCount)
                            } else {
                                stringResource(Res.string.telegram_saved_messages_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val savedAction: @Composable (Modifier) -> Unit = { actionModifier ->
                    Button(
                        onClick = {
                            errorMessage = null
                            scope.launch {
                                telegramRepository.syncSavedMessages().onFailure {
                                    errorMessage = it.message ?: getString(Res.string.telegram_saved_messages_failed)
                                }
                            }
                        },
                        enabled = !isSyncing,
                        shape = CircleShape,
                        modifier = actionModifier
                    ) {
                        Text(stringResource(Res.string.telegram_sync_action))
                    }
                }

                if (isCompact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        savedInfo(Modifier.fillMaxWidth())
                        savedAction(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        savedInfo(Modifier.weight(1f).padding(end = 12.dp))
                        savedAction(Modifier)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(Res.string.telegram_channels_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (channels.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                telegramRepository.syncSavedMessages()
                                channels.forEach { telegramRepository.syncChannel(it) }
                            }
                        },
                        enabled = !isSyncing,
                        shape = CircleShape
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_sync),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.telegram_sync_all))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = channelInput,
                    onValueChange = { channelInput = it },
                    label = {
                        Text(
                            text = stringResource(Res.string.telegram_channel_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addChannel() }),
                    modifier = Modifier.weight(1f).trackInputFocus()
                )
                AppTooltip(text = stringResource(Res.string.telegram_add_channel)) {
                    FilledIconButton(
                        onClick = { addChannel() },
                        enabled = channelInput.trim().isNotEmpty() && channelInput.trim() !in channels,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(56.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_add),
                            contentDescription = stringResource(Res.string.telegram_add_channel),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (channels.isEmpty()) {
                Text(
                    text = stringResource(Res.string.telegram_channels_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(channels, key = { _, ch -> ch }) { index, channel ->
                        val songCount = channelCounts[channel] ?: 0
                        val itemShape = when {
                            channels.size == 1 -> RoundedCornerShape(24.dp)
                            index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                            index == channels.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                            else -> RoundedCornerShape(6.dp)
                        }
                        Surface(
                            shape = itemShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).trackInputFocus().padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = channel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (songCount > 0) {
                                        Text(
                                            text = pluralStringResource(Res.plurals.telegram_channel_songs_synced, songCount, songCount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AppTooltip(text = stringResource(Res.string.telegram_sync_channel_tooltip)) {
                                        IconButton(
                                            onClick = {
                                                errorMessage = null
                                                scope.launch {
                                                    telegramRepository.syncChannel(channel).onFailure {
                                                        errorMessage = it.message ?: getString(Res.string.telegram_sync_channel_failed, channel)
                                                    }
                                                }
                                            },
                                            enabled = !isSyncing
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_sync),
                                                contentDescription = stringResource(Res.string.telegram_sync_channel_cd, channel),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    AppTooltip(text = stringResource(Res.string.telegram_remove_channel_tooltip)) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    telegramRepository.removeChannel(channel)
                                                    settingsRepository.updateSettings {
                                                        it.copy(telegramChannels = it.telegramChannels - channel)
                                                    }
                                                }
                                            },
                                            enabled = !isSyncing
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_delete),
                                                contentDescription = stringResource(Res.string.telegram_remove_channel_cd, channel),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
}
