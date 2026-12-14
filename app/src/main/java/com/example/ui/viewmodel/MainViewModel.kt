package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallMediaStreamManager
import com.example.data.ChatRepository
import com.example.data.GeminiAiService
import com.example.data.ImageEncoder
import com.example.data.InstagramApiClient
import com.example.data.SimNetworkManager
import com.example.data.SoundAndToneManager
import com.example.data.TonePreferences
import com.example.data.VideoMediaHelper
import com.example.data.sql.ChatRoomPrefEntity
import com.example.data.sql.StarredMessageEntity
import com.example.data.sql.StudioSqlRepository
import com.example.model.AvailabilityStatus
import com.example.model.CallSession
import com.example.model.ChatRoom
import com.example.model.ContactPerson
import com.example.model.InstagramAccountInfo
import com.example.model.InstagramMediaPost
import com.example.model.PublicUserProfile
import com.example.model.ReelItem
import com.example.model.StatusStory
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ResolvedPersonTarget(
    val displayName: String,
    val handle: String?,
    val phoneNumber: String?,
    val publicProfile: PublicUserProfile?,
    val savedContact: ContactPerson?,
    val isSelf: Boolean,
)

class MainViewModel(
    private val repository: ChatRepository,
    private val instagramClient: InstagramApiClient,
    val currentUserId: String,
    private val simNetworkManager: SimNetworkManager? = null,
    private val soundAndToneManager: SoundAndToneManager? = null,
    private val callMediaStreamManager: CallMediaStreamManager? = null,
    private val geminiAiService: GeminiAiService? = null,
    private val sqlRepository: StudioSqlRepository? = null,
) : ViewModel() {

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeMyProfile(currentUserId)
            .asUiState("Failed to load profile")

    val myRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observeMyRooms(currentUserId)
            .asUiState("Failed to load your chats")

    val publicRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observePublicRooms(currentUserId)
            .asUiState("Failed to load public channels")

    val discoverableUsersState: StateFlow<UiState<List<PublicUserProfile>>> =
        repository.observeDiscoverableUsers()
            .map { users -> users.filter { it.userId != currentUserId } }
            .asUiState("Failed to load people directory")

    val contactsState: StateFlow<UiState<List<ContactPerson>>> =
        repository.observeContacts(currentUserId)
            .asUiState("Failed to load contacts")

    val statusesState: StateFlow<UiState<List<StatusStory>>> =
        repository.observeStatuses(currentUserId)
            .asUiState("Failed to load statuses")

    val reelsState: StateFlow<UiState<List<ReelItem>>> =
        repository.observeReels(currentUserId)
            .asUiState("Failed to load reels")

    val callsHistoryState: StateFlow<UiState<List<CallSession>>> =
        repository.observeCalls(currentUserId)
            .asUiState("Failed to load calls")

    val activeCall: StateFlow<CallSession?> =
        combine(callsHistoryState, myProfileState) { state, profileState ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            val blocked = (profileState as? UiState.Success)?.data?.blockedUids.orEmpty()
            list.firstOrNull { call ->
                (call.status == "ringing" || call.status == "active") &&
                    !(call.status == "ringing" && call.callerId != currentUserId && call.callerId in blocked)
            }
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null,
            )

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _resolvedPersonTarget = MutableStateFlow<ResolvedPersonTarget?>(null)
    val resolvedPersonTarget: StateFlow<ResolvedPersonTarget?> = _resolvedPersonTarget.asStateFlow()

    private val _isUploadingMedia = MutableStateFlow(false)
    val isUploadingMedia: StateFlow<Boolean> = _isUploadingMedia.asStateFlow()

    // Instagram Integration State (real Graph API + 60s auto-update)
    private val _igAccount = MutableStateFlow<InstagramAccountInfo?>(null)
    val igAccount: StateFlow<InstagramAccountInfo?> = _igAccount.asStateFlow()

    private val _igPosts = MutableStateFlow<List<InstagramMediaPost>>(emptyList())
    val igPosts: StateFlow<List<InstagramMediaPost>> = _igPosts.asStateFlow()

    private val _igIsSyncing = MutableStateFlow(false)
    val igIsSyncing: StateFlow<Boolean> = _igIsSyncing.asStateFlow()

    private val _igError = MutableStateFlow<String?>(null)
    val igError: StateFlow<String?> = _igError.asStateFlow()

    private val _igHasToken = MutableStateFlow(instagramClient.getSavedAccessToken().isNotBlank())
    val igHasToken: StateFlow<Boolean> = _igHasToken.asStateFlow()

    private val _igSavedHandle = MutableStateFlow(instagramClient.getSavedHandle())
    val igSavedHandle: StateFlow<String> = _igSavedHandle.asStateFlow()

    private val _igAutoUpdate = MutableStateFlow(instagramClient.isAutoUpdateEnabled())
    val igAutoUpdate: StateFlow<Boolean> = _igAutoUpdate.asStateFlow()

    private val _igLastSyncedMillis = MutableStateFlow<Long?>(null)
    val igLastSyncedMillis: StateFlow<Long?> = _igLastSyncedMillis.asStateFlow()

    val isSpeakerOn: StateFlow<Boolean> =
        callMediaStreamManager?.isSpeakerOn ?: MutableStateFlow(false).asStateFlow()

    val voiceBoostEnabled: StateFlow<Boolean> =
        callMediaStreamManager?.voiceBoostEnabled ?: MutableStateFlow(true).asStateFlow()

    val activeAudioRouteLabel: StateFlow<String> =
        callMediaStreamManager?.activeAudioRouteLabel ?: MutableStateFlow("Auto Receiver").asStateFlow()

    val useFrontCamera: StateFlow<Boolean> =
        callMediaStreamManager?.useFrontCamera ?: MutableStateFlow(true).asStateFlow()

    val localAudioLevel: StateFlow<Float> =
        callMediaStreamManager?.localAudioLevel ?: MutableStateFlow(0f).asStateFlow()

    val remoteAudioLevel: StateFlow<Float> =
        callMediaStreamManager?.remoteAudioLevel ?: MutableStateFlow(0f).asStateFlow()

    val txPacketCount: StateFlow<Long> =
        callMediaStreamManager?.txPacketCount ?: MutableStateFlow(0L).asStateFlow()

    val rxPacketCount: StateFlow<Long> =
        callMediaStreamManager?.rxPacketCount ?: MutableStateFlow(0L).asStateFlow()

    val remoteVideoBitmap: StateFlow<Bitmap?> =
        callMediaStreamManager?.remoteVideoBitmap ?: MutableStateFlow<Bitmap?>(null).asStateFlow()

    val callQualitySummary: StateFlow<String> =
        callMediaStreamManager?.callQualitySummary ?: MutableStateFlow("HD 720p · 16kHz").asStateFlow()

    val tonePreferences: StateFlow<TonePreferences> =
        soundAndToneManager?.preferences ?: MutableStateFlow(TonePreferences()).asStateFlow()

    val roomPrefsMap: StateFlow<Map<String, ChatRoomPrefEntity>> =
        (sqlRepository?.roomPrefs
            ?.map { list -> list.associateBy { it.roomId } }
            ?: kotlinx.coroutines.flow.flowOf(emptyMap()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyMap(),
            )

    val starredMessages: StateFlow<List<StarredMessageEntity>> =
        (sqlRepository?.starredMessages
            ?: kotlinx.coroutines.flow.flowOf(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    private var igAutoSyncJob: Job? = null
    private var lastCallStateKey: String? = null
    private var activeCallStartedAtMillis: Long? = null
    private var activeCallTrackedId: String? = null
    private var roomsToneInitialized = false
    private val knownRoomTimestamps = mutableMapOf<String, Long>()

    init {
        if (_igHasToken.value) {
            syncInstagramNow(silent = true)
        }
        startInstagramAutoSyncLoop()
        observeCallAudioAndRingtoneLifecycle()
        observeIncomingRoomMessageTones()
    }

    private fun observeCallAudioAndRingtoneLifecycle() {
        viewModelScope.launch {
            activeCall.collect { call ->
                val stateKey = call?.let {
                    "${it.id}:${it.status}:${it.callerMuted}:${it.calleeMuted}:${it.callerVideoEnabled}:${it.calleeVideoEnabled}"
                }
                if (stateKey == lastCallStateKey) return@collect
                lastCallStateKey = stateKey

                when (call?.status) {
                    "ringing" -> {
                        callMediaStreamManager?.stopCallMedia()
                        if (call.callerId == currentUserId) {
                            soundAndToneManager?.startOutgoingRingback()
                        } else {
                            soundAndToneManager?.startIncomingRingtone()
                        }
                    }
                    "active" -> {
                        if (activeCallTrackedId != call.id) {
                            activeCallTrackedId = call.id
                            activeCallStartedAtMillis = System.currentTimeMillis()
                        }
                        soundAndToneManager?.stopAllCallTones()
                        callMediaStreamManager?.startOrUpdateActiveCall(call)
                    }
                    else -> {
                        activeCallTrackedId = null
                        activeCallStartedAtMillis = null
                        soundAndToneManager?.stopAllCallTones()
                        callMediaStreamManager?.stopCallMedia()
                    }
                }
            }
        }
    }

    private fun observeIncomingRoomMessageTones() {
        viewModelScope.launch {
            myRoomsState.collect { state ->
                val rooms = (state as? UiState.Success)?.data ?: return@collect
                val profile = (myProfileState.value as? UiState.Success)?.data
                val myName = profile?.displayName.orEmpty()
                val blocked = profile?.blockedUids.orEmpty()
                val tonePrefs = tonePreferences.value
                if (!roomsToneInitialized) {
                    roomsToneInitialized = true
                    rooms.forEach { room ->
                        val ts = (room.lastMessageAt ?: room.updatedAt)?.seconds ?: 0L
                        knownRoomTimestamps[room.id] = ts
                    }
                    return@collect
                }
                var shouldPlayTone = false
                val prefs = roomPrefsMap.value
                rooms.forEach { room ->
                    val ts = (room.lastMessageAt ?: room.updatedAt)?.seconds ?: 0L
                    val prevTs = knownRoomTimestamps[room.id] ?: 0L
                    val isMuted = prefs[room.id]?.muted == true
                    val isGroup = room.roomType == "channel"
                    val notifyAllowed = tonePrefs.notifyMessages && (!isGroup || tonePrefs.notifyGroups)
                    val senderBlocked = room.lastMessageSenderId.isNotBlank() && room.lastMessageSenderId in blocked
                    if (!isMuted &&
                        notifyAllowed &&
                        !senderBlocked &&
                        ts > prevTs &&
                        room.lastMessageText.isNotBlank() &&
                        room.lastMessageSenderName.isNotBlank() &&
                        !room.lastMessageSenderName.equals(myName, ignoreCase = true)
                    ) {
                        shouldPlayTone = true
                    }
                    knownRoomTimestamps[room.id] = ts
                }
                if (shouldPlayTone && activeCall.value == null) {
                    soundAndToneManager?.playMessageTone()
                }
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun showActionMessage(message: String) {
        _actionMessage.value = message
    }

    fun clearResolvedPersonTarget() {
        _resolvedPersonTarget.value = null
    }

    fun saveProfile(
        displayName: String,
        handle: String,
        bio: String,
        status: AvailabilityStatus,
        avatarColorHex: String,
        discoverable: Boolean,
        photoUrl: String? = null,
        avatarBase64: String? = null,
        phoneNumber: String? = null,
        phoneVerified: Boolean? = null,
        showOnlineStatus: Boolean? = null,
        readReceiptsEnabled: Boolean? = null,
        onSuccess: () -> Unit = {},
    ) {
        if (_isSavingProfile.value) return
        _isSavingProfile.value = true
        viewModelScope.launch {
            val result = repository.saveUserProfile(
                displayName = displayName,
                handle = handle,
                bio = bio,
                status = status,
                avatarColorHex = avatarColorHex,
                discoverable = discoverable,
                photoUrl = photoUrl,
                avatarBase64 = avatarBase64,
                phoneNumber = phoneNumber,
                phoneVerified = phoneVerified,
                showOnlineStatus = showOnlineStatus,
                readReceiptsEnabled = readReceiptsEnabled,
            )
            _isSavingProfile.value = false
            result.onSuccess {
                _actionMessage.value = "Profile saved"
                onSuccess()
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not save profile"
            }
        }
    }

    fun encodeProfileAvatar(context: Context, uri: Uri, onEncoded: (String) -> Unit) {
        viewModelScope.launch {
            ImageEncoder.compressAndEncodePhoto(
                context = context.applicationContext,
                uri = uri,
                dataSaver = true,
            ).onSuccess { encoded ->
                if (encoded.length <= 180_000) {
                    onEncoded(encoded)
                } else {
                    _actionMessage.value = "Selected image is too large for an avatar."
                }
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not process profile photo"
            }
        }
    }

    fun updatePrivacySettings(
        currentProfile: UserProfile,
        discoverable: Boolean,
        showOnlineStatus: Boolean,
        readReceiptsEnabled: Boolean,
    ) {
        viewModelScope.launch {
            repository.updatePrivacySettings(
                currentProfile = currentProfile,
                discoverable = discoverable,
                showOnlineStatus = showOnlineStatus,
                readReceiptsEnabled = readReceiptsEnabled,
            ).onSuccess {
                _actionMessage.value = "Privacy settings updated"
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not update privacy settings"
            }
        }
    }

    fun toggleBlockUser(targetUid: String, block: Boolean) {
        viewModelScope.launch {
            repository.toggleBlockUser(targetUid, block)
                .onSuccess {
                    _actionMessage.value = if (block) "User blocked" else "User unblocked"
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not update block list"
                }
        }
    }

    fun verifyPhoneNumber(phoneNumber: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updatePhoneVerification(phoneNumber, verified = true)
                .onSuccess {
                    _actionMessage.value = "Phone number verified"
                    onSuccess()
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not verify phone number"
                }
        }
    }

    fun setDefaultWallpaper(wallpaperId: String) {
        soundAndToneManager?.setDefaultWallpaperId(wallpaperId)
        _actionMessage.value = "Default chat wallpaper updated"
    }

    fun createChannel(
        title: String,
        description: String,
        visibility: String,
        wsEndpoint: String?,
        memberUids: List<String> = emptyList(),
        avatarBase64: String? = null,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.createChannel(
                title = title,
                description = description,
                visibility = visibility,
                wsEndpoint = wsEndpoint,
                initialMemberUids = memberUids,
                avatarBase64 = avatarBase64,
            )
            result.onSuccess { roomId ->
                sqlRepository?.markRoomRead(roomId, messageCount = 0)
                onCreated(roomId)
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Failed to create channel"
            }
        }
    }

    fun toggleRoomPinned(roomId: String) {
        viewModelScope.launch {
            val pinned = sqlRepository?.toggleRoomPinned(roomId) ?: return@launch
            _actionMessage.value = if (pinned) "Chat pinned to top" else "Chat unpinned"
        }
    }

    fun toggleRoomMuted(roomId: String) {
        viewModelScope.launch {
            val muted = sqlRepository?.toggleRoomMuted(roomId) ?: return@launch
            _actionMessage.value = if (muted) "Chat notifications muted" else "Chat notifications unmuted"
        }
    }

    fun toggleRoomArchived(roomId: String) {
        viewModelScope.launch {
            val archived = sqlRepository?.toggleRoomArchived(roomId) ?: return@launch
            _actionMessage.value = if (archived) "Chat archived" else "Chat restored from archive"
        }
    }

    fun markRoomRead(roomId: String, messageCount: Int = 0) {
        viewModelScope.launch {
            sqlRepository?.markRoomRead(roomId, messageCount = messageCount)
        }
    }

    fun removeStarredMessage(messageId: String) {
        viewModelScope.launch {
            sqlRepository?.removeStarredMessage(messageId)
        }
    }

    fun joinPublicRoom(roomId: String, onJoined: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.joinPublicRoom(roomId)
            result.onSuccess {
                onJoined()
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not join channel"
            }
        }
    }

    fun openDirectMessage(
        currentUser: UserProfile,
        peer: PublicUserProfile,
        onReady: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.openOrCreateDirectMessage(currentUser, peer)
            result.onSuccess { roomId ->
                onReady(roomId)
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not open direct message"
            }
        }
    }

    fun saveContact(
        contactId: String? = null,
        name: String,
        phoneNumber: String,
        note: String,
        avatarColorHex: String,
    ) {
        viewModelScope.launch {
            val result = repository.saveContact(
                contactId = contactId,
                name = name,
                phoneNumber = phoneNumber,
                note = note,
                avatarColorHex = avatarColorHex,
            )
            result.onSuccess {
                _actionMessage.value = if (contactId == null) "Contact saved" else "Contact updated"
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not save contact"
            }
        }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            val result = repository.deleteContact(contactId)
            result.onSuccess {
                _actionMessage.value = "Contact removed"
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not remove contact"
            }
        }
    }

    fun openCommunicateForContact(contact: ContactPerson) {
        val discoverableList = (discoverableUsersState.value as? UiState.Success)?.data.orEmpty()
        val matchedUser = discoverableList.firstOrNull { user ->
            user.displayName.equals(contact.name, ignoreCase = true)
        }
        _resolvedPersonTarget.value = ResolvedPersonTarget(
            displayName = contact.name,
            handle = matchedUser?.handle,
            phoneNumber = contact.phoneNumber,
            publicProfile = matchedUser,
            savedContact = contact,
            isSelf = false,
        )
    }

    fun openCommunicateForUser(peer: PublicUserProfile) {
        val contactsList = (contactsState.value as? UiState.Success)?.data.orEmpty()
        val matchedContact = contactsList.firstOrNull { c ->
            c.name.equals(peer.displayName, ignoreCase = true)
        }
        _resolvedPersonTarget.value = ResolvedPersonTarget(
            displayName = peer.displayName,
            handle = peer.handle,
            phoneNumber = matchedContact?.phoneNumber,
            publicProfile = peer,
            savedContact = matchedContact,
            isSelf = false,
        )
    }

    fun openSharedLink(
        rawInput: String,
        currentUser: UserProfile,
        onOpenRoom: (String) -> Unit,
    ) {
        val target = com.example.data.ShareLinkHelper.parseSharedLink(rawInput)
        if (target == null) {
            _actionMessage.value = "Enter a valid Chatting Bot link, phone number, or @handle."
            return
        }
        viewModelScope.launch {
            when (target) {
                is com.example.data.SharedLinkTarget.JoinRoom -> {
                    repository.openSharedRoom(target.roomId)
                        .onSuccess { roomId -> onOpenRoom(roomId) }
                        .onFailure { error ->
                            _actionMessage.value = error.localizedMessage ?: "Could not open chat room link."
                        }
                }
                is com.example.data.SharedLinkTarget.ConnectUser -> {
                    val isSelf = target.userId == currentUserId ||
                        (target.handle != null && target.handle.equals(currentUser.handle, ignoreCase = true))
                    val matchedProfile = if (isSelf) {
                        null
                    } else {
                        repository.findDiscoverableUser(target.userId, target.handle).getOrNull()
                    }
                    val contactsList = (contactsState.value as? UiState.Success)?.data.orEmpty()
                    val matchedContact = contactsList.firstOrNull { c ->
                        (!target.phoneNumber.isNullOrBlank() && c.phoneNumber == target.phoneNumber) ||
                            (!target.displayName.isNullOrBlank() && c.name.equals(target.displayName, ignoreCase = true)) ||
                            (matchedProfile != null && c.name.equals(matchedProfile.displayName, ignoreCase = true))
                    }
                    val bestName = matchedProfile?.displayName
                        ?: matchedContact?.name
                        ?: target.displayName
                        ?: target.handle?.let { "@$it" }
                        ?: target.phoneNumber
                        ?: "Chatting Bot Contact"
                    _resolvedPersonTarget.value = ResolvedPersonTarget(
                        displayName = bestName,
                        handle = matchedProfile?.handle ?: target.handle,
                        phoneNumber = target.phoneNumber ?: matchedContact?.phoneNumber,
                        publicProfile = matchedProfile,
                        savedContact = matchedContact,
                        isSelf = isSelf,
                    )
                }
            }
        }
    }

    // --- Status Stories ---

    fun postTextStatus(author: UserProfile, text: String, backgroundHex: String, onPosted: () -> Unit = {}) {
        if (_isUploadingMedia.value) return
        _isUploadingMedia.value = true
        viewModelScope.launch {
            val result = repository.postStatus(
                author = author,
                mediaType = "text",
                caption = text,
                backgroundHex = backgroundHex,
            )
            _isUploadingMedia.value = false
            result.onSuccess {
                _actionMessage.value = "Status shared with everyone"
                onPosted()
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Failed to share status"
            }
        }
    }

    fun postPhotoStatus(
        context: Context,
        author: UserProfile,
        photoUri: Uri,
        caption: String,
        onPosted: () -> Unit = {},
    ) {
        if (_isUploadingMedia.value) return
        _isUploadingMedia.value = true
        val dataSaver = simNetworkManager?.state?.value?.simDataSaverEnabled == true
        viewModelScope.launch {
            val encoded = ImageEncoder.compressAndEncodePhoto(
                context = context.applicationContext,
                uri = photoUri,
                dataSaver = dataSaver,
            )
            val result = encoded.fold(
                onSuccess = { base64 ->
                    repository.postStatus(
                        author = author,
                        mediaType = "image",
                        caption = caption,
                        backgroundHex = author.avatarColorHex,
                        imageBase64 = base64,
                    )
                },
                onFailure = { Result.failure(it) },
            )
            _isUploadingMedia.value = false
            result.onSuccess {
                _actionMessage.value = "Photo status shared"
                onPosted()
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Failed to share photo status"
            }
        }
    }

    fun postVideoStatus(
        context: Context,
        author: UserProfile,
        videoUri: Uri,
        caption: String,
        onPosted: () -> Unit = {},
    ) {
        if (_isUploadingMedia.value) return
        _isUploadingMedia.value = true
        viewModelScope.launch {
            val encoded = VideoMediaHelper.encodeVideoClip(context.applicationContext, videoUri)
            val result = encoded.fold(
                onSuccess = { clip ->
                    repository.postStatus(
                        author = author,
                        mediaType = "video",
                        caption = caption,
                        backgroundHex = author.avatarColorHex,
                        videoBase64 = clip.videoBase64,
                        videoThumbBase64 = clip.thumbnailBase64,
                        videoDurationMs = clip.durationMs,
                    )
                },
                onFailure = { Result.failure(it) },
            )
            _isUploadingMedia.value = false
            result.onSuccess {
                _actionMessage.value = "Video status shared"
                onPosted()
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Failed to share video status"
            }
        }
    }

    fun markStatusViewed(status: StatusStory) {
        if (currentUserId in status.viewerIds) return
        viewModelScope.launch {
            repository.markStatusViewed(status)
        }
    }

    fun deleteStatus(statusId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteStatus(statusId)
                .onSuccess {
                    _actionMessage.value = "Status removed"
                    onDeleted()
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not delete status"
                }
        }
    }

    // --- Reels ---

    fun publishVideoReel(
        context: Context,
        author: UserProfile,
        videoUri: Uri,
        caption: String,
        audioLabel: String,
        onPublished: () -> Unit = {},
    ) {
        if (_isUploadingMedia.value) return
        _isUploadingMedia.value = true
        viewModelScope.launch {
            val encoded = VideoMediaHelper.encodeVideoClip(context.applicationContext, videoUri)
            val result = encoded.fold(
                onSuccess = { clip ->
                    repository.publishReel(
                        author = author,
                        caption = caption,
                        audioLabel = audioLabel,
                        sourceType = "upload",
                        videoBase64 = clip.videoBase64,
                        thumbnailBase64 = clip.thumbnailBase64,
                        durationMs = clip.durationMs,
                    )
                },
                onFailure = { Result.failure(it) },
            )
            _isUploadingMedia.value = false
            result.onSuccess {
                _actionMessage.value = "Reel uploaded!"
                onPublished()
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not upload reel"
            }
        }
    }

    fun publishUrlReel(
        author: UserProfile,
        videoUrl: String,
        caption: String,
        audioLabel: String,
        sourceType: String = "upload",
        thumbnailUrl: String? = null,
        onPublished: () -> Unit = {},
    ) {
        if (_isUploadingMedia.value) return
        _isUploadingMedia.value = true
        viewModelScope.launch {
            val result = repository.publishReel(
                author = author,
                caption = caption,
                audioLabel = audioLabel,
                sourceType = sourceType,
                videoUrl = videoUrl,
                thumbnailUrl = thumbnailUrl,
            )
            _isUploadingMedia.value = false
            result.onSuccess {
                _actionMessage.value = "Reel published!"
                onPublished()
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not publish reel"
            }
        }
    }

    fun toggleReelLike(reel: ReelItem) {
        viewModelScope.launch {
            repository.toggleReelLike(reel).onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not update like"
            }
        }
    }

    fun deleteReel(reelId: String) {
        viewModelScope.launch {
            repository.deleteReel(reelId)
                .onSuccess { _actionMessage.value = "Reel deleted" }
                .onFailure { error -> _actionMessage.value = error.localizedMessage ?: "Could not delete reel" }
        }
    }

    suspend fun suggestReelCaption(draft: String): Result<String> {
        val ai = geminiAiService ?: return Result.failure(IllegalStateException("Gemini AI is unavailable"))
        return try {
            val generated = ai.suggestReelCaption(draft) {}
            if (generated.isBlank()) {
                Result.failure(IllegalStateException("No caption generated. Try again."))
            } else {
                Result.success(generated)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Real-Time Calls ---

    fun startCall(
        caller: UserProfile,
        callee: PublicUserProfile,
        callType: String,
        roomId: String? = null,
    ) {
        viewModelScope.launch {
            repository.startCall(
                caller = caller,
                callee = callee,
                callType = callType,
                roomId = roomId,
            ).onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not start call"
            }
        }
    }

    fun startCallInRoom(
        caller: UserProfile,
        room: ChatRoom,
        callType: String,
    ) {
        val peerId = room.memberUids.firstOrNull { it != currentUserId }
        if (peerId.isNullOrBlank()) {
            _actionMessage.value = "Invite another person to this room before starting a call."
            return
        }
        val discoverableList = (discoverableUsersState.value as? UiState.Success)?.data.orEmpty()
        val matched = discoverableList.firstOrNull { it.userId == peerId }
        val fallbackName = room.title
            .replace(caller.displayName, "", ignoreCase = true)
            .replace("&", "")
            .trim()
            .ifBlank { "Member" }
            .take(50)
        val callee = matched ?: PublicUserProfile(
            userId = peerId,
            displayName = fallbackName,
            handle = "member",
            avatarColorHex = "#0891B2",
        )
        startCall(
            caller = caller,
            callee = callee,
            callType = callType,
            roomId = room.id,
        )
    }

    fun answerCall(call: CallSession) {
        viewModelScope.launch {
            repository.answerCall(call.id, videoEnabled = call.callType == "video")
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not answer call"
                }
        }
    }

    fun toggleCallVideo(call: CallSession) {
        val isCaller = call.callerId == currentUserId
        val nextVideo = if (isCaller) !call.callerVideoEnabled else !call.calleeVideoEnabled
        val currentMuted = if (isCaller) call.callerMuted else call.calleeMuted
        viewModelScope.launch {
            repository.updateCallMedia(
                callId = call.id,
                isCaller = isCaller,
                videoEnabled = nextVideo,
                muted = currentMuted,
            )
        }
    }

    fun toggleCallMute(call: CallSession) {
        val isCaller = call.callerId == currentUserId
        val currentVideo = if (isCaller) call.callerVideoEnabled else call.calleeVideoEnabled
        val nextMuted = if (isCaller) !call.callerMuted else !call.calleeMuted
        viewModelScope.launch {
            repository.updateCallMedia(
                callId = call.id,
                isCaller = isCaller,
                videoEnabled = currentVideo,
                muted = nextMuted,
            )
        }
    }

    fun endCall(call: CallSession) {
        val nextStatus = if (call.status == "ringing" && call.calleeId == currentUserId) "declined" else "ended"
        val elapsedSec = if (call.status == "active") {
            val startMs = activeCallStartedAtMillis ?: call.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(1L)
        } else {
            0L
        }
        activeCallTrackedId = null
        activeCallStartedAtMillis = null
        soundAndToneManager?.stopAllCallTones()
        callMediaStreamManager?.stopCallMedia()
        viewModelScope.launch {
            repository.endCall(call.id, nextStatus, durationSeconds = elapsedSec)
        }
    }

    fun toggleSpeakerphone() {
        callMediaStreamManager?.toggleSpeakerphone()
    }

    fun toggleVoiceBoost() {
        callMediaStreamManager?.toggleVoiceBoost()
    }

    fun toggleCameraFacing() {
        callMediaStreamManager?.toggleCameraFacing()
    }

    fun onLocalCameraFrame(imageProxy: ImageProxy) {
        callMediaStreamManager?.onLocalCameraFrame(imageProxy) ?: imageProxy.close()
    }

    fun onCallMicPermissionGranted() {
        callMediaStreamManager?.restartMicIfPermissionGranted(activeCall.value)
    }

    override fun onCleared() {
        super.onCleared()
        soundAndToneManager?.stopAllCallTones()
        callMediaStreamManager?.release()
    }

    // --- Instagram Account Integration & Auto-Update ---

    fun connectInstagram(
        accessToken: String,
        handleHint: String,
        autoUpdate: Boolean,
        onConnected: () -> Unit = {},
    ) {
        val cleanToken = accessToken.trim()
        if (cleanToken.isBlank()) {
            _actionMessage.value = "Paste your Instagram Graph API access token."
            return
        }
        instagramClient.saveCredentials(cleanToken, handleHint, autoUpdate)
        _igHasToken.value = true
        _igSavedHandle.value = instagramClient.getSavedHandle()
        _igAutoUpdate.value = autoUpdate
        syncInstagramNow(silent = false, onSuccess = onConnected)
    }

    fun setInstagramAutoUpdate(enabled: Boolean) {
        instagramClient.setAutoUpdateEnabled(enabled)
        _igAutoUpdate.value = enabled
        startInstagramAutoSyncLoop()
    }

    fun syncInstagramNow(silent: Boolean = false, onSuccess: () -> Unit = {}) {
        if (!_igHasToken.value || _igIsSyncing.value) return
        _igIsSyncing.value = true
        _igError.value = null
        viewModelScope.launch {
            val result = instagramClient.fetchAccountAndPosts()
            _igIsSyncing.value = false
            result.onSuccess { payload ->
                _igAccount.value = payload.account
                _igPosts.value = payload.posts
                _igLastSyncedMillis.value = System.currentTimeMillis()
                if (payload.account.username.isNotBlank()) {
                    _igSavedHandle.value = payload.account.username
                }
                if (!silent) {
                    _actionMessage.value = "Synced ${payload.posts.size} Instagram posts"
                }
                onSuccess()
            }.onFailure { error ->
                val msg = error.localizedMessage ?: "Failed to sync Instagram posts"
                _igError.value = msg
                if (!silent) {
                    _actionMessage.value = msg
                }
            }
        }
    }

    fun disconnectInstagram() {
        instagramClient.clearCredentials()
        _igHasToken.value = false
        _igSavedHandle.value = ""
        _igAccount.value = null
        _igPosts.value = emptyList()
        _igError.value = null
        _igLastSyncedMillis.value = null
        _actionMessage.value = "Instagram account disconnected"
    }

    fun crossPostInstagramToReel(author: UserProfile, post: InstagramMediaPost) {
        if (post.mediaType != "VIDEO") {
            _actionMessage.value = "Only Instagram video/reel posts can be cross-posted to Reels."
            return
        }
        val igUser = _igAccount.value?.username?.ifBlank { _igSavedHandle.value } ?: "Instagram"
        publishUrlReel(
            author = author,
            videoUrl = post.mediaUrl,
            caption = post.caption.ifBlank { "Shared from @$igUser on Instagram" },
            audioLabel = "@$igUser • Instagram",
            sourceType = "instagram",
            thumbnailUrl = post.thumbnailUrl,
        )
    }

    fun crossPostInstagramToStatus(author: UserProfile, post: InstagramMediaPost) {
        val igUser = _igAccount.value?.username?.ifBlank { _igSavedHandle.value } ?: "Instagram"
        val caption = buildString {
            append("From Instagram @$igUser")
            if (post.caption.isNotBlank()) {
                append(": ${post.caption.take(220)}")
            }
            if (post.permalink.isNotBlank()) {
                append("\n${post.permalink}")
            }
        }
        postTextStatus(
            author = author,
            text = caption,
            backgroundHex = "#E1306C",
        )
    }

    private fun startInstagramAutoSyncLoop() {
        igAutoSyncJob?.cancel()
        if (!_igAutoUpdate.value) return
        igAutoSyncJob = viewModelScope.launch {
            while (isActive) {
                delay(INSTAGRAM_AUTO_SYNC_INTERVAL_MS)
                if (_igHasToken.value && _igAutoUpdate.value && !_igIsSyncing.value) {
                    syncInstagramNow(silent = true)
                }
            }
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val INSTAGRAM_AUTO_SYNC_INTERVAL_MS = 60_000L
    }
}
