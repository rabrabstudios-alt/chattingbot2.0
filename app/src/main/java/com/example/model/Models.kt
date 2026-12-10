package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AvailabilityStatus(val label: String) {
    ONLINE("Online"),
    FOCUS("Focus"),
    AWAY("Away");

    companion object {
        fun fromLabel(raw: String?): AvailabilityStatus =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: ONLINE
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val email: String = "",
    val bio: String = "",
    val status: String = AvailabilityStatus.ONLINE.label,
    val avatarColorHex: String = "#4F46E5",
    val photoUrl: String? = null,
    val discoverable: Boolean = true,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val status: String = AvailabilityStatus.ONLINE.label,
    val avatarColorHex: String = "#4F46E5",
    val photoUrl: String? = null,
    val discoverable: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val roomType: String = "channel",
    val visibility: String = "private",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val wsEndpoint: String? = null,
    val lastMessageText: String = "",
    val lastMessageSenderName: String = "",
    val pinnedMessageId: String? = null,
    val pinnedMessagePreview: String? = null,
    val pinnedByName: String? = null,
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val senderAvatarColor: String = "#4F46E5",
    val text: String = "",
    val messageType: String = "text",
    val imageBase64: String? = null,
    val audioBase64: String? = null,
    val audioDurationMs: Long? = null,
    val videoBase64: String? = null,
    val videoThumbBase64: String? = null,
    val videoDurationMs: Long? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, Int> = emptyMap(),
    val replyToId: String? = null,
    val replyToSenderName: String? = null,
    val replyToPreview: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val transport: String = "cloud",
    val edited: Boolean = false,
    val roomVisibility: String = "private",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TypingStatus(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val typing: Boolean = false,
    val roomVisibility: String = "private",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ContactPerson(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val phoneNumber: String = "",
    val note: String = "",
    val avatarColorHex: String = "#4F46E5",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StatusStory(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarColor: String = "#4F46E5",
    val authorPhotoUrl: String? = null,
    val mediaType: String = "text", // "text" | "image" | "video"
    val caption: String = "",
    val backgroundHex: String = "#4F46E5",
    val imageBase64: String? = null,
    val videoBase64: String? = null,
    val videoThumbBase64: String? = null,
    val videoDurationMs: Long? = null,
    val viewerIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReelItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarColor: String = "#4F46E5",
    val authorPhotoUrl: String? = null,
    val caption: String = "",
    val audioLabel: String = "Original Audio",
    val sourceType: String = "upload", // "upload" | "instagram"
    val videoBase64: String? = null,
    val videoUrl: String? = null,
    val thumbnailBase64: String? = null,
    val thumbnailUrl: String? = null,
    val durationMs: Long = 0L,
    val likedBy: Map<String, Boolean> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val callerHandle: String = "",
    val callerAvatarColor: String = "#4F46E5",
    val calleeId: String = "",
    val calleeName: String = "",
    val calleeHandle: String = "",
    val calleeAvatarColor: String = "#0891B2",
    val participantUids: List<String> = emptyList(),
    val callType: String = "video", // "audio" | "video"
    val status: String = "ringing", // "ringing" | "active" | "declined" | "ended"
    val callerVideoEnabled: Boolean = true,
    val calleeVideoEnabled: Boolean = true,
    val callerMuted: Boolean = false,
    val calleeMuted: Boolean = false,
    val roomId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallAudioPacket(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val participantUids: List<String> = emptyList(),
    val seq: Long = 0L,
    val audioBase64: String = "",
    val sampleRate: Int = 8000,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallVideoFrame(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val participantUids: List<String> = emptyList(),
    val frameBase64: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class InstagramAccountInfo(
    val id: String = "",
    val username: String = "",
    val accountType: String = "",
    val mediaCount: Int = 0,
)

data class InstagramMediaPost(
    val id: String = "",
    val caption: String = "",
    val mediaType: String = "IMAGE", // IMAGE | VIDEO | CAROUSEL_ALBUM
    val mediaUrl: String = "",
    val thumbnailUrl: String? = null,
    val permalink: String = "",
    val timestamp: String = "",
)
