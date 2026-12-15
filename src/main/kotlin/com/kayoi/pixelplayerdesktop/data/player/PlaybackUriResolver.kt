// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.player

import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.domain.repository.JellyfinRepository
import com.kayoi.pixelplayerdesktop.domain.repository.NavidromeRepository
import com.kayoi.pixelplayerdesktop.domain.repository.TelegramRepository

class PlaybackUriResolver(
    private val navidromeRepository: NavidromeRepository,
    private val jellyfinRepository: JellyfinRepository,
    private val telegramRepository: TelegramRepository? = null
) {

    fun resolve(song: Song): String {
        val navId = song.navidromeId ?: song.path.takeIf { it.startsWith("navidrome://") }?.removePrefix("navidrome://")
        if (navId != null) {
            val streamUrl = navidromeRepository.getStreamUrl(navId)
            if (streamUrl != null) return streamUrl
        }

        val jfId = song.jellyfinId ?: song.path.takeIf { it.startsWith("jellyfin://") }?.removePrefix("jellyfin://")
        if (jfId != null) {
            val streamUrl = jellyfinRepository.getStreamUrl(jfId)
            if (streamUrl != null) return streamUrl
        }

        val tgId = song.path.takeIf { it.startsWith("telegram://") }?.removePrefix("telegram://")
        if (tgId != null) {
            val streamUrl = telegramRepository?.getStreamUrl(tgId)
            if (streamUrl != null) return streamUrl
        }

        return song.path
    }
}
