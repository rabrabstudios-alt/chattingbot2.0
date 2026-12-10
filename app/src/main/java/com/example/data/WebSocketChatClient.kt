package com.example.data

import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

sealed interface SocketConnectionState {
    data object Idle : SocketConnectionState
    data object Connecting : SocketConnectionState
    data class Connected(val endpoint: String) : SocketConnectionState
    data class Error(val endpoint: String, val message: String) : SocketConnectionState
}

data class WebSocketStats(
    val framesSent: Int = 0,
    val framesReceived: Int = 0,
    val lastAckMillis: Long? = null,
)

sealed interface WebSocketIncomingEvent {
    data class RemoteMessage(
        val id: String,
        val roomId: String,
        val senderId: String,
        val senderName: String,
        val senderAvatarColor: String,
        val text: String,
        val messageType: String = "text",
        val imageBase64: String? = null,
        val audioBase64: String? = null,
        val audioDurationMs: Long? = null,
        val replyToId: String? = null,
        val replyToSenderName: String? = null,
        val replyToPreview: String? = null,
        val timestampMillis: Long,
    ) : WebSocketIncomingEvent

    data class RemoteTyping(
        val roomId: String,
        val senderId: String,
        val senderName: String,
        val typing: Boolean,
        val timestampMillis: Long,
    ) : WebSocketIncomingEvent
}

class WebSocketChatClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build(),
    private val socketFactoryProvider: (() -> SocketFactory?)? = null,
) {
    private val _connectionState = MutableStateFlow<SocketConnectionState>(SocketConnectionState.Idle)
    val connectionState: StateFlow<SocketConnectionState> = _connectionState.asStateFlow()

    private val _stats = MutableStateFlow(WebSocketStats())
    val stats: StateFlow<WebSocketStats> = _stats.asStateFlow()

    private val _incomingEvents = MutableSharedFlow<WebSocketIncomingEvent>(extraBufferCapacity = 64)
    val incomingEvents: SharedFlow<WebSocketIncomingEvent> = _incomingEvents.asSharedFlow()

    private var activeSocket: WebSocket? = null
    private var activeEndpoint: String? = null
    private var currentRoomId: String = ""
    private var localUserId: String = ""

    @Synchronized
    fun connect(endpoint: String, roomId: String, userId: String, displayName: String) {
        val trimmed = endpoint.trim()
        if (trimmed.isBlank()) {
            disconnect()
            return
        }
        if (!trimmed.startsWith("ws://") && !trimmed.startsWith("wss://")) {
            _connectionState.value = SocketConnectionState.Error(trimmed, "URL must start with ws:// or wss://")
            return
        }
        if (activeSocket != null && activeEndpoint == trimmed && currentRoomId == roomId &&
            (_connectionState.value is SocketConnectionState.Connected || _connectionState.value is SocketConnectionState.Connecting)
        ) {
            return
        }

        disconnectInternal()
        activeEndpoint = trimmed
        currentRoomId = roomId
        localUserId = userId
        _connectionState.value = SocketConnectionState.Connecting

        val request = try {
            Request.Builder().url(trimmed).build()
        } catch (e: Exception) {
            _connectionState.value = SocketConnectionState.Error(trimmed, e.localizedMessage ?: "Invalid WebSocket URL")
            return
        }

        val effectiveClient = socketFactoryProvider?.invoke()?.let { factory ->
            client.newBuilder().socketFactory(factory).build()
        } ?: client

        activeSocket = effectiveClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (webSocket !== activeSocket) return
                    _connectionState.value = SocketConnectionState.Connected(trimmed)
                    val joinFrame = JSONObject().apply {
                        put("type", "presence")
                        put("roomId", roomId)
                        put("senderId", userId)
                        put("senderName", displayName)
                        put("timestamp", System.currentTimeMillis())
                    }
                    if (webSocket.send(joinFrame.toString())) {
                        _stats.value = _stats.value.copy(framesSent = _stats.value.framesSent + 1)
                    }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (webSocket !== activeSocket) return
                    _stats.value = _stats.value.copy(
                        framesReceived = _stats.value.framesReceived + 1,
                        lastAckMillis = System.currentTimeMillis(),
                    )
                    handleIncomingFrame(text, roomId)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    if (webSocket !== activeSocket) return
                    webSocket.close(1000, null)
                    _connectionState.value = SocketConnectionState.Idle
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (webSocket !== activeSocket) return
                    activeSocket = null
                    _connectionState.value = SocketConnectionState.Idle
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (webSocket !== activeSocket) return
                    Log.w(TAG, "WebSocket failure on $trimmed: ${t.message}")
                    activeSocket = null
                    _connectionState.value = SocketConnectionState.Error(
                        trimmed,
                        t.localizedMessage ?: "WebSocket connection failed",
                    )
                }
            },
        )
    }

    private fun handleIncomingFrame(raw: String, fallbackRoomId: String) {
        try {
            val json = JSONObject(raw)
            val type = json.optString("type", "")
            val senderId = json.optString("senderId", "")
            val senderName = json.optString("senderName", "Socket Peer")
            val frameRoomId = json.optString("roomId", fallbackRoomId)
            val timestamp = json.optLong("timestamp", System.currentTimeMillis())

            // Ignore self-echoed frames so we don't duplicate local messages or self-typing
            if (senderId == localUserId) return

            when (type) {
                "message" -> {
                    val body = json.optString("text", "")
                    val messageType = json.optString("messageType", "text")
                    val imageBase64 = json.optString("imageBase64", "").takeIf { it.isNotBlank() }
                    val audioBase64 = json.optString("audioBase64", "").takeIf { it.isNotBlank() }
                    val audioDurationMs = json.optLong("audioDurationMs", 0L).takeIf { it > 0L }
                    val replyToId = json.optString("replyToId", "").takeIf { it.isNotBlank() }
                    val replyToSenderName = json.optString("replyToSenderName", "").takeIf { it.isNotBlank() }
                    val replyToPreview = json.optString("replyToPreview", "").takeIf { it.isNotBlank() }
                    val resolvedType = when {
                        imageBase64 != null -> "image"
                        audioBase64 != null -> "audio"
                        else -> "text"
                    }
                    if (body.isNotBlank() ||
                        (messageType == "image" && imageBase64 != null) ||
                        (messageType == "audio" && audioBase64 != null)
                    ) {
                        _incomingEvents.tryEmit(
                            WebSocketIncomingEvent.RemoteMessage(
                                id = json.optString("id", UUID.randomUUID().toString()),
                                roomId = frameRoomId,
                                senderId = senderId.ifBlank { "ws_peer" },
                                senderName = senderName,
                                senderAvatarColor = json.optString("senderAvatarColor", "#06B6D4"),
                                text = body,
                                messageType = resolvedType,
                                imageBase64 = imageBase64,
                                audioBase64 = audioBase64,
                                audioDurationMs = audioDurationMs,
                                replyToId = replyToId,
                                replyToSenderName = replyToSenderName,
                                replyToPreview = replyToPreview,
                                timestampMillis = timestamp,
                            )
                        )
                    }
                }
                "typing" -> {
                    _incomingEvents.tryEmit(
                        WebSocketIncomingEvent.RemoteTyping(
                            roomId = frameRoomId,
                            senderId = senderId.ifBlank { "ws_peer" },
                            senderName = senderName,
                            typing = json.optBoolean("typing", false),
                            timestampMillis = timestamp,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Plain text message from a generic WebSocket server/broadcast
            if (raw.isNotBlank()) {
                _incomingEvents.tryEmit(
                    WebSocketIncomingEvent.RemoteMessage(
                        id = "ws_${UUID.randomUUID()}",
                        roomId = fallbackRoomId,
                        senderId = "ws_server",
                        senderName = "WebSocket Relay",
                        senderAvatarColor = "#06B6D4",
                        text = raw.take(2000),
                        timestampMillis = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    fun sendMessageFrame(
        roomId: String,
        senderId: String,
        senderName: String,
        senderAvatarColor: String,
        text: String,
        imageBase64: String? = null,
        audioBase64: String? = null,
        audioDurationMs: Long? = null,
        replyToId: String? = null,
        replyToSenderName: String? = null,
        replyToPreview: String? = null,
    ): Boolean {
        val socket = activeSocket ?: return false
        val msgType = when {
            imageBase64 != null -> "image"
            audioBase64 != null -> "audio"
            else -> "text"
        }
        val frame = JSONObject().apply {
            put("type", "message")
            put("id", UUID.randomUUID().toString())
            put("roomId", roomId)
            put("senderId", senderId)
            put("senderName", senderName)
            put("senderAvatarColor", senderAvatarColor)
            put("text", text)
            put("messageType", msgType)
            if (imageBase64 != null) {
                put("imageBase64", imageBase64)
            }
            if (audioBase64 != null) {
                put("audioBase64", audioBase64)
                if (audioDurationMs != null && audioDurationMs > 0L) {
                    put("audioDurationMs", audioDurationMs)
                }
            }
            if (!replyToId.isNullOrBlank()) {
                put("replyToId", replyToId)
                if (!replyToSenderName.isNullOrBlank()) put("replyToSenderName", replyToSenderName)
                if (!replyToPreview.isNullOrBlank()) put("replyToPreview", replyToPreview)
            }
            put("timestamp", System.currentTimeMillis())
        }
        val sent = socket.send(frame.toString())
        if (sent) {
            _stats.value = _stats.value.copy(framesSent = _stats.value.framesSent + 1)
        }
        return sent
    }

    fun sendTypingFrame(
        roomId: String,
        senderId: String,
        senderName: String,
        typing: Boolean,
    ): Boolean {
        val socket = activeSocket ?: return false
        val frame = JSONObject().apply {
            put("type", "typing")
            put("roomId", roomId)
            put("senderId", senderId)
            put("senderName", senderName)
            put("typing", typing)
            put("timestamp", System.currentTimeMillis())
        }
        val sent = socket.send(frame.toString())
        if (sent) {
            _stats.value = _stats.value.copy(framesSent = _stats.value.framesSent + 1)
        }
        return sent
    }

    @Synchronized
    fun disconnect() {
        disconnectInternal()
        _connectionState.value = SocketConnectionState.Idle
    }

    private fun disconnectInternal() {
        activeSocket?.close(1000, "Client closed")
        activeSocket = null
        activeEndpoint = null
        currentRoomId = ""
    }

    private companion object {
        const val TAG = "WebSocketChatClient"
    }
}
