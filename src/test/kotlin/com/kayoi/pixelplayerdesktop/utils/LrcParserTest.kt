// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

import com.kayoi.pixelplayerdesktop.data.model.Lyrics
import com.kayoi.pixelplayerdesktop.data.model.SyncedLine
import com.kayoi.pixelplayerdesktop.data.model.SyncedWord

class LrcParserTest {

    @Test
    fun parseSyncedLyricsSuccessfully() {
        val lrcContent = """
            [00:12.50]First line
            [01:05.120]Second line
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        assertEquals(2, result.synced?.size)
        assertEquals(12500, result.synced?.get(0)?.time)
        assertEquals("First line", result.synced?.get(0)?.line)
        assertEquals(65120, result.synced?.get(1)?.time)
        assertEquals("Second line", result.synced?.get(1)?.line)
    }

    @Test
    fun toLrcStringFormatsSyncedLyrics() {
        val lyrics = Lyrics(
            synced = listOf(
                SyncedLine(time = 12500, line = "First line"),
                SyncedLine(time = 65000, line = "Second line")
            )
        )

        val lrcString = LrcParser.toLrcString(lyrics)
        assertTrue(lrcString.contains("[00:12.50]First line"))
        assertTrue(lrcString.contains("[01:05.00]Second line"))
    }

    @Test
    fun toLrcStringFormatsPlainLyrics() {
        val lyrics = Lyrics(
            plain = listOf("Line one", "Line two")
        )

        val lrcString = LrcParser.toLrcString(lyrics)
        assertEquals("Line one\nLine two", lrcString)
    }

    @Test
    fun parseWordSyncedLyricsSuccessfully() {
        val lrcContent = """
            [00:01.00]<00:01.00>Hel<00:01.50>lo <00:02.00>world
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        assertEquals(1, result.synced?.size)
        val line = result.synced?.firstOrNull()
        assertEquals("Hello world", line?.line)
        assertEquals(3, line?.words?.size)

        val words = line?.words ?: emptyList()
        assertEquals("Hel", words[0].word)
        assertEquals(1000, words[0].time)
        assertTrue(words[0].startsNewWord)

        assertEquals("lo", words[1].word)
        assertEquals(1500, words[1].time)
        assertEquals(false, words[1].startsNewWord)

        assertEquals("world", words[2].word)
        assertEquals(2000, words[2].time)
        assertTrue(words[2].startsNewWord)
    }

    @Test
    fun toLrcStringFormatsWordSyncedLyrics() {
        val lyrics = Lyrics(
            synced = listOf(
                SyncedLine(
                    time = 1000,
                    line = "Hello world",
                    words = listOf(
                        SyncedWord(1000, "Hello", startsNewWord = true),
                        SyncedWord(2000, "world", startsNewWord = true)
                    )
                )
            )
        )

        val lrcString = LrcParser.toLrcString(lyrics)
        assertEquals("[00:01.00]<00:01.00>Hello <00:02.00>world", lrcString)
    }

    @Test
    fun parseKugouLyricsSuccessfully() {
        val kugouContent = """
            [offset:100]
            [500,1000]<0,400,0>Intro <400,600,0>sound
            [1000,2000]<0,400,0>First <400,500,0>word <900,1000,0>line
        """.trimIndent()

        val result = LrcParser.parse(kugouContent)
        val synced = requireNotNull(result.synced)
        assertEquals(2, synced.size)

        val introLine = synced[0]
        assertEquals(400, introLine.time)
        assertEquals("Intro sound", introLine.line)

        val line = synced[1]
        assertEquals(900, line.time)
        assertEquals("First word line", line.line)
        assertEquals(3, line.words?.size)
        assertEquals(900, line.words?.get(0)?.time)
        assertEquals(1300, line.words?.get(0)?.endTime)
        assertEquals("First", line.words?.get(0)?.word)
    }

    @Test
    fun parseEnhancedLrcWithVoiceAndBackingVocals() {
        val lrcContent = """
            [00:01.00]v1:Lead vocal
            [bg: (backing)]
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        val line = requireNotNull(result.synced?.firstOrNull())
        assertEquals(1, line.voice)
        assertEquals("Lead vocal", line.line)
        val background = requireNotNull(line.background)
        assertEquals("(backing)", background.text)
    }

    @Test
    fun pairTranslationLinesMergesIdenticalTimestamps() {
        val lrcContent = """
            [00:01.00]Original lyrics
            [00:01.00]Translated lyrics
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        val synced = requireNotNull(result.synced)
        assertEquals(1, synced.size)
        assertEquals("Original lyrics", synced.first().line)
        assertEquals("Translated lyrics", synced.first().translation)
    }

