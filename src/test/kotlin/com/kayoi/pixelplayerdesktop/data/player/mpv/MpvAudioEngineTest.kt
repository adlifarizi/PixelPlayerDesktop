// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.player.mpv

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

import com.sun.jna.Memory
import org.junit.jupiter.api.Test

import com.kayoi.pixelplayerdesktop.domain.player.PlaybackState

class MpvAudioEngineTest {

    @Test
    fun testEngineInitializationAndVolumeControls() {
        val engine = runCatching { MpvAudioEngine() }.getOrNull()
        if (engine == null) {
            println("libmpv not available in test environment, skipping test.")
            return
        }

        try {
            assertEquals(PlaybackState.IDLE, engine.playbackState.value)
            assertEquals(1.0f, engine.volume.value)
            assertFalse(engine.isMuted.value)

            engine.setVolume(0.753f)
            assertEquals(0.753f, engine.volume.value)
            val player = assertNotNull(engine.getActivePlayerForTest())
            Memory(Double.SIZE_BYTES.toLong()).use { volume ->
                assertEquals(0, MpvApi.INSTANCE.mpv_get_property(player, "volume", MpvApi.MPV_FORMAT_DOUBLE, volume))
                assertEquals(75.3, volume.getDouble(0), 0.001)
            }

            engine.setMute(true)
            assertTrue(engine.isMuted.value)

            engine.setMute(false)
            assertFalse(engine.isMuted.value)

            assertEquals(1.0f, engine.playbackSpeed.value)
            engine.setPlaybackSpeed(1.25f)
            assertEquals(1.25f, engine.playbackSpeed.value)
            Memory(Double.SIZE_BYTES.toLong()).use { speed ->
                for (handle in listOfNotNull(engine.getActivePlayerForTest(), engine.getStandbyPlayerForTest())) {
                    assertEquals(0, MpvApi.INSTANCE.mpv_get_property(handle, "speed", MpvApi.MPV_FORMAT_DOUBLE, speed))
                    assertEquals(1.25, speed.getDouble(0), 0.0001)
                }
            }
            engine.setPlaybackSpeed(1.0f)
            assertEquals(1.0f, engine.playbackSpeed.value)

            engine.setReplayGain(true, "album")
            engine.setEqualizer(true, listOf(2f, 3f, 0f, -1f, 0f, 0f, 1f, 2f, 3f, 4f), preamp = 1.5f)
            engine.setAudioFadeOnPlayPause(false)
            engine.setAudioFadeOnPlayPause(true)

            assertEquals("auto", engine.getCurrentAudioDevice())
            val devices = engine.getAudioDevices()
            assertTrue(devices.isNotEmpty(), "Audio devices list should not be empty")
            engine.setAudioDevice("auto")
            assertEquals("auto", engine.getCurrentAudioDevice())

            engine.pause()
            assertEquals(PlaybackState.IDLE, engine.playbackState.value)

            engine.stop()
            assertEquals(PlaybackState.IDLE, engine.playbackState.value)
            assertEquals(0L, engine.currentPositionMs.value)
        } finally {
            engine.release()
            assertTrue(engine.isClosed())
        }
    }

    @Test
    fun testFilterNumberExpressions() {
        assertEquals("15/10", filterNumberExpression(1.5f))
        assertEquals("-05/10", filterNumberExpression(-0.5f))
        assertEquals("000001/100000", filterNumberExpression(0.00001f))
        assertEquals("10", filterNumberExpression(10f))
    }

    @Test
    fun testPlaybackOfAudioFile() {
        val engine = runCatching { MpvAudioEngine() }.getOrNull() ?: return
        val tempWav = createTinyWavFile()
        try {
            engine.play(tempWav.absolutePath)
            Thread.sleep(600)
            assertTrue(
                engine.playbackState.value == PlaybackState.PLAYING ||
                engine.playbackState.value == PlaybackState.ENDED ||
                engine.playbackState.value == PlaybackState.IDLE
            )
        } finally {
            tempWav.delete()
            engine.release()
            assertTrue(engine.isClosed())
        }
    }

