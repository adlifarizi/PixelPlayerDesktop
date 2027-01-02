// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.database

import com.kayoi.pixelplayerdesktop.data.model.Lyrics
import com.kayoi.pixelplayerdesktop.data.model.SyncedLine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val syncedLineListSerializer = ListSerializer(SyncedLine.serializer())

/** Bumped whenever the lyric parser's output changes; older cached rows are re-resolved. */
private const val LYRICS_CACHE_PARSER_VERSION = 2

class LyricsDao(
    private val database: PixelPlayerDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {

    suspend fun getLyrics(songId: String): Lyrics? = withContext(ioDispatcher) {
        database.withConnection(readOnly = true) { conn ->
            val sql = "SELECT plain_lyrics, synced_lyrics_json, is_from_remote, parser_version FROM lyrics_cache WHERE song_id = ?"
            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, songId)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        if (rs.getInt("parser_version") != LYRICS_CACHE_PARSER_VERSION) {
                            return@withConnection null
                        }
                        val plainStr = rs.getString("plain_lyrics")
                        val plain = if (!plainStr.isNullOrBlank()) {
                            try {
                                json.decodeFromString<List<String>>(plainStr)
                            } catch (_: Exception) {
                                plainStr.split("\n").filter { it.isNotBlank() }
                            }
                        } else null
                        val syncedJson = rs.getString("synced_lyrics_json")
                        val isRemote = rs.getInt("is_from_remote") == 1
                        val synced = if (!syncedJson.isNullOrBlank()) {
                            try {
                                json.decodeFromString(syncedLineListSerializer, syncedJson)
                            } catch (e: Exception) {
                                null
                            }
                        } else null
                        Lyrics(plain = plain, synced = synced, areFromRemote = isRemote)
                    } else {
                        null
                    }
                }
            }
        }
    }

    suspend fun insertOrUpdateLyrics(songId: String, lyrics: Lyrics) = withContext(ioDispatcher) {
        database.withConnection { conn ->
            val sql = """
                INSERT INTO lyrics_cache (song_id, plain_lyrics, synced_lyrics_json, is_from_remote, last_updated, parser_version)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(song_id) DO UPDATE SET
                    plain_lyrics = excluded.plain_lyrics,
                    synced_lyrics_json = excluded.synced_lyrics_json,
                    is_from_remote = excluded.is_from_remote,
                    last_updated = excluded.last_updated,
                    parser_version = excluded.parser_version;
            """.trimIndent()
            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, songId)
                stmt.setString(2, lyrics.plain?.let { json.encodeToString(it) })
                stmt.setString(3, lyrics.synced?.let { json.encodeToString(syncedLineListSerializer, it) })
                stmt.setInt(4, if (lyrics.areFromRemote) 1 else 0)
                stmt.setLong(5, System.currentTimeMillis())
                stmt.setInt(6, LYRICS_CACHE_PARSER_VERSION)
                stmt.executeUpdate()
            }
            database.notifyTableChanged("lyrics_cache")
        }
    }

    suspend fun deleteLyrics(songId: String) = withContext(ioDispatcher) {
        database.withConnection { conn ->
            val sql = "DELETE FROM lyrics_cache WHERE song_id = ?"
            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, songId)
                stmt.executeUpdate()
            }
            database.notifyTableChanged("lyrics_cache")
        }
    }

    suspend fun deleteAllLyrics() = withContext(ioDispatcher) {
        database.withConnection { conn ->
            conn.createStatement().use { stmt ->
                stmt.executeUpdate("DELETE FROM lyrics_cache")
            }
            database.notifyTableChanged("lyrics_cache")
        }
    }
}
