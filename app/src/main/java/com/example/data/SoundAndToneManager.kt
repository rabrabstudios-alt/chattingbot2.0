package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import kotlin.math.PI
import kotlin.math.sin

enum class TonePreset(val id: String, val label: String) {
    SYSTEM("system", "Device Default"),
    CHIME("chime", "Mint Chime"),
    PULSE("pulse", "Sky Pulse"),
    BELL("bell", "Soft Bell"),
    SILENT("silent", "Silent");

    companion object {
        fun fromId(raw: String?): TonePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

data class TonePreferences(
    val callRingtonePreset: TonePreset = TonePreset.SYSTEM,
    val callRingtoneUri: String? = null,
    val callRingtoneTitle: String = "Device Default",
    val messageTonePreset: TonePreset = TonePreset.SYSTEM,
    val messageToneUri: String? = null,
    val messageToneTitle: String = "Device Default",
    val vibrateOnCall: Boolean = true,
    val vibrateOnMessage: Boolean = false,
    val notifyMessages: Boolean = true,
    val notifyGroups: Boolean = true,
    val showNotificationPreview: Boolean = true,
    val defaultWallpaperId: String = ChatWallpaperStyle.WHATSAPP_DOODLE.id,
)

class SoundAndToneManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<TonePreferences> = _preferences.asStateFlow()

    private var ringtoneJob: Job? = null
    private var ringbackJob: Job? = null
    private var previewJob: Job? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null
    @Volatile
    private var activeSynthTrack: AudioTrack? = null
    private var lastMessageToneAtMs: Long = 0L

    private fun loadPreferences(): TonePreferences {
        val callPreset = TonePreset.fromId(prefs.getString(KEY_CALL_PRESET, TonePreset.SYSTEM.id))
        val callUri = prefs.getString(KEY_CALL_URI, null)
        val callTitle = prefs.getString(KEY_CALL_TITLE, null)
            ?.takeIf { it.isNotBlank() }
            ?: callPreset.label

        val msgPreset = TonePreset.fromId(prefs.getString(KEY_MSG_PRESET, TonePreset.SYSTEM.id))
        val msgUri = prefs.getString(KEY_MSG_URI, null)
        val msgTitle = prefs.getString(KEY_MSG_TITLE, null)
            ?.takeIf { it.isNotBlank() }
            ?: msgPreset.label

        return TonePreferences(
            callRingtonePreset = callPreset,
            callRingtoneUri = callUri,
            callRingtoneTitle = callTitle,
            messageTonePreset = msgPreset,
            messageToneUri = msgUri,
            messageToneTitle = msgTitle,
            vibrateOnCall = prefs.getBoolean(KEY_VIBRATE_CALL, true),
            vibrateOnMessage = prefs.getBoolean(KEY_VIBRATE_MSG, false),
            notifyMessages = prefs.getBoolean(KEY_NOTIFY_MESSAGES, true),
            notifyGroups = prefs.getBoolean(KEY_NOTIFY_GROUPS, true),
            showNotificationPreview = prefs.getBoolean(KEY_SHOW_PREVIEW, true),
            defaultWallpaperId = ChatWallpaperStyle.fromId(
                prefs.getString(KEY_DEFAULT_WALLPAPER, ChatWallpaperStyle.WHATSAPP_DOODLE.id)
            ).id,
        )
    }

    fun setCallRingtonePreset(preset: TonePreset) {
        val nextTitle = if (preset == TonePreset.SYSTEM && !_preferences.value.callRingtoneUri.isNullOrBlank()) {
            resolveRingtoneTitle(Uri.parse(_preferences.value.callRingtoneUri), "Device Default")
        } else {
            preset.label
        }
        prefs.edit()
            .putString(KEY_CALL_PRESET, preset.id)
            .putString(KEY_CALL_TITLE, nextTitle)
            .apply()
        _preferences.value = _preferences.value.copy(
            callRingtonePreset = preset,
            callRingtoneTitle = nextTitle,
        )
    }

    fun setCustomCallRingtoneUri(uri: Uri?) {
        if (uri == null) {
            prefs.edit()
                .remove(KEY_CALL_URI)
                .putString(KEY_CALL_PRESET, TonePreset.SILENT.id)
                .putString(KEY_CALL_TITLE, TonePreset.SILENT.label)
                .apply()
            _preferences.value = _preferences.value.copy(
                callRingtonePreset = TonePreset.SILENT,
                callRingtoneUri = null,
                callRingtoneTitle = TonePreset.SILENT.label,
            )
            return
        }
        val title = resolveRingtoneTitle(uri, "Custom Ringtone")
        prefs.edit()
            .putString(KEY_CALL_PRESET, TonePreset.SYSTEM.id)
            .putString(KEY_CALL_URI, uri.toString())
            .putString(KEY_CALL_TITLE, title)
            .apply()
        _preferences.value = _preferences.value.copy(
            callRingtonePreset = TonePreset.SYSTEM,
            callRingtoneUri = uri.toString(),
            callRingtoneTitle = title,
        )
    }

    fun setMessageTonePreset(preset: TonePreset) {
        val nextTitle = if (preset == TonePreset.SYSTEM && !_preferences.value.messageToneUri.isNullOrBlank()) {
            resolveRingtoneTitle(Uri.parse(_preferences.value.messageToneUri), "Device Default")
        } else {
            preset.label
        }
        prefs.edit()
            .putString(KEY_MSG_PRESET, preset.id)
            .putString(KEY_MSG_TITLE, nextTitle)
            .apply()
        _preferences.value = _preferences.value.copy(
            messageTonePreset = preset,
            messageToneTitle = nextTitle,
        )
    }

    fun setCustomMessageToneUri(uri: Uri?) {
        if (uri == null) {
            prefs.edit()
                .remove(KEY_MSG_URI)
                .putString(KEY_MSG_PRESET, TonePreset.SILENT.id)
                .putString(KEY_MSG_TITLE, TonePreset.SILENT.label)
                .apply()
            _preferences.value = _preferences.value.copy(
                messageTonePreset = TonePreset.SILENT,
                messageToneUri = null,
                messageToneTitle = TonePreset.SILENT.label,
            )
            return
        }
        val title = resolveRingtoneTitle(uri, "Custom Message Tone")
        prefs.edit()
            .putString(KEY_MSG_PRESET, TonePreset.SYSTEM.id)
            .putString(KEY_MSG_URI, uri.toString())
            .putString(KEY_MSG_TITLE, title)
            .apply()
        _preferences.value = _preferences.value.copy(
            messageTonePreset = TonePreset.SYSTEM,
            messageToneUri = uri.toString(),
            messageToneTitle = title,
        )
    }

    fun setVibrateOnCall(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATE_CALL, enabled).apply()
        _preferences.value = _preferences.value.copy(vibrateOnCall = enabled)
    }

