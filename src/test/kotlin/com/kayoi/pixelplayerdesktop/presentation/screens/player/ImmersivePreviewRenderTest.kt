// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.screens.player

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import com.kayoi.pixelplayerdesktop.data.model.Lyrics
import com.kayoi.pixelplayerdesktop.data.model.PlayerInfo
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.data.model.SyncedLine
import com.kayoi.pixelplayerdesktop.data.model.SyncedWord
import com.kayoi.pixelplayerdesktop.data.preferences.FullscreenBackdropMode
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.DynamicColorProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.skia.EncodedImageFormat
import java.awt.Color as AwtColor
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Renders the fullscreen stage offscreen to PNGs so the layout, palette and karaoke states can
 * be inspected without launching the app. Off by default (it needs a graphics stack and takes a
 * few seconds); run with:
 *
 *   $env:PX_RENDER_PREVIEWS="1"; .\gradlew.bat test --tests "*ImmersivePreviewRenderTest*" -x setupMpvWindows
 *
 * Output goes to `build/preview/`.
 */
class ImmersivePreviewRenderTest {

    @Test
    fun renderImmersiveStagePreviews() {
        if (System.getenv("PX_RENDER_PREVIEWS") != "1") return
        val art = createSampleCover(File("build/preview/sample-cover.png"))
        val lyrics = sampleLyrics()
        val schemePair = DynamicColorProcessor.generateColorSchemePair(Color(0xFFE85D75))

        val cases = listOf(
            PreviewCase("wide-dark-word-sync.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics),
            PreviewCase("wide-dark-idle.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, idleChrome = true),
            PreviewCase("wide-dark-split-idle.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT, idleChrome = true),
            PreviewCase("wide-light-split-idle.png", 1440, 900, 1f, dark = false, positionMs = 16_500L, scheme = schemePair.light, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT, idleChrome = true),
            PreviewCase("wide-dark-long-lyrics.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = longLyrics()),
            PreviewCase("wide-dark-split.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT),
            PreviewCase("wide-light-split.png", 1440, 900, 1f, dark = false, positionMs = 16_500L, scheme = schemePair.light, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT),
            PreviewCase("wide-dark-split-noart.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT, noArtwork = true),
            PreviewCase("wide-dark-ambient-noart.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, noArtwork = true),
            PreviewCase("wide-dark-plain.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.PLAIN),
            PreviewCase("wide-720p-split.png", 1280, 720, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT),
            PreviewCase("wide-light-word-sync.png", 1440, 900, 1f, dark = false, positionMs = 16_500L, scheme = schemePair.light, lyrics = lyrics),
            PreviewCase("wide-dark-japanese.png", 1440, 900, 1f, dark = true, positionMs = 19_200L, scheme = schemePair.dark, lyrics = lyrics),
            PreviewCase("wide-dark-interlude.png", 1440, 900, 1f, dark = true, positionMs = 14_000L, scheme = schemePair.dark, lyrics = lyrics),
            PreviewCase("wide-dark-line-sync.png", 1440, 900, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lineSyncedLyrics()),
            PreviewCase("wide-720p-dark.png", 1280, 720, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics),
            PreviewCase("hidpi-1080p-dark.png", 1920, 1080, 1.5f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics),
            PreviewCase("compact-dark.png", 900, 820, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics),
            PreviewCase("compact-dark-split.png", 900, 820, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT),
            PreviewCase("compact-dark-split-idle.png", 900, 820, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT, idleChrome = true),
            PreviewCase("compact-tiny-dark.png", 600, 400, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics),
            PreviewCase("compact-tiny-dark-split.png", 600, 400, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT),
            PreviewCase("compact-tiny-dark-split-idle.png", 600, 400, 1f, dark = true, positionMs = 16_500L, scheme = schemePair.dark, lyrics = lyrics, backdropMode = FullscreenBackdropMode.SPLIT, idleChrome = true),
            PreviewCase("wide-dark-no-lyrics.png", 1440, 900, 1f, dark = true, positionMs = 4_000L, scheme = schemePair.dark, lyrics = null)
        )

        val outputDir = File("build/preview").apply { mkdirs() }
        cases.forEach { case ->
            val file = renderCase(case, art, outputDir)
            assertTrue(file.exists() && file.length() > 10_000, "preview ${case.name} was not written")
        }
    }

    /**
     * Switches from one track to another and captures the ambient backdrop + palette transition.
     * Frames are written as `ambient-transition-00..13.png`; the crossfade should hold the old
     * cover until the new one is ready, then blend both and the colour scheme together.
     */
    @Test
    fun renderAmbientTrackTransitionPreviews() {
        if (System.getenv("PX_RENDER_PREVIEWS") != "1") return
        val artA = createSampleCover(File("build/preview/sample-cover.png"))
        val artB = createBlueCover(File("build/preview/sample-cover-blue.png"))
        val schemeA = DynamicColorProcessor.generateColorSchemePair(Color(0xFFE85D75)).dark
        val schemeB = DynamicColorProcessor.generateColorSchemePair(Color(0xFF1E6FE8)).dark
        val lyrics = sampleLyrics()
        fun song(id: String, title: String, artist: String, album: String, art: File, duration: Long) = Song(
            id = id,
            title = title,
            artist = artist,
            album = album,
            albumArtUriString = art.absolutePath,
            duration = duration,
            path = art.absolutePath
        )
        val songA = song("preview-a", "Fading Light", "Aurora Lane", "Midnight Bloom", artA, 222_000L)
        val songB = song("preview-b", "Blue Hour", "Nova Waves", "Night Tide", artB, 200_000L)
        val songState = mutableStateOf(songA)
        val schemeState = mutableStateOf(schemeA)
        val positionFlow = MutableStateFlow(16_500L)
        val scene = ImageComposeScene(
            width = 1440,
            height = 900,
            density = Density(1f),
            coroutineContext = Dispatchers.Unconfined
        ) {
            val song = songState.value
            val info = PlayerInfo(
                songTitle = song.title,
                artistName = song.artist,
                isPlaying = true,
                isBuffering = false,
                albumArtUri = song.albumArtUriString,
                totalDurationMs = song.duration,
                isFavorite = true,
                lyrics = lyrics,
                isLoadingLyrics = false,
                isShuffleEnabled = false,
                repeatMode = 1,
                volume = 0.72f,
                isMuted = false,
                lyricsSyncOffsetMs = 0
            )
            ImmersivePlayerContent(
                isDarkTheme = true,
                song = song,
                playerInfoState = rememberUpdatedState(info),
                currentPositionFlow = positionFlow,
                showRomanization = true,
                lyricsTextSize = "medium",
                lyricsAlignment = "left",
                colorSchemeOverride = schemeState.value,
                actions = ImmersivePlayerActions()
            )
        }
        val outputDir = File("build/preview").apply { mkdirs() }
        try {
            var frameNanos = 0L
            fun renderTo(name: String) {
                val image = scene.render(frameNanos)
                val data = image.encodeToData(EncodedImageFormat.PNG, 100)
                    ?: error("Could not encode $name")
                File(outputDir, name).writeBytes(data.bytes)
                frameNanos += 100_000_000L
            }
            // Let track A's backdrop load and settle.
            repeat(10) {
                Thread.sleep(80)
                scene.render(frameNanos)
                frameNanos += 100_000_000L
            }
            renderTo("ambient-transition-00.png")
            songState.value = songB
            schemeState.value = schemeB
            repeat(14) { index ->
                Thread.sleep(100)
                renderTo("ambient-transition-${(index + 1).toString().padStart(2, '0')}.png")
            }
        } finally {
            scene.close()
        }
    }

    /**
     * Cycles Split -> Ambient -> Plain -> Split and captures frames so the backdrop/colour
     * crossfade (and the identical content placement across modes) can be inspected.
     */
    @Test
    fun renderBackdropModeTransitionPreviews() {
        if (System.getenv("PX_RENDER_PREVIEWS") != "1") return
        val art = createSampleCover(File("build/preview/sample-cover.png"))
        val scheme = DynamicColorProcessor.generateColorSchemePair(Color(0xFFE85D75)).dark
        val lyrics = sampleLyrics()
        val song = Song(
            id = "preview-mode",
            title = "Fading Light",
            artist = "Aurora Lane",
            album = "Midnight Bloom",
            albumArtUriString = art.absolutePath,
            duration = 222_000L,
            path = art.absolutePath
        )
        val modeState = mutableStateOf(FullscreenBackdropMode.SPLIT)
        val positionFlow = MutableStateFlow(16_500L)
        val scene = ImageComposeScene(
            width = 1440,
            height = 900,
            density = Density(1f),
            coroutineContext = Dispatchers.Unconfined
        ) {
            val info = PlayerInfo(
                songTitle = song.title,
                artistName = song.artist,
                isPlaying = true,
                isBuffering = false,
                albumArtUri = art.absolutePath,
                totalDurationMs = song.duration,
                isFavorite = true,
                lyrics = lyrics,
                isLoadingLyrics = false,
                isShuffleEnabled = false,
                repeatMode = 1,
                volume = 0.72f,
                isMuted = false,
                lyricsSyncOffsetMs = 0
            )
            ImmersivePlayerContent(
                isDarkTheme = true,
                song = song,
                playerInfoState = rememberUpdatedState(info),
                currentPositionFlow = positionFlow,
                showRomanization = true,
                lyricsTextSize = "medium",
                lyricsAlignment = "left",
                colorSchemeOverride = scheme,
                backdropMode = modeState.value,
                actions = ImmersivePlayerActions()
            )
        }
        val outputDir = File("build/preview").apply { mkdirs() }
        try {
            var frameNanos = 0L
            fun renderTo(name: String) {
                val image = scene.render(frameNanos)
                val data = image.encodeToData(EncodedImageFormat.PNG, 100)
                    ?: error("Could not encode $name")
                File(outputDir, name).writeBytes(data.bytes)
                frameNanos += 100_000_000L
            }
            fun settle(frames: Int, sleepMs: Long = 70) {
                repeat(frames) {
                    Thread.sleep(sleepMs)
                    scene.render(frameNanos)
                    frameNanos += 100_000_000L
                }
            }
            // Let Split settle, then give the stage-level warm-up time to pre-blur the cover.
            settle(10)
            settle(12, sleepMs = 100)
            renderTo("mode-transition-00-split.png")
            modeState.value = FullscreenBackdropMode.AMBIENT
            repeat(10) { index ->
                Thread.sleep(80)
                renderTo("mode-transition-ambient-${(index + 1).toString().padStart(2, '0')}.png")
            }
            modeState.value = FullscreenBackdropMode.PLAIN
            repeat(10) { index ->
                Thread.sleep(80)
                renderTo("mode-transition-plain-${(index + 1).toString().padStart(2, '0')}.png")
            }
            modeState.value = FullscreenBackdropMode.SPLIT
            repeat(10) { index ->
                Thread.sleep(80)
                renderTo("mode-transition-split-${(index + 1).toString().padStart(2, '0')}.png")
            }
        } finally {
            scene.close()
        }
    }

    private data class PreviewCase(
        val name: String,
        val width: Int,
        val height: Int,
        val density: Float,
        val dark: Boolean,
        val positionMs: Long,
        val scheme: ColorScheme,
        val lyrics: Lyrics?,
        val idleChrome: Boolean = false,
        val backdropMode: FullscreenBackdropMode = FullscreenBackdropMode.AMBIENT,
        val noArtwork: Boolean = false
    )

    private fun renderCase(case: PreviewCase, artwork: File, outputDir: File): File {
        val positionFlow = MutableStateFlow(case.positionMs)
        val song = Song(
            id = "preview-song",
            title = "Fading Light",
            artist = "Aurora Lane",
            album = "Midnight Bloom",
            albumArtUriString = if (case.noArtwork) null else artwork.absolutePath,
            duration = 222_000L,
            path = artwork.absolutePath
        )
        val info = PlayerInfo(
            songTitle = song.title,
            artistName = song.artist,
            isPlaying = false,
            isBuffering = false,
            albumArtUri = if (case.noArtwork) null else artwork.absolutePath,
            totalDurationMs = song.duration,
            isFavorite = true,
            lyrics = case.lyrics,
            isLoadingLyrics = false,
            isShuffleEnabled = false,
            repeatMode = 1,
            volume = 0.72f,
            isMuted = false,
            lyricsSyncOffsetMs = 0
        )

        val scene = ImageComposeScene(
            width = case.width,
            height = case.height,
            density = Density(case.density),
            coroutineContext = Dispatchers.Unconfined
        ) {
            ImmersivePlayerContent(
                isDarkTheme = case.dark,
                song = song,
                playerInfoState = rememberUpdatedState(info),
                currentPositionFlow = positionFlow,
                showRomanization = true,
                lyricsTextSize = "medium",
                lyricsAlignment = "left",
                colorSchemeOverride = case.scheme,
                backdropMode = case.backdropMode,
                actions = ImmersivePlayerActions()
            )
        }

        try {
            var frameNanos = 0L
            // Let the artwork load, blur, the initial scroll snap and the entrance settle, while
            // staying under the auto-hide timeout so the chrome is captured too.
            repeat(9) {
                Thread.sleep(80)
                scene.render(frameNanos)
                frameNanos += 100_000_000L
            }
            if (case.idleChrome) {
                // Let the 3.2 s chrome auto-hide fire so the idle composition (grown frame,
                // recentred artwork, lyric anchor held, no chrome) can be inspected.
                repeat(12) {
                    Thread.sleep(250)
                    scene.render(frameNanos)
                    frameNanos += 100_000_000L
                }
            }
            repeat(1) {
                Thread.sleep(100)
                scene.render(frameNanos)
                frameNanos += 100_000_000L
            }
            val image = scene.render(frameNanos)
            val data = image.encodeToData(EncodedImageFormat.PNG, 100)
                ?: error("Could not encode preview ${case.name}")
            val outFile = File(outputDir, case.name)
            outFile.writeBytes(data.bytes)
            return outFile
        } finally {
            scene.close()
        }
    }

    private fun createSampleCover(target: File): File {
        target.parentFile?.mkdirs()
        val size = 600
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.paint = GradientPaint(
            0f, 0f, AwtColor(242, 92, 120),
            size.toFloat(), size.toFloat(), AwtColor(42, 22, 74)
        )
        g.fillRect(0, 0, size, size)
        g.paint = AwtColor(255, 205, 140, 180)
        g.fillOval(160, 110, 280, 280)
        g.paint = GradientPaint(
            0f, 380f, AwtColor(36, 18, 64, 190),
            0f, size.toFloat(), AwtColor(10, 6, 18, 245)
        )
        g.fillRect(0, 380, size, size - 380)
        g.paint = AwtColor(255, 255, 255, 50)
        for (i in 0 until 5) {
            g.drawLine(0, 420 + i * 28, size, 430 + i * 22)
        }
        g.dispose()
        ImageIO.write(image, "png", target)
        return target
    }

    private fun createBlueCover(target: File): File {
        target.parentFile?.mkdirs()
        val size = 600
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.paint = GradientPaint(
            0f, 0f, AwtColor(24, 96, 190),
            0f, size.toFloat(), AwtColor(6, 22, 54)
        )
        g.fillRect(0, 0, size, size)
        g.paint = AwtColor(180, 232, 255, 200)
        g.fillOval(90, 90, 210, 210)
        g.paint = AwtColor(255, 255, 255, 45)
        for (i in 0 until 7) {
            g.fillOval(320 + i * 18, 340 + i * 16, 150 - i * 12, 150 - i * 12)
        }
        g.dispose()
        ImageIO.write(image, "png", target)
        return target
    }

    private fun words(start: Int, vararg text: String, step: Int = 380, lastDuration: Int = 900): List<SyncedWord> {
        var t = start
        return text.mapIndexed { index, word ->
            val isLast = index == text.lastIndex
            val end = if (isLast) t + lastDuration else t + step
            SyncedWord(time = t, word = word, endTime = end).also { t = end }
        }
    }

    private fun sampleLyrics(): Lyrics = Lyrics(
        synced = listOf(
            SyncedLine(
                time = 1_000,
                line = "City lights are waking",
                words = words(1_000, "City", "lights", "are", "waking")
            ),
            SyncedLine(
                time = 3_200,
                line = "Every window glows",
                words = words(3_200, "Every", "window", "glows")
            ),
            SyncedLine(
                time = 6_000,
                line = "We were only shadows",
                words = words(6_000, "We", "were", "only", "shadows")
            ),
            SyncedLine(
                time = 9_000,
                line = "Dancing in the afterglow",
                words = words(9_000, "Dancing", "in", "the", "afterglow", step = 420, lastDuration = 1_100)
            ),
            SyncedLine(
                time = 15_000,
                line = "Hold on to the morning",
                translation = "Bertahanlah hingga pagi",
                words = words(15_000, "Hold", "on", "to", "the", "morning", step = 340, lastDuration = 1_400)
            ),
            SyncedLine(
                time = 18_000,
                line = "夜明けはもうすぐ",
                translation = "Dawn is almost here",
                romanization = "yoake wa mousugu",
                words = listOf(
                    SyncedWord(time = 18_000, word = "夜明け", endTime = 18_600),
                    SyncedWord(time = 18_650, word = "は", endTime = 18_950),
                    SyncedWord(time = 19_000, word = "もうすぐ", endTime = 20_200)
                )
            ),
            SyncedLine(
                time = 22_000,
                line = "Hold on to the morning",
                translation = "Bertahanlah hingga pagi",
                words = words(22_000, "Hold", "on", "to", "the", "morning", step = 340, lastDuration = 1_400)
            ),
            SyncedLine(
                time = 26_000,
                line = "We will find the daylight",
                words = words(26_000, "We", "will", "find", "the", "daylight", step = 360, lastDuration = 1_200)
            )
        )
    )

    /** Same song, but line-synced only, to exercise the line-sweep karaoke path. */
    private fun lineSyncedLyrics(): Lyrics = Lyrics(
        synced = listOf(
            SyncedLine(time = 1_000, line = "City lights are waking"),
            SyncedLine(time = 3_200, line = "Every window glows"),
            SyncedLine(time = 6_000, line = "We were only shadows"),
            SyncedLine(time = 9_000, line = "Dancing in the afterglow"),
            SyncedLine(time = 15_000, line = "Hold on to the morning", translation = "Bertahanlah hingga pagi"),
            SyncedLine(time = 18_000, line = "夜明けはもうすぐ", translation = "Dawn is almost here"),
            SyncedLine(time = 22_000, line = "Hold on to the morning", translation = "Bertahanlah hingga pagi"),
            SyncedLine(time = 26_000, line = "We will find the daylight")
        )
    )

    /** A deliberately over-long active line; it must wrap inside the stage, never clip. */
    private fun longLyrics(): Lyrics = Lyrics(
        synced = listOf(
            SyncedLine(
                time = 1_000,
                line = "City lights are waking",
                words = words(1_000, "City", "lights", "are", "waking")
            ),
            SyncedLine(
                time = 3_200,
                line = "Every window glows",
                words = words(3_200, "Every", "window", "glows")
            ),
            SyncedLine(
                time = 15_000,
                line = "I keep on dancing through the afterglow until the morning light comes shining through",
                words = words(
                    15_000,
                    "I", "keep", "on", "dancing", "through", "the", "afterglow",
                    "until", "the", "morning", "light", "comes", "shining", "through",
                    step = 260,
                    lastDuration = 1_200
                )
            ),
            SyncedLine(
                time = 22_000,
                line = "Hold on to the morning",
                words = words(22_000, "Hold", "on", "to", "the", "morning")
            )
        )
    )
}
