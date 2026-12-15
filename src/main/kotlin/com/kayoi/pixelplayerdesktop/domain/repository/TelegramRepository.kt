// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.domain.repository

import kotlinx.coroutines.flow.StateFlow

sealed interface TelegramAuthState {
    data object Disconnected : TelegramAuthState
    data object WaitPhoneNumber : TelegramAuthState
    data object WaitCode : TelegramAuthState
    data object WaitPassword : TelegramAuthState
    data class Ready(val userId: Long, val displayName: String) : TelegramAuthState
    data class Error(val message: String) : TelegramAuthState
}

interface TelegramRepository {
    val isLoggedInFlow: StateFlow<Boolean>
    val authStateFlow: StateFlow<TelegramAuthState>
    val syncProgressFlow: StateFlow<Pair<Float, String>?>

    fun startAuth(apiId: Int, apiHash: String)
    suspend fun submitPhoneNumber(phone: String): Result<Unit>
    suspend fun submitCode(code: String): Result<Unit>
    suspend fun submitPassword(password: String): Result<Unit>
    suspend fun logout()
    suspend fun syncSavedMessages(onProgress: ((Float, String) -> Unit)? = null): Result<Int>
    suspend fun syncChannel(username: String, onProgress: ((Float, String) -> Unit)? = null): Result<Int>
    suspend fun removeChannel(username: String)
    suspend fun getSavedMessagesSongCount(): Int
    suspend fun getChannelSongCount(username: String): Int
    fun getStreamUrl(fileId: String): String?
}
