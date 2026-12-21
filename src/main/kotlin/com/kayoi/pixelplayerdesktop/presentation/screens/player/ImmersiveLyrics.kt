// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import com.kayoi.pixelplayerdesktop.data.model.SyncedLine
import com.kayoi.pixelplayerdesktop.data.model.SyncedWord

/**
 * Pure timing/entry model for the fullscreen karaoke stage. Kept free of Compose and Android
 * types so it can be unit-tested and reasoned about without a window.
 */

/**
 * A pause longer than this between the end of one sung line and the start of the next gets an
 * animated interlude (the "..." dots). Measured from the line's estimated/known end, not its
 * start, so a long line is never cut short by its own interlude.
 */
internal const val INTERLUDE_GAP_THRESHOLD_MS = 3500L

/** How long before the next line the interlude becomes the active entry. */
internal const val INTERLUDE_LEAD_MS = 2200L

/**
 * A word cluster longer than this is allowed to break across lines. TTML/CJK spans without
 * spaces can otherwise turn a whole phrase into one unbreakable cluster whose tail clips away.
 */
internal const val KARAOKE_MAX_CLUSTER_CHARS = 10

/** One row of the stage: a lyric line, or an instrumental interlude between lines. */
internal sealed interface LyricStageEntry {
    val timeMs: Long

    data class Line(
        val lineIndex: Int,
        val line: SyncedLine
    ) : LyricStageEntry {
        override val timeMs: Long get() = line.time.toLong()
    }

    data class Interlude(
        /** Index of the last line before this interlude, or -1 when nothing has played yet. */
        val afterLineIndex: Int,
        val startMs: Long,
        val endMs: Long
    ) : LyricStageEntry {
        override val timeMs: Long get() = startMs
    }
}

private fun SyncedLine.isBlankLine(): Boolean =
    line.isBlank() && background?.text.isNullOrBlank()

private fun SyncedLine.hasWordTimings(): Boolean = !words.isNullOrEmpty()

/**
 * Best-effort end time of a sung line.
 * - Word-synced lines use the last word's explicit end, or a short estimate after its start.
 * - Line-synced lines estimate from the text length (roughly 110 ms per character, clamped),
 *   never past the next line.
 */
internal fun estimatedLineEndMs(line: SyncedLine, nextLineStartMs: Long?): Long {
    val startMs = line.time.toLong()
    val words = line.words
    if (!words.isNullOrEmpty()) {
        val lastWord = words.last()
        val rawEnd = lastWord.endTime?.toLong() ?: (lastWord.time.toLong() + 350L)
        val bounded = if (nextLineStartMs != null) rawEnd.coerceAtMost(nextLineStartMs) else rawEnd
        return bounded.coerceAtLeast(startMs + 1L)
    }
    val estimated = startMs + (line.line.length * 110L).coerceIn(1_200L, 5_000L)
    val bounded = if (nextLineStartMs != null) minOf(estimated, nextLineStartMs) else estimated
    return bounded.coerceAtLeast(startMs + 1L)
}

/**
 * Turns the parsed synced lines into stage rows:
 * - blank/placeholder lines (already used by the parser for breaks) become interludes,
 * - silent gaps between two sung lines get an interlude that activates shortly before the next
 *   line starts, so the dots pulse while the singer waits. Only a real gap after the previous
 *   line finished qualifies (see [estimatedLineEndMs]); for line-synced lyrics, which have no
 *   timings to prove the line ended, a wider safety margin is required.
 */
