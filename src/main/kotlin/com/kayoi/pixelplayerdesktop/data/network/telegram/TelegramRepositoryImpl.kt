// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.network.telegram

import com.kayoi.pixelplayerdesktop.BuildConfig
import com.kayoi.pixelplayerdesktop.data.database.MusicDao
import com.kayoi.pixelplayerdesktop.data.model.ArtistRef
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.utils.audio.collectArtistNames
import com.kayoi.pixelplayerdesktop.utils.system.DesktopPathProvider
import com.kayoi.pixelplayerdesktop.domain.repository.SettingsRepository
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramAuthState
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TelegramRepositoryImpl(
    private val client: TelegramClient,
    private val streamProxy: TelegramStreamProxy,
    private val musicDao: MusicDao,
    private val settingsRepository: SettingsRepository,
    coroutineScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : TelegramRepository {

    override val authStateFlow: StateFlow<TelegramAuthState> = client.authStateFlow

    init {
        if (client.hasExistingSession() && BuildConfig.TELEGRAM_API_ID != 0 && BuildConfig.TELEGRAM_API_HASH.isNotBlank()) {
            coroutineScope.launch {
                startAuth(BuildConfig.TELEGRAM_API_ID, BuildConfig.TELEGRAM_API_HASH)
            }
        }
    }

    override val isLoggedInFlow: StateFlow<Boolean> = client.authStateFlow
        .map { it is TelegramAuthState.Ready }
        .stateIn(coroutineScope, SharingStarted.Eagerly, false)

    private val _syncProgressFlow = MutableStateFlow<Pair<Float, String>?>(null)
    override val syncProgressFlow: StateFlow<Pair<Float, String>?> = _syncProgressFlow.asStateFlow()

    override fun startAuth(apiId: Int, apiHash: String) {
        streamProxy.start()
        client.start(apiId, apiHash)
    }

    override suspend fun submitPhoneNumber(phone: String): Result<Unit> = client.submitInput(phone)

    override suspend fun submitCode(code: String): Result<Unit> = client.submitInput(code)

    override suspend fun submitPassword(password: String): Result<Unit> = client.submitInput(password)

    override suspend fun logout() {
        _syncProgressFlow.value = null
        client.logout()
        streamProxy.stop()
        musicDao.clearTelegramSongs()
        settingsRepository.updateSettings { it.copy(telegramChannels = emptyList()) }
        runCatching {
            DesktopPathProvider.artworkCacheDir.listFiles { file ->
                file.name.startsWith("tg_")
            }?.forEach { it.delete() }
        }
    }

    override suspend fun syncSavedMessages(onProgress: ((Float, String) -> Unit)?): Result<Int> {
        return syncFrom("Saved Messages", onProgress) {
            client.getSavedMessagesAudio()
        }
    }

    override suspend fun syncChannel(username: String, onProgress: ((Float, String) -> Unit)?): Result<Int> {
        return syncFrom("channel $username", onProgress) {
            client.getChannelAudio(username)
        }
    }

    private suspend fun syncFrom(
        label: String,
        onProgress: ((Float, String) -> Unit)?,
        fetch: suspend () -> Result<List<TelegramAudioItem>>
    ): Result<Int> = withContext(Dispatchers.IO) {
        val syncStartedAt = System.currentTimeMillis()
        _syncProgressFlow.value = 0.1f to "Fetching audio from $label..."
        onProgress?.invoke(0.1f, "Fetching audio from $label...")

        val items = fetch().getOrElse { error ->
            val elapsed = System.currentTimeMillis() - syncStartedAt
            if (elapsed < 900L) delay(900L - elapsed)
            _syncProgressFlow.value = null
            return@withContext Result.failure(error)
        }

        _syncProgressFlow.value = 0.7f to "Saving ${items.size} tracks..."
        onProgress?.invoke(0.7f, "Saving ${items.size} tracks...")

        val currentSettings = settingsRepository.settingsFlow.value
        val songs = items.map { item ->
            val artworkUri = item.thumbnailFileId?.let { thumbId ->
                "telegram_cover://${item.chatId}_${item.messageId}_$thumbId"
            }
            val parsedArtists = collectArtistNames(
                rawArtistName = item.artist,
                title = item.title,
                artistDelimiters = currentSettings.artistDelimiters,
                wordDelimiters = currentSettings.wordDelimiters,
                extractFromTitle = currentSettings.extractArtistFromTitle
            )
            val primaryArtist = parsedArtists.firstOrNull()?.ifBlank { null } ?: item.artist
            val artistRefs = parsedArtists.mapIndexed { index, name ->
                val hash = name.trim().lowercase().hashCode().toLong()
                val stableId = (if (hash < 0) -hash else hash).coerceAtLeast(1L)
                ArtistRef(id = stableId, name = name, isPrimary = index == 0)
            }
            val primaryArtistId = artistRefs.firstOrNull()?.id ?: run {
                val hash = primaryArtist.trim().lowercase().hashCode().toLong()
                (if (hash < 0) -hash else hash).coerceAtLeast(1L)
            }
            Song(
                id = "tg_${item.chatId}_${item.messageId}",
                title = item.title,
                artist = primaryArtist,
                album = "Telegram",
                albumArtist = "Telegram",
                albumId = -1L,
                artistId = primaryArtistId,
                artists = artistRefs,
                path = "telegram://${item.fileId}",
                albumArtUriString = artworkUri,
                duration = item.durationMs,
                mimeType = item.mimeType
            )
        }
        if (songs.isNotEmpty()) {
            musicDao.upsertSongs(songs)
        }

        val elapsed = System.currentTimeMillis() - syncStartedAt
        if (elapsed < 900L) delay(900L - elapsed)
        _syncProgressFlow.value = null
        Result.success(songs.size)
    }

    override suspend fun removeChannel(username: String) {
        val chatId = client.resolveChannelChatId(username) ?: return
        musicDao.deleteSongsByIdPrefix("tg_${chatId}_")
        runCatching {
            DesktopPathProvider.artworkCacheDir.listFiles { file ->
                file.name.startsWith("tg_${chatId}_")
            }?.forEach { it.delete() }
        }
    }

    override suspend fun getSavedMessagesSongCount(): Int {
        val userId = (authStateFlow.value as? TelegramAuthState.Ready)?.userId ?: return 0
        return musicDao.countSongsByIdPrefix("tg_${userId}_")
    }

    override suspend fun getChannelSongCount(username: String): Int {
        val chatId = client.resolveChannelChatId(username) ?: return 0
        return musicDao.countSongsByIdPrefix("tg_${chatId}_")
    }

    override fun getStreamUrl(fileId: String): String? {
        val numericId = fileId.toIntOrNull() ?: return null
        streamProxy.start()
        return streamProxy.streamUrlFor(numericId)
    }
}
