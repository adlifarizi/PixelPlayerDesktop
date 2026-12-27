// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import com.kayoi.pixelplayerdesktop.data.model.PlaybackStatsSummary
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.StatsTimeRange
import com.kayoi.pixelplayerdesktop.domain.PlaybackStatsCalculator
import com.kayoi.pixelplayerdesktop.domain.repository.MusicRepository

class StatsStateHolder(
    private val musicRepository: MusicRepository,
    coroutineScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val statsJob = SupervisorJob(coroutineScope.coroutineContext[Job])
    private val statsScope = CoroutineScope(coroutineScope.coroutineContext + statsJob)
    private val calculator = PlaybackStatsCalculator()

    private val _selectedRange = MutableStateFlow(StatsTimeRange.WEEK)
    val selectedRange: StateFlow<StatsTimeRange> = _selectedRange.asStateFlow()

    private val _homeOverview = MutableStateFlow<PlaybackStatsSummary?>(null)
    val homeOverview: StateFlow<PlaybackStatsSummary?> = _homeOverview.asStateFlow()

    private val _currentSummary = MutableStateFlow<PlaybackStatsSummary?>(null)
    val currentSummary: StateFlow<PlaybackStatsSummary?> = _currentSummary.asStateFlow()

    private val homeOverviewRanges = listOf(
        StatsTimeRange.WEEK,
        StatsTimeRange.MONTH,
        StatsTimeRange.DAY,
        StatsTimeRange.YEAR,
        StatsTimeRange.ALL
    )

    init {
        statsScope.launch {
            musicRepository.getPlaybackEventsFlow(limit = 1).collect {
                val songs = musicRepository.getAllSongs()
                refreshStats(songs)
            }
        }
    }

    fun selectRange(range: StatsTimeRange) {
        if (_selectedRange.value == range) return
        _selectedRange.value = range
        statsScope.launch {
            val songs = musicRepository.getAllSongs()
            val now = System.currentTimeMillis()
            val events = loadEvents(range, now)
            val summary = calculator.calculateSummary(range, events, songs, now)
            if (_selectedRange.value == range) _currentSummary.value = summary
        }
    }

    private suspend fun loadEvents(range: StatsTimeRange, now: Long) =
        musicRepository.getPlaybackEventsBetween(range.resolveBounds(now).first ?: 0L, now)

    suspend fun stop() {
        statsJob.cancelAndJoin()
    }

    suspend fun refreshStats(songs: List<Song>? = null) {
        val targetSongs = songs ?: musicRepository.getAllSongs()
        val now = System.currentTimeMillis()
        val selectedRange = _selectedRange.value
        val start = if (selectedRange == StatsTimeRange.ALL) 0L else
            homeOverviewRanges.filter { it != StatsTimeRange.ALL }
                .minOf { it.resolveBounds(now).first ?: 0L }
        val events = musicRepository.getPlaybackEventsBetween(start, now)

        var foundHomeSummary: PlaybackStatsSummary? = null
        for (range in homeOverviewRanges) {
            val rangeEvents = if (range == StatsTimeRange.ALL && selectedRange != StatsTimeRange.ALL) loadEvents(range, now) else events
            val summary = calculator.calculateSummary(range, rangeEvents, targetSongs, now)
            if (summary.hasListeningActivity()) {
                foundHomeSummary = summary
                break
            }
        }
        _homeOverview.value = foundHomeSummary

        val selectedSummary = calculator.calculateSummary(selectedRange, events, targetSongs, now)
        if (_selectedRange.value == selectedRange) _currentSummary.value = selectedSummary
    }
}
