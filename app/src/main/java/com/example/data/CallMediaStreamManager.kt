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
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.camera.core.ImageProxy
import androidx.core.content.ContextCompat
import com.example.model.CallSession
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.sqrt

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

    private val _useFrontCamera = MutableStateFlow(true)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private val _localAudioLevel = MutableStateFlow(0f)
    val localAudioLevel: StateFlow<Float> = _localAudioLevel.asStateFlow()

    private val _remoteAudioLevel = MutableStateFlow(0f)
    val remoteAudioLevel: StateFlow<Float> = _remoteAudioLevel.asStateFlow()

    private val _remoteVideoBitmap = MutableStateFlow<Bitmap?>(null)
    val remoteVideoBitmap: StateFlow<Bitmap?> = _remoteVideoBitmap.asStateFlow()

    private var activeCallId: String? = null
    private var participantUids: List<String> = emptyList()
    private var isLocalMuted: Boolean = false
    private var isLocalVideoEnabled: Boolean = false
    private var isCallVideoMode: Boolean = false

    private var micJob: Job? = null
    private var receiveAudioJob: Job? = null
    private var receiveVideoJob: Job? = null

    private var savedAudioMode: Int? = null
    private var savedSpeakerState: Boolean? = null
    private var focusRequest: AudioFocusRequest? = null

    private val packetSeq = AtomicLong(1L)
    private val lastFrameSentAtMs = AtomicLong(0L)
    private val isUploadingFrame = AtomicBoolean(false)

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
        if (activeCallId == call.id && micJob?.isActive != true) {
            startMicCaptureLoop(call.id, call.participantUids)
        }
    }

    fun toggleSpeakerphone() {
        setSpeakerphone(!_isSpeakerOn.value)
    }

    fun setSpeakerphone(enabled: Boolean) {
        _isSpeakerOn.value = enabled
        applySpeakerRouting(enabled)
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
        val dataSaver = simNetworkManager?.state?.value?.simDataSaverEnabled == true
        val minIntervalMs = if (dataSaver) 650L else 380L
        val now = System.currentTimeMillis()
        if (now - lastFrameSentAtMs.get() < minIntervalMs || !isUploadingFrame.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val front = _useFrontCamera.value
        val jpegBase64 = runCatching {
            encodeImageProxyToBase64(imageProxy, quality = if (dataSaver) 35 else 48, mirror = front)
        }.getOrNull()
        imageProxy.close()

        if (jpegBase64.isNullOrBlank() || jpegBase64.length > 88_000) {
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
        receiveAudioJob?.cancel()
        receiveAudioJob = null
        receiveVideoJob?.cancel()
        receiveVideoJob = null
        _localAudioLevel.value = 0f
        _remoteAudioLevel.value = 0f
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

    private fun applySpeakerRouting(enabled: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (enabled) {
                    val speakerDevice = audioManager.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    if (speakerDevice != null) {
                        audioManager.setCommunicationDevice(speakerDevice)
                    }
                } else {
                    val earpiece = audioManager.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                    if (earpiece != null) {
                        audioManager.setCommunicationDevice(earpiece)
                    } else {
                        audioManager.clearCommunicationDevice()
                    }
                }
            }
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = enabled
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
    }

    private fun startMicCaptureLoop(callId: String, participants: List<String>) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        micJob?.cancel()
        micJob = scope.launch {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(CHUNK_BYTES * 2)

            val recorder = createAudioRecord(minBuf) ?: return@launch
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

            val buffer = ByteArray(CHUNK_BYTES)
            val sentPacketIds = ArrayDeque<String>()

            try {
                recorder.startRecording()
                while (isActive && activeCallId == callId) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read <= 0) {
                        delay(20L)
                        continue
                    }
                    if (isLocalMuted) {
                        _localAudioLevel.value = 0f
                        continue
                    }
                    val rms = computeRmsLevel(buffer, read)
                    _localAudioLevel.value = rms
                    // Transmit real voice packets cleanly while avoiding sending pure dead-air packets
                    if (rms > 0.002f || packetSeq.get() <= 2L) {
                        val compressedBase64 = compressPcmToBase64(buffer, read)
                        if (compressedBase64.length <= 30_000) {
                            val seq = packetSeq.getAndIncrement()
                            val packetId = repository.sendCallAudioPacket(
                                callId = callId,
                                participantUids = participants,
                                seq = seq,
                                audioBase64 = compressedBase64,
                                sampleRate = SAMPLE_RATE,
                            ).getOrNull()
                            if (packetId != null) {
                                sentPacketIds.addLast(packetId)
                                while (sentPacketIds.size > MAX_RETAINED_SENT_PACKETS) {
                                    val oldId = sentPacketIds.removeFirst()
                                    launch { repository.deleteCallAudioPacket(callId, oldId) }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Mic capture loop stopped", e)
            } finally {
                _localAudioLevel.value = 0f
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                runCatching { aec?.release() }
                runCatching { ns?.release() }
                while (sentPacketIds.isNotEmpty()) {
                    val oldId = sentPacketIds.removeFirst()
                    runCatching { repository.deleteCallAudioPacket(callId, oldId) }
                }
            }
        }
    }

    private fun createAudioRecord(bufferSize: Int): AudioRecord? {
        val sources = listOf(MediaRecorder.AudioSource.VOICE_COMMUNICATION, MediaRecorder.AudioSource.MIC)
        for (source in sources) {
            val candidate = runCatching {
                AudioRecord(
                    source,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                )
            }.getOrNull()
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                return candidate
            }
            runCatching { candidate?.release() }
        }
        return null
    }

    private fun startRemoteAudioPlaybackLoop(callId: String) {
        receiveAudioJob?.cancel()
        receiveAudioJob = scope.launch {
            val minPlayBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(CHUNK_BYTES * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minPlayBuf)
                    .build()
            }.getOrNull() ?: return@launch

            var lastPlayedSeq = 0L
            try {
                track.play()
                repository.observeCallAudioPackets(callId, currentUserId).collect { packets ->
                    val fresh = packets
                        .filter { it.senderId != currentUserId && it.seq > lastPlayedSeq }
                        .sortedBy { it.seq }
                    if (fresh.isEmpty()) {
                        _remoteAudioLevel.value = 0f
                        return@collect
                    }
                    for (packet in fresh) {
                        lastPlayedSeq = packet.seq
                        val pcm = decompressBase64ToPcm(packet.audioBase64) ?: continue
                        _remoteAudioLevel.value = computeRmsLevel(pcm, pcm.size)
                        track.write(pcm, 0, pcm.size)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Remote audio playback stopped", e)
            } finally {
                _remoteAudioLevel.value = 0f
                runCatching { track.stop() }
                runCatching { track.release() }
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
        quality: Int,
        mirror: Boolean,
    ): String? {
        val nv21 = yuv420888ToNv21(imageProxy) ?: return null
        val yuvImage = YuvImage(nv21, ImageFormat.NV21, imageProxy.width, imageProxy.height, null)
        val rawOut = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, imageProxy.width, imageProxy.height), 72, rawOut)
        val rawBytes = rawOut.toByteArray()
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null

        val rotation = imageProxy.imageInfo.rotationDegrees.toFloat()
        val maxSide = 280f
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
        val jpegOut = ByteArrayOutputStream()
        transformed.compress(Bitmap.CompressFormat.JPEG, quality, jpegOut)
        transformed.recycle()
        return Base64.encodeToString(jpegOut.toByteArray(), Base64.NO_WRAP)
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

    companion object {
        private const val TAG = "CallMediaStreamMgr"
        const val SAMPLE_RATE = 8000
        private const val CHUNK_MS = 220
        const val CHUNK_BYTES = (SAMPLE_RATE * 2 * CHUNK_MS) / 1000 // 3520 bytes (~220ms mono PCM16)
        private const val MAX_RETAINED_SENT_PACKETS = 12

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
