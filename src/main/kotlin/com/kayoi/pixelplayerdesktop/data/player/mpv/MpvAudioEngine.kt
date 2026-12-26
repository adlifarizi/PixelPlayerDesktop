// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.player.mpv

import java.io.File
import java.math.BigDecimal
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.math.abs

import com.sun.jna.Memory
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.Structure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

import com.kayoi.pixelplayerdesktop.data.player.ReplayGainManager
import com.kayoi.pixelplayerdesktop.domain.player.AudioDevice
import com.kayoi.pixelplayerdesktop.domain.player.AudioEngine
import com.kayoi.pixelplayerdesktop.domain.player.PlaybackState

// FFmpeg parses decimal points according to the native locale, so use integer ratios.
internal fun filterNumberExpression(value: Float): String {
    val parts = BigDecimal(value.toString()).stripTrailingZeros().toPlainString().split('.')
    if (parts.size == 1) return parts[0]
    return "${parts[0]}${parts[1]}/1${"0".repeat(parts[1].length)}"
}

class MpvAudioEngine(
    private val coroutineScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) : AudioEngine {

    private data class PlayerPair(
        val active: Pointer?,
        val standby: Pointer?
    )

    private class CrossfadeSession(
        val outgoingPlayer: Pointer,
        val incomingPlayer: Pointer,
        val incomingMultiplier: Float
    ) {
        var job: Job? = null
    }

    private val isReleased = AtomicBoolean(false)
    private val engineJob = SupervisorJob(coroutineScope.coroutineContext[Job])
    private val engineScope = CoroutineScope(coroutineScope.coroutineContext + engineJob)

    override fun isClosed(): Boolean = isReleased.get()

    private val _playbackState = MutableStateFlow(PlaybackState.IDLE)
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    override val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    override val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _volume = MutableStateFlow(1.0f)
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    override val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    override val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _errorEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    override val errorEvents: SharedFlow<String> = _errorEvents.asSharedFlow()

    private val _completionEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    override val completionEvents: SharedFlow<Unit> = _completionEvents.asSharedFlow()

    private val _isCrossfading = MutableStateFlow(false)
    override val isCrossfading: StateFlow<Boolean> = _isCrossfading.asStateFlow()

    private val api: MpvApi = MpvApi.INSTANCE
    private val playerPair = AtomicReference(PlayerPair(null, null))
    private val commandLock = Any()
    private var activeCrossfadeSession: CrossfadeSession? = null

    private var handleA: Pointer? = null
    private var handleB: Pointer? = null
    private var eventThreadA: Thread? = null
    private var eventThreadB: Thread? = null

    private var playPauseFadeJob: Job? = null
    private var isAudioFadeOnPlayPauseEnabled = true

    private val replayGainManager = ReplayGainManager()
    private var replayGainEnabled = false
    private var replayGainMode = "track"
    private var currentReplayGainMultiplier = 1.0f
    override var currentTrackPath: String? = null
        private set

    private var equalizerEnabled = false
    private var equalizerBands: List<Float> = List(10) { 0f }
    private var equalizerPreamp = 0f
    private var currentAudioDevice: String = "auto"
    private val jsonParser = Json { ignoreUnknownKeys = true }

    private val _audioDeviceFallbackEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val audioDeviceFallbackEvents: SharedFlow<String> = _audioDeviceFallbackEvents.asSharedFlow()
    private val _audioDeviceListChangedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    override val audioDeviceListChangedEvents: SharedFlow<Unit> = _audioDeviceListChangedEvents.asSharedFlow()
    private var deviceListCheckJob: Job? = null
    private var pendingSeekPositionMs: Long? = null

    /**
     * Seek target while pre-seek `time-pos` events may still be in flight, else null.
     *
     * mpv can have already queued a time-pos event for the position the track was at when
     * a seek is issued. That event arrives after seekTo has recorded the new position and
     * it differs from it by far more than the 250 ms update filter allows, so the thumb
     * visibly snaps back to where the track was before the seek. Any event that neither
     * matches the target nor lands after [seekSettleWindowMs] is stale and dropped.
     */
    @Volatile
    private var seekTargetMs: Long? = null

    @Volatile
    private var seekSettleDeadlineMs: Long = 0L

    /** How long mpv's queued pre-seek position events may be discarded. */
    private val seekSettleWindowMs: Long = 400L

    /** How close an event must be to the seek target to be accepted early. */
    private val seekTargetToleranceMs: Long = 1500L

    init {
        initMpvPair()
    }

    private fun initMpvPair() {
        val pA = createConfiguredHandle()
        val pB = createConfiguredHandle()
        handleA = pA
        handleB = pB
        playerPair.set(PlayerPair(active = pA, standby = pB))

        eventThreadA = startEventLoop(pA, "PixelPlayer-MPV-A")
        eventThreadB = startEventLoop(pB, "PixelPlayer-MPV-B")
    }

    private fun createConfiguredHandle(): Pointer {
        val handle = api.mpv_create() ?: throw IllegalStateException("mpv_create() returned null pointer")

        api.mpv_set_property_string(handle, "vo", "null")
        api.mpv_set_property_string(handle, "video", "no")
        api.mpv_set_property_string(handle, "terminal", "no")
        api.mpv_set_property_string(handle, "msg-level", "all=warn")
        api.mpv_set_property_string(handle, "gapless-audio", "yes")
        api.mpv_set_property_string(handle, "audio-client-name", "PixelPlayer")
        api.mpv_set_property_string(handle, "audio-pitch-correction", "yes")
        api.mpv_set_property_string(handle, "audio-fallback-to-null", "no")
        setDoubleProperty(handle, "speed", _playbackSpeed.value.toDouble())

        val aoDriver = when {
            Platform.isWindows() -> "wasapi"
            Platform.isMac() -> "coreaudio,avfoundation"
            else -> "pipewire,pulse,alsa"
        }
        api.mpv_set_property_string(handle, "ao", aoDriver)
        if (currentAudioDevice != "auto") {
            api.mpv_set_property_string(handle, "audio-device", currentAudioDevice)
        }

        val status = api.mpv_initialize(handle)
        if (status < 0) {
            val errStr = api.mpv_error_string(status)
            api.mpv_terminate_destroy(handle)
            throw IllegalStateException("mpv_initialize failed: $errStr")
        }

        api.mpv_observe_property(handle, 1L, "time-pos", MpvApi.MPV_FORMAT_DOUBLE)
        api.mpv_observe_property(handle, 2L, "duration", MpvApi.MPV_FORMAT_DOUBLE)
        api.mpv_observe_property(handle, 3L, "pause", MpvApi.MPV_FORMAT_FLAG)
        api.mpv_observe_property(handle, 4L, "idle-active", MpvApi.MPV_FORMAT_FLAG)
        api.mpv_observe_property(handle, 5L, "paused-for-cache", MpvApi.MPV_FORMAT_FLAG)
        api.mpv_observe_property(handle, 6L, "audio-device-list", MpvApi.MPV_FORMAT_NONE)

        setVolumeOnHandle(handle, getEffectiveVolume())
        return handle
    }

    private fun startEventLoop(handle: Pointer, threadName: String): Thread {
        return thread(name = threadName, isDaemon = true) {
            while (!isClosed()) {
                val eventRef = api.mpv_wait_event(handle, 0.1) ?: continue
                if (isClosed()) break
                val eventId = eventRef.eventId
                if (eventId == MpvApi.MPV_EVENT_NONE) continue
                if (eventId == MpvApi.MPV_EVENT_SHUTDOWN) break

                try {
                    handleMpvEvent(handle, eventRef)
                } catch (t: Throwable) {
                    System.err.println("[MpvAudioEngine] Error handling event: ${t.message}")
                }
            }
        }
    }

    /**
     * Decides whether a `time-pos` event may update the reported position.
     *
     * Right after a seek, mpv still delivers events for the pre-seek position. They are
     * stale by definition unless they have reached the seek target; once the settle
     * window elapses any remaining event is trusted so playback never freezes on a seek
     * that took longer than expected.
     */
    private fun acceptPositionEvent(newMs: Long): Boolean {
        val target = seekTargetMs ?: return true
        if (abs(newMs - target) <= seekTargetToleranceMs) {
            seekTargetMs = null
            return true
        }
        if (System.currentTimeMillis() >= seekSettleDeadlineMs) {
            seekTargetMs = null
            return true
        }
        return false
    }

    private fun handleMpvEvent(sourceHandle: Pointer, event: MpvEvent.ByReference) {
        val isActivePlayer = sourceHandle == playerPair.get().active

        when (event.eventId) {
            MpvApi.MPV_EVENT_PROPERTY_CHANGE -> {
                if (!isActivePlayer) return
                val dataPtr = event.data ?: return
                val prop = Structure.newInstance(MpvEventProperty::class.java, dataPtr).apply { read() }
                when (prop.name) {
                    "time-pos" -> {
                        if (prop.format == MpvApi.MPV_FORMAT_DOUBLE && prop.data != null) {
                            val seconds = prop.data!!.getDouble(0)
                            val newMs = (seconds * 1000).toLong().coerceAtLeast(0L)
                            if (!acceptPositionEvent(newMs)) return
                            val current = _currentPositionMs.value
                            if (abs(newMs - current) >= 250L) {
                                _currentPositionMs.value = newMs
                            }
                        }
                    }
                    "duration" -> {
                        if (prop.format == MpvApi.MPV_FORMAT_DOUBLE && prop.data != null) {
                            val seconds = prop.data!!.getDouble(0)
                            _durationMs.value = (seconds * 1000).toLong().coerceAtLeast(0L)
                        }
                    }
                    "pause" -> {
                        if (prop.format == MpvApi.MPV_FORMAT_FLAG && prop.data != null) {
                            val isPaused = prop.data!!.getInt(0) != 0
                            if (isPaused && _playbackState.value == PlaybackState.PLAYING) {
                                _playbackState.value = PlaybackState.PAUSED
                            } else if (!isPaused && _playbackState.value == PlaybackState.PAUSED) {
                                _playbackState.value = PlaybackState.PLAYING
                            }
                        }
                    }
                    "idle-active" -> {
                        if (prop.format == MpvApi.MPV_FORMAT_FLAG && prop.data != null) {
                            val isIdle = prop.data!!.getInt(0) != 0
                            if (isIdle && _playbackState.value != PlaybackState.ENDED && _playbackState.value != PlaybackState.ERROR) {
                                _playbackState.value = PlaybackState.IDLE
                            }
                        }
                    }
                    "paused-for-cache" -> {
                        if (prop.format == MpvApi.MPV_FORMAT_FLAG && prop.data != null) {
                            val isBuffering = prop.data!!.getInt(0) != 0
                            if (isBuffering && _playbackState.value == PlaybackState.PLAYING) {
                                _playbackState.value = PlaybackState.BUFFERING
                            } else if (!isBuffering && _playbackState.value == PlaybackState.BUFFERING) {
                                _playbackState.value = PlaybackState.PLAYING
                            }
                        }
                    }
                    "audio-device-list" -> {
                        if (isActivePlayer) {
                            scheduleDeviceListCheck()
                        }
                    }
                }
            }
            MpvApi.MPV_EVENT_START_FILE -> {
                if (isActivePlayer) {
                    _playbackState.value = PlaybackState.BUFFERING
                }
            }
            MpvApi.MPV_EVENT_FILE_LOADED -> {
                if (isActivePlayer) {
                    val isPaused = api.getPropertyString(sourceHandle, "pause") == "yes"
                    if (isPaused) {
                        _playbackState.value = PlaybackState.PAUSED
                    } else {
                        _playbackState.value = PlaybackState.PLAYING
                    }
                    val pendingSeek = pendingSeekPositionMs
                    if (pendingSeek != null) {
                        pendingSeekPositionMs = null
                        seekTo(pendingSeek)
                    }
                }
            }
            MpvApi.MPV_EVENT_END_FILE -> {
                if (isActivePlayer && !_isCrossfading.value) {
                    val dataPtr = event.data
                    val reason = if (dataPtr != null) {
                        val endFile = Structure.newInstance(MpvEventEndFile::class.java, dataPtr).apply { read() }
                        endFile.reason
                    } else {
                        MpvApi.MPV_END_FILE_REASON_EOF
                    }
                    if (reason == MpvApi.MPV_END_FILE_REASON_EOF) {
                        _playbackState.value = PlaybackState.ENDED
                        _currentPositionMs.value = _durationMs.value
                        _completionEvents.tryEmit(Unit)
                    } else if (reason == MpvApi.MPV_END_FILE_REASON_ERROR) {
                        _playbackState.value = PlaybackState.ERROR
                        _errorEvents.tryEmit("Playback error encountered in audio track")
                    }
                }
            }
        }
    }

    private fun updateReplayGainMultiplier(filePath: String) {
        if (!replayGainEnabled) {
            currentReplayGainMultiplier = 1.0f
            return
        }
        val values = replayGainManager.readReplayGain(filePath)
        val useAlbum = replayGainMode.equals("album", ignoreCase = true)
        currentReplayGainMultiplier = replayGainManager.getVolumeMultiplier(values, useAlbum)
    }

    private fun getEffectiveVolume(multiplier: Float = currentReplayGainMultiplier): Float {
        val rawVol = _volume.value * multiplier
        return (rawVol * 100f).coerceIn(0f, 100f)
    }

    private fun setDoubleProperty(handle: Pointer, name: String, value: Double): Int =
        Memory(Double.SIZE_BYTES.toLong()).use { data ->
            data.setDouble(0, value)
            api.mpv_set_property(handle, name, MpvApi.MPV_FORMAT_DOUBLE, data)
        }

    private fun setVolumeOnHandle(handle: Pointer?, volumePercent: Float) {
        if (handle == null || isClosed()) return
        setDoubleProperty(handle, "volume", volumePercent.coerceIn(0f, 100f).toDouble())
    }

    private fun getVolumeOnHandle(handle: Pointer?): Float {
        if (handle == null || isClosed()) return 0f
        return Memory(Double.SIZE_BYTES.toLong()).use { volume ->
            if (api.mpv_get_property(handle, "volume", MpvApi.MPV_FORMAT_DOUBLE, volume) < 0) {
                0f
            } else {
                volume.getDouble(0).toFloat()
            }
        }
    }

    private fun cancelCrossfade() {
        val session = synchronized(commandLock) {
            val s = activeCrossfadeSession ?: return
            activeCrossfadeSession = null
            s
        }
        session.job?.cancel()
        currentReplayGainMultiplier = session.incomingMultiplier
        if (!isClosed()) {
            try {
                setVolumeOnHandle(session.outgoingPlayer, 0f)
                api.mpv_set_property_string(session.outgoingPlayer, "pause", "yes")
                api.mpv_command(session.outgoingPlayer, arrayOf("stop"))
                val normalVol = getEffectiveVolume(session.incomingMultiplier)
                setVolumeOnHandle(session.outgoingPlayer, normalVol)
                setVolumeOnHandle(session.incomingPlayer, normalVol)
            } catch (_: Exception) {}
        }
        _isCrossfading.value = false
    }

    override fun play(mediaPathOrUri: String): Unit = synchronized(commandLock) {
        if (isClosed()) return
        cancelCrossfade()
        playPauseFadeJob?.cancel()
        _isCrossfading.value = false

        val (player, standby) = playerPair.get()
        try {
            standby?.let {
                api.mpv_set_property_string(it, "pause", "yes")
                api.mpv_command(it, arrayOf("stop"))
            }
        } catch (_: Exception) {}

        _currentPositionMs.value = 0L
        _durationMs.value = 0L
        pendingSeekPositionMs = null
        seekTargetMs = null

        val file = File(mediaPathOrUri)
        val validPath = if (file.exists()) file.absolutePath else mediaPathOrUri

        if (file.exists() && !file.canRead()) {
            _playbackState.value = PlaybackState.ERROR
            _errorEvents.tryEmit("File is not readable: $mediaPathOrUri")
            return
        }

        currentTrackPath = validPath
        updateReplayGainMultiplier(validPath)

        if (player == null) return

        try {
            _playbackState.value = PlaybackState.BUFFERING
            val targetVol = getEffectiveVolume()
            setVolumeOnHandle(player, targetVol)

            val cmdStatus = api.mpv_command(player, arrayOf("loadfile", validPath, "replace"))
            if (cmdStatus < 0) {
                val err = api.mpv_error_string(cmdStatus)
                System.err.println("[MpvAudioEngine] loadfile failed ($cmdStatus): $err for $validPath")
            }
            api.mpv_set_property_string(player, "pause", "no")
        } catch (e: Exception) {
            _playbackState.value = PlaybackState.ERROR
            _errorEvents.tryEmit(e.message ?: "Failed to play media")
        }
    }

    override fun play(): Unit = synchronized(commandLock) {
        if (isClosed()) return
        val (player, standby) = playerPair.get()
        if (player == null) return
        playPauseFadeJob?.cancel()

        try {
            if (currentAudioDevice != "auto") {
                val devices = getAudioDevices()
                if (devices.none { it.name == currentAudioDevice }) {
                    currentAudioDevice = "auto"
                    player.let { api.mpv_set_property_string(it, "audio-device", "auto") }
                    standby?.let { api.mpv_set_property_string(it, "audio-device", "auto") }
                    _audioDeviceFallbackEvents.tryEmit("auto")

                    val path = currentTrackPath
                    if (path != null) {
                        val posMs = _currentPositionMs.value
                        pendingSeekPositionMs = posMs
                        val targetVol = getEffectiveVolume()
                        setVolumeOnHandle(player, targetVol)
                        api.mpv_command(player, arrayOf("loadfile", path, "replace"))
                        api.mpv_set_property_string(player, "pause", "no")
                        _playbackState.value = PlaybackState.PLAYING
                        return
                    }
                }
            }

            _playbackState.value = PlaybackState.PLAYING

            if (_isCrossfading.value) {
                api.mpv_set_property_string(player, "pause", "no")
                standby?.let { api.mpv_set_property_string(it, "pause", "no") }
                return
            }

            val targetVol = getEffectiveVolume()
            if (!isAudioFadeOnPlayPauseEnabled || targetVol <= 0f) {
                setVolumeOnHandle(player, targetVol)
                api.mpv_set_property_string(player, "pause", "no")
                return
            }

            setVolumeOnHandle(player, 0f)
            api.mpv_set_property_string(player, "pause", "no")

            playPauseFadeJob = engineScope.launch {
                val durationMs = 300L
                val steps = 15
                val stepDelay = durationMs / steps
                for (i in 1..steps) {
                    synchronized(commandLock) {
                        if (!isActive || isClosed()) return@launch
                        val progress = i.toFloat() / steps
                        setVolumeOnHandle(player, progress * getEffectiveVolume())
                    }
                    delay(stepDelay)
                }
                synchronized(commandLock) {
                    if (isActive && !isClosed()) setVolumeOnHandle(player, getEffectiveVolume())
                }
            }
        } catch (e: Exception) {
            _errorEvents.tryEmit(e.message ?: "Failed to resume playback")
        }
    }

    override fun pause(): Unit = synchronized(commandLock) {
        if (isClosed()) return
        val (player, _) = playerPair.get()
        if (player == null || _playbackState.value == PlaybackState.IDLE) {
            return
        }
        playPauseFadeJob?.cancel()

        try {
            _playbackState.value = PlaybackState.PAUSED

            if (_isCrossfading.value || activeCrossfadeSession != null) {
                cancelCrossfade()
                api.mpv_set_property_string(player, "pause", "yes")
                return
            }

            val targetVol = getEffectiveVolume()
            val currentVol = getVolumeOnHandle(player)
            val startVol = currentVol.coerceIn(0f, 100f)

            if (!isAudioFadeOnPlayPauseEnabled) {
                api.mpv_set_property_string(player, "pause", "yes")
                setVolumeOnHandle(player, targetVol)
                return
            }

            playPauseFadeJob = engineScope.launch {
                val durationMs = 300L
                val steps = 15
                val stepDelay = durationMs / steps
                for (i in 1..steps) {
                    synchronized(commandLock) {
                        if (!isActive || isClosed()) return@launch
                        val progress = i.toFloat() / steps
                        setVolumeOnHandle(player, startVol * (1f - progress))
                    }
                    delay(stepDelay)
                }
                synchronized(commandLock) {
                    if (isActive && !isClosed()) {
                        api.mpv_set_property_string(player, "pause", "yes")
                        setVolumeOnHandle(player, getEffectiveVolume())
                    }
                }
            }
        } catch (e: Exception) {
            _errorEvents.tryEmit(e.message ?: "Failed to pause playback")
        }
    }

    override fun stop(): Unit = synchronized(commandLock) {
        if (isClosed()) return
        cancelCrossfade()
        playPauseFadeJob?.cancel()

        val (player, standby) = playerPair.get()
        try {
            if (player != null) {
                api.mpv_command(player, arrayOf("stop"))
            }
            if (standby != null) {
                api.mpv_command(standby, arrayOf("stop"))
            }
        } catch (_: Exception) {}

        _playbackState.value = PlaybackState.IDLE
        _currentPositionMs.value = 0L
        seekTargetMs = null
        currentTrackPath = null
    }

    override fun seekTo(positionMs: Long): Unit = synchronized(commandLock) {
        if (isClosed()) return
        if (_isCrossfading.value || activeCrossfadeSession != null) {
            cancelCrossfade()
        }
        val (player, _) = playerPair.get() ?: return
        if (player == null) return
        val effectiveDuration = _durationMs.value
        val clampedMs = if (effectiveDuration > 500L) {
            positionMs.coerceIn(0L, effectiveDuration - 300L)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        val status = setDoubleProperty(player, "time-pos", clampedMs / 1000.0)
        if (status < 0) {
            _errorEvents.tryEmit("Failed to seek: ${api.mpv_error_string(status)}")
            return
        }
        if (pendingSeekPositionMs != null) {
            pendingSeekPositionMs = clampedMs
        }
        _currentPositionMs.value = clampedMs
        seekTargetMs = clampedMs
        seekSettleDeadlineMs = System.currentTimeMillis() + seekSettleWindowMs
    }

    override fun setVolume(volume: Float): Unit = synchronized(commandLock) {
        if (isClosed()) return
        _volume.value = volume.coerceIn(0.0f, 1.0f)
        applyEffectiveVolume()
    }

    override fun setMute(muted: Boolean): Unit = synchronized(commandLock) {
        if (isClosed()) return
        _isMuted.value = muted
        val (player, standby) = playerPair.get()
        val muteStr = if (muted) "yes" else "no"
        player?.let { api.mpv_set_property_string(it, "mute", muteStr) }
        standby?.let { api.mpv_set_property_string(it, "mute", muteStr) }
    }

    override fun setPlaybackSpeed(speed: Float): Unit = synchronized(commandLock) {
        if (isClosed()) return
        val clamped = speed.coerceIn(0.25f, 3.0f)
        if (_playbackSpeed.value == clamped) return
        _playbackSpeed.value = clamped
        val (player, standby) = playerPair.get()
        player?.let { setDoubleProperty(it, "speed", clamped.toDouble()) }
        if (!_isCrossfading.value) {
            standby?.let { setDoubleProperty(it, "speed", clamped.toDouble()) }
        }
    }

    private fun applyEffectiveVolume() {
        if (!_isCrossfading.value && playPauseFadeJob?.isActive != true) {
            val (player, standby) = playerPair.get()
            if (!isClosed()) {
                val targetVol = getEffectiveVolume()
                player?.let { setVolumeOnHandle(it, targetVol) }
                standby?.let { setVolumeOnHandle(it, targetVol) }
            }
        }
    }

    override fun setReplayGain(enabled: Boolean, mode: String): Unit = synchronized(commandLock) {
        if (isClosed()) return
        replayGainEnabled = enabled
        replayGainMode = mode
        val path = currentTrackPath
        if (path != null) {
            updateReplayGainMultiplier(path)
            applyEffectiveVolume()
        }
    }

    override fun setEqualizer(enabled: Boolean, bands: List<Float>, preamp: Float): Unit = synchronized(commandLock) {
        equalizerEnabled = enabled
        equalizerBands = bands
        equalizerPreamp = preamp
        applyEqualizerToPlayers()
    }

    override fun setAudioFadeOnPlayPause(enabled: Boolean): Unit = synchronized(commandLock) {
        isAudioFadeOnPlayPauseEnabled = enabled
        if (!enabled && playPauseFadeJob?.isActive == true) {
            playPauseFadeJob?.cancel()
            val (player, _) = playerPair.get()
            if (player != null && !isClosed()) {
                if (_playbackState.value == PlaybackState.PAUSED) {
                    api.mpv_set_property_string(player, "pause", "yes")
                }
                setVolumeOnHandle(player, getEffectiveVolume())
            }
        }
    }

    private fun applyEqualizerToPlayers() {
        if (isClosed()) return
        val (player, standby) = playerPair.get()

        val afString = if (!equalizerEnabled) {
            ""
        } else {
            val frequencies = listOf(31, 63, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
            val filterList = mutableListOf<String>()

            if (equalizerPreamp != 0f) {
                val preamp = filterNumberExpression(equalizerPreamp)
                filterList.add("volume=volume=exp(($preamp)*log(10)/20)")
            }

            frequencies.forEachIndexed { index, freq ->
                val gain = equalizerBands.getOrElse(index) { 0f }
                if (gain != 0f) {
                    filterList.add("equalizer=f=$freq:width_type=o:w=1:g=${filterNumberExpression(gain)}")
                }
            }
            if (filterList.isEmpty()) "" else filterList.joinToString(",")
        }

        player?.let { api.mpv_set_property_string(it, "af", afString) }
        standby?.let { api.mpv_set_property_string(it, "af", afString) }
    }

    override fun setAudioDevice(deviceName: String): Unit = synchronized(commandLock) {
        if (isClosed()) return
        val targetDevice = deviceName.ifBlank { "auto" }
        if (currentAudioDevice == targetDevice) return
        currentAudioDevice = targetDevice
        val (player, standby) = playerPair.get()
        player?.let {
            api.mpv_set_property_string(it, "audio-device", currentAudioDevice)
            api.mpv_command_string(it, "ao-reload")
        }
        standby?.let {
            api.mpv_set_property_string(it, "audio-device", currentAudioDevice)
            api.mpv_command_string(it, "ao-reload")
        }
    }

    private fun scheduleDeviceListCheck() {
        deviceListCheckJob?.cancel()
        deviceListCheckJob = engineScope.launch {
            delay(300)
            if (isClosed()) return@launch
            _audioDeviceListChangedEvents.tryEmit(Unit)
            if (currentAudioDevice == "auto") return@launch
            val devices = getAudioDevices()
            val stillExists = devices.any { it.name == currentAudioDevice }
            if (!stillExists) {
                fallbackToDefaultDevice()
            }
        }
    }

    private fun fallbackToDefaultDevice() {
        synchronized(commandLock) {
            if (isClosed() || currentAudioDevice == "auto") return
            currentAudioDevice = "auto"
            val (player, standby) = playerPair.get()
            player?.let { api.mpv_set_property_string(it, "audio-device", "auto") }
            standby?.let { api.mpv_set_property_string(it, "audio-device", "auto") }

            val path = currentTrackPath
            if (player != null && path != null) {
                api.mpv_set_property_string(player, "pause", "yes")
                _playbackState.value = PlaybackState.PAUSED

                val resumePosMs = _currentPositionMs.value
                pendingSeekPositionMs = resumePosMs

                api.mpv_command(player, arrayOf("loadfile", path, "replace"))
            }
        }
        _audioDeviceFallbackEvents.tryEmit("auto")
    }

    override fun getCurrentAudioDevice(): String = currentAudioDevice

    override fun getAudioDevices(): List<AudioDevice> = synchronized(commandLock) {
        if (isClosed()) return emptyList()
        val player = playerPair.get()?.active ?: return emptyList()
        val jsonStr = api.getPropertyString(player, "audio-device-list") ?: return emptyList()
        val rawList = runCatching {
            jsonParser.decodeFromString<List<AudioDevice>>(jsonStr)
        }.getOrDefault(emptyList())

        val hasSoundServer = rawList.any { it.name.startsWith("pipewire") || it.name.startsWith("pulse") }

        return rawList.filter { device ->
            val name = device.name
            val desc = device.description

            val isVirtualPlugin = name.startsWith("alsa/lavrate") ||
                name.startsWith("alsa/samplerate") ||
                name.startsWith("alsa/speex") ||
                name.startsWith("alsa/oss") ||
                name.startsWith("alsa/jack") ||
                name.startsWith("alsa/upmix") ||
                name.startsWith("alsa/vdownmix") ||
                name.startsWith("alsa/dmix") ||
                name.startsWith("alsa/plughw") ||
                name.startsWith("alsa/surround") ||
                name.startsWith("alsa/sysdefault") ||
                name.startsWith("alsa/default") ||
                name.startsWith("alsa/usbstream") ||
                desc.contains("Rate Converter", ignoreCase = true) ||
                desc.contains("Direct sample mixing", ignoreCase = true) ||
                desc.contains("Hardware device with all software conversions", ignoreCase = true) ||
                desc.contains("Plugin using", ignoreCase = true) ||
                desc.contains("JACK Audio Connection Kit", ignoreCase = true) ||
                desc.contains("Open Sound System", ignoreCase = true)

            if (isVirtualPlugin) return@filter false

            if (hasSoundServer && name.startsWith("alsa/")) {
                return@filter false
            }

            true
        }
    }

    override fun crossfadeTo(mediaPathOrUri: String, durationMs: Long, targetSpeed: Float?): Unit = synchronized(commandLock) {
        if (isClosed()) return
        if (activeCrossfadeSession != null || _isCrossfading.value) {
            cancelCrossfade()
        }
        playPauseFadeJob?.cancel()

        val (outgoingPlayer, incomingPlayer) = playerPair.get()
        if (outgoingPlayer == null || incomingPlayer == null || _playbackState.value != PlaybackState.PLAYING) {
            targetSpeed?.let { setPlaybackSpeed(it) }
            play(mediaPathOrUri)
            return
        }

        val file = File(mediaPathOrUri)
        val validPath = if (file.exists()) file.absolutePath else mediaPathOrUri

        if (file.exists() && !file.canRead()) {
            _playbackState.value = PlaybackState.ERROR
            _errorEvents.tryEmit("File is not readable: $mediaPathOrUri")
            return
        }

        val outgoingMultiplier = currentReplayGainMultiplier
        val incomingValues = if (replayGainEnabled) replayGainManager.readReplayGain(validPath) else null
        val incomingMultiplier = if (replayGainEnabled) {
            replayGainManager.getVolumeMultiplier(incomingValues, replayGainMode.equals("album", ignoreCase = true))
        } else 1.0f
        currentTrackPath = validPath

        val session = CrossfadeSession(
            outgoingPlayer = outgoingPlayer,
            incomingPlayer = incomingPlayer,
            incomingMultiplier = incomingMultiplier
        )

        try {
            _isCrossfading.value = true
            _currentPositionMs.value = 0L
            _durationMs.value = 0L

            playerPair.set(PlayerPair(active = incomingPlayer, standby = outgoingPlayer))

            val effectiveSpeed = (targetSpeed ?: _playbackSpeed.value).coerceIn(0.25f, 3.0f)
            _playbackSpeed.value = effectiveSpeed
            setDoubleProperty(incomingPlayer, "speed", effectiveSpeed.toDouble())

            setVolumeOnHandle(incomingPlayer, 0f)
            val cmdStatus = api.mpv_command(incomingPlayer, arrayOf("loadfile", validPath, "replace"))
            if (cmdStatus < 0) {
                val err = api.mpv_error_string(cmdStatus)
                System.err.println("[MpvAudioEngine] crossfade loadfile failed ($cmdStatus): $err for $validPath")
            }
            api.mpv_set_property_string(incomingPlayer, "pause", "no")

            val clampedDuration = durationMs.coerceIn(500L, 12000L)
            val stepMs = 50L

            activeCrossfadeSession = session

            val job = engineScope.launch {
                var elapsedMs = 0L
                try {
                    while (isActive) {
                        if (_playbackState.value == PlaybackState.PLAYING) {
                            val progress = (elapsedMs.toFloat() / clampedDuration).coerceIn(0f, 1f)
                            val baseVol = _volume.value
                            val isMuted = _isMuted.value

                            val outTarget = if (isMuted) 0f else (1f - progress) * baseVol * outgoingMultiplier * 100f
                            val inTarget = if (isMuted) 0f else progress * baseVol * incomingMultiplier * 100f

                            setVolumeOnHandle(outgoingPlayer, outTarget)
                            setVolumeOnHandle(incomingPlayer, inTarget)

                            if (progress >= 1f) break
                            elapsedMs += stepMs
                        }
                        delay(stepMs)
                    }
                } finally {
                    val shouldCleanUp = synchronized(commandLock) {
                        if (activeCrossfadeSession === session) {
                            activeCrossfadeSession = null
                            true
                        } else {
                            false
                        }
                    }
                    if (shouldCleanUp) {
                        currentReplayGainMultiplier = incomingMultiplier
                        if (!isClosed()) {
                            try {
                                setVolumeOnHandle(outgoingPlayer, 0f)
                                api.mpv_set_property_string(outgoingPlayer, "pause", "yes")
                                api.mpv_command(outgoingPlayer, arrayOf("stop"))
                                val normalVol = getEffectiveVolume(incomingMultiplier)
                                setVolumeOnHandle(outgoingPlayer, normalVol)
                                setVolumeOnHandle(incomingPlayer, normalVol)
                            } catch (_: Exception) {}
                        }
                        _isCrossfading.value = false
                    }
                }
            }
            session.job = job
        } catch (e: Exception) {
            if (activeCrossfadeSession === session) {
                activeCrossfadeSession = null
            }
            _isCrossfading.value = false
            play(mediaPathOrUri)
        }
    }



    internal fun getActivePlayerForTest(): Pointer? = playerPair.get().active
    internal fun getStandbyPlayerForTest(): Pointer? = playerPair.get().standby

    override fun release(): Unit = synchronized(commandLock) {
        if (!isReleased.compareAndSet(false, true)) return
        cancelCrossfade()
        playPauseFadeJob?.cancel()
        deviceListCheckJob?.cancel()

        val pA = handleA
        val pB = handleB
        handleA = null
        handleB = null
        playerPair.set(PlayerPair(null, null))

        if (pA != null) api.mpv_wakeup(pA)
        if (pB != null) api.mpv_wakeup(pB)

        runCatching {
            eventThreadA?.join(250)
            eventThreadB?.join(250)
        }
        eventThreadA = null
        eventThreadB = null

        try {
            if (pA != null) {
                api.mpv_command(pA, arrayOf("stop"))
                api.mpv_terminate_destroy(pA)
            }
            if (pB != null) {
                api.mpv_command(pB, arrayOf("stop"))
                api.mpv_terminate_destroy(pB)
            }
        } catch (_: Exception) {}

        _playbackState.value = PlaybackState.IDLE
        _currentPositionMs.value = 0L
        _durationMs.value = 0L

        engineJob.cancel()
    }
}