    @Test
    fun testDualPlayerInstancesAreDistinct() {
        val engine = runCatching { MpvAudioEngine() }.getOrNull() ?: return
        try {
            val active = engine.getActivePlayerForTest()
            val standby = engine.getStandbyPlayerForTest()
            kotlin.test.assertNotNull(active)
            kotlin.test.assertNotNull(standby)
            kotlin.test.assertNotSame(active, standby)
        } finally {
            engine.release()
            assertTrue(engine.isClosed())
        }
    }

    @Test
    fun testCrossfadeLifecycleAndCancelOnStop() {
        val engine = runCatching { MpvAudioEngine() }.getOrNull() ?: return
        val wav1 = createTinyWavFile(durationSec = 3.0)
        val wav2 = createTinyWavFile(durationSec = 3.0)
        try {
            engine.play(wav1.absolutePath)
            var attempts = 0
            while (engine.playbackState.value != PlaybackState.PLAYING && attempts < 20) {
                Thread.sleep(50)
                attempts++
            }
            assertEquals(PlaybackState.PLAYING, engine.playbackState.value)

            engine.setPlaybackSpeed(0.9f)
            assertEquals(0.9f, engine.playbackSpeed.value)

            engine.crossfadeTo(wav2.absolutePath, 1500L, targetSpeed = 1.5f)
            assertTrue(engine.isCrossfading.value)
            assertEquals(1.5f, engine.playbackSpeed.value)

            engine.stop()
            assertFalse(engine.isCrossfading.value)
            assertEquals(PlaybackState.IDLE, engine.playbackState.value)
        } finally {
            wav1.delete()
            wav2.delete()
            engine.release()
            assertTrue(engine.isClosed())
        }
    }

    @Test
    fun testPlayPauseMicroFade() {
        val engine = runCatching { MpvAudioEngine() }.getOrNull() ?: return
        val wav = createTinyWavFile(durationSec = 5.0)
        try {
            engine.setVolume(1.0f)
            engine.play(wav.absolutePath)
            var attempts = 0
            while (engine.playbackState.value != PlaybackState.PLAYING && attempts < 20) {
                Thread.sleep(50)
                attempts++
            }
            assertEquals(PlaybackState.PLAYING, engine.playbackState.value)

            engine.pause()
            assertEquals(PlaybackState.PAUSED, engine.playbackState.value)
            Thread.sleep(350)

            engine.play()
            assertEquals(PlaybackState.PLAYING, engine.playbackState.value)
            Thread.sleep(350)

            engine.stop()
            assertEquals(PlaybackState.IDLE, engine.playbackState.value)
        } finally {
            wav.delete()
            engine.release()
            assertTrue(engine.isClosed())
        }
    }

    @Test
    fun testMutePauseAndResumePreserveVolume() {
        val engine = runCatching { MpvAudioEngine() }.getOrNull() ?: return
        val wav = createTinyWavFile(durationSec = 12.0)
        try {
            engine.setVolume(0.65f)
            engine.play(wav.absolutePath)
            var attempts = 0
            while (engine.playbackState.value != PlaybackState.PLAYING && attempts < 20) {
                Thread.sleep(50)
                attempts++
            }
            assertEquals(PlaybackState.PLAYING, engine.playbackState.value)
            val player = assertNotNull(engine.getActivePlayerForTest())
            val api = MpvApi.INSTANCE

            for (fadeEnabled in listOf(true, false)) {
                engine.setAudioFadeOnPlayPause(fadeEnabled)
                for (unmuteBeforeResume in listOf(true, false)) {
                    engine.setMute(true)
                    engine.pause()
                    Thread.sleep(450)
                    assertEquals("yes", api.getPropertyString(player, "pause"))
                    if (unmuteBeforeResume) engine.setMute(false)
                    engine.play()
                    if (!unmuteBeforeResume) engine.setMute(false)
                    Thread.sleep(450)
                    assertEquals("no", api.getPropertyString(player, "pause"))
                    assertEquals("no", api.getPropertyString(player, "mute"))
                    Memory(Double.SIZE_BYTES.toLong()).use { volume ->
                        assertEquals(0, api.mpv_get_property(player, "volume", MpvApi.MPV_FORMAT_DOUBLE, volume))
                        assertEquals(65.0, volume.getDouble(0), 0.001)
                    }
                }
            }

            engine.setAudioFadeOnPlayPause(true)
            engine.pause()
            engine.setMute(true)
            Thread.sleep(450)
            assertEquals("yes", api.getPropertyString(player, "pause"))
        } finally {
            wav.delete()
            engine.release()
        }
    }

