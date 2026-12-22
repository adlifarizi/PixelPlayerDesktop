// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import kotlin.math.roundToLong

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

import com.kayoi.pixelplayerdesktop.data.model.SyncedLine
import com.kayoi.pixelplayerdesktop.data.model.SyncedWord

internal data class SyncedWordCluster(
    val startIndex: Int,
    val words: List<SyncedWord>
)

internal enum class LyricWordPhase {
    Future,
    Active,
    Completed
}

internal data class LyricWordVisualState(
    val phase: LyricWordPhase,
    val progress: Float
)

internal const val MAX_WORD_EMPHASIS_DURATION_MS = 240L
internal const val ACTIVE_WORD_SCALE_DELTA = 0.08f

@Stable
internal class WordSyncState(
    private val words: List<SyncedWord>,
    private val lineStartTimeMs: Long,
    private val lineEndTimeMs: Long,
    private val positionState: State<Long>
) {
    private val activeWordIndex: State<Int> = derivedStateOf {
        val position = positionState.value
        if (position < lineStartTimeMs || position >= lineEndTimeMs) {
            -1
        } else {
            words.indexOfLast { it.time.toLong() <= position }
        }
    }

    fun isHighlighted(index: Int): Boolean = activeWordIndex.value >= index

    fun scaleFor(index: Int): Float {
        val activeIndex = activeWordIndex.value
        if (index != activeIndex) return 1f
        val activeWord = words[activeIndex]
        val position = positionState.value
        if (activeWord.endTime?.let { position >= it.toLong() } == true) return 1f
        val progress = resolveActiveWordProgress(
            words = words,
            activeIndex = activeIndex,
            positionMs = position,
            lineEndTimeMs = lineEndTimeMs
        )
        return 1f + ACTIVE_WORD_SCALE_DELTA * (1f - progress.coerceIn(0f, 1f))
    }
}

internal fun clusterSyncedWords(words: List<SyncedWord>): List<SyncedWordCluster> {
    if (words.isEmpty()) return emptyList()

    val clusters = mutableListOf<SyncedWordCluster>()
    var currentWords = mutableListOf<SyncedWord>()
    var currentStartIndex = 0

    words.forEachIndexed { index, word ->
        if (word.startsNewWord && currentWords.isNotEmpty()) {
            clusters += SyncedWordCluster(startIndex = currentStartIndex, words = currentWords.toList())
            currentWords = mutableListOf()
            currentStartIndex = index
        } else if (currentWords.isEmpty()) {
            currentStartIndex = index
        }

        currentWords += word
    }

    if (currentWords.isNotEmpty()) {
        clusters += SyncedWordCluster(startIndex = currentStartIndex, words = currentWords.toList())
    }

    return clusters
}

internal fun resolveWordVisualStates(
    words: List<SyncedWord>,
    positionMs: Long,
    lineStartTimeMs: Long,
    lineEndTimeMs: Long
): List<LyricWordVisualState> {
    if (words.isEmpty()) return emptyList()
    if (positionMs < lineStartTimeMs || positionMs >= lineEndTimeMs) {
        return List(words.size) { LyricWordVisualState(LyricWordPhase.Future, 0f) }
    }

    val activeIndex = words.indexOfLast { it.time.toLong() <= positionMs }
    if (activeIndex < 0) {
        return List(words.size) { LyricWordVisualState(LyricWordPhase.Future, 0f) }
    }

    val activeWord = words[activeIndex]
    val activeProgress = resolveActiveWordProgress(
        words = words,
        activeIndex = activeIndex,
        positionMs = positionMs,
        lineEndTimeMs = lineEndTimeMs
    )
    val isPastActiveWordEnd = activeWord.endTime?.let { positionMs >= it.toLong() } ?: false

    return List(words.size) { index ->
        when {
            index < activeIndex || (index == activeIndex && isPastActiveWordEnd) -> {
                LyricWordVisualState(LyricWordPhase.Completed, 1f)
            }
            index == activeIndex -> LyricWordVisualState(LyricWordPhase.Active, activeProgress)
            else -> LyricWordVisualState(LyricWordPhase.Future, 0f)
        }
    }
}