    fun setVibrateOnMessage(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATE_MSG, enabled).apply()
        _preferences.value = _preferences.value.copy(vibrateOnMessage = enabled)
    }

    fun setNotifyMessages(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_MESSAGES, enabled).apply()
        _preferences.value = _preferences.value.copy(notifyMessages = enabled)
    }

    fun setNotifyGroups(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_GROUPS, enabled).apply()
        _preferences.value = _preferences.value.copy(notifyGroups = enabled)
    }

    fun setShowNotificationPreview(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_PREVIEW, enabled).apply()
        _preferences.value = _preferences.value.copy(showNotificationPreview = enabled)
    }

    fun setDefaultWallpaperId(wallpaperId: String) {
        val cleanId = ChatWallpaperStyle.fromId(wallpaperId).id
        prefs.edit().putString(KEY_DEFAULT_WALLPAPER, cleanId).apply()
        _preferences.value = _preferences.value.copy(defaultWallpaperId = cleanId)
    }

    fun resolveRingtoneTitle(uri: Uri?, fallback: String): String {
        if (uri == null) return fallback
        return runCatching {
            RingtoneManager.getRingtone(appContext, uri)?.getTitle(appContext)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
    }

    fun startIncomingRingtone() {
        stopAllCallTones()
        val current = _preferences.value
        if (current.vibrateOnCall) {
            startRepeatingCallVibration()
        }
        if (current.callRingtonePreset == TonePreset.SILENT) return

        ringtoneJob = scope.launch {
            if (current.callRingtonePreset == TonePreset.SYSTEM) {
                val targetUri = current.callRingtoneUri?.let(Uri::parse)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                val startedNative = targetUri != null && startLoopingMediaOrRingtone(targetUri)
                if (startedNative) return@launch
            }

            // Synthesized fallback / preset ringtone loop (works on all devices including emulators)
            val pattern = ringtoneNotesForPreset(current.callRingtonePreset)
            while (isActive) {
                playSynthesizedSequence(
                    notes = pattern,
                    usage = AudioAttributes.USAGE_NOTIFICATION_RINGTONE,
                    volume = 0.72f,
                )
                delay(1200L)
            }
        }
    }

    fun startOutgoingRingback() {
        stopAllCallTones()
        ringbackJob = scope.launch {
            while (isActive) {
                playDualToneBurst(
                    freqA = 440.0,
                    freqB = 480.0,
                    durationMs = 950,
                    usage = AudioAttributes.USAGE_VOICE_COMMUNICATION,
                    volume = 0.28f,
                )
                delay(2100L)
            }
        }
    }

    fun stopAllCallTones() {
        ringtoneJob?.cancel()
        ringtoneJob = null
        ringbackJob?.cancel()
        ringbackJob = null
        previewJob?.cancel()
        previewJob = null
        stopNativePlayers()
        stopVibration()
    }

    fun previewCallRingtone() {
        previewJob?.cancel()
        stopNativePlayers()
        val current = _preferences.value
        if (current.callRingtonePreset == TonePreset.SILENT) return
        previewJob = scope.launch {
            if (current.callRingtonePreset == TonePreset.SYSTEM) {
                val uri = current.callRingtoneUri?.let(Uri::parse)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                if (uri != null && startLoopingMediaOrRingtone(uri)) {
                    delay(1800L)
                    stopNativePlayers()
                    return@launch
                }
            }
            playSynthesizedSequence(
                notes = ringtoneNotesForPreset(current.callRingtonePreset),
                usage = AudioAttributes.USAGE_NOTIFICATION_RINGTONE,
                volume = 0.7f,
            )
        }
    }

    fun playMessageTone(forcePreview: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!forcePreview && now - lastMessageToneAtMs < MESSAGE_TONE_DEBOUNCE_MS) return
        lastMessageToneAtMs = now

        val current = _preferences.value
        if (current.vibrateOnMessage && !forcePreview) {
            triggerShortVibration()
        }
        if (current.messageTonePreset == TonePreset.SILENT) return

        scope.launch {
            if (current.messageTonePreset == TonePreset.SYSTEM) {
                val uri = current.messageToneUri?.let(Uri::parse)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                if (uri != null && playOneShotNotificationUri(uri)) {
                    return@launch
                }
            }
            val notes = messageNotesForPreset(current.messageTonePreset)
            playSynthesizedSequence(
                notes = notes,
                usage = AudioAttributes.USAGE_NOTIFICATION,
                volume = 0.6f,
            )
        }
    }

    private fun startLoopingMediaOrRingtone(uri: Uri): Boolean {
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(appContext, uri)
                isLooping = true
                prepare()
                start()
            }
        }.getOrNull()

        if (player != null) {
            activeMediaPlayer = player
            return true
        }

        val ringtone = runCatching {
            RingtoneManager.getRingtone(appContext, uri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }
        }.getOrNull()

        if (ringtone != null) {
            activeRingtone = ringtone
            return true
        }
        return false
    }

    private fun playOneShotNotificationUri(uri: Uri): Boolean {
        val ringtone = runCatching {
            RingtoneManager.getRingtone(appContext, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        }.getOrNull()
        return ringtone != null
    }

    private fun stopNativePlayers() {
        runCatching {
            activeMediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        }
        activeMediaPlayer = null
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        runCatching {
            activeSynthTrack?.apply {
                pause()
                flush()
                stop()
                release()
            }
        }
        activeSynthTrack = null
    }

    private fun startRepeatingCallVibration() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val pattern = longArrayOf(0L, 450L, 650L)
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 450L, 650L), 0)
            }
        }
    }

    private fun triggerShortVibration() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(90L)
            }
        }
    }

    private fun stopVibration() {
        runCatching { getVibrator()?.cancel() }
    }

    private fun getVibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun ringtoneNotesForPreset(preset: TonePreset): List<Pair<Double, Int>> = when (preset) {
        TonePreset.PULSE -> listOf(587.33 to 150, 783.99 to 150, 987.77 to 260, 0.0 to 100, 783.99 to 180)
        TonePreset.BELL -> listOf(659.25 to 260, 880.0 to 360)
        TonePreset.CHIME, TonePreset.SYSTEM -> listOf(523.25 to 170, 659.25 to 170, 783.99 to 220, 1046.50 to 320)
        TonePreset.SILENT -> emptyList()
    }

    private fun messageNotesForPreset(preset: TonePreset): List<Pair<Double, Int>> = when (preset) {
        TonePreset.PULSE -> listOf(783.99 to 95, 1174.66 to 170)
        TonePreset.BELL -> listOf(880.0 to 210)
        TonePreset.CHIME, TonePreset.SYSTEM -> listOf(659.25 to 90, 987.77 to 180)
        TonePreset.SILENT -> emptyList()
    }

    private suspend fun playSynthesizedSequence(
        notes: List<Pair<Double, Int>>,
        usage: Int,
        volume: Float,
    ) {
        if (notes.isEmpty()) return
        val pcm = buildSequencePcm(notes, SYNTH_SAMPLE_RATE, volume)
        playPcmBuffer(pcm, SYNTH_SAMPLE_RATE, usage)
    }

    private suspend fun playDualToneBurst(
        freqA: Double,
        freqB: Double,
        durationMs: Int,
        usage: Int,
        volume: Float,
    ) {
        val sampleCount = (SYNTH_SAMPLE_RATE * durationMs) / 1000
        val pcm = ShortArray(sampleCount)
        val fadeSamples = (SYNTH_SAMPLE_RATE * 15) / 1000
        for (i in 0 until sampleCount) {
            val env = when {
                i < fadeSamples -> i.toFloat() / fadeSamples
                i > sampleCount - fadeSamples -> (sampleCount - i).toFloat() / fadeSamples
                else -> 1f
            }
            val t = i.toDouble() / SYNTH_SAMPLE_RATE
            val wave = 0.5 * sin(2.0 * PI * freqA * t) + 0.5 * sin(2.0 * PI * freqB * t)
            pcm[i] = (wave * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        playPcmBuffer(pcm, SYNTH_SAMPLE_RATE, usage)
    }

    private suspend fun playPcmBuffer(pcm: ShortArray, sampleRate: Int, usage: Int) {
        if (pcm.isEmpty()) return
        val byteCount = pcm.size * 2
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteCount)
                .build()
        }.getOrNull() ?: return

        activeSynthTrack = track
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (pcm.size * 1000L) / sampleRate
            delay(durationMs + 40L)
        } finally {
            if (activeSynthTrack === track) {
                activeSynthTrack = null
            }
            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        stopAllCallTones()
        scope.cancel()
    }

    companion object {
        private const val PREFS_NAME = "chatbot_tone_prefs"
        private const val KEY_CALL_PRESET = "call_ringtone_preset"
        private const val KEY_CALL_URI = "call_ringtone_uri"
        private const val KEY_CALL_TITLE = "call_ringtone_title"
        private const val KEY_MSG_PRESET = "message_tone_preset"
        private const val KEY_MSG_URI = "message_tone_uri"
        private const val KEY_MSG_TITLE = "message_tone_title"
        private const val KEY_VIBRATE_CALL = "vibrate_on_call"
        private const val KEY_VIBRATE_MSG = "vibrate_on_message"
        private const val KEY_NOTIFY_MESSAGES = "notify_messages"
        private const val KEY_NOTIFY_GROUPS = "notify_groups"
        private const val KEY_SHOW_PREVIEW = "show_notification_preview"
        private const val KEY_DEFAULT_WALLPAPER = "default_wallpaper_id"
        private const val SYNTH_SAMPLE_RATE = 22050
        private const val MESSAGE_TONE_DEBOUNCE_MS = 700L

        internal fun buildSequencePcm(
            notes: List<Pair<Double, Int>>,
            sampleRate: Int = SYNTH_SAMPLE_RATE,
            volume: Float = 0.65f,
        ): ShortArray {
            val totalSamples = notes.sumOf { (_, ms) -> (sampleRate * ms) / 1000 }
            val pcm = ShortArray(totalSamples)
            var offset = 0
            val fadeSamples = (sampleRate * 12) / 1000
            notes.forEach { (freq, ms) ->
                val count = (sampleRate * ms) / 1000
                if (freq > 0.0 && count > 0) {
                    for (i in 0 until count) {
                        val env = when {
                            i < fadeSamples -> i.toFloat() / fadeSamples
                            i > count - fadeSamples -> (count - i).toFloat() / fadeSamples
                            else -> 1f
                        }
                        val t = i.toDouble() / sampleRate
                        val sample = sin(2.0 * PI * freq * t) * env * volume * Short.MAX_VALUE
                        pcm[offset + i] = sample.toInt().coerceIn(-32767, 32767).toShort()
                    }
                }
                offset += count
            }
            return pcm
        }
    }
}
