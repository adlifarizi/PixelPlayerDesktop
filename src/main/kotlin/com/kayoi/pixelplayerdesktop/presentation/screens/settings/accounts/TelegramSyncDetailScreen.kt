package com.kayoi.pixelplayerdesktop.presentation.screens.settings.accounts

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kayoi.pixelplayerdesktop.domain.repository.SettingsRepository
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramRepository
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveCircularProgressIndicator
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.SettingsHeader
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun TelegramSyncDetailScreen(
    onBack: () -> Unit,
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

    fun addChannel() {
        val trimmed = channelInput.trim()
        if (trimmed.isEmpty() || trimmed in channels || isSyncing) return
        if (trimmed.contains(" ")) {
            errorMessage = "Channel username or link cannot contain spaces"
            return
        }
        errorMessage = null
        scope.launch {
            telegramRepository.syncChannel(trimmed)
                .onSuccess {
                    settingsRepository.updateSettings {
                        if (trimmed !in it.telegramChannels) {
                            it.copy(telegramChannels = it.telegramChannels + trimmed)
                        } else {
                            it
                        }
                    }
                    channelInput = ""
                }
                .onFailure {
                    errorMessage = it.message ?: "Channel not found or inaccessible"
                }
        }
    }

    val colors = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalPadding = if (maxWidth < 540.dp) 16.dp else 28.dp

        Column(modifier = Modifier.fillMaxSize()) {
            SettingsHeader(
                title = "Telegram Sync",
                subtitle = "Sync audio from Saved Messages or individual channels",
                horizontalPadding = horizontalPadding
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (channels.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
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
                            Text("Sync All")
                        }
                    }
                }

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
                        text = progress.second.ifBlank { "Syncing Telegram audio..." },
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
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Saved Messages",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (savedMessagesCount > 0) {
                            "Sync audio files saved in your personal Saved Messages chat • $savedMessagesCount songs synced"
                        } else {
                            "Sync audio files saved in your personal Saved Messages chat."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = {
                        errorMessage = null
                        scope.launch {
                            telegramRepository.syncSavedMessages().onFailure {
                                errorMessage = it.message ?: "Failed to sync Saved Messages"
                            }
                        }
                    },
                    enabled = !isSyncing,
                    shape = CircleShape
                ) {
                    Text("Sync")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Channels",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = channelInput,
                    onValueChange = { channelInput = it },
                    label = { Text("Channel (@username or link)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addChannel() }),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = { addChannel() },
                    enabled = channelInput.trim().isNotEmpty() && channelInput.trim() !in channels,
                    shape = CircleShape
                ) {
                    Text("Add")
                }
            }

            if (channels.isEmpty()) {
                Text(
                    text = "No channels added yet. Add a channel above to sync it individually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(channels, key = { it }) { channel ->
                        val songCount = channelCounts[channel] ?: 0
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                val isCompact = maxWidth < 520.dp
                                val channelInfo: @Composable (Modifier) -> Unit = { infoModifier ->
                                    Column(
                                        modifier = infoModifier,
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
                                                text = "$songCount songs synced",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                val channelActions: @Composable () -> Unit = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = {
                                                errorMessage = null
                                                scope.launch {
                                                    telegramRepository.syncChannel(channel).onFailure {
                                                        errorMessage = it.message ?: "Failed to sync $channel"
                                                    }
                                                }
                                            },
                                            enabled = !isSyncing,
                                            shape = CircleShape
                                        ) {
                                            Text("Sync")
                                        }
                                        TextButton(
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
                                            Text("Remove")
                                        }
                                    }
                                }

                                if (isCompact) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        channelInfo(Modifier.fillMaxWidth())
                                        channelActions()
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        channelInfo(Modifier.weight(1f).padding(end = 12.dp))
                                        channelActions()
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
