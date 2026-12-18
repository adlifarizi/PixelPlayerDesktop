// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import com.kayoi.pixelplayerdesktop.data.model.SyncedLine
import com.kayoi.pixelplayerdesktop.data.model.SyncedWord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ImmersiveLyricsTest {

    @Test
    fun buildEntries_mapsBlankLinesToInterludesAndKeepsSungLines() {
        val lines = listOf(
            SyncedLine(time = 1_000, line = "First line"),
            SyncedLine(time = 4_000, line = ""),
            SyncedLine(time = 12_000, line = "Second line")
        )

        val entries = buildLyricStageEntries(lines)

        assertEquals(3, entries.size)
        val first = entries[0] as LyricStageEntry.Line
        assertEquals(0, first.lineIndex)
        assertEquals(1_000L, first.timeMs)

        val interlude = entries[1] as LyricStageEntry.Interlude
        assertEquals(0, interlude.afterLineIndex)
        assertEquals(4_000L, interlude.startMs)
        assertEquals(12_000L, interlude.endMs)

        val second = entries[2] as LyricStageEntry.Line
        assertEquals(2, second.lineIndex)
    }

    @Test
    fun buildEntries_addsLeadInInterludeForLongSilentGap() {
        val lines = listOf(
            SyncedLine(time = 1_000, line = "First"),
            SyncedLine(time = 10_000, line = "Second")
        )

        val entries = buildLyricStageEntries(lines)

        assertEquals(3, entries.size)
        val interlude = entries[1] as LyricStageEntry.Interlude
        assertEquals(0, interlude.afterLineIndex)
        // Interlude activates INTERLUDE_LEAD_MS before the next line starts.
        assertEquals(10_000L - INTERLUDE_LEAD_MS, interlude.startMs)
        assertEquals(10_000L, interlude.endMs)
    }

    @Test
    fun buildEntries_shortGapGetsNoInterlude() {
        val lines = listOf(
            SyncedLine(time = 1_000, line = "First"),
            SyncedLine(time = 4_000, line = "Second")
        )

        val entries = buildLyricStageEntries(lines)

        assertEquals(2, entries.size)
        assertTrue(entries.all { it is LyricStageEntry.Line })
    }

    @Test
    fun buildEntries_blankLineBeforeAnySungLineUsesMinusOneAfterIndex() {
        val lines = listOf(
            SyncedLine(time = 500, line = ""),
            SyncedLine(time = 3_000, line = "First")
        )

        val entries = buildLyricStageEntries(lines)

        val interlude = entries.first() as LyricStageEntry.Interlude
        assertEquals(-1, interlude.afterLineIndex)
        assertEquals(500L, interlude.startMs)
        assertEquals(3_000L, interlude.endMs)
    }

    @Test
    fun buildEntries_wordSyncedLineEndingLateNeverGetsInterludeOverItsTail() {
        val longLine = SyncedLine(
            time = 9_000,
            line = "Dancing in the afterglow",
            words = listOf(
                SyncedWord(time = 9_000, word = "Dancing", endTime = 11_000),
                SyncedWord(time = 11_000, word = "in", endTime = 12_000),
                SyncedWord(time = 12_000, word = "the", endTime = 13_000),
                SyncedWord(time = 13_000, word = "afterglow", endTime = 14_800)
            )
        )
        val lines = listOf(longLine, SyncedLine(time = 15_000, line = "Next"))

        val entries = buildLyricStageEntries(lines)

        // Only 200 ms between the last word's end and the next line: no interlude may cut the line.
        assertEquals(2, entries.size)
        assertTrue(entries.all { it is LyricStageEntry.Line })
    }

    @Test
    fun buildEntries_wordSyncedLongPauseStartsAfterTheLastWordEnds() {
        val line = SyncedLine(
            time = 9_000,
            line = "Dancing in the afterglow",
            words = listOf(
                SyncedWord(time = 9_000, word = "Dancing", endTime = 9_420),
                SyncedWord(time = 9_420, word = "in", endTime = 9_840),
                SyncedWord(time = 9_840, word = "the", endTime = 10_260),
                SyncedWord(time = 10_260, word = "afterglow", endTime = 11_360)
            )
        )
        val lines = listOf(line, SyncedLine(time = 15_000, line = "Next"))

        val entries = buildLyricStageEntries(lines)

        val interlude = entries[1] as LyricStageEntry.Interlude
        // The pause is 3.64 s (> threshold) and the interlude leads the next line.
        assertEquals(15_000L - INTERLUDE_LEAD_MS, interlude.startMs)
        assertEquals(15_000L, interlude.endMs)
        // Never before the line actually finished + a small gap.
        assertTrue(interlude.startMs >= 11_360L)
    }

    @Test
    fun buildEntries_lineSyncedNeedsWiderMarginBeforeInterlude() {
        // 40 characters at ~110 ms each: the line is estimated to end around 5.4 s.
        val longLine = SyncedLine(time = 1_000, line = "A".repeat(40))
        val shortGap = buildLyricStageEntries(listOf(longLine, SyncedLine(time = 8_000, line = "Next")))
        // 8 s total is not enough room to prove the long line ended before an interlude.
        assertTrue(shortGap.all { it is LyricStageEntry.Line })

        val longGap = buildLyricStageEntries(listOf(longLine, SyncedLine(time = 12_000, line = "Next")))
        assertEquals(3, longGap.size)
        assertTrue(longGap[1] is LyricStageEntry.Interlude)
    }

    @Test
    fun estimatedLineEnd_usesLastWordEndThenLengthEstimate() {
        val wordLine = SyncedLine(
            time = 1_000,
            line = "Hello world",
            words = listOf(
                SyncedWord(time = 1_000, word = "Hello", endTime = 1_400),
                SyncedWord(time = 1_400, word = "world", endTime = 2_100)
            )
        )
        assertEquals(2_100L, estimatedLineEndMs(wordLine, 4_000L))
        // Never past the next line.
        assertEquals(2_000L, estimatedLineEndMs(wordLine, 2_000L))

        val noEndWord = SyncedLine(
            time = 1_000,
            line = "Hello",
            words = listOf(SyncedWord(time = 1_000, word = "Hello"))
        )
        assertEquals(1_350L, estimatedLineEndMs(noEndWord, 4_000L))

        val plainLine = SyncedLine(time = 1_000, line = "A".repeat(40))
        assertEquals(5_400L, estimatedLineEndMs(plainLine, 20_000L))
        // Estimated end is clamped to the next line.
        assertEquals(3_000L, estimatedLineEndMs(plainLine, 3_000L))
    }

    @Test
    fun activeEntry_picksLineOrInterludeByPosition() {
        val lines = listOf(
            SyncedLine(time = 1_000, line = "First"),
            SyncedLine(time = 3_000, line = "Second")
        )
        val entries = buildLyricStageEntries(lines)

        // Before anything starts: nothing is active.
        assertEquals(-1, activeStageEntryIndex(entries, 0L))

        // First line active.
        assertEquals(0, activeStageEntryIndex(entries, 1_500L))

        // Second line active.
        assertEquals(1, activeStageEntryIndex(entries, 3_500L))
    }

    @Test
    fun activeEntry_switchesToInterludeDuringTheLeadInAndBackToTheNextLine() {
        val lines = listOf(
            SyncedLine(time = 1_000, line = "First"),
            SyncedLine(time = 10_000, line = "Second")
        )
        val entries = buildLyricStageEntries(lines)

        // 7_000ms: inside the gap, before the interlude's lead-in: still the first line.
        assertEquals(0, activeStageEntryIndex(entries, 7_000L))

        // 9_000ms: inside the interlude lead-in window.
        val interludeIndex = activeStageEntryIndex(entries, 9_000L)
        val interlude = entries[interludeIndex] as LyricStageEntry.Interlude
        assertEquals(0, interlude.afterLineIndex)
        assertTrue(9_000L >= interlude.startMs && 9_000L < interlude.endMs)

        // At the next line start, the interlude ends.
        assertEquals(2, activeStageEntryIndex(entries, 10_000L))
        assertFalse(entries[activeStageEntryIndex(entries, 10_000L)] is LyricStageEntry.Interlude)
    }

    @Test
    fun karaokeLineFill_clampsAndInterpolates() {
        assertEquals(0f, karaokeLineFill(positionMs = 900L, lineStartMs = 1_000L, lineEndMs = 3_000L))
        assertEquals(0.25f, karaokeLineFill(positionMs = 1_500L, lineStartMs = 1_000L, lineEndMs = 3_000L))
        assertEquals(0.5f, karaokeLineFill(positionMs = 2_000L, lineStartMs = 1_000L, lineEndMs = 3_000L))
        assertEquals(1f, karaokeLineFill(positionMs = 3_000L, lineStartMs = 1_000L, lineEndMs = 3_000L))
        assertEquals(1f, karaokeLineFill(positionMs = 4_000L, lineStartMs = 1_000L, lineEndMs = 3_000L))
        // A zero-length window never divides by zero.
        assertEquals(1f, karaokeLineFill(positionMs = 1_500L, lineStartMs = 1_000L, lineEndMs = 1_000L))
    }

    @Test
    fun karaokeWordFill_usesExplicitEndTimeThenNextWordThenLineEnd() {
        val explicit = SyncedWord(time = 1_000, word = "Hello", endTime = 1_400)
        assertEquals(0f, karaokeWordFill(explicit, nextWordStartMs = 1_800L, lineEndMs = 4_000L, positionMs = 900L))
        assertEquals(0.5f, karaokeWordFill(explicit, nextWordStartMs = 1_800L, lineEndMs = 4_000L, positionMs = 1_200L))
        assertEquals(1f, karaokeWordFill(explicit, nextWordStartMs = 1_800L, lineEndMs = 4_000L, positionMs = 1_400L))
        // Past the explicit end, the word stays complete even if the next word starts later.
        assertEquals(1f, karaokeWordFill(explicit, nextWordStartMs = 1_800L, lineEndMs = 4_000L, positionMs = 1_700L))

        val noEnd = SyncedWord(time = 1_000, word = "world")
        // No explicit end: falls back to the next word's start.
        assertEquals(0.5f, karaokeWordFill(noEnd, nextWordStartMs = 2_000L, lineEndMs = 4_000L, positionMs = 1_500L))
        // Last word: falls back to the line end.
        assertEquals(0.5f, karaokeWordFill(noEnd, nextWordStartMs = null, lineEndMs = 3_000L, positionMs = 2_000L))
        assertEquals(1f, karaokeWordFill(noEnd, nextWordStartMs = null, lineEndMs = 3_000L, positionMs = 3_200L))
    }

    @Test
    fun karaokeWordFill_neverDividesByZeroOnDegenerateWord() {
        val degenerate = SyncedWord(time = 1_000, word = "x", endTime = 1_000)
        assertEquals(0f, karaokeWordFill(degenerate, nextWordStartMs = null, lineEndMs = 1_000L, positionMs = 999L))
        // At the word's own start nothing has been sung yet; one millisecond later it is done.
        assertEquals(0f, karaokeWordFill(degenerate, nextWordStartMs = null, lineEndMs = 1_000L, positionMs = 1_000L))
        assertEquals(1f, karaokeWordFill(degenerate, nextWordStartMs = null, lineEndMs = 1_000L, positionMs = 1_001L))
    }

    @Test
    fun clusterKaraokeWords_keepsSyllablesTogetherUntilTheyGetLong() {
        val syllables = listOf(
            SyncedWord(time = 0, word = "un", startsNewWord = true),
            SyncedWord(time = 100, word = "be", startsNewWord = false),
            SyncedWord(time = 200, word = "liev", startsNewWord = false)
        )

        val clusters = clusterKaraokeWords(syllables, maxClusterChars = 10)

        assertEquals(1, clusters.size)
        assertEquals(0, clusters.first().startIndex)
        assertEquals(3, clusters.first().words.size)

        // A phrase whose spans forgot to mark new words must still be able to wrap.
        val phrase = listOf(
            SyncedWord(time = 0, word = "夜明けはもうすぐ", startsNewWord = true),
            SyncedWord(time = 500, word = "君の声を聴いていた", startsNewWord = false)
        )
        val split = clusterKaraokeWords(phrase, maxClusterChars = 10)
        assertEquals(2, split.size)
        assertEquals(0, split[0].startIndex)
        assertEquals(1, split[1].startIndex)
    }

    @Test
    fun clusterKaraokeWords_separatesWordsMarkedAsNew() {
        val words = listOf(
            SyncedWord(time = 0, word = "City", startsNewWord = true),
            SyncedWord(time = 400, word = "lights", startsNewWord = true),
            SyncedWord(time = 800, word = "are", startsNewWord = true)
        )

        val clusters = clusterKaraokeWords(words)

        assertEquals(3, clusters.size)
        assertEquals(listOf(0, 1, 2), clusters.map { it.startIndex })
    }
}
