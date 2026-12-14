package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LiveSessionMode {
    VOICE_CONVERSATION,
    LIVE_TRANSLATION,
}

data class LiveTranscriptLine(
    val id: String,
    val speaker: String,
    val text: String,
    val isUser: Boolean,
)

sealed interface LiveAudioState {
    data object Idle : LiveAudioState
    data object Connecting : LiveAudioState
    data class Active(val mode: LiveSessionMode, val voiceName: String) : LiveAudioState
    data class Error(val message: String) : LiveAudioState
}

@OptIn(PublicPreviewAPI::class)
class GeminiLiveAudioManager {
    private val _state = MutableStateFlow<LiveAudioState>(LiveAudioState.Idle)
    val state: StateFlow<LiveAudioState> = _state.asStateFlow()

    private val _transcripts = MutableStateFlow<List<LiveTranscriptLine>>(emptyList())
    val transcripts: StateFlow<List<LiveTranscriptLine>> = _transcripts.asStateFlow()

    private var activeSession: LiveSession? = null
    private var conversationJob: Job? = null

    fun clearTranscripts() {
        _transcripts.value = emptyList()
    }

    fun startSession(
        scope: CoroutineScope,
        mode: LiveSessionMode,
        voiceName: String,
        sourceLanguage: String,
        targetLanguage: String,
    ) {
        stopSession(scope)
        _state.value = LiveAudioState.Connecting

        val systemText = when (mode) {
            LiveSessionMode.VOICE_CONVERSATION ->
                "You are Chatting Bot Live Voice Assistant. Respond naturally, concisely, and warmly in real-time spoken conversation."
            LiveSessionMode.LIVE_TRANSLATION ->
                "You are a real-time spoken interpreter between $sourceLanguage and $targetLanguage. " +
                    "Listen carefully to whatever the speaker says: if they speak $sourceLanguage, translate it immediately and naturally into $targetLanguage; " +
                    "if they speak $targetLanguage, translate it into $sourceLanguage. Output ONLY the spoken translation without extra commentary."
        }

        conversationJob = scope.launch(Dispatchers.IO) {
            try {
                val liveModel = Firebase.ai.liveModel(
                    modelName = LIVE_MODEL_ID,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        speechConfig = SpeechConfig(voice = Voice(voiceName))
                        inputAudioTranscription = AudioTranscriptionConfig()
                        outputAudioTranscription = AudioTranscriptionConfig()
                    },
                    systemInstruction = content { text(systemText) },
                )

                val session = liveModel.connect()
                activeSession = session
                _state.value = LiveAudioState.Active(mode = mode, voiceName = voiceName)

                val config = liveAudioConversationConfig {
                    enableInterruptions = true
                    transcriptHandler = { inputTx, outputTx ->
                        val userText = inputTx?.text.orEmpty().trim()
                        val modelText = outputTx?.text.orEmpty().trim()
                        if (userText.isNotBlank()) {
                            appendTranscript(
                                speaker = "You",
                                text = userText,
                                isUser = true,
                            )
                        }
                        if (modelText.isNotBlank()) {
                            appendTranscript(
                                speaker = if (mode == LiveSessionMode.LIVE_TRANSLATION) "Interpreter" else "Gemini Live",
                                text = modelText,
                                isUser = false,
                            )
                        }
                    }
                    goAwayHandler = { _ ->
                        _state.value = LiveAudioState.Error("Live session reached server time limit. Tap Start to reconnect.")
                    }
                }
                session.startAudioConversation(config)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live session failed", e)
                _state.value = LiveAudioState.Error(
                    e.localizedMessage ?: "Unable to start Gemini Live audio session."
                )
            }
        }
    }

    fun sendTextNudge(scope: CoroutineScope, message: String) {
        val clean = message.trim()
        val session = activeSession ?: return
        if (clean.isBlank()) return
        appendTranscript(speaker = "You (text)", text = clean, isUser = true)
        scope.launch(Dispatchers.IO) {
            runCatching { session.sendTextRealtime(clean) }
                .onFailure { Log.w(TAG, "sendTextRealtime failed", it) }
        }
    }

    fun stopSession(scope: CoroutineScope) {
        val session = activeSession
        activeSession = null
        conversationJob?.cancel()
        conversationJob = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            scope.launch(Dispatchers.IO) {
                runCatching { session.close() }
            }
        }
        _state.value = LiveAudioState.Idle
    }

    private fun appendTranscript(speaker: String, text: String, isUser: Boolean) {
        val current = _transcripts.value
        val last = current.lastOrNull()
        if (last != null && last.isUser == isUser && last.speaker == speaker) {
            val merged = (last.text + " " + text).trim()
            _transcripts.value = current.dropLast(1) + last.copy(text = merged)
        } else {
            _transcripts.value = (current + LiveTranscriptLine(
                id = "${System.currentTimeMillis()}_${current.size}",
                speaker = speaker,
                text = text,
                isUser = isUser,
            )).takeLast(40)
        }
    }

    companion object {
        private const val TAG = "GeminiLiveAudioMgr"
        const val LIVE_MODEL_ID = "gemini-3.1-flash-live-preview"
        val AVAILABLE_VOICES = listOf("Puck", "Aoede", "Kore", "Charon", "Fenrir")
        val SUPPORTED_LANGUAGES = listOf(
            "English", "Spanish", "Hindi", "French", "German",
            "Japanese", "Korean", "Arabic", "Portuguese", "Mandarin",
        )
    }
}