    @Test
    fun testPlaybackChangesDuringFades() {
        val engine = runCatching { MpvAudioEngine() }.getOrNull() ?: return
        val wav = createTinyWavFile(durationSec = 12.0)
        try {
            engine.play(wav.absolutePath)
            var attempts = 0
            while (engine.playbackState.value != PlaybackState.PLAYING && attempts < 20) {
                Thread.sleep(50)
                attempts++
            }
            assertEquals(PlaybackState.PLAYING, engine.playbackState.value)
            val player = assertNotNull(engine.getActivePlayerForTest())
            val api = MpvApi.INSTANCE

            engine.pause()
            engine.setVolume(0.4f)
            engine.seekTo(1500L)
            Thread.sleep(450)
            assertEquals("yes", api.getPropertyString(player, "pause"))
            Memory(Double.SIZE_BYTES.toLong()).use { volume ->
                assertEquals(0, api.mpv_get_property(player, "volume", MpvApi.MPV_FORMAT_DOUBLE, volume))
                assertEquals(40.0, volume.getDouble(0), 0.001)
            }

            engine.play()
            engine.setVolume(0.7f)
            Thread.sleep(450)
            assertEquals("no", api.getPropertyString(player, "pause"))
            Memory(Double.SIZE_BYTES.toLong()).use { volume ->
                assertEquals(0, api.mpv_get_property(player, "volume", MpvApi.MPV_FORMAT_DOUBLE, volume))
                assertEquals(70.0, volume.getDouble(0), 0.001)
            }

            engine.pause()
            engine.setAudioFadeOnPlayPause(false)
            assertEquals("yes", api.getPropertyString(player, "pause"))
            Thread.sleep(400)
            assertEquals("yes", api.getPropertyString(player, "pause"))

            engine.setAudioFadeOnPlayPause(true)
            repeat(5) {
                engine.play()
                engine.pause()
            }
            engine.play()
            Thread.sleep(450)
            assertEquals("no", api.getPropertyString(player, "pause"))
            Memory(Double.SIZE_BYTES.toLong()).use { volume ->
                assertEquals(0, api.mpv_get_property(player, "volume", MpvApi.MPV_FORMAT_DOUBLE, volume))
                assertEquals(70.0, volume.getDouble(0), 0.001)
            }
        } finally {
            wav.delete()
            engine.release()
        }
    }

    private fun createTinyWavFile(durationSec: Double = 0.1): java.io.File {
        val file = java.io.File.createTempFile("test_audio_", ".wav")
        file.deleteOnExit()
        val sampleRate = 44100
        val numSamples = (sampleRate * durationSec).toInt()
        val dataSize = numSamples * 2
        val totalSize = 36 + dataSize
        java.io.FileOutputStream(file).use { out ->
            out.write("RIFF".toByteArray())
            out.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(totalSize).array())
            out.write("WAVE".toByteArray())
            out.write("fmt ".toByteArray())
            out.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(16).array())
            out.write(java.nio.ByteBuffer.allocate(2).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort(1.toShort()).array())
            out.write(java.nio.ByteBuffer.allocate(2).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort(1.toShort()).array())
            out.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(sampleRate).array())
            out.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(sampleRate * 2).array())
            out.write(java.nio.ByteBuffer.allocate(2).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort(2.toShort()).array())
            out.write(java.nio.ByteBuffer.allocate(2).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort(16.toShort()).array())
            out.write("data".toByteArray())
            out.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(dataSize).array())
            out.write(ByteArray(dataSize))
        }
        return file
    }
}
