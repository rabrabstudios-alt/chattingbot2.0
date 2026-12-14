package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatRepository
import com.example.data.DocumentExtractor
import com.example.data.EncodedDocumentAttachment
import com.example.data.EncodedVideo
import com.example.data.GeminiAiService
import com.example.data.ImageEncoder
import com.example.data.SimNetworkManager
import com.example.data.SocketConnectionState
import com.example.data.SoundAndToneManager
import com.example.data.TonePreferences
import com.example.data.VideoMediaHelper
import com.example.data.VoiceNoteAudioManager
import com.example.data.VoicePlaybackState
import com.example.data.WebSocketChatClient
import com.example.data.WebSocketIncomingEvent
import com.example.data.WebSocketStats
import com.example.data.ChatWallpaperStyle
import com.example.data.WhatsAppHelpers
import com.example.data.sql.ChatRoomPrefEntity
import com.example.data.sql.StudioSqlRepository
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.ContactPerson
import com.example.model.PublicUserProfile
import com.example.model.TypingStatus
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class ChatRoomViewModel(
    private val repository: ChatRepository,
    private val webSocketClient: WebSocketChatClient,
    val currentUserId: String,
    val roomId: String,
    private val simNetworkManager: SimNetworkManager? = null,
    private val soundAndToneManager: SoundAndToneManager? = null,
    private val geminiAiService: GeminiAiService? = null,
    private val sqlRepository: StudioSqlRepository? = null,
) : ViewModel() {

    val roomState: StateFlow<UiState<ChatRoom?>> =
        repository.observeRoom(roomId, currentUserId)
            .map<ChatRoom?, UiState<ChatRoom?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing room $roomId", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load chat room"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    private val myProfile: StateFlow<UserProfile?> =
        repository.observeMyProfile(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing profile in chat room", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null,
            )

    val currentUserProfile: StateFlow<UserProfile?> = myProfile

    val tonePreferences: StateFlow<TonePreferences> =
        soundAndToneManager?.preferences ?: MutableStateFlow(TonePreferences()).asStateFlow()

    private val socketEphemeralMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val socketRemoteTypers = MutableStateFlow<Map<String, Pair<String, Long>>>(emptyMap())

    val socketConnectionState: StateFlow<SocketConnectionState> = webSocketClient.connectionState
    val socketStats: StateFlow<WebSocketStats> = webSocketClient.stats

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val audioManager = VoiceNoteAudioManager(viewModelScope)

    private val _pendingPhotoBase64 = MutableStateFlow<String?>(null)
    val pendingPhotoBase64: StateFlow<String?> = _pendingPhotoBase64.asStateFlow()

    private val _isPreparingPhoto = MutableStateFlow(false)
    val isPreparingPhoto: StateFlow<Boolean> = _isPreparingPhoto.asStateFlow()

    private val _pendingVideo = MutableStateFlow<EncodedVideo?>(null)
    val pendingVideo: StateFlow<EncodedVideo?> = _pendingVideo.asStateFlow()

    private val _isPreparingVideo = MutableStateFlow(false)
    val isPreparingVideo: StateFlow<Boolean> = _isPreparingVideo.asStateFlow()

    private val _pendingDocument = MutableStateFlow<EncodedDocumentAttachment?>(null)
    val pendingDocument: StateFlow<EncodedDocumentAttachment?> = _pendingDocument.asStateFlow()

    private val _isPreparingDocument = MutableStateFlow(false)
    val isPreparingDocument: StateFlow<Boolean> = _isPreparingDocument.asStateFlow()

    val isRecordingAudio: StateFlow<Boolean> = audioManager.isRecording
    val recordingDurationMs: StateFlow<Long> = audioManager.recordingDurationMs
    val recordingLevel: StateFlow<Float> = audioManager.recordingLevel
    val playbackState: StateFlow<VoicePlaybackState> = audioManager.playbackState

    private val _pendingAudioBase64 = MutableStateFlow<String?>(null)
    val pendingAudioBase64: StateFlow<String?> = _pendingAudioBase64.asStateFlow()

    private val _pendingAudioDurationMs = MutableStateFlow<Long?>(null)
    val pendingAudioDurationMs: StateFlow<Long?> = _pendingAudioDurationMs.asStateFlow()

    private val _isPreparingAudio = MutableStateFlow(false)
    val isPreparingAudio: StateFlow<Boolean> = _isPreparingAudio.asStateFlow()

    private val _replyingTo = MutableStateFlow<ChatMessage?>(null)
    val replyingTo: StateFlow<ChatMessage?> = _replyingTo.asStateFlow()

    private val _smartReplies = MutableStateFlow<List<String>>(emptyList())
    val smartReplies: StateFlow<List<String>> = _smartReplies.asStateFlow()

    private val _isLoadingSmartReplies = MutableStateFlow(false)
    val isLoadingSmartReplies: StateFlow<Boolean> = _isLoadingSmartReplies.asStateFlow()

    val myRooms: StateFlow<List<ChatRoom>> =
        repository.observeMyRooms(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val discoverableUsers: StateFlow<List<PublicUserProfile>> =
        repository.observeDiscoverableUsers()
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedContacts: StateFlow<List<ContactPerson>> =
        repository.observeContacts(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomPref: StateFlow<ChatRoomPrefEntity> =
        (sqlRepository?.roomPrefs
            ?.map { list -> list.firstOrNull { it.roomId == roomId } ?: ChatRoomPrefEntity(roomId = roomId) }
            ?: flowOf(ChatRoomPrefEntity(roomId = roomId)))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ChatRoomPrefEntity(roomId = roomId))

    val starredMessageIds: StateFlow<Set<String>> =
        (sqlRepository?.starredMessages
            ?.map { list -> list.mapTo(HashSet()) { it.messageId } }
            ?: flowOf<Set<String>>(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        roomState
            .flatMapLatest { state ->
                when (state) {
                    is UiState.Loading -> flowOf<UiState<List<ChatMessage>>>(UiState.Loading)
                    is UiState.Error -> flowOf(UiState.Error(state.message))
                    is UiState.Success -> {
                        val room = state.data
                        if (room == null) {
                            flowOf(UiState.Success(emptyList()))
                        } else {
                            combine(
                                repository.observeMessages(room.id, room.visibility, currentUserId),
                                socketEphemeralMessages,
                            ) { cloudMessages, wsMessages ->
                                (cloudMessages + wsMessages)
                                    .sortedWith(
                                        compareBy<ChatMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                                            .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
                                    )
                            }.map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                                .catch { error ->
                                    val firestoreError = unwrapFirestoreError(error)
                                    if (firestoreError == null && error is CancellationException) throw error
                                    val rootError = firestoreError ?: error
                                    Log.w(TAG, "Error observing messages", rootError)
                                    emit(UiState.Error(rootError.message ?: "Failed to load messages"))
                                }
                        }
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val activeTypers: StateFlow<List<String>> =
        roomState
            .flatMapLatest { state ->
                val room = (state as? UiState.Success)?.data
                if (room == null) {
                    flowOf(emptyList())
                } else {
                    combine(
                        repository.observeTypingIndicators(room.id, room.visibility, currentUserId)
                            .catch { error ->
                                val firestoreError = unwrapFirestoreError(error)
                                if (firestoreError == null && error is CancellationException) throw error
                                emit(emptyList())
                            },
                        socketRemoteTypers,
                    ) { cloudTypers: List<TypingStatus>, wsTypers: Map<String, Pair<String, Long>> ->
                        val nowMillis = System.currentTimeMillis()
                        val fromCloud = cloudTypers
                            .filter { it.userId != currentUserId && it.typing }
                            .filter { status ->
                                val updatedMs = status.updatedAt?.toDate()?.time ?: nowMillis
                                (nowMillis - updatedMs) <= TYPING_TTL_MILLIS
                            }
                            .map { it.displayName }

                        val fromWs = wsTypers.values
                            .filter { (_, ts) -> (nowMillis - ts) <= TYPING_TTL_MILLIS }
                            .map { (name, _) -> name }

                        (fromCloud + fromWs).distinct()
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList(),
            )

    private var lastTypingSentMillis = 0L
    private var typingStopJob: Job? = null
    private var lastAutoConnectedUrl: String? = null

    init {
        // Automatically connect WebSocket if the room has a wsEndpoint configured
        viewModelScope.launch {
            combine(
                roomState.map { (it as? UiState.Success)?.data }.filterNotNull(),
                myProfile,
            ) { room, profile -> room to profile }
                .distinctUntilChanged { old, new ->
                    old.first.wsEndpoint == new.first.wsEndpoint &&
                        old.second?.displayName == new.second?.displayName
                }
                .collect { (room, profile) ->
                    val endpoint = room.wsEndpoint?.trim().orEmpty()
                    if (endpoint.isNotBlank() && endpoint != lastAutoConnectedUrl) {
                        lastAutoConnectedUrl = endpoint
                        webSocketClient.connect(
                            endpoint = endpoint,
                            roomId = room.id,
                            userId = currentUserId,
                            displayName = profile?.displayName ?: "Member",
                        )
                    } else if (endpoint.isBlank() && lastAutoConnectedUrl != null) {
                        lastAutoConnectedUrl = null
                        webSocketClient.disconnect()
                    }
                }
        }

        // Collect live WebSocket frames
        viewModelScope.launch {
            webSocketClient.incomingEvents.collect { event ->
                when (event) {
                    is WebSocketIncomingEvent.RemoteMessage -> {
                        if (event.roomId == roomId) {
                            val msg = ChatMessage(
                                id = event.id,
                                roomId = event.roomId,
                                senderId = event.senderId,
                                senderName = event.senderName,
                                senderHandle = "websocket",
                                senderAvatarColor = event.senderAvatarColor,
                                text = event.text,
                                messageType = event.messageType,
                                imageBase64 = event.imageBase64,
                                audioBase64 = event.audioBase64,
                                audioDurationMs = event.audioDurationMs,
                                replyToId = event.replyToId,
                                replyToSenderName = event.replyToSenderName,
                                replyToPreview = event.replyToPreview,
                                transport = "websocket",
                                edited = false,
                                roomVisibility = "public",
                                memberUids = emptyList(),
                                createdAt = Timestamp(Date(event.timestampMillis)),
                                updatedAt = Timestamp(Date(event.timestampMillis)),
                            )
                            socketEphemeralMessages.value = (socketEphemeralMessages.value + msg).takeLast(100)
                        }
                    }
                    is WebSocketIncomingEvent.RemoteTyping -> {
                        if (event.roomId == roomId) {
                            val updated = socketRemoteTypers.value.toMutableMap()
                            if (event.typing) {
                                updated[event.senderId] = event.senderName to event.timestampMillis
                            } else {
                                updated.remove(event.senderId)
                            }
                            socketRemoteTypers.value = updated
                        }
                    }
                }
            }
        }

        // Play notification tone when a new message arrives from someone else (after initial snapshot)
        viewModelScope.launch {
            var initialized = false
            val seenIds = mutableSetOf<String>()
            messagesState.collect { state ->
                val list = (state as? UiState.Success)?.data ?: return@collect
                val room = (roomState.value as? UiState.Success)?.data
                val profile = myProfile.value
                val readCount = maxOf(room?.messageCount ?: 0, list.size)
                sqlRepository?.markRoomRead(roomId, messageCount = readCount)

                if (profile?.readReceiptsEnabled != false) {
                    val unreadRemoteIds = list.filter { msg ->
                        msg.id.isNotBlank() &&
                            msg.senderId != currentUserId &&
                            !(msg.transport == "websocket" && msg.memberUids.isEmpty()) &&
                            currentUserId !in msg.readBy.keys &&
                            (currentUserId in msg.memberUids)
                    }.map { it.id }
                    if (unreadRemoteIds.isNotEmpty()) {
                        repository.markMessagesAsRead(roomId, unreadRemoteIds)
                    }
                }

                if (!initialized) {
                    initialized = true
                    list.forEach { seenIds.add(it.id) }
                    return@collect
                }
                val blocked = profile?.blockedUids.orEmpty()
                val hasNewRemoteMessage = list.any { msg ->
                    msg.id.isNotBlank() &&
                        msg.id !in seenIds &&
                        msg.senderId != currentUserId &&
                        msg.senderId !in blocked
                }
                list.forEach { if (it.id.isNotBlank()) seenIds.add(it.id) }
                val prefs = tonePreferences.value
                val isGroup = room?.roomType == "channel"
                val toneAllowed = prefs.notifyMessages && (!isGroup || prefs.notifyGroups)
                if (hasNewRemoteMessage && toneAllowed && !roomPref.value.muted) {
                    soundAndToneManager?.playMessageTone()
                }
            }
        }
    }

    fun clearError() {
        _actionError.value = null
    }

    fun onComposerChanged(text: String) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val profile = myProfile.value ?: return
        if (text.isBlank()) {
            stopTypingNow(room, profile)
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastTypingSentMillis >= TYPING_THROTTLE_MILLIS) {
            lastTypingSentMillis = now
            viewModelScope.launch {
                repository.setTypingStatus(room, profile, typingNow = true)
            }
            webSocketClient.sendTypingFrame(
                roomId = room.id,
                senderId = currentUserId,
                senderName = profile.displayName,
                typing = true,
            )
        }

        typingStopJob?.cancel()
        typingStopJob = viewModelScope.launch {
            delay(TYPING_IDLE_STOP_MILLIS)
            stopTypingNow(room, profile)
        }
    }

    private fun stopTypingNow(room: ChatRoom, profile: UserProfile) {
        typingStopJob?.cancel()
        lastTypingSentMillis = 0L
        viewModelScope.launch {
            repository.setTypingStatus(room, profile, typingNow = false)
        }
        webSocketClient.sendTypingFrame(
            roomId = room.id,
            senderId = currentUserId,
            senderName = profile.displayName,
            typing = false,
        )
    }

    fun onPhotoCaptured(context: Context, uri: Uri) {
        if (_isPreparingPhoto.value) return
        _isPreparingPhoto.value = true
        val dataSaver = simNetworkManager?.state?.value?.simDataSaverEnabled == true
        viewModelScope.launch {
            val encoded = ImageEncoder.compressAndEncodePhoto(
                context = context.applicationContext,
                uri = uri,
                dataSaver = dataSaver,
            )
            _isPreparingPhoto.value = false
            encoded.onSuccess { base64 ->
                clearPendingAudio()
                clearPendingVideo()
                clearPendingDocument()
                _pendingPhotoBase64.value = base64
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Failed to process captured photo"
            }
        }
    }

    fun clearPendingPhoto() {
        _pendingPhotoBase64.value = null
    }

    fun onVideoSelected(context: Context, uri: Uri) {
        if (_isPreparingVideo.value) return
        _isPreparingVideo.value = true
        viewModelScope.launch {
            val encoded = VideoMediaHelper.encodeVideoClip(context.applicationContext, uri)
            _isPreparingVideo.value = false
            encoded.onSuccess { video ->
                clearPendingAudio()
                clearPendingPhoto()
                clearPendingDocument()
                _pendingVideo.value = video
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Failed to prepare video clip"
            }
        }
    }

    fun clearPendingVideo() {
        _pendingVideo.value = null
    }

    fun onDocumentSelected(context: Context, uri: Uri) {
        if (_isPreparingDocument.value) return
        _isPreparingDocument.value = true
        viewModelScope.launch {
            val encoded = DocumentExtractor.encodeDocumentAttachment(context.applicationContext, uri)
            _isPreparingDocument.value = false
            encoded.onSuccess { doc ->
                clearPendingAudio()
                clearPendingPhoto()
                clearPendingVideo()
                _pendingDocument.value = doc
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Failed to prepare document attachment"
            }
        }
    }

    fun clearPendingDocument() {
        _pendingDocument.value = null
    }

    fun startAudioRecording(context: Context) {
        if (isRecordingAudio.value || _isPreparingAudio.value) return
        clearPendingAudio()
        _pendingPhotoBase64.value = null
        _pendingVideo.value = null
        _pendingDocument.value = null
        audioManager.startRecording(context.applicationContext) {
            stopAudioRecording(cancel = false)
        }.onFailure { error ->
            _actionError.value = error.localizedMessage ?: "Could not start microphone recording"
        }
    }

    fun stopAudioRecording(cancel: Boolean = false) {
        if (!isRecordingAudio.value) return
        if (cancel) {
            audioManager.cancelRecording()
            return
        }
        if (_isPreparingAudio.value) return
        _isPreparingAudio.value = true
        viewModelScope.launch {
            val result = audioManager.stopAndEncodeRecording()
            _isPreparingAudio.value = false
            result.onSuccess { recorded ->
                _pendingAudioBase64.value = recorded.base64
                _pendingAudioDurationMs.value = recorded.durationMs
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not save voice note"
            }
        }
    }

    fun clearPendingAudio() {
        if (playbackState.value.activeKey == PENDING_AUDIO_PLAYBACK_KEY) {
            audioManager.stopPlayback()
        }
        _pendingAudioBase64.value = null
        _pendingAudioDurationMs.value = null
    }

    fun togglePlayVoiceNote(
        context: Context,
        key: String,
        audioBase64: String,
        durationMs: Long,
    ) {
        audioManager.togglePlayback(
            context = context.applicationContext,
            key = key,
            audioBase64 = audioBase64,
            fallbackDurationMs = durationMs,
        ).onFailure { error ->
            _actionError.value = error.localizedMessage ?: "Unable to play voice note"
        }
    }

    fun startReply(message: ChatMessage) {
        _replyingTo.value = message
    }

    fun clearReply() {
        _replyingTo.value = null
    }

    fun messagePreviewSummary(message: ChatMessage): String =
        WhatsAppHelpers.buildForwardPreview(message)

    fun sendMessage(text: String, onSent: () -> Unit = {}) {
        val clean = text.trim()
        val photoBase64 = _pendingPhotoBase64.value
        val audioBase64 = _pendingAudioBase64.value
        val audioDurationMs = _pendingAudioDurationMs.value
        val videoAttachment = _pendingVideo.value
        val docAttachment = _pendingDocument.value
        val replyTarget = _replyingTo.value
        val replyId = replyTarget?.id?.takeIf { it.isNotBlank() }
        val replySender = replyTarget?.senderName?.take(50)
        val replyPreview = replyTarget?.let(::messagePreviewSummary)

        if ((clean.isEmpty() && photoBase64.isNullOrBlank() && audioBase64.isNullOrBlank() && videoAttachment == null && docAttachment == null) || _isSending.value) return
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val profile = myProfile.value
        if (profile == null) {
            _actionError.value = "Finish loading your profile before sending."
            return
        }
        val isRoomAdmin = room.ownerId == currentUserId || currentUserId in room.adminUids
        if (room.adminsOnly && !isRoomAdmin) {
            _actionError.value = "Only group admins can send messages right now."
            return
        }

        if (playbackState.value.activeKey == PENDING_AUDIO_PLAYBACK_KEY) {
            audioManager.stopPlayback()
        }
        _isSending.value = true
        _smartReplies.value = emptyList()
        stopTypingNow(room, profile)

        val wsSent = if (videoAttachment == null && docAttachment == null && socketConnectionState.value is SocketConnectionState.Connected) {
            webSocketClient.sendMessageFrame(
                roomId = room.id,
                senderId = currentUserId,
                senderName = profile.displayName,
                senderAvatarColor = profile.avatarColorHex,
                text = clean,
                imageBase64 = photoBase64,
                audioBase64 = audioBase64,
                audioDurationMs = audioDurationMs,
                replyToId = replyId,
                replyToSenderName = replySender,
                replyToPreview = replyPreview,
            )
        } else {
            false
        }

        viewModelScope.launch {
            val result = repository.sendMessage(
                room = room,
                sender = profile,
                text = clean,
                imageBase64 = photoBase64,
                audioBase64 = audioBase64,
                audioDurationMs = audioDurationMs,
                videoBase64 = videoAttachment?.videoBase64,
                videoThumbBase64 = videoAttachment?.thumbnailBase64,
                videoDurationMs = videoAttachment?.durationMs,
                documentBase64 = docAttachment?.base64,
                documentName = docAttachment?.fileName,
                documentMimeType = docAttachment?.mimeType,
                documentSizeBytes = docAttachment?.sizeBytes,
                replyToId = replyId,
                replyToSenderName = replySender,
                replyToPreview = replyPreview,
                transport = if (wsSent) "websocket" else "cloud",
            )
            _isSending.value = false
            result.onSuccess {
                _pendingPhotoBase64.value = null
                _pendingAudioBase64.value = null
                _pendingAudioDurationMs.value = null
                _pendingVideo.value = null
                _pendingDocument.value = null
                _replyingTo.value = null
                onSent()
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Failed to send message"
            }
        }
    }

    fun toggleReaction(message: ChatMessage, emoji: String) {
        if (message.id.isBlank() || message.transport == "websocket" && message.memberUids.isEmpty()) {
            _actionError.value = "Reactions are supported on cloud-synced messages."
            return
        }
        val current = message.reactions[currentUserId]
        viewModelScope.launch {
            repository.toggleReaction(
                roomId = roomId,
                messageId = message.id,
                currentReaction = current,
                emoji = emoji,
            ).onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not update reaction"
            }
        }
    }

    fun sendPoll(question: String, options: List<String>, onSent: () -> Unit = {}) {
        if (_isSending.value) return
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val profile = myProfile.value
        if (profile == null) {
            _actionError.value = "Finish loading your profile before creating a poll."
            return
        }
        _isSending.value = true
        viewModelScope.launch {
            val result = repository.sendPoll(
                room = room,
                sender = profile,
                question = question,
                options = options,
            )
            _isSending.value = false
            result.onSuccess { onSent() }
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Could not create poll"
                }
        }
    }

    fun votePoll(message: ChatMessage, optionIndex: Int) {
        if (message.id.isBlank() || message.pollOptions.isEmpty()) return
        viewModelScope.launch {
            repository.votePoll(
                roomId = roomId,
                messageId = message.id,
                optionIndex = optionIndex,
                optionCount = message.pollOptions.size,
            ).onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not record poll vote"
            }
        }
    }

    fun pinMessage(message: ChatMessage) {
        val profileName = myProfile.value?.displayName ?: "Member"
        val preview = "${message.senderName}: ${messagePreviewSummary(message)}"
        viewModelScope.launch {
            repository.pinMessage(
                roomId = roomId,
                messageId = message.id,
                preview = preview,
                pinnedByName = profileName,
            ).onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not pin message"
            }
        }
    }

    fun unpinMessage() {
        viewModelScope.launch {
            repository.pinMessage(
                roomId = roomId,
                messageId = null,
                preview = null,
                pinnedByName = null,
            ).onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not unpin message"
            }
        }
    }

    fun editMessage(messageId: String, newText: String) {
        viewModelScope.launch {
            repository.editMessage(roomId, messageId, newText).onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Failed to edit message"
            }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            val currentPinnedId = (roomState.value as? UiState.Success)?.data?.pinnedMessageId
            repository.deleteMessage(roomId, messageId)
                .onSuccess {
                    if (currentPinnedId == messageId) {
                        repository.pinMessage(roomId, null, null, null)
                    }
                }
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Failed to delete message"
                }
        }
    }

    fun saveAndConnectWebSocket(endpoint: String?) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val profile = myProfile.value
        val trimmed = endpoint?.trim()?.takeIf { it.isNotBlank() }

        viewModelScope.launch {
            if (room.ownerId == currentUserId) {
                repository.updateRoomWebSocketEndpoint(roomId, trimmed).onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Could not save WebSocket URL"
                }
            }
            if (trimmed != null) {
                lastAutoConnectedUrl = trimmed
                webSocketClient.connect(
                    endpoint = trimmed,
                    roomId = roomId,
                    userId = currentUserId,
                    displayName = profile?.displayName ?: "Member",
                )
            } else {
                lastAutoConnectedUrl = null
                webSocketClient.disconnect()
            }
        }
    }

    fun generateSmartReplies() {
        val aiService = geminiAiService ?: return
        if (_isLoadingSmartReplies.value) return
        val room = (roomState.value as? UiState.Success)?.data
        val messages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val roomTitle = room?.title ?: "Chat"
        val summaryLines = messages.takeLast(8).map { msg ->
            "${msg.senderName}: ${messagePreviewSummary(msg)}"
        }

        _isLoadingSmartReplies.value = true
        viewModelScope.launch {
            try {
                val suggestions = aiService.generateSmartReplies(roomTitle, summaryLines)
                _smartReplies.value = suggestions
                if (suggestions.isEmpty()) {
                    _actionError.value = "Gemini did not return suggestions. Try again."
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.e(TAG, "Smart reply generation timed out", e)
                _actionError.value = "Smart replies timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate Gemini smart replies", e)
                _actionError.value = e.localizedMessage ?: "Failed to generate smart replies."
            } finally {
                _isLoadingSmartReplies.value = false
            }
        }
    }

    fun dismissSmartReplies() {
        _smartReplies.value = emptyList()
    }

    fun leaveRoom(onLeft: () -> Unit) {
        viewModelScope.launch {
            repository.leaveRoom(roomId)
                .onSuccess { onLeft() }
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Could not leave channel"
                }
        }
    }

    fun sendLocationMessage(lat: Double, lng: Double, label: String, note: String = "") {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val profile = myProfile.value ?: return
        if (_isSending.value) return
        _isSending.value = true
        viewModelScope.launch {
            val result = repository.sendMessage(
                room = room,
                sender = profile,
                text = note,
                locationLat = lat,
                locationLng = lng,
                locationLabel = label,
            )
            _isSending.value = false
            result.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not send location"
            }
        }
    }

    fun sendContactCardMessage(name: String, phone: String) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val profile = myProfile.value ?: return
        if (_isSending.value) return
        _isSending.value = true
        viewModelScope.launch {
            val result = repository.sendMessage(
                room = room,
                sender = profile,
                text = "",
                contactName = name,
                contactPhone = phone,
            )
            _isSending.value = false
            result.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not share contact"
            }
        }
    }

    fun forwardMessage(source: ChatMessage, targetRoom: ChatRoom, onSuccess: () -> Unit = {}) {
        val profile = myProfile.value ?: return
        viewModelScope.launch {
            repository.forwardMessage(targetRoom, profile, source)
                .onSuccess { onSuccess() }
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Could not forward message"
                }
        }
    }

    fun toggleStarMessage(message: ChatMessage, onResult: (Boolean) -> Unit = {}) {
        val roomTitle = (roomState.value as? UiState.Success)?.data?.title ?: "Chat"
        viewModelScope.launch {
            val starred = sqlRepository?.toggleStarMessage(
                messageId = message.id,
                roomId = roomId,
                roomTitle = roomTitle,
                senderName = message.senderName,
                previewText = messagePreviewSummary(message),
                messageType = message.messageType,
                timestampMillis = message.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            ) ?: false
            onResult(starred)
        }
    }

    fun setWallpaper(style: ChatWallpaperStyle) {
        viewModelScope.launch {
            sqlRepository?.setRoomWallpaper(roomId, style.id)
        }
    }

    fun toggleRoomMuted() {
        viewModelScope.launch {
            sqlRepository?.toggleRoomMuted(roomId)
        }
    }

    fun toggleRoomPinned() {
        viewModelScope.launch {
            sqlRepository?.toggleRoomPinned(roomId)
        }
    }

    fun toggleRoomArchived() {
        viewModelScope.launch {
            sqlRepository?.toggleRoomArchived(roomId)
        }
    }

    fun addMembersToRoom(memberUids: List<String>, onSuccess: () -> Unit = {}) {
        if (memberUids.isEmpty()) return
        viewModelScope.launch {
            repository.addMembersToRoom(roomId, memberUids)
                .onSuccess { onSuccess() }
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Could not add members"
                }
        }
    }

    fun updateGroupInfo(
        title: String,
        description: String,
        adminsOnly: Boolean,
        avatarBase64: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateGroupInfo(
                roomId = roomId,
                title = title,
                description = description,
                adminsOnly = adminsOnly,
                avatarBase64 = avatarBase64,
            ).onSuccess {
                onSuccess()
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not update group settings"
            }
        }
    }

    fun encodeAndSetGroupIcon(context: Context, uri: Uri, currentRoom: ChatRoom) {
        viewModelScope.launch {
            ImageEncoder.compressAndEncodePhoto(
                context = context.applicationContext,
                uri = uri,
                dataSaver = true,
            ).onSuccess { encoded ->
                if (encoded.length <= 180_000) {
                    updateGroupInfo(
                        title = currentRoom.title,
                        description = currentRoom.description,
                        adminsOnly = currentRoom.adminsOnly,
                        avatarBase64 = encoded,
                    )
                } else {
                    _actionError.value = "Group photo is too large."
                }
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not process group photo"
            }
        }
    }

    fun removeMember(targetUid: String) {
        viewModelScope.launch {
            repository.removeMemberFromRoom(roomId, targetUid)
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Could not remove member"
                }
        }
    }

    fun toggleGroupAdmin(targetUid: String, makeAdmin: Boolean) {
        viewModelScope.launch {
            repository.toggleGroupAdmin(roomId, targetUid, makeAdmin)
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Could not update admin role"
                }
        }
    }

    fun toggleBlockUser(targetUid: String, block: Boolean) {
        viewModelScope.launch {
            repository.toggleBlockUser(targetUid, block)
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Could not update block status"
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        typingStopJob?.cancel()
        audioManager.release()
        webSocketClient.disconnect()
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        const val PENDING_AUDIO_PLAYBACK_KEY = "pending_audio_preview"
        private const val TAG = "ChatRoomVM"
        const val TYPING_THROTTLE_MILLIS = 2500L
        const val TYPING_IDLE_STOP_MILLIS = 3000L
        const val TYPING_TTL_MILLIS = 8500L
    }
}
