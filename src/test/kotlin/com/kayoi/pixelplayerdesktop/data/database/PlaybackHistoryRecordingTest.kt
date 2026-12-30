// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.database

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

import kotlinx.coroutines.test.runTest

import com.kayoi.pixelplayerdesktop.data.model.Song

class PlaybackHistoryRecordingTest {
    @Test
    fun `missing songs do not create playback events`() = runTest {
        val file = File.createTempFile("playback_history", ".db")
        val database = PixelPlayerDatabase(file)
        try {
            val dao = MusicDao(database)
            val song = Song(id = "song", title = "Song", artist = "Artist")
            dao.upsertSongs(listOf(song))
            dao.recordSongPlayed(song.id, durationMs = 8_000, timestamp = 10_000)
            assertEquals(1, dao.getSongById(song.id)?.playCount)
            assertEquals(1, dao.getPlaybackEvents().size)

            dao.deleteSong(song)
            dao.recordSongPlayed(song.id, durationMs = 8_000, timestamp = 20_000)
            assertTrue(dao.getPlaybackEvents().isEmpty())
        } finally {
            database.close()
            file.delete()
        }
    }

    @Test
    fun `failed event insertion rolls back play count`() = runTest {
        val file = File.createTempFile("playback_history", ".db")
        val database = PixelPlayerDatabase(file)
        try {
            val dao = MusicDao(database)
            val song = Song(id = "song", title = "Song", artist = "Artist")
            dao.upsertSongs(listOf(song))
            database.withConnection { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("CREATE TRIGGER reject_playback_event BEFORE INSERT ON playback_events BEGIN SELECT RAISE(ABORT, 'rejected'); END")
                }
            }

            assertFailsWith<java.sql.SQLException> { dao.recordSongPlayed(song.id, 8_000, 10_000) }
            assertEquals(0, dao.getSongById(song.id)?.playCount)
            assertTrue(dao.getPlaybackEvents().isEmpty())
        } finally {
            database.close()
            file.delete()
        }
    }
}
