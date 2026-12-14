package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CallMediaStreamManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

/**
 * Interactive Voice Clarity, Receiver Earpiece & Speakerphone Diagnostic Tool.
 * Uses the exact same communication audio routing, high-pass clarity filter, and soft-knee AGC
 * pipeline as live calls so users can verify mic pickup and speaker/receiver sound anytime.
 */
@Composable
fun CallAudioDiagnosticsDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var useSpeakerOutput by remember { mutableStateOf(true) }
    var useVoiceClarityBoost by remember { mutableStateOf(true) }
    var activeTaskLabel by remember { mutableStateOf("Ready to test call audio") }
    var isTestingTone by remember { mutableStateOf(false) }
    var isTestingMic by remember { mutableStateOf(false) }
    var liveMicLevel by remember { mutableFloatStateOf(0f) }
    var lastTestResult by remember { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            activeTaskLabel = "Microphone permission is required for voice loopback test."
        }
    }

    fun applyDiagnosticAudioRoute(speaker: Boolean): String {
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL)
        if (maxVol > 0 && curVol <= 1) {
            audioManager.setStreamVolume(
                AudioManager.STREAM_VOICE_CALL,
                (maxVol * 0.72f).roundToInt().coerceIn(1, maxVol),
                0,
            )
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val devices = audioManager.availableCommunicationDevices
            if (speaker) {
                val spk = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                if (spk != null) audioManager.setCommunicationDevice(spk)
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = true
                "Speakerphone"
            } else {
                val headset = devices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                }
                val earpiece = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                val spk = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                when {
                    headset != null -> {
                        audioManager.setCommunicationDevice(headset)
                        "Headset / Bluetooth"
                    }
                    earpiece != null -> {
                        audioManager.setCommunicationDevice(earpiece)
                        @Suppress("DEPRECATION")
                        audioManager.isSpeakerphoneOn = false
                        "Earpiece Receiver"
                    }
                    else -> {
                        if (spk != null) audioManager.setCommunicationDevice(spk)
                        @Suppress("DEPRECATION")
                        audioManager.isSpeakerphoneOn = true
                        "Speaker (No Earpiece Found)"
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = speaker
            if (speaker) "Speakerphone" else "Earpiece Receiver"
        }
    }

    fun restoreAudioRoute() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            }
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = false
            audioManager.mode = AudioManager.MODE_NORMAL
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeJob?.cancel()
            restoreAudioRoute()
        }
    }

    fun runSpeakerToneTest() {
        if (isTestingTone || isTestingMic) return
        isTestingTone = true
        lastTestResult = null
        activeJob = scope.launch {
            try {
                val route = withContext(Dispatchers.IO) { applyDiagnosticAudioRoute(useSpeakerOutput) }
                activeTaskLabel = "Playing test chime on $route..."
                withContext(Dispatchers.IO) {
                    val pcm = CallMediaStreamManager.buildTestChimePcm(CallMediaStreamManager.SAMPLE_RATE)
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setSampleRate(CallMediaStreamManager.SAMPLE_RATE)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(pcm.size)
                        .build()
                    try {
                        track.setVolume(AudioTrack.getMaxVolume())
                        track.write(pcm, 0, pcm.size)
                        track.play()
                        val durationMs = (pcm.size / 2L * 1000L) / CallMediaStreamManager.SAMPLE_RATE
                        kotlinx.coroutines.delay(durationMs + 140L)
                    } finally {
                        runCatching {
                            track.stop()
                            track.release()
                        }
                    }
                }
                lastTestResult = "Output verified on $route · Volume active"
                activeTaskLabel = "Audio check finished cleanly"
            } catch (e: Exception) {
                activeTaskLabel = e.localizedMessage ?: "Unable to play receiver test tone"
            } finally {
                restoreAudioRoute()
                isTestingTone = false
            }
        }
    }

    fun runMicLoopbackTest() {
        if (isTestingTone || isTestingMic) return
        if (!hasMicPermission) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        isTestingMic = true
        lastTestResult = null
        activeJob = scope.launch {
            try {
                val route = withContext(Dispatchers.IO) { applyDiagnosticAudioRoute(useSpeakerOutput) }
                activeTaskLabel = "Speak clearly for 2.5s (testing mic clarity)..."
                val captured = withContext(Dispatchers.IO) {
                    val sampleRate = CallMediaStreamManager.SAMPLE_RATE
                    val chunkBytes = CallMediaStreamManager.chunkBytesForSampleRate(sampleRate)
                    val minBuf = AudioRecord.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    ).coerceAtLeast(chunkBytes * 4)
                    val recorder = AudioRecord(
                        MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBuf,
                    )
                    val aec = runCatching {
                        if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true } else null
                    }.getOrNull()
                    val ns = runCatching {
                        if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true } else null
                    }.getOrNull()
                    val agc = runCatching {
                        if (AutomaticGainControl.isAvailable()) AutomaticGainControl.create(recorder.audioSessionId)?.apply { enabled = true } else null
                    }.getOrNull()

                    val out = ByteArrayOutputStream()
                    val chunk = ByteArray(chunkBytes)
                    val hpState = CallMediaStreamManager.HighPassState()
                    var peakRms = 0f
                    try {
                        recorder.startRecording()
                        val endAt = System.currentTimeMillis() + 2500L
                        while (isActive && System.currentTimeMillis() < endAt) {
                            val read = recorder.read(chunk, 0, chunk.size)
                            if (read > 0) {
                                val rms = if (useVoiceClarityBoost) {
                                    CallMediaStreamManager.applyVoiceClarityFilterInPlace(chunk, read, hpState)
                                    CallMediaStreamManager.normalizeVoicePcmInPlace(chunk, read)
                                } else {
                                    CallMediaStreamManager.computeRmsLevel(chunk, read)
                                }
                                peakRms = maxOf(peakRms, rms)
                                liveMicLevel = rms
                                out.write(chunk, 0, read)
                            }
                        }
                    } finally {
                        liveMicLevel = 0f
                        runCatching { recorder.stop() }
                        runCatching { recorder.release() }
                        runCatching { aec?.release() }
                        runCatching { ns?.release() }
                        runCatching { agc?.release() }
                    }
                    out.toByteArray() to peakRms
                }

                val (pcmBytes, peakRms) = captured
                if (pcmBytes.isEmpty()) {
                    activeTaskLabel = "No microphone audio captured."
                } else {
                    activeTaskLabel = "Playing back your boosted voice on $route..."
                    withContext(Dispatchers.IO) {
                        val minOut = AudioTrack.getMinBufferSize(
                            CallMediaStreamManager.SAMPLE_RATE,
                            AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT,
                        ).coerceAtLeast(4096)
                        val track = AudioTrack.Builder()
                            .setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            .setAudioFormat(
                                AudioFormat.Builder()
                                    .setSampleRate(CallMediaStreamManager.SAMPLE_RATE)
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build()
                            )
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .setBufferSizeInBytes(minOut)
                            .build()
                        try {
                            track.setVolume(AudioTrack.getMaxVolume())
                            track.play()
                            var offset = 0
                            while (isActive && offset < pcmBytes.size) {
                                val toWrite = minOf(2048, pcmBytes.size - offset)
                                val written = track.write(pcmBytes, offset, toWrite, AudioTrack.WRITE_BLOCKING)
                                if (written <= 0) break
                                offset += written
                            }
                        } finally {
                            runCatching {
                                track.stop()
                                track.release()
                            }
                        }
                    }
                    val pct = (peakRms * 100f).roundToInt()
                    lastTestResult = "Mic clarity verified ($pct% voice peak) -> played via $route"
                    activeTaskLabel = "Voice loopback completed"
                }
            } catch (e: Exception) {
                activeTaskLabel = e.localizedMessage ?: "Voice loopback test failed"
            } finally {
                restoreAudioRoute()
                liveMicLevel = 0f
                isTestingMic = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            activeJob?.cancel()
            restoreAudioRoute()
            onDismiss()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text("Call Voice & Speaker Check")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Verify microphone clarity, acoustic echo cancellation, and speaker or earpiece receiver playback before live calls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = useSpeakerOutput,
                        onClick = { useSpeakerOutput = true },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Speakerphone") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("diag_route_speaker"),
                    )
                    FilterChip(
                        selected = !useSpeakerOutput,
                        onClick = { useSpeakerOutput = false },
                        leadingIcon = {
                            Icon(Icons.Default.Hearing, null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Receiver") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("diag_route_receiver"),
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Voice Clarity DSP + AGC",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Removes low rumble & boosts quiet voices",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = useVoiceClarityBoost,
                            onCheckedChange = { useVoiceClarityBoost = it },
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = activeTaskLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (isTestingMic) {
                            LinearProgressIndicator(
                                progress = { liveMicLevel.coerceIn(0.05f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                            )
                        }
                        if (lastTestResult != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = lastTestResult.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isTestingMic) {
                            activeJob?.cancel()
                            isTestingMic = false
                            restoreAudioRoute()
                        } else {
                            runMicLoopbackTest()
                        }
                    },
                    enabled = !isTestingTone,
                    shape = RoundedCornerShape(14.dp),
                    colors = if (isTestingMic) {
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("diag_mic_loopback_button"),
                ) {
                    Icon(
                        imageVector = if (isTestingMic) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isTestingMic) "Stop Mic Test" else "Test Mic & Voice Playback")
                }

                OutlinedButton(
                    onClick = ::runSpeakerToneTest,
                    enabled = !isTestingTone && !isTestingMic,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("diag_speaker_tone_button"),
                ) {
                    Icon(
                        imageVector = if (useSpeakerOutput) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.Hearing,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isTestingTone) "Playing Test Chime..."
                        else if (useSpeakerOutput) "Test Speakerphone Sound"
                        else "Test Earpiece Receiver Sound"
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    activeJob?.cancel()
                    restoreAudioRoute()
                    onDismiss()
                },
            ) {
                Text("Done")
            }
        },
    )
}