    @Test
    fun translationTagUnderBlankLineIsRead() {
        val lrcContent = """
            [00:01.00]
            [tr:Translated lyrics]
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        val synced = requireNotNull(result.synced)
        assertEquals(1, synced.size)
        assertEquals("", synced.first().line)
        assertEquals("Translated lyrics", synced.first().translation)
    }

    @Test
    fun translationTagUnderTextLineIsIgnoredLikeAndroid() {
        val lrcContent = """
            [00:01.00]Original lyrics
            [tr:Translated lyrics]
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        val synced = requireNotNull(result.synced)
        assertEquals(1, synced.size)
        assertEquals("Original lyrics", synced.first().line)
        assertNull(synced.first().translation)
    }

    @Test
    fun simultaneousDuetsWithVoiceMarkersStaySeparate() {
        val lrcContent = """
            [00:01.00]v1:<00:01.00>First <00:01.50>singer
            [00:01.00]v2:<00:01.00>Second <00:01.50>singer
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        val synced = requireNotNull(result.synced)
        assertEquals(2, synced.size)
        assertEquals("First singer", synced[0].line)
        assertEquals(1, synced[0].voice)
        assertNotNull(synced[0].words)
        assertEquals("Second singer", synced[1].line)
        assertEquals(2, synced[1].voice)
        assertNotNull(synced[1].words)
        assertTrue(synced.all { it.translation == null })
    }

    @Test
    fun parseKugouLyricsWithUppercaseOffsetAndRomanization() {
        val kugouContent = """
            [OFFSET: 250]
            [1000,2000]<0,500,0>你好
        """.trimIndent()

        val result = LrcParser.parse(kugouContent)
        val synced = requireNotNull(result.synced)
        assertEquals(1, synced.size)
        assertEquals(750, synced.first().time)
        assertEquals("你好", synced.first().line)
        assertEquals("Ni hao", synced.first().romanization)
    }

    @Test
    fun hasSyncedTimestampsDetectsFormatsAccurately() {
        assertTrue(LrcParser.hasSyncedTimestamps("[00:01.00]Hello world"))
        assertTrue(LrcParser.hasSyncedTimestamps("[1000,2000]<0,400,0>Intro"))
        assertTrue(LrcParser.hasSyncedTimestamps("<tt><body><div><p begin=\"1.000\">Hi</p></div></body></tt>"))
        assertTrue(!LrcParser.hasSyncedTimestamps("Just some regular plain text lyrics without timestamps"))
    }

    @Test
    fun sanitizePreservesMidLineBracketsInPlainText() {
        val plain = """
            Verse 1
            He said [crying] why did you leave?
            Chorus [repeat 2x]
        """.trimIndent()

        val result = LrcParser.parse(plain)
        val plainLines = requireNotNull(result.plain)
        assertEquals(3, plainLines.size)
        assertEquals("He said [crying] why did you leave?", plainLines[1])
        assertEquals("Chorus [repeat 2x]", plainLines[2])
    }

    @Test
    fun sanitizeStripsLeadingNoiseBeforeTimestamp() {
        val lrc = "01. [00:01.50]Hello world"
        val result = LrcParser.parse(lrc)
        val synced = requireNotNull(result.synced)
        assertEquals(1, synced.size)
        assertEquals(1500, synced[0].time)
        assertEquals("Hello world", synced[0].line)
    }

    @Test
    fun pairTranslationLinesMergesTranslationWithoutWordTimings() {
        val lrcContent = """
            [00:01.00]<00:01.00>Orig<00:01.50>inal
            [00:01.00]Translated lyrics
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        val synced = requireNotNull(result.synced)
        assertEquals(1, synced.size)
        assertEquals("Original", synced.first().line)
        assertEquals("Translated lyrics", synced.first().translation)
        assertNotNull(synced.first().words)
    }

    @Test
    fun parseRelaxedTimestampVariants() {
        val lrcContent = """
            [0:01]No fraction, one digit minute
            [00:02.5]One digit fraction
            [00:03.00]Standard
        """.trimIndent()

        val result = LrcParser.parse(lrcContent)
        val synced = requireNotNull(result.synced)
        assertEquals(3, synced.size)
        assertEquals(1000, synced[0].time)
        assertEquals(2500, synced[1].time)
        assertEquals(3000, synced[2].time)
    }

    // ---- Ported from PixelPlayer Android's LyricsUtilsTest so both apps parse alike ----

    @Test
    fun parseLyricsHandlesBomAtStartOfSyncedLine() {
        val lrc = "\uFEFF[00:03.80]Time is standing still\n[00:09.86]Tracing my body"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(2, synced.size)
        assertEquals(3_800, synced[0].time)
        assertEquals("Time is standing still", synced[0].line)
        assertEquals(9_860, synced[1].time)
        assertEquals("Tracing my body", synced[1].line)
    }

