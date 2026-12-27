// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.domain

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

import com.kayoi.pixelplayerdesktop.data.model.AlbumPlaybackSummary
import com.kayoi.pixelplayerdesktop.data.model.ArtistPlaybackSummary
import com.kayoi.pixelplayerdesktop.data.model.GenrePlaybackSummary
import com.kayoi.pixelplayerdesktop.data.model.PlaybackEvent
import com.kayoi.pixelplayerdesktop.data.model.PlaybackStatsSummary
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.SongPlaybackSummary
import com.kayoi.pixelplayerdesktop.data.model.StatsTimeRange
import com.kayoi.pixelplayerdesktop.data.model.TimelineEntry

class PlaybackStatsCalculator {

    private data class TimelineBucket(
        val label: String,
        val startMillis: Long,
        val endMillis: Long
    )

    private data class ListeningSpan(val start: Long, val end: Long) {
        val duration: Long get() = end - start
    }

    private data class PlaybackSegment(
        val songId: String,
        val start: Long,
        val end: Long,
        val playStarts: List<Long>
    ) {
        val durationMs: Long get() = end - start
        val playCount: Int get() = playStarts.size
    }

    private fun mergeSongEvents(events: List<PlaybackSegment>): List<PlaybackSegment> {
        val sorted = events.sortedWith(compareBy<PlaybackSegment> { it.start }.thenByDescending { it.end })
        if (sorted.isEmpty()) return emptyList()
        val merged = mutableListOf<PlaybackSegment>()
        var start = sorted.first().start
        var end = sorted.first().end
        var playStarts = mutableListOf(start)
        val songId = sorted.first().songId
        for (event in sorted.drop(1)) {
            if (event.start <= end) {
                val overlap = min(event.end, end) - event.start
                if (overlap <= event.durationMs / 2) playStarts.add(event.start)
                end = max(end, event.end)
            } else {
                merged.add(PlaybackSegment(songId, start, end, playStarts))
                start = event.start
                end = event.end
                playStarts = mutableListOf(start)
            }
        }
        merged.add(PlaybackSegment(songId, start, end, playStarts))
        return merged
    }

    private fun mergeSpans(segments: List<PlaybackSegment>): List<ListeningSpan> {
        val sorted = segments.sortedBy { it.start }
        val merged = mutableListOf<ListeningSpan>()
        for (segment in sorted) {
            val last = merged.lastOrNull()
            if (last != null && segment.start <= last.end) {
                merged[merged.lastIndex] = ListeningSpan(last.start, max(last.end, segment.end))
            } else {
                merged.add(ListeningSpan(segment.start, segment.end))
            }
        }
        return merged
    }

