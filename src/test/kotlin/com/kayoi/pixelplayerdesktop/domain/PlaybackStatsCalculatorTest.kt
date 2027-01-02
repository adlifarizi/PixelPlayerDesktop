// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.domain

import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

import com.kayoi.pixelplayerdesktop.data.model.ArtistRef
import com.kayoi.pixelplayerdesktop.data.model.PlaybackEvent
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.StatsTimeRange

class PlaybackStatsCalculatorTest {

    private val calculator = PlaybackStatsCalculator()
    private val zoneId = ZoneId.of("UTC")
    private lateinit var originalLocale: Locale

    // Timeline labels are rendered in the JVM default locale (e.g. "8pm" vs "8下午").
    // Pin a known locale so the English label assertions hold on any machine.
    @BeforeTest
    fun pinEnglishLocale() {
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @AfterTest
    fun restoreLocale() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun testDayTimelineGeneratesSixFourHourBuckets() {
        val nowMillis = Instant.parse("2026-10-16T12:00:00Z").toEpochMilli()
        val summary = calculator.calculateSummary(
            range = StatsTimeRange.DAY,
            events = emptyList(),
            songs = emptyList(),
            nowMillis = nowMillis,
            zoneId = zoneId
        )

        assertEquals(6, summary.timeline.size)
        assertEquals("12am", summary.timeline[0].label)
        assertEquals("4am", summary.timeline[1].label)
        assertEquals("8am", summary.timeline[2].label)
        assertEquals("12pm", summary.timeline[3].label)
        assertEquals("4pm", summary.timeline[4].label)
        assertEquals("8pm", summary.timeline[5].label)
    }

    @Test
    fun testWeekTimelineGeneratesSevenDailyBuckets() {
        val nowMillis = Instant.parse("2026-10-16T12:00:00Z").toEpochMilli()
        val summary = calculator.calculateSummary(
            range = StatsTimeRange.WEEK,
            events = emptyList(),
            songs = emptyList(),
            nowMillis = nowMillis,
            zoneId = zoneId
        )

        assertEquals(7, summary.timeline.size)
        assertEquals("Mon", summary.timeline[0].label)
        assertEquals("Sun", summary.timeline[6].label)
    }

    @Test
    fun testCalculateSummaryAggregatesCorrectly() {
        val now = Instant.parse("2026-10-16T15:00:00Z")
        val nowMillis = now.toEpochMilli()
        val sampleSongs = listOf(
            Song(
                id = "song_1",
                title = "Song One",
                artist = "Artist A",
                album = "Album Alpha",
                genre = "Rock",
                duration = 180000L
            ),
            Song(
                id = "song_2",
                title = "Song Two",
                artist = "Artist B",
                album = "Album Beta",
                genre = "Pop",
                duration = 240000L
            )
        )

        val events = listOf(
            PlaybackEvent(
                id = 1L,
                songId = "song_1",
                timestamp = now.minusSeconds(3600).toEpochMilli(),
                durationMs = 60000L
            ),
            PlaybackEvent(
                id = 2L,
                songId = "song_1",
                timestamp = now.minusSeconds(1800).toEpochMilli(),
                durationMs = 120000L
            ),
            PlaybackEvent(
                id = 3L,
                songId = "song_2",
                timestamp = now.minusSeconds(600).toEpochMilli(),
                durationMs = 90000L
            )
        )

        val summary = calculator.calculateSummary(
            range = StatsTimeRange.DAY,
            events = events,
            songs = sampleSongs,
            nowMillis = nowMillis,
            zoneId = zoneId
        )

        assertEquals(270000L, summary.totalDurationMs)
        assertEquals(3, summary.totalPlayCount)
        assertEquals(2, summary.uniqueSongs)
        assertTrue(summary.hasListeningActivity())

        assertEquals(2, summary.topArtists.size)
        assertEquals("Artist A", summary.topArtists[0].artist)
        assertEquals(180000L, summary.topArtists[0].totalDurationMs)
        assertEquals(2, summary.topArtists[0].playCount)

        assertEquals("song_1", summary.topSongs[0].songId)
        assertEquals(2, summary.topSongs[0].playCount)
    }

    @Test
    fun groupsSessionsAndSplitsListeningAtMidnight() {
        val now = Instant.parse("2026-10-17T02:00:00Z").toEpochMilli()
        val events = listOf(
            PlaybackEvent(1L, "a", Instant.parse("2026-10-17T00:10:00Z").toEpochMilli(), 1_200_000L),
            PlaybackEvent(2L, "a", Instant.parse("2026-10-17T00:45:00Z").toEpochMilli(), 600_000L),
            PlaybackEvent(3L, "a", Instant.parse("2026-10-17T01:30:00Z").toEpochMilli(), 600_000L)
        )
        val summary = calculator.calculateSummary(StatsTimeRange.WEEK, events, emptyList(), now, zoneId)

        assertEquals(2, summary.activeDays)
        assertEquals(2, summary.longestStreakDays)
        assertEquals(2, summary.totalSessions)
        assertEquals(1_200_000L, summary.averageSessionDurationMs)
        assertEquals(1_800_000L, summary.longestSessionDurationMs)
        assertEquals(1_800_000L, summary.peakDayDurationMs)
    }

    @Test
    fun overlappingPlaysDoNotDoubleCountListeningTime() {
        val now = Instant.parse("2026-10-16T15:00:00Z").toEpochMilli()
        val events = listOf(
            PlaybackEvent(1L, "a", now - 60_000L, 120_000L),
            PlaybackEvent(2L, "b", now, 120_000L)
        )
        val summary = calculator.calculateSummary(StatsTimeRange.DAY, events, emptyList(), now, zoneId)
        assertEquals(180_000L, summary.totalDurationMs)
        assertEquals(1, summary.totalSessions)
        assertEquals(180_000L, summary.longestSessionDurationMs)
        assertEquals(180_000L, summary.timeline.sumOf { it.totalDurationMs })
        assertEquals(2, summary.timeline.sumOf { it.playCount })
    }

    @Test
    fun playStartingBeforeRangeContributesTimeButNotPlayCount() {
        val now = Instant.parse("2026-10-17T01:00:00Z").toEpochMilli()
        val event = PlaybackEvent(1L, "a", Instant.parse("2026-10-17T00:10:00Z").toEpochMilli(), 1_200_000L)
        val summary = calculator.calculateSummary(StatsTimeRange.DAY, listOf(event), emptyList(), now, zoneId)
        assertEquals(600_000L, summary.totalDurationMs)
        assertEquals(0, summary.totalPlayCount)
        assertEquals(1, summary.totalSessions)
    }

    @Test
    fun duplicateAndRepeatedSameSongEventsMatchAndroidAggregation() {
        val now = Instant.parse("2026-10-16T15:00:00Z").toEpochMilli()
        val song = Song(id = "a", title = "Song", artist = "Artist", album = "Album", genre = "Rock")
        val events = listOf(
            PlaybackEvent(1L, "a", now - 300_000L, 120_000L),
            PlaybackEvent(2L, "a", now - 300_000L, 120_000L),
            PlaybackEvent(3L, "a", now - 240_000L, 120_000L),
            PlaybackEvent(4L, "a", now - 120_000L, 120_000L)
        )
        val summary = calculator.calculateSummary(StatsTimeRange.DAY, events, listOf(song), now, zoneId)

        assertEquals(3, summary.totalPlayCount)
        assertEquals(300_000L, summary.totalDurationMs)
        assertEquals(3, summary.songs.single().playCount)
        assertEquals(300_000L, summary.songs.single().totalDurationMs)
        assertEquals(3, summary.topArtists.single().playCount)
        assertEquals(3, summary.topAlbums.single().playCount)
        assertEquals(3, summary.topGenres.single().playCount)
        assertEquals(3, summary.timeline.sumOf { it.playCount })
    }

    @Test
    fun duplicateDetectionOccursBeforeClippingAtRangeBoundary() {
        val now = Instant.parse("2026-10-17T01:00:00Z").toEpochMilli()
        val end = Instant.parse("2026-10-17T00:10:00Z").toEpochMilli()
        val events = listOf(
            PlaybackEvent(1L, "a", end, 1_200_000L),
            PlaybackEvent(2L, "a", end, 600_000L)
        )
        val summary = calculator.calculateSummary(StatsTimeRange.DAY, events, emptyList(), now, zoneId)
        assertEquals(0, summary.totalPlayCount)
        assertEquals(600_000L, summary.totalDurationMs)
    }

    @Test
    fun allTimeTimelineCoversEveryYearFromFirstToLastPlay() {
        val now = Instant.parse("2026-10-16T15:00:00Z").toEpochMilli()
        val events = listOf(
            PlaybackEvent(1L, "a", Instant.parse("2015-01-02T12:00:00Z").toEpochMilli(), 60_000L),
            PlaybackEvent(2L, "a", Instant.parse("2023-01-02T12:00:00Z").toEpochMilli(), 60_000L)
        )
        val summary = calculator.calculateSummary(StatsTimeRange.ALL, events, emptyList(), now, zoneId)
        assertEquals((2015..2023).map { it.toString() }, summary.timeline.map { it.label })
        assertEquals(120_000L, summary.timeline.sumOf { it.totalDurationMs })
        assertEquals(2, summary.timeline.sumOf { it.playCount })
    }

    @Test
    fun dailyTimelineUsesLocalClockHoursOnDaylightSavingTransition() {
        val zone = ZoneId.of("America/New_York")
        val now = Instant.parse("2026-03-09T03:30:00Z").toEpochMilli()
        val event = PlaybackEvent(1L, "a", now, 3_600_000L)
        val summary = calculator.calculateSummary(StatsTimeRange.DAY, listOf(event), emptyList(), now, zone)
        assertEquals("8pm", summary.timeline.last().label)
        assertEquals(3_600_000L, summary.timeline.last().totalDurationMs)
        assertEquals(1, summary.timeline.last().playCount)
    }

    @Test
    fun rankingsGroupAlbumsByIdentityAndSplitGenresLikeAndroid() {
        val now = Instant.parse("2026-10-16T15:00:00Z").toEpochMilli()
        val songs = listOf(
            Song("a", "One", "First", artists = listOf(ArtistRef(1, "First"), ArtistRef(2, "FIRST")),
                album = "Greatest Hits", albumId = 1, genre = "House; Electronic"),
            Song("b", "Two", "Second", album = "Greatest Hits", albumId = 2, genre = "house, Rock"),
            Song("c", "Three", "<unknown>", album = "Unknown Album", genre = "<unknown>")
        )
        val events = songs.mapIndexed { index, song ->
            PlaybackEvent(index.toLong(), song.id, now - index * 120_000L, 60_000L)
        }
        val summary = calculator.calculateSummary(StatsTimeRange.DAY, events, songs, now, zoneId)
        assertEquals(3, summary.totalPlayCount)
        assertEquals(2, summary.topAlbums.size)
        assertEquals(listOf("First", "Second"), summary.topArtists.map { it.artist })
        assertEquals(2, summary.topGenres.single { it.genre.equals("House", true) }.playCount)
        assertEquals(setOf("house", "electronic", "rock"), summary.topGenres.map { it.genre.lowercase() }.toSet())
    }
}