internal fun buildLyricStageEntries(
    lines: List<SyncedLine>,
    interludeGapThresholdMs: Long = INTERLUDE_GAP_THRESHOLD_MS,
    interludeLeadMs: Long = INTERLUDE_LEAD_MS
): List<LyricStageEntry> {
    val entries = ArrayList<LyricStageEntry>(lines.size)
    var lastLineIndex = -1

    for (index in lines.indices) {
        val line = lines[index]
        val next = lines.getOrNull(index + 1)
        val startMs = line.time.toLong()

        if (line.isBlankLine()) {
            val endMs = next?.time?.toLong() ?: (startMs + interludeLeadMs)
            if (endMs > startMs) {
                entries += LyricStageEntry.Interlude(
                    afterLineIndex = lastLineIndex,
                    startMs = startMs,
                    endMs = endMs
                )
            }
            continue
        }

        entries += LyricStageEntry.Line(lineIndex = index, line = line)
        lastLineIndex = index

        if (next != null && !next.isBlankLine()) {
            val nextStartMs = next.time.toLong()
            val lineEndMs = estimatedLineEndMs(line, nextStartMs)
            val gapMs = nextStartMs - lineEndMs
            val hasWords = line.hasWordTimings()
            // Line-synced lines cannot prove where they end, so require a wider margin before
            // showing an interlude that could otherwise stomp on the last sung words.
            val enoughRoom = gapMs > interludeGapThresholdMs &&
                (hasWords || (nextStartMs - startMs) > interludeGapThresholdMs + 4_000L)
            if (enoughRoom) {
                val interludeStart = (nextStartMs - interludeLeadMs)
                    .coerceAtLeast(lineEndMs + 150L)
                    .coerceAtMost(nextStartMs - 1L)
                if (interludeStart < nextStartMs) {
                    entries += LyricStageEntry.Interlude(
                        afterLineIndex = index,
                        startMs = interludeStart,
                        endMs = nextStartMs
                    )
                }
            }
        }
    }

    return entries
}

/** Index of the entry that is current at [positionMs], or -1 before the first entry. */
internal fun activeStageEntryIndex(entries: List<LyricStageEntry>, positionMs: Long): Int =
    entries.indexOfLast { it.timeMs <= positionMs }

/** Continuous 0..1 fill of a whole line, used for line-synced lyrics without word timings. */
internal fun karaokeLineFill(positionMs: Long, lineStartMs: Long, lineEndMs: Long): Float {
    val spanMs = (lineEndMs - lineStartMs).coerceAtLeast(1L)
    return ((positionMs - lineStartMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)
}

/**
 * Continuous 0..1 fill of one word. The word ends at its explicit end time when the TTML/LRC
 * provides one, otherwise where the next word starts (or at the end of the line for the last
 * word). Unlike the pop-emphasis timing in [resolveWordVisualStates], this is meant to sweep
 * smoothly across the whole word.
 */
internal fun karaokeWordFill(
    word: SyncedWord,
    nextWordStartMs: Long?,
    lineEndMs: Long,
    positionMs: Long
): Float {
    val startMs = word.time.toLong()
    val rawEndMs = word.endTime?.toLong() ?: nextWordStartMs ?: lineEndMs
    val endMs = rawEndMs.coerceAtLeast(startMs + 1L)
    if (positionMs <= startMs) return 0f
    if (positionMs >= endMs) return 1f
    return (positionMs - startMs).toFloat() / (endMs - startMs).toFloat()
}

/**
 * Groups syllable spans into clusters that should stay on one line, breaking clusters that grew
 * past [maxClusterChars] so a long CJK phrase from TTML without spaces can still wrap.
 */
internal fun clusterKaraokeWords(
    words: List<SyncedWord>,
    maxClusterChars: Int = KARAOKE_MAX_CLUSTER_CHARS
): List<SyncedWordCluster> {
    if (words.isEmpty()) return emptyList()

    val clusters = mutableListOf<SyncedWordCluster>()
    var current = mutableListOf<SyncedWord>()
    var currentStartIndex = 0
    var currentChars = 0

    words.forEachIndexed { index, word ->
        val startsNew = word.startsNewWord || current.isEmpty()
        val wouldOverflow = current.isNotEmpty() &&
            !word.startsNewWord &&
            currentChars + word.word.length > maxClusterChars
        if (startsNew || wouldOverflow) {
            if (current.isNotEmpty()) {
                clusters += SyncedWordCluster(startIndex = currentStartIndex, words = current.toList())
            }
            current = mutableListOf()
            currentStartIndex = index
            currentChars = 0
        }
        current += word
        currentChars += word.word.length
    }

    if (current.isNotEmpty()) {
        clusters += SyncedWordCluster(startIndex = currentStartIndex, words = current.toList())
    }
    return clusters
}