    fun calculateSummary(
        range: StatsTimeRange,
        events: List<PlaybackEvent>,
        songs: List<Song>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PlaybackStatsSummary {
        val (startBound, endBound) = range.resolveBounds(nowMillis, zoneId)
        val songMap = songs.associateBy { it.id }

        val lowerBound = startBound ?: 0L
        val segmentsBySong = events.mapNotNull { event ->
            val duration = if (event.durationMs > 0L) event.durationMs else (songMap[event.songId]?.duration ?: 0L)
            val end = event.timestamp.coerceAtLeast(0L)
            val start = (end - duration.coerceAtLeast(0L)).coerceAtLeast(0L)
            if (min(end, endBound) <= max(start, lowerBound)) null
            else PlaybackSegment(event.songId, start, end, listOf(start))
        }.groupBy { it.songId }.mapValues { (_, songEvents) ->
            mergeSongEvents(songEvents).map { segment ->
                segment.copy(
                    start = max(segment.start, lowerBound),
                    end = min(segment.end, endBound),
                    playStarts = segment.playStarts.filter { it >= lowerBound && it < endBound }
                )
            }
        }
        val segments = segmentsBySong.values.flatten()
        val totalPlays = segments.sumOf { it.playCount }
        val spans = mergeSpans(segments)
        val totalDuration = spans.sumOf { it.duration }
        val uniqueSongs = segmentsBySong.size
        val effectiveStart = startBound ?: spans.firstOrNull()?.start ?: nowMillis

        val daySpan = if (effectiveStart < endBound) {
            val startDate = Instant.ofEpochMilli(effectiveStart).atZone(zoneId).toLocalDate()
            val endDate = Instant.ofEpochMilli(endBound).atZone(zoneId).toLocalDate()
            max(1L, ChronoUnit.DAYS.between(startDate, endDate) + 1)
        } else {
            1L
        }

        val averageDailyDuration = if (daySpan > 0) totalDuration / daySpan else totalDuration

        val allSongsSummary = segmentsBySong.mapNotNull { (songId, songEvents) ->
            val song = songMap[songId] ?: return@mapNotNull null
            SongPlaybackSummary(
                songId = songId,
                title = song.title.ifBlank { song.path.substringAfterLast('/') },
                artist = song.displayArtist.ifBlank { "Unknown Artist" },
                albumArtUri = song.albumArtUriString,
                totalDurationMs = songEvents.sumOf { it.durationMs },
                playCount = songEvents.sumOf { it.playCount }
            )
        }.sortedWith(
            compareByDescending<SongPlaybackSummary> { it.totalDurationMs }
                .thenByDescending { it.playCount }
        )

        val topSongs = allSongsSummary.take(5)

        val topArtists = segmentsBySong.entries.flatMap { (songId, songEvents) ->
            artistNames(songMap[songId]).map { artist -> artist to songEvents }
        }.groupBy({ it.first }, { it.second })
            .map { (artist, eventLists) ->
                val artistEvents = eventLists.flatten()
                ArtistPlaybackSummary(
                    artist = artist,
                    totalDurationMs = artistEvents.sumOf { it.durationMs },
                    playCount = artistEvents.sumOf { it.playCount },
                    uniqueSongs = artistEvents.map { it.songId }.distinct().size
                )
            }.filterNot { isMissingTag(it.artist, "Unknown Artist") }
            .sortedWith(
                compareByDescending<ArtistPlaybackSummary> { it.totalDurationMs }
                    .thenByDescending { it.playCount }
            ).take(5)

        val topAlbums = segmentsBySong.entries.mapNotNull { (songId, songEvents) ->
            val song = songMap[songId] ?: return@mapNotNull null
            if (isMissingTag(song.album, "Unknown Album")) return@mapNotNull null
            song to songEvents
        }.groupBy { (song, _) ->
            if (song.albumId != 0L) song.albumId.toString()
            else "${song.album.trim().lowercase(Locale.ROOT)}:${song.albumArtist ?: song.displayArtist}"
        }.map { (_, entries) ->
            val flattened = entries.flatMap { it.second }
            AlbumPlaybackSummary(
                album = entries.first().first.album,
                albumArtUri = entries.firstNotNullOfOrNull { it.first.albumArtUriString },
                totalDurationMs = flattened.sumOf { it.durationMs },
                playCount = flattened.sumOf { it.playCount },
                uniqueSongs = entries.size
            )
        }.sortedWith(
            compareByDescending<AlbumPlaybackSummary> { it.totalDurationMs }
                .thenByDescending { it.playCount }
        ).take(5)

        val topGenres = segmentsBySong.entries.flatMap { (songId, songEvents) ->
            genreNames(songMap[songId]?.genre).map { genre -> Triple(genre, songId, songEvents) }
        }.groupBy { genreKey(it.first) }
            .map { (_, entries) ->
                val flattened = entries.flatMap { it.third }
                val uniqueArtists = entries.flatMap { artistNames(songMap[it.second]) }
                    .distinctBy { it.trim().lowercase(Locale.ROOT) }.size
                GenrePlaybackSummary(
                    genre = entries.first().first,
                    totalDurationMs = flattened.sumOf { it.durationMs },
                    playCount = flattened.sumOf { it.playCount },
                    uniqueArtists = uniqueArtists
                )
            }.sortedWith(
                compareByDescending<GenrePlaybackSummary> { it.totalDurationMs }
                    .thenByDescending { it.playCount }
            ).take(5)

        val durationByDate = mutableMapOf<LocalDate, Long>()
        for (span in spans) {
            var cursor = span.start
            while (cursor < span.end) {
                val date = Instant.ofEpochMilli(cursor).atZone(zoneId).toLocalDate()
                val nextDay = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
                val sliceEnd = min(span.end, nextDay)
                durationByDate[date] = (durationByDate[date] ?: 0L) + sliceEnd - cursor
                cursor = sliceEnd
            }
        }
        val datesWithEvents = durationByDate.keys.sorted()
        val activeDays = datesWithEvents.size
        var longestStreak = 0
        var currentStreak = 0
        var lastDate: LocalDate? = null
        for (date in datesWithEvents) {
            currentStreak = if (lastDate == null || date == lastDate.plusDays(1)) currentStreak + 1 else 1
            longestStreak = max(longestStreak, currentStreak)
            lastDate = date
        }

        val durationsByDayOfWeek = durationByDate.entries.groupBy { it.key.dayOfWeek }
            .mapValues { (_, days) -> days.sumOf { it.value } }
        val peakDay = durationsByDayOfWeek.maxByOrNull { it.value }
        val peakDayLabel = peakDay?.key?.getDisplayName(TextStyle.FULL, Locale.getDefault())
        val peakDayDuration = peakDay?.value ?: 0L

        val sessionDurations = mutableListOf<Long>()
        var sessionEnd = 0L
        var sessionDuration = 0L
        for (span in spans) {
            if (sessionDuration > 0 && span.start - sessionEnd > Duration.ofMinutes(30).toMillis()) {
                sessionDurations.add(sessionDuration)
                sessionDuration = 0L
            }
            sessionDuration += span.duration
            sessionEnd = span.end
        }
        if (sessionDuration > 0) sessionDurations.add(sessionDuration)

        val timelineBuckets = createTimelineBuckets(range, zoneId, Instant.ofEpochMilli(endBound), spans)
        val timelineEntries = accumulateTimelineEntries(timelineBuckets, spans, segments.flatMap { it.playStarts })

        return PlaybackStatsSummary(
            range = range,
            startTimestamp = startBound,
            endTimestamp = endBound,
            totalDurationMs = totalDuration,
            totalPlayCount = totalPlays,
            uniqueSongs = uniqueSongs,
            averageDailyDurationMs = averageDailyDuration,
            songs = allSongsSummary,
            topSongs = topSongs,
            topArtists = topArtists,
            topAlbums = topAlbums,
            topGenres = topGenres,
            timeline = timelineEntries,
            activeDays = activeDays,
            longestStreakDays = longestStreak,
            totalSessions = sessionDurations.size,
            averageSessionDurationMs = if (sessionDurations.isEmpty()) 0L else sessionDurations.sum() / sessionDurations.size,
            longestSessionDurationMs = sessionDurations.maxOrNull() ?: 0L,
            averageSessionsPerDay = sessionDurations.size.toDouble() / daySpan,
            peakDayLabel = peakDayLabel,
            peakDayDurationMs = peakDayDuration
        )
    }

    private fun isMissingTag(value: String, unknownLabel: String): Boolean {
        val normalized = value.trim().lowercase(Locale.ROOT)
        return normalized.isEmpty() || normalized == "unknown" || normalized == "<unknown>" ||
            normalized == unknownLabel.lowercase(Locale.ROOT)
    }

    private fun artistNames(song: Song?): List<String> {
        if (song == null) return listOf("Unknown Artist")
        val artists = song.artists.sortedByDescending { it.isPrimary }
            .map { it.name.trim() }.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
        return artists.ifEmpty { listOf(song.displayArtist.trim().ifBlank { "Unknown Artist" }) }
    }

    private fun genreNames(raw: String?): List<String> = raw.orEmpty().split(GENRE_SEPARATORS)
        .map { it.trim().trimStart('&').trim().replace(GENRE_WHITESPACE, " ") }
        .filterNot { isMissingTag(it, "Unknown Genre") }
        .distinctBy(::genreKey)

    private fun genreKey(name: String): String = Normalizer.normalize(name.trim(), Normalizer.Form.NFC)
        .replace(GENRE_WHITESPACE, " ").lowercase(Locale.ROOT).replace(' ', '_').replace('/', '_')

    private fun createTimelineBuckets(
        range: StatsTimeRange,
        zoneId: ZoneId,
        now: Instant,
        spans: List<ListeningSpan>
    ): List<TimelineBucket> {
        return when (range) {
            StatsTimeRange.DAY -> {
                val day = now.atZone(zoneId).toLocalDate()
                val formatter = DateTimeFormatter.ofPattern("ha", Locale.getDefault())
                val edges = (0 until 24 step 4).map { hour -> day.atTime(hour, 0).atZone(zoneId).toInstant() } +
                    day.plusDays(1).atStartOfDay(zoneId).toInstant()
                (0 until 6).map { index ->
                    TimelineBucket(
                        label = formatter.format(edges[index].atZone(zoneId)).lowercase(Locale.getDefault()),
                        startMillis = edges[index].toEpochMilli(),
                        endMillis = edges[index + 1].toEpochMilli()
                    )
                }
            }
            StatsTimeRange.WEEK -> {
                val startOfWeek = now.atZone(zoneId).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                (0 until 7).map { index ->
                    val day = startOfWeek.plusDays(index.toLong())
                    val start = day.atStartOfDay(zoneId).toInstant()
                    val end = day.plusDays(1).atStartOfDay(zoneId).toInstant()
                    TimelineBucket(
                        label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        startMillis = start.toEpochMilli(),
                        endMillis = end.toEpochMilli()
                    )
                }
            }
            StatsTimeRange.MONTH -> {
                val yearMonth = YearMonth.from(now.atZone(zoneId))
                val daysInMonth = yearMonth.lengthOfMonth()
                (0 until 4).mapNotNull { index ->
                    val startDay = index * 7 + 1
                    if (startDay > daysInMonth) return@mapNotNull null
                    val endDay = if (index == 3) daysInMonth else min(startDay + 6, daysInMonth)
                    val start = yearMonth.atDay(startDay).atStartOfDay(zoneId).toInstant()
                    val end = yearMonth.atDay(endDay).plusDays(1).atStartOfDay(zoneId).toInstant()
                    TimelineBucket(
                        label = "Week ${index + 1}",
                        startMillis = start.toEpochMilli(),
                        endMillis = end.toEpochMilli()
                    )
                }
            }
            StatsTimeRange.YEAR -> {
                val year = Year.from(now.atZone(zoneId))
                (1..12).map { monthIndex ->
                    val start = year.atMonth(monthIndex).atDay(1).atStartOfDay(zoneId).toInstant()
                    val end = year.atMonth(monthIndex).atEndOfMonth().plusDays(1).atStartOfDay(zoneId).toInstant()
                    TimelineBucket(
                        label = year.atMonth(monthIndex).month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        startMillis = start.toEpochMilli(),
                        endMillis = end.toEpochMilli()
                    )
                }
            }
            StatsTimeRange.ALL -> {
                val firstYear = Instant.ofEpochMilli(spans.firstOrNull()?.start ?: now.toEpochMilli()).atZone(zoneId).year
                val lastYear = Instant.ofEpochMilli(spans.lastOrNull()?.end ?: now.toEpochMilli()).atZone(zoneId).year
                (firstYear..lastYear).map { y ->
                    val start = Year.of(y).atDay(1).atStartOfDay(zoneId).toInstant()
                    val end = Year.of(y + 1).atDay(1).atStartOfDay(zoneId).toInstant()
                    TimelineBucket(
                        label = y.toString(),
                        startMillis = start.toEpochMilli(),
                        endMillis = end.toEpochMilli()
                    )
                }
            }
        }
    }

    private fun accumulateTimelineEntries(
        buckets: List<TimelineBucket>,
        spans: List<ListeningSpan>,
        playStarts: List<Long>
    ): List<TimelineEntry> = buckets.map { bucket ->
        val duration = spans.sumOf { span ->
            (min(span.end, bucket.endMillis) - max(span.start, bucket.startMillis)).coerceAtLeast(0L)
        }
        val plays = playStarts.count { start -> start >= bucket.startMillis && start < bucket.endMillis }
        TimelineEntry(label = bucket.label, totalDurationMs = duration, playCount = plays)
    }
    private companion object {
        val GENRE_SEPARATORS = Regex("""\s*[;,|\\\u0000]\s*""")
        val GENRE_WHITESPACE = Regex("""\s+""")
    }

}
