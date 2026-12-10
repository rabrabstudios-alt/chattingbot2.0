package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

data class RecordedVoiceNote(
    val base64: String,
    val durationMs: Long,
)

data class VoicePlaybackState(
    val activeKey: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

class VoiceNoteAudioManager(
    private val scope: CoroutineScope,
) {
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartMillis: Long = 0L
    private var recordingTickerJob: Job? = null

    private var mediaPlayer: MediaPlayer? = null
    private var playbackTickerJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private val _recordingLevel = MutableStateFlow(0f)
    val recordingLevel: StateFlow<Float> = _recordingLevel.asStateFlow()

    private val _playbackState = MutableStateFlow(VoicePlaybackState())
    val playbackState: StateFlow<VoicePlaybackState> = _playbackState.asStateFlow()

    fun startRecording(
        context: Context,
        onMaxDurationReached: () -> Unit,
    ): Result<Unit> {
        if (_isRecording.value) return Result.success(Unit)
        stopPlayback()

        return runCatching {
            val dir = File(context.cacheDir, "voice_notes_rec").apply { mkdirs() }
            val outFile = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(24_000)
                setMaxDuration(MAX_DURATION_MS)
                setOutputFile(outFile.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        onMaxDurationReached()
                    }
                }
                prepare()
                start()
            }

            mediaRecorder = recorder
            recordingFile = outFile
            recordingStartMillis = System.currentTimeMillis()
            _recordingDurationMs.value = 0L
            _recordingLevel.value = 0.08f
            _isRecording.value = true

            recordingTickerJob?.cancel()
            recordingTickerJob = scope.launch {
                while (isActive && _isRecording.value) {
                    val elapsed = (System.currentTimeMillis() - recordingStartMillis).coerceAtLeast(0L)
                    _recordingDurationMs.value = elapsed
                    val amp = try {
                        mediaRecorder?.maxAmplitude ?: 0
                    } catch (_: Exception) {
                        0
                    }
                    // Normalize 0..32767 into 0.08f..1f for responsive meter
                    val normalized = min(1f, (amp / 14_000f).coerceIn(0.08f, 1f))
                    _recordingLevel.value = normalized
                    delay(90L)
                }
            }
        }.onFailure {
            cleanupRecorder(deleteFile = true)
        }
    }

    suspend fun stopAndEncodeRecording(): Result<RecordedVoiceNote> {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        val elapsedMs = (System.currentTimeMillis() - recordingStartMillis).coerceAtLeast(0L)
        val file = recordingFile
        val recorder = mediaRecorder
        mediaRecorder = null
        recordingFile = null
        _isRecording.value = false
        _recordingLevel.value = 0f
        _recordingDurationMs.value = 0L

        if (recorder == null || file == null) {
            return Result.failure(IllegalStateException("No active recording."))
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                try {
                    recorder.stop()
                } finally {
                    try {
                        recorder.release()
                    } catch (_: Exception) {
                    }
                }

                require(elapsedMs >= MIN_DURATION_MS) {
                    "Recording was too short. Record for at least 1 second."
                }
                require(file.exists() && file.length() > 0L) {
                    "Recorded audio file is empty."
                }
                val bytes = file.readBytes()
                require(bytes.size <= MAX_AUDIO_BYTES) {
                    "Voice note exceeds the 250 KB upload limit."
                }
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                require(base64.length in 1..260_000) {
                    "Voice note exceeds maximum message size."
                }
                RecordedVoiceNote(
                    base64 = base64,
                    durationMs = elapsedMs.coerceIn(1L, MAX_DURATION_MS.toLong()),
                )
            }.also {
                runCatching { file.delete() }
            }
        }
    }

    fun cancelRecording() {
        cleanupRecorder(deleteFile = true)
    }

    fun togglePlayback(
        context: Context,
        key: String,
        audioBase64: String,
        fallbackDurationMs: Long,
    ): Result<Unit> {
        val current = _playbackState.value
        val existingPlayer = mediaPlayer
        if (current.activeKey == key && existingPlayer != null) {
            return runCatching {
                if (current.isPlaying) {
                    existingPlayer.pause()
                    playbackTickerJob?.cancel()
                    _playbackState.value = current.copy(
                        isPlaying = false,
                        positionMs = existingPlayer.currentPosition.toLong().coerceAtLeast(0L),
                    )
                } else {
                    existingPlayer.start()
                    _playbackState.value = current.copy(isPlaying = true)
                    startPlaybackTicker()
                }
            }.onFailure {
                stopPlayback()
            }
        }

        stopPlayback()
        return runCatching {
            val dir = File(context.cacheDir, "voice_notes_play").apply { mkdirs() }
            val safeKey = key.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val audioFile = File(dir, "play_$safeKey.m4a")
            if (!audioFile.exists() || audioFile.length() == 0L) {
                val decoded = Base64.decode(audioBase64, Base64.DEFAULT)
                audioFile.writeBytes(decoded)
            }

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(audioFile.absolutePath)
                prepare()
            }

            val actualDuration = player.duration.toLong().takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(1L)
            player.setOnCompletionListener {
                playbackTickerJob?.cancel()
                _playbackState.value = VoicePlaybackState(
                    activeKey = null,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L,
                )
                releasePlayerOnly()
            }

            mediaPlayer = player
            player.start()
            _playbackState.value = VoicePlaybackState(
                activeKey = key,
                isPlaying = true,
                positionMs = 0L,
                durationMs = actualDuration,
            )
            startPlaybackTicker()
        }.onFailure {
            stopPlayback()
        }
    }

    fun stopPlayback() {
        playbackTickerJob?.cancel()
        playbackTickerJob = null
        releasePlayerOnly()
        _playbackState.value = VoicePlaybackState()
    }

    private fun startPlaybackTicker() {
        playbackTickerJob?.cancel()
        playbackTickerJob = scope.launch {
            while (isActive && _playbackState.value.isPlaying) {
                val pos = try {
                    mediaPlayer?.currentPosition?.toLong()?.coerceAtLeast(0L) ?: 0L
                } catch (_: Exception) {
                    0L
                }
                _playbackState.value = _playbackState.value.copy(positionMs = pos)
                delay(80L)
            }
        }
    }

    private fun releasePlayerOnly() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    private fun cleanupRecorder(deleteFile: Boolean) {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
        if (deleteFile) {
            runCatching { recordingFile?.delete() }
        }
        recordingFile = null
        _isRecording.value = false
        _recordingLevel.value = 0f
        _recordingDurationMs.value = 0L
    }

    fun release() {
        cleanupRecorder(deleteFile = true)
        stopPlayback()
    }

    companion object {
        const val MAX_DURATION_MS = 60_000
        private const val MIN_DURATION_MS = 500L
        private const val MAX_AUDIO_BYTES = 190_000

        fun formatDuration(durationMs: Long): String {
            val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return "%d:%02d".format(minutes, seconds)
        }
    }
}