private fun resolveActiveWordProgress(
    words: List<SyncedWord>,
    activeIndex: Int,
    positionMs: Long,
    lineEndTimeMs: Long
): Float {
    val activeWord = words[activeIndex]
    val activeWordStart = activeWord.time.toLong()
    val nextWordStart = words.getOrNull(activeIndex + 1)?.time?.toLong() ?: lineEndTimeMs
    val targetWordEnd = activeWord.endTime?.toLong() ?: nextWordStart
    val normalizedEnd = normalizeWordEndTime(
        currentWordTimeMs = activeWordStart,
        nextWordTimeMs = targetWordEnd,
        lineEndTimeMs = lineEndTimeMs
    )
    val emphasisEnd = minOf(normalizedEnd, activeWordStart + MAX_WORD_EMPHASIS_DURATION_MS)
    val emphasisDuration = (emphasisEnd - activeWordStart).coerceAtLeast(1L)
    return (
        (positionMs - activeWordStart).toFloat() / emphasisDuration.toFloat()
    ).coerceIn(0f, 1f)
}

internal fun resolveWordScale(
    state: LyricWordVisualState,
    motionEnabled: Boolean = true
): Float {
    if (!motionEnabled || state.phase != LyricWordPhase.Active) return 1f
    return 1f + ACTIVE_WORD_SCALE_DELTA * (1f - state.progress.coerceIn(0f, 1f))
}

internal fun normalizeWordEndTime(
    currentWordTimeMs: Long,
    nextWordTimeMs: Long,
    lineEndTimeMs: Long
): Long {
    val minEnd = currentWordTimeMs + 1L
    val boundedLineEnd = lineEndTimeMs.coerceAtLeast(minEnd)
    return nextWordTimeMs.coerceIn(minEnd, boundedLineEnd)
}

internal fun resolveLineEndTimeMs(line: SyncedLine, nextLineStartMs: Int): Long {
    val baseEnd = if (nextLineStartMs > 0) nextLineStartMs.toLong() else Long.MAX_VALUE
    val lastWordStart = line.words?.maxOfOrNull { it.time.toLong() } ?: line.time.toLong()
    return if (nextLineStartMs > 0) maxOf(baseEnd, lastWordStart + 1L) else lastWordStart + 5000L
}

@Composable
internal fun rememberInterpolatedPlaybackPosition(
    sampledPositionState: State<Long>,
    initialPositionMs: Long,
    isPlaying: Boolean,
    activeLineHasWordTimings: State<Boolean>,
    lyricsVisible: State<Boolean>,
    windowActive: Boolean,
    playbackSpeed: Float = 1f
): State<Long> {
    val interpolatedPositionMs = remember(sampledPositionState) {
        mutableLongStateOf(initialPositionMs.coerceAtLeast(0L))
    }
    val safePlaybackSpeed = playbackSpeed.takeIf { it.isFinite() && it > 0f } ?: 1f

    LaunchedEffect(sampledPositionState, isPlaying, windowActive, safePlaybackSpeed) {
        var anchorPositionMs = sampledPositionState.value.coerceAtLeast(0L)
        var anchorNano = System.nanoTime()
        interpolatedPositionMs.longValue = anchorPositionMs
        coroutineScope {
            // New position samples re-anchor the loop instead of restarting it.
            launch {
                snapshotFlow { sampledPositionState.value }.collect { sampled ->
                    anchorPositionMs = sampled.coerceAtLeast(0L)
                    anchorNano = System.nanoTime()
                    interpolatedPositionMs.longValue = anchorPositionMs
                }
            }
            snapshotFlow {
                isPlaying && windowActive && activeLineHasWordTimings.value && lyricsVisible.value
            }.collectLatest { shouldInterpolate ->
                if (!shouldInterpolate) return@collectLatest
                anchorPositionMs = sampledPositionState.value.coerceAtLeast(0L)
                anchorNano = System.nanoTime()
                interpolatedPositionMs.longValue = anchorPositionMs
                while (true) {
                    delay(33L)
                    val elapsedMs = ((System.nanoTime() - anchorNano) / 1_000_000L).coerceAtLeast(0L)
                    interpolatedPositionMs.longValue =
                        anchorPositionMs + (elapsedMs * safePlaybackSpeed).roundToLong()
                }
            }
        }
    }

    return interpolatedPositionMs
}
