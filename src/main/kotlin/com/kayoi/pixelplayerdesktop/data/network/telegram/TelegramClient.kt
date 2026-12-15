// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.network.telegram

import com.kayoi.pixelplayerdesktop.domain.repository.TelegramAuthState
import com.kayoi.pixelplayerdesktop.utils.system.trimDirectoryLru
import it.tdlight.Init
import it.tdlight.client.APIToken
import it.tdlight.client.AuthenticationSupplier
import it.tdlight.client.ClientInteraction
import it.tdlight.client.InputParameter
import it.tdlight.client.SimpleTelegramClient
import it.tdlight.client.SimpleTelegramClientFactory
import it.tdlight.client.TDLibSettings
import it.tdlight.jni.TdApi
import java.io.File
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.future.await
import kotlinx.coroutines.withContext

data class TelegramAudioItem(
    val fileId: Int,
    val messageId: Long,
    val chatId: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val fileSize: Long,
    val mimeType: String,
    val thumbnailFileId: Int? = null
)

class TelegramClient(
    private val sessionDir: Path
) {
    private val _authStateFlow = MutableStateFlow<TelegramAuthState>(TelegramAuthState.Disconnected)
    val authStateFlow: StateFlow<TelegramAuthState> = _authStateFlow.asStateFlow()

    private var factory: SimpleTelegramClientFactory? = null
    private var client: SimpleTelegramClient? = null
    private var pendingInput: CompletableFuture<String>? = null
    private var savedApiId: Int = 0
    private var savedApiHash: String = ""

    fun hasExistingSession(): Boolean = sessionDir.resolve("db").toFile().exists()

    fun start(apiId: Int, apiHash: String) {
        if (client != null) return
        savedApiId = apiId
        savedApiHash = apiHash
        if (sessionDir.resolve("db").toFile().exists()) {
            startClientWithPhone("")
        } else {
            _authStateFlow.value = TelegramAuthState.WaitPhoneNumber
        }
    }

    private fun startClientWithPhone(phone: String) {
        if (client != null) return
        Init.init()
        val clientFactory = SimpleTelegramClientFactory()
        factory = clientFactory

        val settings = TDLibSettings.create(APIToken(savedApiId, savedApiHash))
        settings.databaseDirectoryPath = sessionDir.resolve("db")
        settings.downloadedFilesDirectoryPath = sessionDir.resolve("downloads")

        val builder = clientFactory.builder(settings)
        builder.addUpdateHandler(TdApi.UpdateAuthorizationState::class.java) { update ->
            handleAuthState(update.authorizationState)
        }
        builder.setClientInteraction(object : ClientInteraction {
            override fun onParameterRequest(
                parameter: InputParameter,
                parameterInfo: it.tdlight.client.ParameterInfo
            ): CompletableFuture<String> {
                val future = CompletableFuture<String>()
                pendingInput = future
                when (parameter) {
                    InputParameter.ASK_CODE -> _authStateFlow.value = TelegramAuthState.WaitCode
                    InputParameter.ASK_PASSWORD -> _authStateFlow.value = TelegramAuthState.WaitPassword
                    else -> _authStateFlow.value = TelegramAuthState.WaitPhoneNumber
                }
                return future
            }
        })

        client = builder.build(AuthenticationSupplier.user(phone))
    }

    private fun handleAuthState(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _authStateFlow.value = TelegramAuthState.WaitPhoneNumber
            }
            is TdApi.AuthorizationStateWaitCode -> {
                _authStateFlow.value = TelegramAuthState.WaitCode
            }
            is TdApi.AuthorizationStateWaitPassword -> {
                _authStateFlow.value = TelegramAuthState.WaitPassword
            }
            is TdApi.AuthorizationStateReady -> {
                val activeClient = client ?: return
                activeClient.send(TdApi.GetMe()) { result ->
                    if (!result.isError) {
                        val me = result.get()
                        val name = listOfNotNull(me.firstName, me.lastName).joinToString(" ").ifBlank { me.usernames?.editableUsername ?: "Telegram" }
                        _authStateFlow.value = TelegramAuthState.Ready(me.id, name)
                    }
                }
            }
            is TdApi.AuthorizationStateClosed -> {
                _authStateFlow.value = TelegramAuthState.Disconnected
            }
        }
    }

    suspend fun submitInput(value: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val activeClient = client
            if (activeClient == null && _authStateFlow.value is TelegramAuthState.WaitPhoneNumber) {
                startClientWithPhone(value)
                return@runCatching
            }
            val future = pendingInput
            if (future != null) {
                pendingInput = null
                future.complete(value)
                return@runCatching
            }
            if (activeClient != null && _authStateFlow.value is TelegramAuthState.WaitPhoneNumber) {
                activeClient.send(TdApi.SetAuthenticationPhoneNumber(value, null)).await()
                return@runCatching
            }
            error("No pending Telegram auth input")
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        runCatching {
            client?.send(TdApi.LogOut())?.await()
            client?.close()
            client = null
            factory?.close()
            factory = null
            sessionDir.resolve("db").toFile().deleteRecursively()
            sessionDir.resolve("downloads").toFile().deleteRecursively()
            _authStateFlow.value = TelegramAuthState.Disconnected
        }
    }

    suspend fun getSavedMessagesAudio(limit: Int = 200): Result<List<TelegramAudioItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val activeClient = client ?: error("Telegram client not initialized")
            val me = activeClient.send(TdApi.GetMe()).await()
            fetchAudioFromChat(activeClient, me.id, limit)
        }
    }

    private fun normalizeUsername(input: String): String {
        return input.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("t.me/")
            .removePrefix("telegram.me/")
            .removePrefix("@")
            .substringBefore("?")
            .trimEnd('/')
    }

    suspend fun resolveChannelChatId(username: String): Long? = withContext(Dispatchers.IO) {
        val activeClient = client ?: return@withContext null
        val clean = normalizeUsername(username)
        runCatching { activeClient.send(TdApi.SearchPublicChat(clean)).await().id }.getOrNull()
    }

    suspend fun getChannelAudio(username: String, limit: Int = 200): Result<List<TelegramAudioItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val activeClient = client ?: error("Telegram client not initialized")
            val clean = normalizeUsername(username)
            val chat = activeClient.send(TdApi.SearchPublicChat(clean)).await()
            fetchAudioFromChat(activeClient, chat.id, limit)
        }
    }

    private suspend fun fetchAudioFromChat(
        activeClient: SimpleTelegramClient,
        chatId: Long,
        limit: Int
    ): List<TelegramAudioItem> {
        val items = mutableListOf<TelegramAudioItem>()
        var fromMessageId = 0L
        while (items.size < limit) {
            val history = activeClient.send(TdApi.GetChatHistory(chatId, fromMessageId, 0, 50, false)).await()
            val messages = history.messages
            if (messages.isEmpty()) break

            for (msg in messages) {
                val audio = (msg.content as? TdApi.MessageAudio)?.audio ?: continue
                items.add(
                    TelegramAudioItem(
                        fileId = audio.audio.id,
                        messageId = msg.id,
                        chatId = chatId,
                        title = audio.title.ifBlank { audio.fileName.substringBeforeLast(".") },
                        artist = audio.performer.ifBlank { "Unknown Artist" },
                        durationMs = audio.duration * 1000L,
                        fileSize = audio.audio.size,
                        mimeType = audio.mimeType,
                        thumbnailFileId = audio.albumCoverThumbnail?.file?.id
                    )
                )
            }
            fromMessageId = messages.last().id
        }
        return items
    }

    suspend fun downloadFile(fileId: Int): File? = withContext(Dispatchers.IO) {
        val activeClient = client ?: return@withContext null
        val file = activeClient.send(TdApi.DownloadFile(fileId, 32, 0, 0, true)).await()
        val path = file.local?.path
        if (path.isNullOrBlank()) return@withContext null
        val downloaded = File(path)
        trimDirectoryLru(
            dir = sessionDir.resolve("downloads").toFile(),
            maxBytes = 500L * 1024 * 1024,
            targetBytes = 400L * 1024 * 1024,
            excludeFile = downloaded
        )
        downloaded
    }
}
