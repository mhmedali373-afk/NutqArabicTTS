package com.nutq.arabictts.data.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import com.nutq.arabictts.data.model.PlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class AudioPlayerManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    fun playFile(
        filePath: String,
        title: String,
        subtitle: String,
        itemId: String? = null
    ) {
        val file = File(filePath)
        if (!file.exists()) return

        // Toggle if already loaded
        if (_state.value.activeFilePath == filePath && _state.value.isPrepared) {
            togglePlayPause()
            return
        }

        stopAndReleasePlayer()

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(filePath)
                setOnPreparedListener { player ->
                    applyPlaybackSpeed(player, _state.value.playbackSpeed)
                    player.start()
                    _state.value = _state.value.copy(
                        activeItemId = itemId,
                        activeTitle = title,
                        activeSubtitle = subtitle,
                        activeFilePath = filePath,
                        isPrepared = true,
                        isPlaying = true,
                        currentPositionMs = 0L,
                        durationMs = player.duration.toLong().coerceAtLeast(0L)
                    )
                    startProgressPolling()
                }
                setOnCompletionListener { player ->
                    progressJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        currentPositionMs = player.duration.toLong().coerceAtLeast(0L)
                    )
                }
                setOnErrorListener { _, _, _ ->
                    stopAndReleasePlayer()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
            _state.value = _state.value.copy(
                activeItemId = itemId,
                activeTitle = title,
                activeSubtitle = subtitle,
                activeFilePath = filePath,
                isPrepared = false,
                isPlaying = false,
                currentPositionMs = 0L
            )
        }.onFailure {
            stopAndReleasePlayer()
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        if (mp.isPlaying) {
            mp.pause()
            progressJob?.cancel()
            _state.value = _state.value.copy(
                isPlaying = false,
                currentPositionMs = mp.currentPosition.toLong().coerceAtLeast(0L)
            )
        } else {
            if (_state.value.durationMs > 0 && mp.currentPosition >= _state.value.durationMs - 120) {
                mp.seekTo(0)
            }
            applyPlaybackSpeed(mp, _state.value.playbackSpeed)
            mp.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressPolling()
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        mp.seekTo(clamped.toInt())
        _state.value = _state.value.copy(currentPositionMs = clamped)
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val current = _state.value.playbackSpeed
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        setSpeed(next)
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.value = _state.value.copy(playbackSpeed = clamped)
        mediaPlayer?.let { mp ->
            if (_state.value.isPrepared) {
                applyPlaybackSpeed(mp, clamped)
            }
        }
    }

    private fun applyPlaybackSpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = player.playbackParams ?: PlaybackParams()
                params.speed = speed
                val wasPlaying = player.isPlaying
                player.playbackParams = params
                if (!wasPlaying && player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPrepared) {
                    _state.value = _state.value.copy(
                        currentPositionMs = mp.currentPosition.toLong().coerceAtLeast(0L),
                        isPlaying = mp.isPlaying
                    )
                }
                delay(120L)
            }
        }
    }

    fun stopAndClear() {
        stopAndReleasePlayer()
        _state.value = PlayerState(playbackSpeed = _state.value.playbackSpeed)
    }

    private fun stopAndReleasePlayer() {
        progressJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun release() {
        stopAndReleasePlayer()
        scope.cancel()
    }
}