    @Test
    fun parseLyricsHandlesWhitespacesBeforeTimestamp() {
        val lrc = "\uFEFF   [00:03.80]Time is standing still\r\n\t[00:09.86]Tracing my body"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(2, synced.size)
        assertEquals(3_800, synced[0].time)
        assertEquals("Time is standing still", synced[0].line)
        assertEquals(9_860, synced[1].time)
        assertEquals("Tracing my body", synced[1].line)
    }

    @Test
    fun parseLyricsIgnoresFormatCharactersInsideTimestamp() {
        val lrc = "\u202a[00:03.80\u202c]Time is standing still\n[00:09.86]Tracing my body"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(2, synced.size)
        assertEquals(3_800, synced[0].time)
        assertEquals("Time is standing still", synced[0].line)
        assertEquals(9_860, synced[1].time)
        assertEquals("Tracing my body", synced[1].line)
    }

    @Test
    fun parseLyricsRepeatsLinesWithAdditionalLrcTimestamps() {
        val lrc = """
            [00:12.57] Sinking under
            [00:26.42][01:12.34] Three in the morning, I ain't slept all weekend
            [00:41.71][00:52.96][01:27.42] My heart keeps breaking
        """.trimIndent()

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(
            listOf(
                12_570 to "Sinking under",
                26_420 to "Three in the morning, I ain't slept all weekend",
                41_710 to "My heart keeps breaking",
                52_960 to "My heart keeps breaking",
                72_340 to "Three in the morning, I ain't slept all weekend",
                87_420 to "My heart keeps breaking"
            ),
            synced.map { it.time to it.line }
        )
    }

    @Test
    fun parseLyricsWordByWordIgnoresTrailingUntaggedTranslationInWordTiming() {
        val lrc = "[00:10.00]<00:10.00>To <00:10.30>fall <00:10.60>in <00:10.90>love\\n怦然心动"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)
        val first = synced.first()
        val words = requireNotNull(first.words)

