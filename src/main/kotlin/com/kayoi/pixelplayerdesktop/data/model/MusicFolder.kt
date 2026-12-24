// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.model

data class MusicFolder(
    val path: String,
    val name: String,
    val songs: List<Song> = emptyList(),
    val subFolders: List<MusicFolder> = emptyList()
) {
    val totalSongCount: Int by lazy {
        songs.size + subFolders.sumOf { it.totalSongCount }
    }

    val totalSubFolderCount: Int by lazy {
        subFolders.size + subFolders.sumOf { it.totalSubFolderCount }
    }

    fun collectAllSongs(): List<Song> = songs + subFolders.flatMap { it.collectAllSongs() }

    fun collectAllSongs(limit: Int): List<Song> {
        if (limit <= 0) return emptyList()
        val result = ArrayList<Song>(limit)
        fun traverse(folder: MusicFolder) {
            for (song in folder.songs) {
                if (result.size == limit) return
                result.add(song)
            }
            for (subFolder in folder.subFolders) {
                if (result.size == limit) return
                traverse(subFolder)
            }
        }
        traverse(this)
        return result
    }
}
