package com.example.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.camera.core.ImageProxy
import androidx.core.content.ContextCompat
import com.example.model.CallAudioPacket
import com.example.model.CallSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class CallQualityTier(val badge: String) {
    HD_720P("HD 720p · 16kHz"),
    BALANCED_480P("Balanced 480p · 16kHz"),
    VOICE_PRIORITY("Voice Clear · 12kHz"),
}

data class CallQualityProfile(
    val tier: CallQualityTier,
    val audioSampleRate: Int,
    val videoMaxSidePx: Float,
    val videoJpegQuality: Int,
    val videoFrameIntervalMs: Long,
) {
    fun formatSummary(simState: SimNetworkState): String {
        val networkLabel = if (simState.isConnected) simState.networkTechLabel else "Reconnecting"
        val tierLabel = if (simState.simDataSaverEnabled) "${tier.badge} · Saver" else tier.badge
        return "$tierLabel · $networkLabel"
    }
}

private data class QueuedTxAudioPacket(
    val seq: Long,
    val compressedBase64: String,
    val sampleRate: Int,
)

class CallMediaStreamManager(
    context: Context,
    private val repository: ChatRepository,
    private val currentUserId: String,
    private val simNetworkManager: SimNetworkManager? = null,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isSpeakerOn = MutableStateFlow(false)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _voiceBoostEnabled = MutableStateFlow(true)
    val voiceBoostEnabled: StateFlow<Boolean> = _voiceBoostEnabled.asStateFlow()

    private val _activeAudioRouteLabel = MutableStateFlow("Auto Receiver")
    val activeAudioRouteLabel: StateFlow<String> = _activeAudioRouteLabel.asStateFlow()

    private val _useFrontCamera = MutableStateFlow(true)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private val _localAudioLevel = MutableStateFlow(0f)
    val localAudioLevel: StateFlow<Float> = _localAudioLevel.asStateFlow()

    private val _remoteAudioLevel = MutableStateFlow(0f)
    val remoteAudioLevel: StateFlow<Float> = _remoteAudioLevel.asStateFlow()

    private val _txPacketCount = MutableStateFlow(0L)
    val txPacketCount: StateFlow<Long> = _txPacketCount.asStateFlow()

    private val _rxPacketCount = MutableStateFlow(0L)
    val rxPacketCount: StateFlow<Long> = _rxPacketCount.asStateFlow()

    private val _remoteVideoBitmap = MutableStateFlow<Bitmap?>(null)
    val remoteVideoBitmap: StateFlow<Bitmap?> = _remoteVideoBitmap.asStateFlow()

    private val _callQualitySummary = MutableStateFlow(
        resolveQualityProfile(simNetworkManager?.state?.value ?: SimNetworkState())
            .formatSummary(simNetworkManager?.state?.value ?: SimNetworkState())
    )
    val callQualitySummary: StateFlow<String> = _callQualitySummary.asStateFlow()

    private var activeCallId: String? = null
    private var participantUids: List<String> = emptyList()
    private var isLocalMuted: Boolean = false
    private var isLocalVideoEnabled: Boolean = false
    private var isCallVideoMode: Boolean = false

    private var simObserverJob: Job? = null
    private var micJob: Job? = null
    private var txSenderJob: Job? = null
    private var receiveAudioJob: Job? = null
    private var receiveVideoJob: Job? = null

    private var savedAudioMode: Int? = null
    private var savedSpeakerState: Boolean? = null
    private var focusRequest: AudioFocusRequest? = null

    private val packetSeq = AtomicLong(1L)
    private val lastFrameSentAtMs = AtomicLong(0L)
    private val isUploadingFrame = AtomicBoolean(false)

    init {
        simNetworkManager?.let { mgr ->
            simObserverJob = scope.launch {
                mgr.state.collect { simState ->
                    val profile = resolveQualityProfile(simState)
                    _callQualitySummary.value = profile.formatSummary(simState)
                }
            }
        }
    }

    fun startOrUpdateActiveCall(call: CallSession?) {
        if (call == null || call.status != "active") {
            stopCallMedia()
            return
        }

        val isCaller = call.callerId == currentUserId
        isLocalMuted = if (isCaller) call.callerMuted else call.calleeMuted
        isLocalVideoEnabled = if (isCaller) call.callerVideoEnabled else call.calleeVideoEnabled
        isCallVideoMode = call.callType == "video"

        if (activeCallId == call.id) {
            if (!isLocalVideoEnabled) {
                lastFrameSentAtMs.set(0L)
            }
            val peerVideoOn = if (isCaller) call.calleeVideoEnabled else call.callerVideoEnabled
            if (!isCallVideoMode || !peerVideoOn) {
                _remoteVideoBitmap.value = null
            }
            return
        }

        stopCallMedia()
        activeCallId = call.id
        participantUids = call.participantUids
        packetSeq.set(1L)
        _txPacketCount.value = 0L
        _rxPacketCount.value = 0L

        configureAudioRouting(speakerDefault = call.callType == "video")
        startMicCaptureLoop(call.id, call.participantUids)
        startRemoteAudioPlaybackLoop(call.id)
        if (call.callType == "video") {
            val peerId = if (isCaller) call.calleeId else call.callerId
            startRemoteVideoLoop(call.id, peerId)
        }
    }

    fun restartMicIfPermissionGranted(call: CallSession?) {
        if (call == null || call.status != "active") return
        if (activeCallId == call.id) {
            applySpeakerRouting(_isSpeakerOn.value)
            if (micJob?.isActive != true) {
                startMicCaptureLoop(call.id, call.participantUids)
            }
        }
    }

    fun toggleSpeakerphone() {
        setSpeakerphone(!_isSpeakerOn.value)
    }

    fun setSpeakerphone(enabled: Boolean) {
        _isSpeakerOn.value = enabled
        applySpeakerRouting(enabled)
    }

    fun toggleVoiceBoost() {
        _voiceBoostEnabled.value = !_voiceBoostEnabled.value
    }

    fun toggleCameraFacing() {
        _useFrontCamera.value = !_useFrontCamera.value
    }

    fun onLocalCameraFrame(imageProxy: ImageProxy) {
        val callId = activeCallId
        val participants = participantUids
        if (callId.isNullOrBlank() || !isCallVideoMode || !isLocalVideoEnabled || participants.size != 2) {
            imageProxy.close()
            return
        }
        val profile = resolveQualityProfile(simNetworkManager?.state?.value ?: SimNetworkState())
        val now = System.currentTimeMillis()
        if (now - lastFrameSentAtMs.get() < profile.videoFrameIntervalMs || !isUploadingFrame.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val front = _useFrontCamera.value
        val jpegBase64 = runCatching {
            encodeImageProxyToBase64(
                imageProxy = imageProxy,
                maxSide = profile.videoMaxSidePx,
                quality = profile.videoJpegQuality,
                mirror = front,
            )
        }.getOrNull()
        imageProxy.close()

        if (jpegBase64.isNullOrBlank() || jpegBase64.length > MAX_FRAME_BASE64_LEN) {
            isUploadingFrame.set(false)
            return
        }

        lastFrameSentAtMs.set(now)
        scope.launch {
            try {
                repository.publishCallVideoFrame(callId, participants, jpegBase64)
            } finally {
                isUploadingFrame.set(false)
            }
        }
    }

    fun stopCallMedia() {
        val previousCallId = activeCallId
        activeCallId = null
        participantUids = emptyList()
        micJob?.cancel()
        micJob = null
        txSenderJob?.cancel()
        txSenderJob = null
        receiveAudioJob?.cancel()
        receiveAudioJob = null
        receiveVideoJob?.cancel()
        receiveVideoJob = null
        _localAudioLevel.value = 0f
        _remoteAudioLevel.value = 0f
        _txPacketCount.value = 0L
        _rxPacketCount.value = 0L
        _remoteVideoBitmap.value = null
        restoreAudioRouting()

        if (!previousCallId.isNullOrBlank()) {
            scope.launch {
                runCatching { repository.clearCallVideoFrame(previousCallId) }
            }
        }
    }

    fun release() {
        stopCallMedia()
        simObserverJob?.cancel()
        scope.cancel()
    }

    private fun configureAudioRouting(speakerDefault: Boolean) {
        runCatching {
            if (savedAudioMode == null) {
                savedAudioMode = audioManager.mode
            }
            if (savedSpeakerState == null) {
                @Suppress("DEPRECATION")
                savedSpeakerState = audioManager.isSpeakerphoneOn
            }
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            ensureAudibleVoiceStreamVolume()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(true)
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
                )
            }
        }
        setSpeakerphone(speakerDefault)
    }

    private fun ensureAudibleVoiceStreamVolume() {
        runCatching {
            val current = audioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL)
            if (max > 0 && current <= 1) {
                val target = (max * 0.72f).roundToInt().coerceIn(1, max)
                audioManager.setStreamVolume(AudioManager.STREAM_VOICE_CALL, target, 0)
            }
        }
    }

    private fun applySpeakerRouting(enabled: Boolean) {
        runCatching {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            ensureAudibleVoiceStreamVolume()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = audioManager.availableCommunicationDevices
                if (enabled) {
                    val speakerDevice = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    if (speakerDevice != null && audioManager.setCommunicationDevice(speakerDevice)) {
                        _activeAudioRouteLabel.value = "Speakerphone"
                    } else {
                        _activeAudioRouteLabel.value = "Speaker"
                    }
                } else {
                    val headset = devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                    }
                    val earpiece = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                    val speakerFallback = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    when {
                        headset != null && audioManager.setCommunicationDevice(headset) -> {
                            _activeAudioRouteLabel.value = "Headset / Bluetooth"
                        }
                        earpiece != null && audioManager.setCommunicationDevice(earpiece) -> {
                            _activeAudioRouteLabel.value = "Earpiece Receiver"
                        }
                        speakerFallback != null && audioManager.setCommunicationDevice(speakerFallback) -> {
                            // Tablet / emulator has no earpiece: auto-route to speaker instead of silent audio
                            _isSpeakerOn.value = true
                            _activeAudioRouteLabel.value = "Speakerphone (Auto)"
                            @Suppress("DEPRECATION")
                            audioManager.isSpeakerphoneOn = true
                            return
                        }
                        else -> {
                            audioManager.clearCommunicationDevice()
                            _activeAudioRouteLabel.value = "Default Receiver"
                        }
                    }
                }
            } else {
                _activeAudioRouteLabel.value = if (enabled) "Speakerphone" else "Earpiece Receiver"
            }
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = _isSpeakerOn.value
        }
    }

    private fun restoreAudioRouting() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            }
            savedSpeakerState?.let {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = it
            }
            savedAudioMode?.let { audioManager.mode = it }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            }
        }
        savedSpeakerState = null
        savedAudioMode = null
        focusRequest = null
        _activeAudioRouteLabel.value = "Auto Receiver"
    }

    private fun startMicCaptureLoop(callId: String, participants: List<String>) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        micJob?.cancel()
        txSenderJob?.cancel()

        val txChannel = Channel<QueuedTxAudioPacket>(
            capacity = 14,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

        // Dedicated non-blocking network uploader so AudioRecord.read() never stalls or overflows
        txSenderJob = scope.launch {
            val sentPacketIds = ArrayDeque<String>()
            try {
                for (pkt in txChannel) {
                    if (!isActive || activeCallId != callId) break
                    val packetId = repository.sendCallAudioPacket(
                        callId = callId,
                        participantUids = participants,
                        seq = pkt.seq,
                        audioBase64 = pkt.compressedBase64,
                        sampleRate = pkt.sampleRate,
                    ).getOrNull()
                    if (packetId != null) {
                        _txPacketCount.value = _txPacketCount.value + 1L
                        sentPacketIds.addLast(packetId)
                        while (sentPacketIds.size > MAX_RETAINED_SENT_PACKETS) {
                            val oldId = sentPacketIds.removeFirst()
                            launch { repository.deleteCallAudioPacket(callId, oldId) }
                        }
                    }
                }
            } finally {
                while (sentPacketIds.isNotEmpty()) {
                    val oldId = sentPacketIds.removeFirst()
                    runCatching { repository.deleteCallAudioPacket(callId, oldId) }
                }
            }
        }

        micJob = scope.launch {
            // Brief settle pause after ringback track release so HAL opens comm mic cleanly
            delay(75L)
            if (!isActive || activeCallId != callId) {
                txChannel.close()
                return@launch
            }
            val profile = resolveQualityProfile(simNetworkManager?.state?.value ?: SimNetworkState())
            val captureSetup = createBestAudioRecord(profile.audioSampleRate)
            if (captureSetup == null) {
                txChannel.close()
                return@launch
            }
            val recorder = captureSetup.recorder
            val actualSampleRate = captureSetup.sampleRate
            val chunkBytes = chunkBytesForSampleRate(actualSampleRate)

            val aec = runCatching {
                if (AcousticEchoCanceler.isAvailable()) {
                    AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
                } else null
            }.getOrNull()
            val ns = runCatching {
                if (NoiseSuppressor.isAvailable()) {
                    NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
                } else null
            }.getOrNull()
            val agc = runCatching {
                if (AutomaticGainControl.isAvailable()) {
                    AutomaticGainControl.create(recorder.audioSessionId)?.apply { enabled = true }
                } else null
            }.getOrNull()

            val buffer = ByteArray(chunkBytes)
            val hpState = HighPassState()
            var hangoverChunks = 0

            try {
                recorder.startRecording()
                while (isActive && activeCallId == callId) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read <= 0) {
                        delay(12L)
                        continue
                    }
                    if (isLocalMuted) {
                        _localAudioLevel.value = 0f
                        hangoverChunks = 0
                        continue
                    }

                    // Apply high-pass vocal clarity filter + smooth soft-knee AGC boost
                    val rms = if (_voiceBoostEnabled.value) {
                        applyVoiceClarityFilterInPlace(buffer, read, hpState)
                        normalizeVoicePcmInPlace(buffer, read)
                    } else {
                        normalizeVoicePcmInPlace(buffer, read)
                    }
                    _localAudioLevel.value = rms

                    val isSpeechActive = rms > 0.0012f || packetSeq.get() <= 4L
                    if (isSpeechActive) {
                        hangoverChunks = SPEECH_HANGOVER_CHUNKS
                    } else if (hangoverChunks > 0) {
                        hangoverChunks--
                    }

                    if (isSpeechActive || hangoverChunks > 0) {
                        val compressedBase64 = compressPcmToBase64(buffer, read)
                        if (compressedBase64.length <= MAX_AUDIO_BASE64_LEN) {
                            val seq = packetSeq.getAndIncrement()
                            txChannel.trySend(
                                QueuedTxAudioPacket(
                                    seq = seq,
                                    compressedBase64 = compressedBase64,
                                    sampleRate = actualSampleRate,
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Mic capture loop stopped", e)
            } finally {
                txChannel.close()
                _localAudioLevel.value = 0f
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                runCatching { aec?.release() }
                runCatching { ns?.release() }
                runCatching { agc?.release() }
            }
        }
    }

    private data class CaptureSetup(
        val recorder: AudioRecord,
        val sampleRate: Int,
    )

    private fun createBestAudioRecord(preferredRate: Int): CaptureSetup? {
        val candidateRates = listOf(preferredRate, SAMPLE_RATE, FALLBACK_SAMPLE_RATE).distinct()
        val sources = listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        for (rate in candidateRates) {
            val chunkBytes = chunkBytesForSampleRate(rate)
            val minBuf = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minBuf <= 0) continue
            val bufSize = minBuf.coerceAtLeast(chunkBytes * 4)
            for (source in sources) {
                val candidate = runCatching {
                    AudioRecord(
                        source,
                        rate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufSize,
                    )
                }.getOrNull()
                if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                    return CaptureSetup(candidate, rate)
                }
                runCatching { candidate?.release() }
            }
        }
        return null
    }

    private fun buildPlaybackTrack(sampleRate: Int): AudioTrack? {
        val safeRate = sampleRate.coerceIn(8000, 48000)
        val chunkBytes = chunkBytesForSampleRate(safeRate)
        val minPlayBuf = AudioTrack.getMinBufferSize(
            safeRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minPlayBuf <= 0) return null
        val bufferSize = (minPlayBuf * 2).coerceAtLeast(chunkBytes * 4)

        return runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(safeRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(bufferSize)
                .build()
                .apply {
                    setVolume(AudioTrack.getMaxVolume())
                }
        }.getOrNull()
    }

    private fun startRemoteAudioPlaybackLoop(callId: String) {
        receiveAudioJob?.cancel()
        receiveAudioJob = scope.launch {
            val jitterQueue = Channel<CallAudioPacket>(
                capacity = 32,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )

            // Decoupled writer coroutine prevents AudioTrack.write() from blocking Firestore snapshot ingestion
            val playerJob = launch {
                delay(75L)
                var currentSampleRate = SAMPLE_RATE
                var track: AudioTrack? = buildPlaybackTrack(currentSampleRate)?.also {
                    runCatching { it.play() }
                }
                val rxHpState = HighPassState()
                try {
                    for (packet in jitterQueue) {
                        val pktRate = if (packet.sampleRate in 8000..48000) packet.sampleRate else SAMPLE_RATE
                        if (track == null || pktRate != currentSampleRate || track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                            runCatching {
                                track?.pause()
                                track?.flush()
                                track?.stop()
                                track?.release()
                            }
                            currentSampleRate = pktRate
                            track = buildPlaybackTrack(currentSampleRate)?.also {
                                runCatching { it.play() }
                            }
                        }
                        val activeTrack = track ?: continue
                        val pcm = decompressBase64ToPcm(packet.audioBase64) ?: continue
                        val level = if (_voiceBoostEnabled.value) {
                            applyVoiceClarityFilterInPlace(pcm, pcm.size, rxHpState)
                            normalizeVoicePcmInPlace(pcm, pcm.size)
                        } else {
                            computeRmsLevel(pcm, pcm.size)
                        }
                        _remoteAudioLevel.value = level
                        _rxPacketCount.value = _rxPacketCount.value + 1L

                        val written = activeTrack.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                        if (written < 0) {
                            // Recover automatically if AudioTrack lost route/session
                            runCatching {
                                activeTrack.stop()
                                activeTrack.release()
                            }
                            track = buildPlaybackTrack(currentSampleRate)?.also {
                                runCatching { it.play() }
                                it.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "AudioTrack writer stopped", e)
                } finally {
                    _remoteAudioLevel.value = 0f
                    runCatching {
                        track?.pause()
                        track?.flush()
                        track?.stop()
                        track?.release()
                    }
                }
            }

            var lastQueuedSeq = 0L
            try {
                repository.observeCallAudioPackets(callId, currentUserId).collect { packets ->
                    val fresh = packets
                        .filter { it.senderId != currentUserId && it.seq > lastQueuedSeq }
                        .sortedBy { it.seq }
                    if (fresh.isEmpty()) {
                        return@collect
                    }
                    for (packet in fresh) {
                        lastQueuedSeq = packet.seq
                        jitterQueue.trySend(packet)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Remote audio playback stopped", e)
            } finally {
                jitterQueue.close()
                playerJob.cancel()
            }
        }
    }

    private fun startRemoteVideoLoop(callId: String, peerId: String) {
        receiveVideoJob?.cancel()
        receiveVideoJob = scope.launch {
            repository.observeCallVideoFrames(callId, currentUserId).collect { frames ->
                val peerFrame = frames.firstOrNull { it.senderId == peerId }
                val bmp = peerFrame?.frameBase64?.let(::decodeBase64Bitmap)
                _remoteVideoBitmap.value = bmp
            }
        }
    }

    private fun encodeImageProxyToBase64(
        imageProxy: ImageProxy,
        maxSide: Float,
        quality: Int,
        mirror: Boolean,
    ): String? {
        val nv21 = yuv420888ToNv21(imageProxy) ?: return null
        val yuvImage = YuvImage(nv21, ImageFormat.NV21, imageProxy.width, imageProxy.height, null)
        val rawOut = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, imageProxy.width, imageProxy.height), 86, rawOut)
        val rawBytes = rawOut.toByteArray()
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null

        val rotation = imageProxy.imageInfo.rotationDegrees.toFloat()
        val scale = (maxSide / maxOf(decoded.width, decoded.height).toFloat()).coerceAtMost(1f)
        val matrix = Matrix().apply {
            if (rotation != 0f) postRotate(rotation)
            if (mirror) postScale(-scale, scale) else postScale(scale, scale)
        }
        val transformed = Bitmap.createBitmap(
            decoded,
            0,
            0,
            decoded.width,
            decoded.height,
            matrix,
            true,
        )
        if (transformed !== decoded) {
            decoded.recycle()
        }

        // Step quality slightly if an unusually busy HD frame nears Firestore's 90 KB doc limit
        var candidate: String? = null
        val jpegOut = ByteArrayOutputStream()
        val attempts = listOf(quality, (quality - 14).coerceAtLeast(38), (quality - 26).coerceAtLeast(30)).distinct()
        for (q in attempts) {
            jpegOut.reset()
            transformed.compress(Bitmap.CompressFormat.JPEG, q, jpegOut)
            val encoded = Base64.encodeToString(jpegOut.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= MAX_FRAME_BASE64_LEN) {
                candidate = encoded
                break
            }
        }
        transformed.recycle()
        return candidate
    }

    private fun yuv420888ToNv21(image: ImageProxy): ByteArray? {
        if (image.planes.size < 3) return null
        val width = image.width
        val height = image.height
        val ySize = width * height
        val uvSize = width * height / 4
        val nv21 = ByteArray(ySize + uvSize * 2)

        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer

        var pos = 0
        val yRowStride = image.planes[0].rowStride
        val yPixelStride = image.planes[0].pixelStride
        if (yPixelStride == 1 && yRowStride == width) {
            yBuffer.get(nv21, 0, ySize)
            pos = ySize
        } else {
            for (row in 0 until height) {
                for (col in 0 until width) {
                    nv21[pos++] = yBuffer.get(row * yRowStride + col * yPixelStride)
                }
            }
        }

        val vRowStride = image.planes[2].rowStride
        val vPixelStride = image.planes[2].pixelStride
        val uRowStride = image.planes[1].rowStride
        val uPixelStride = image.planes[1].pixelStride
        val chromaHeight = height / 2
        val chromaWidth = width / 2
        for (row in 0 until chromaHeight) {
            for (col in 0 until chromaWidth) {
                nv21[pos++] = vBuffer.get(row * vRowStride + col * vPixelStride)
                nv21[pos++] = uBuffer.get(row * uRowStride + col * uPixelStride)
            }
        }
        return nv21
    }

    private fun decodeBase64Bitmap(base64: String): Bitmap? =
        runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()

    data class HighPassState(
        var prevInput: Float = 0f,
        var prevOutput: Float = 0f,
    )

    companion object {
        private const val TAG = "CallMediaStreamMgr"
        const val SAMPLE_RATE = 16000
        private const val FALLBACK_SAMPLE_RATE = 8000
        private const val CHUNK_MS = 140
        private const val SPEECH_HANGOVER_CHUNKS = 6
        private const val MAX_AUDIO_BASE64_LEN = 30_000
        private const val MAX_FRAME_BASE64_LEN = 86_000
        private const val MAX_RETAINED_SENT_PACKETS = 18

        fun chunkBytesForSampleRate(sampleRate: Int): Int =
            ((sampleRate * 2 * CHUNK_MS) / 1000).let { bytes ->
                if (bytes % 2 == 0) bytes else bytes + 1
            }

        fun resolveQualityProfile(simState: SimNetworkState): CallQualityProfile {
            if (simState.simDataSaverEnabled) {
                return CallQualityProfile(
                    tier = CallQualityTier.VOICE_PRIORITY,
                    audioSampleRate = 12000,
                    videoMaxSidePx = 320f,
                    videoJpegQuality = 44,
                    videoFrameIntervalMs = 420L,
                )
            }

            val isHighBandwidthTransport = simState.transport == SimTransportType.WIFI ||
                simState.transport == SimTransportType.ETHERNET ||
                simState.networkTechLabel.contains("5G", ignoreCase = true) ||
                simState.networkTechLabel.contains("4G", ignoreCase = true)

            return when {
                !simState.isConnected || simState.signalBars <= 1 || simState.networkTechLabel.contains("2G", ignoreCase = true) -> {
                    CallQualityProfile(
                        tier = CallQualityTier.VOICE_PRIORITY,
                        audioSampleRate = 12000,
                        videoMaxSidePx = 320f,
                        videoJpegQuality = 44,
                        videoFrameIntervalMs = 420L,
                    )
                }
                isHighBandwidthTransport && simState.signalBars >= 3 -> {
                    CallQualityProfile(
                        tier = CallQualityTier.HD_720P,
                        audioSampleRate = 16000,
                        videoMaxSidePx = 720f,
                        videoJpegQuality = 72,
                        videoFrameIntervalMs = 140L,
                    )
                }
                else -> {
                    CallQualityProfile(
                        tier = CallQualityTier.BALANCED_480P,
                        audioSampleRate = 16000,
                        videoMaxSidePx = 480f,
                        videoJpegQuality = 58,
                        videoFrameIntervalMs = 220L,
                    )
                }
            }
        }

        /**
         * Removes low-frequency mic rumble / handling thumps (< ~110Hz) so speech comes through crisp.
         */
        internal fun applyVoiceClarityFilterInPlace(
            pcm: ByteArray,
            length: Int = pcm.size,
            state: HighPassState = HighPassState(),
        ) {
            val usableBytes = (length.coerceIn(0, pcm.size) / 2) * 2
            val alpha = 0.91f
            var i = 0
            while (i < usableBytes) {
                val lo = pcm[i].toInt() and 0xFF
                val hi = pcm[i + 1].toInt()
                val input = ((hi shl 8) or lo).toFloat()
                val output = alpha * (state.prevOutput + input - state.prevInput)
                state.prevInput = input
                state.prevOutput = output
                val clamped = output.roundToInt().coerceIn(-32767, 32767)
                pcm[i] = (clamped and 0xFF).toByte()
                pcm[i + 1] = ((clamped shr 8) and 0xFF).toByte()
                i += 2
            }
        }

        /**
         * Boosts quiet conversational speech up to ~32% RMS while keeping background hiss below
         * noise floor untouched, and clamps peaks cleanly within 16-bit PCM range.
         */
        internal fun normalizeVoicePcmInPlace(pcm: ByteArray, length: Int = pcm.size): Float {
            val rawLevel = computeRmsLevel(pcm, length)
            if (rawLevel < 0.0012f || rawLevel >= 0.42f) {
                return rawLevel
            }
            val gain = (0.32f / rawLevel).coerceIn(1f, 5.5f)
            val usableBytes = (length.coerceIn(0, pcm.size) / 2) * 2
            var i = 0
            while (i < usableBytes) {
                val lo = pcm[i].toInt() and 0xFF
                val hi = pcm[i + 1].toInt()
                val sample = (hi shl 8) or lo
                val boosted = (sample * gain).roundToInt().coerceIn(-32767, 32767)
                pcm[i] = (boosted and 0xFF).toByte()
                pcm[i + 1] = ((boosted shr 8) and 0xFF).toByte()
                i += 2
            }
            return computeRmsLevel(pcm, usableBytes)
        }

        internal fun buildTestChimePcm(sampleRate: Int = SAMPLE_RATE): ByteArray {
            val notes = listOf(523.25 to 140, 659.25 to 140, 783.99 to 180, 1046.50 to 260)
            val totalSamples = notes.sumOf { (_, ms) -> (sampleRate * ms) / 1000 }
            val pcm = ByteArray(totalSamples * 2)
            var sampleOffset = 0
            val fadeSamples = (sampleRate * 14) / 1000
            notes.forEach { (freq, ms) ->
                val count = (sampleRate * ms) / 1000
                for (i in 0 until count) {
                    val env = when {
                        i < fadeSamples -> i.toFloat() / fadeSamples
                        i > count - fadeSamples -> (count - i).toFloat() / fadeSamples
                        else -> 1f
                    }
                    val t = i.toDouble() / sampleRate
                    val v = (sin(2.0 * PI * freq * t) * env * 0.55 * 32767.0).roundToInt().coerceIn(-32767, 32767)
                    val idx = (sampleOffset + i) * 2
                    pcm[idx] = (v and 0xFF).toByte()
                    pcm[idx + 1] = ((v shr 8) and 0xFF).toByte()
                }
                sampleOffset += count
            }
            return pcm
        }

        internal fun compressGzipBytes(pcm: ByteArray, length: Int = pcm.size): ByteArray {
            val bos = ByteArrayOutputStream()
            GZIPOutputStream(bos).use { gzip ->
                gzip.write(pcm, 0, length.coerceIn(0, pcm.size))
            }
            return bos.toByteArray()
        }

        internal fun decompressGzipBytes(compressed: ByteArray): ByteArray? =
            runCatching {
                GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
                    gzip.readBytes()
                }
            }.getOrNull()

        fun compressPcmToBase64(pcm: ByteArray, length: Int = pcm.size): String =
            Base64.encodeToString(compressGzipBytes(pcm, length), Base64.NO_WRAP)

        fun decompressBase64ToPcm(base64: String): ByteArray? =
            runCatching {
                val compressed = Base64.decode(base64, Base64.DEFAULT)
                decompressGzipBytes(compressed)
            }.getOrNull()

        fun computeRmsLevel(pcm: ByteArray, length: Int = pcm.size): Float {
            val usableBytes = (length.coerceIn(0, pcm.size) / 2) * 2
            if (usableBytes <= 0) return 0f
            var sumSq = 0.0
            var sampleCount = 0
            var i = 0
            while (i < usableBytes) {
                val lo = pcm[i].toInt() and 0xFF
                val hi = pcm[i + 1].toInt()
                val sample = (hi shl 8) or lo
                sumSq += sample.toDouble() * sample.toDouble()
                sampleCount++
                i += 2
            }
            if (sampleCount == 0) return 0f
            val rms = sqrt(sumSq / sampleCount) / 32767.0
            return (rms * 4.5).toFloat().coerceIn(0f, 1f)
        }
    }
}