        assertEquals("To fall in love\\n怦然心动", first.line)
        assertEquals(listOf("To", "fall", "in", "love"), words.map { it.word })
        assertEquals(listOf(true, true, true, true), words.map { it.startsNewWord })
        assertTrue(words.none { it.word.contains("怦然心动") })
    }

    @Test
    fun parseLyricsSingleLineWithoutDuplicateTranslationIsNull() {
        val lrc = "[00:10.00]Hello world\n[00:20.00]Goodbye\n[00:30.00]See you"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(3, synced.size)
        synced.forEach { assertNull(it.translation) }
    }

    @Test
    fun parseLyricsThreeLinesAtSameTimestampPairsFirstTwoOnly() {
        val lrc = "[00:10.00]Hello world\n[00:10.00]你好世界\n[00:10.00]Hola mundo"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(2, synced.size)
        assertEquals("Hello world", synced[0].line)
        assertEquals("你好世界", synced[0].translation)
        assertEquals("Hola mundo", synced[1].line)
        assertNull(synced[1].translation)
    }

    @Test
    fun parseLyricsTranslationCreditAtSameTimestampIsGroupedIntoTranslation() {
        val lrc = "[00:10.00]Hello world\n[00:10.00]你好世界\n[00:10.00]by: translator\n[00:20.00]Goodbye"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(2, synced.size)
        assertEquals("Hello world", synced[0].line)
        assertEquals("你好世界\nby: translator", synced[0].translation)
        assertEquals("Goodbye", synced[1].line)
        assertNull(synced[1].translation)
    }

    @Test
    fun parseLyricsNonTimestampedLinePreservedAsMergeNotTranslation() {
        val lrc = "[00:10.00]Hello world\ncontinuation line\n[00:20.00]Next"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(2, synced.size)
        assertEquals("Hello world\ncontinuation line", synced[0].line)
        assertNull(synced[0].translation)
    }

    @Test
    fun parseLyricsColonSubSecondSeparatorParsedAndPairedWithTranslation() {
        val lrc = "[00:00.000]作词: イマニシ\n" +
            "[00:01.000]作曲: イマニシ\n" +
            "[00:22:43]愛情なんて忘れて\n" +
            "[00:25:39]一人ワルツを踊る\n" +
            "[00:22.43]忘掉爱情什么的\n" +
            "[00:25.39]一个人舞动华尔兹"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(4, synced.size)

        val line22 = synced.first { it.line == "愛情なんて忘れて" }
        assertEquals(22_430, line22.time)
        assertEquals("忘掉爱情什么的", line22.translation)

        val line25 = synced.first { it.line == "一人ワルツを踊る" }
        assertEquals(25_390, line25.time)
        assertEquals("一个人舞动华尔兹", line25.translation)
    }

    @Test
    fun parseLyricsWordByWordColonSubSecondSeparatorSupported() {
        val lrc = "[00:10:00]<00:10:00>Hello <00:10:50>world"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)
        val words = requireNotNull(synced.single().words)

        assertEquals("Hello world", synced.single().line)
        assertEquals(listOf("Hello", "world"), words.map { it.word })
        assertEquals(listOf(10_000, 10_500), words.map { it.time })
        assertEquals(listOf(true, true), words.map { it.startsNewWord })
    }

    @Test
    fun parseLyricsWordByWordMarksSyllablesAsSameVisualWord() {
        val lrc = "[00:10.00]<00:10.00>to<00:10.20>geth<00:10.40>er <00:10.60>now"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)
        val words = requireNotNull(synced.single().words)

        assertEquals("together now", synced.single().line)
        assertEquals(listOf("to", "geth", "er", "now"), words.map { it.word })
        assertEquals(listOf(true, false, false, true), words.map { it.startsNewWord })
    }

    @Test
    fun parseLyricsWordByWordStandaloneWhitespaceStillStartsNextWord() {
        val lrc = "[00:10.00]<00:10.00>To<00:10.20> <00:10.40>fall"

        val synced = requireNotNull(LrcParser.parse(lrc).synced)
        val words = requireNotNull(synced.single().words)

        assertEquals("To fall", synced.single().line)
        assertEquals(listOf("To", "fall"), words.map { it.word })
        assertEquals(listOf(true, true), words.map { it.startsNewWord })
    }

    @Test
    fun parseLyricsKugouWordTokensWithoutSpacesAreSeparateVisualWords() {
        val kugou = "[1000,3000]<0,500,0>Never<500,500,0>gonna<1000,500,0>give<1500,500,0>you<2000,500,0>up"

        val synced = requireNotNull(LrcParser.parse(kugou).synced)
        val words = requireNotNull(synced.single().words)

        assertEquals(listOf("Never", "gonna", "give", "you", "up"), words.map { it.word })
        assertEquals(listOf(true, true, true, true, true), words.map { it.startsNewWord })
    }

    @Test
    fun parseLyricsKugouCjkTokensWithoutSpacesDoNotGainArtificialGaps() {
        val kugou = "[1000,2000]<0,500,0>你<500,500,0>好<1000,500,0>世<1500,500,0>界"

        val synced = requireNotNull(LrcParser.parse(kugou).synced)
        val words = requireNotNull(synced.single().words)

        assertEquals(listOf("你", "好", "世", "界"), words.map { it.word })
        assertEquals(listOf(true, false, false, false), words.map { it.startsNewWord })
    }

    @Test
    fun syncedToLrcStringPreservesPairedTranslations() {
        val lrc = LrcParser.toLrcString(
            Lyrics(
                synced = listOf(
                    SyncedLine(time = 10_000, line = "Hello world", translation = "你好世界"),
                    SyncedLine(time = 20_000, line = "Goodbye")
                )
            )
        )

        assertEquals(
            "[00:10.00]Hello world\n[00:10.00]你好世界\n[00:20.00]Goodbye",
            lrc
        )
    }

    /**
     * The bilingual sidecar format used by NetEase-style lyric files: every translated line is
     * stamped with the same timestamp as the line it translates, in any script pairing.
     */
    @Test
    fun bilingualSidecarLinesPairWithSameTimestampInAnyScript() {
        val lrc = """
            [00:00.00] 作词 : 阿木燿子
            [00:30.55]何億光年 輝く星にも 寿命があると
            [00:30.55]闪耀几亿光年的星星 也有寿命
            [00:59.83]last song for you last song for you
            [00:59.83]让我来为你唱最后一首歌
            [01:04.13]約束なしの お別れです
            [01:04.13]这是没有 再见 约定的分别
            [02:09.07]Thank you for your kindness
            [02:09.07]谢谢你们的善意
        """.trimIndent()

        val synced = requireNotNull(LrcParser.parse(lrc).synced)

        assertEquals(
            listOf(
                "作词 : 阿木燿子" to null,
                "何億光年 輝く星にも 寿命があると" to "闪耀几亿光年的星星 也有寿命",
                "last song for you last song for you" to "让我来为你唱最后一首歌",
                "約束なしの お別れです" to "这是没有 再见 约定的分别",
                "Thank you for your kindness" to "谢谢你们的善意"
            ),
            synced.map { it.line to it.translation }
        )
    }
}
