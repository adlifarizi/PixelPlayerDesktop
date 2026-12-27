// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.viewmodel

import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

import com.kayoi.pixelplayerdesktop.data.database.FavoritesDao
import com.kayoi.pixelplayerdesktop.data.database.LocalPlaylistDao
import com.kayoi.pixelplayerdesktop.data.database.MusicDao
import com.kayoi.pixelplayerdesktop.data.database.PixelPlayerDatabase
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.StatsTimeRange
import com.kayoi.pixelplayerdesktop.data.repository.MusicRepositoryImpl

@OptIn(ExperimentalCoroutinesApi::class)
class DesktopListeningStatsTrackerTest {

    private lateinit var tempDbFile: File
    private lateinit var database: PixelPlayerDatabase
    private lateinit var musicDao: MusicDao
    private lateinit var repository: MusicRepositoryImpl

    @BeforeTest
    fun setup() {
        tempDbFile = File.createTempFile("test_tracker_db", ".db")
        tempDbFile.deleteOnExit()
        database = PixelPlayerDatabase(tempDbFile)
        musicDao = MusicDao(database)
        val favoritesDao = FavoritesDao(database)
        val playlistDao = LocalPlaylistDao(database)
        repository = MusicRepositoryImpl(database, musicDao, favoritesDao, playlistDao)
    }

    @AfterTest
    fun tearDown() {
        tempDbFile.delete()
    }

    @Test
    fun testShortListeningUnderThresholdNotRecorded() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val tracker = DesktopListeningStatsTracker(
            musicRepository = repository,
            coroutineScope = testScope
        )

        val song = Song(id = "song_short", title = "Short Song", artist = "Artist", duration = 180000L)
        tracker.onSongChanged(song, isPlaying = true)
        tracker.finalizeCurrentSession()
        testDispatcher.scheduler.advanceUntilIdle()

        val events = repository.getPlaybackEvents()
        assertTrue(events.isEmpty())
    }

    @Test
    fun testSongChangedWithNoSongClearsSession() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val tracker = DesktopListeningStatsTracker(
            musicRepository = repository,
            coroutineScope = testScope
        )

        tracker.onSongChanged(null, isPlaying = false)
        tracker.finalizeCurrentSession()
        testDispatcher.scheduler.advanceUntilIdle()

        val events = repository.getPlaybackEvents()
        assertTrue(events.isEmpty())
    }

    @Test
    fun testConcurrentSessionEndsRecordExactlyOnce() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        var currentTime = 1_000_000L

        val testMusicDao = MusicDao(database, ioDispatcher = testDispatcher)
        val testFavDao = FavoritesDao(database, ioDispatcher = testDispatcher)
        val testPlaylistDao = LocalPlaylistDao(database, ioDispatcher = testDispatcher)
        val testRepo = MusicRepositoryImpl(database, testMusicDao, testFavDao, testPlaylistDao, ioDispatcher = testDispatcher)

        val tracker = DesktopListeningStatsTracker(
            musicRepository = testRepo,
            coroutineScope = testScope,
            timeProvider = { currentTime }
        )

        val song = Song(id = "song_concurrent", title = "Concurrent Song", artist = "Artist", duration = 180000L)
        testMusicDao.upsertSongs(listOf(song))

        tracker.onSongChanged(song, isPlaying = true)
        currentTime += 10_000L

        val jobs = (1..20).map {
            launch(Dispatchers.Default) {
                tracker.finalizeCurrentSession()
            }
        }
        jobs.joinAll()
        testDispatcher.scheduler.advanceUntilIdle()

        val events = testRepo.getPlaybackEvents().filter { it.songId == song.id }
        assertEquals(1, events.size)

        val updatedSong = testRepo.getSongById(song.id)
        assertEquals(1, updatedSong?.playCount)
    }

    @Test
    fun testSessionFlushUnderScopeCancellationFlushesWithoutDataLoss() = runTest {
        var currentTime = 1_000_000L
        val parentJob = Job()
        val cancellableScope = kotlinx.coroutines.CoroutineScope(parentJob + Dispatchers.Default)

        val tracker = DesktopListeningStatsTracker(
            musicRepository = repository,
            coroutineScope = cancellableScope,
            timeProvider = { currentTime }
        )

        val song = Song(id = "song_cancellation", title = "Cancellation Song", artist = "Artist", duration = 180000L)
        musicDao.upsertSongs(listOf(song))

        tracker.onSongChanged(song, isPlaying = true)
        currentTime += 10_000L

        parentJob.cancel()
        tracker.finalizeCurrentSession()

        val events = repository.getPlaybackEvents().filter { it.songId == song.id }
        assertEquals(1, events.size)

        val updatedSong = repository.getSongById(song.id)
        assertEquals(1, updatedSong?.playCount)
    }
    @Test
    fun pausedSessionUsesLastPlaybackTimeAndMonotonicDuration() = runTest {
        var elapsed = 1_000L
        var epoch = 1_000_000L
        val tracker = DesktopListeningStatsTracker(
            musicRepository = repository,
            coroutineScope = backgroundScope,
            timeProvider = { elapsed },
            epochTimeProvider = { epoch }
        )
        val song = Song(id = "paused", title = "Paused", artist = "Artist")
        musicDao.upsertSongs(listOf(song))
        tracker.onSongChanged(song, true)
        elapsed += 10_000L
        epoch += 10_000L
        tracker.onPlaybackStateChanged(false)
        elapsed += 60_000L
        epoch += 60_000L
        tracker.finalizeCurrentSession(forceSynchronous = true)

        val event = repository.getPlaybackEvents().single()
        assertEquals(10_000L, event.durationMs)
        assertEquals(1_010_000L, event.timestamp)
    }

    @Test
    fun statsIncludeMoreThanFiveHundredRecordedPlays() = runTest {
        musicDao.upsertSongs(listOf(Song(id = "song", title = "Song", artist = "Artist")))
        val now = System.currentTimeMillis()
        database.withConnection { connection ->
            connection.prepareStatement(
                "INSERT INTO playback_events (song_id, timestamp, duration_ms) VALUES (?, ?, ?)"
            ).use { statement ->
                repeat(501) { index ->
                    statement.setString(1, "song")
                    statement.setLong(2, now - (501 - index) * 10_000L)
                    statement.setLong(3, 5_000L)
                    statement.addBatch()
                }
                statement.executeBatch()
            }
        }
        val stats = StatsStateHolder(repository, backgroundScope)
        stats.selectRange(StatsTimeRange.ALL)
        stats.refreshStats(emptyList())

        assertEquals(501, stats.currentSummary.value?.totalPlayCount)
        stats.stop()
    }

    @Test
    fun rangeQueryIncludesEventCrossingItsUpperBoundary() = runTest {
        musicDao.upsertSongs(listOf(Song(id = "song", title = "Song", artist = "Artist")))
        database.withConnection { connection ->
            connection.prepareStatement(
                "INSERT INTO playback_events (song_id, timestamp, duration_ms) VALUES (?, ?, ?)"
            ).use { statement ->
                statement.setString(1, "song")
                statement.setLong(2, 20_000L)
                statement.setLong(3, 10_000L)
                statement.executeUpdate()
            }
        }
        assertEquals(1, repository.getPlaybackEventsBetween(12_000L, 15_000L).size)
    }
}
