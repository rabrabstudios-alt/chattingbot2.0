package com.example.data

import com.example.data.sql.ChatRoomPrefEntity
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ChatWallpaperStyle(
    val id: String,
    val label: String,
    val swatchHex: String,
) {
    WHATSAPP_DOODLE("whatsapp_doodle", "Doodle Mint", "#E6F4EA"),
    MINT_MIST("mint_mist", "Mint Mist", "#D1FAE5"),
    SKY_CALM("sky_calm", "Sky Calm", "#E0F2FE"),
    CLASSIC_PAPER("classic_paper", "Warm Sand", "#FEF3C7"),
    DEEP_SLATE("deep_slate", "Night Slate", "#1E293B");

    companion object {
        fun fromId(id: String?): ChatWallpaperStyle =
            entries.firstOrNull { it.id == id } ?: WHATSAPP_DOODLE
    }
}

sealed interface ChatStreamItem {
    data class DateDivider(val key: String, val label: String) : ChatStreamItem
    data class MessageItem(val message: ChatMessage) : ChatStreamItem
}

object WhatsAppHelpers {

    fun formatChatDateHeader(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return when {
            isSameDay(targetCal, todayCal) -> "Today"
            isSameDay(targetCal, yesterdayCal) -> "Yesterday"
            targetCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) ->
                SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(timestampMillis))
            else ->
                SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))
        }
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    fun dayBucketKey(timestampMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    fun buildChatStreamItems(
        messages: List<ChatMessage>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<ChatStreamItem> {
        if (messages.isEmpty()) return emptyList()
        val result = ArrayList<ChatStreamItem>(messages.size + 4)
        var lastBucket: String? = null
        messages.forEach { msg ->
            val tsMillis = msg.createdAt?.toDate()?.time ?: nowMillis
            val bucket = dayBucketKey(tsMillis)
            if (bucket != lastBucket) {
                lastBucket = bucket
                result.add(
                    ChatStreamItem.DateDivider(
                        key = "date_$bucket",
                        label = formatChatDateHeader(tsMillis, nowMillis),
                    )
                )
            }
            result.add(ChatStreamItem.MessageItem(msg))
        }
        return result
    }

    fun getUnreadCount(
        room: ChatRoom,
        pref: ChatRoomPrefEntity?,
        currentUserId: String,
    ): Int {
        if (room.lastMessageText.isBlank()) return 0
        if (room.lastMessageSenderId.isNotBlank() && room.lastMessageSenderId == currentUserId) return 0
        val lastAtMillis = (room.lastMessageAt ?: room.updatedAt)?.toDate()?.time ?: return 0
        val lastRead = pref?.lastReadAtMillis ?: 0L
        if (lastAtMillis <= lastRead && (pref?.lastReadMessageCount ?: 0) >= room.messageCount) return 0
        val delta = (room.messageCount - (pref?.lastReadMessageCount ?: 0)).coerceAtLeast(0)
        return when {
            delta > 0 -> delta
            lastAtMillis > lastRead -> 1
            else -> 0
        }
    }

    fun isRoomUnread(
        room: ChatRoom,
        pref: ChatRoomPrefEntity?,
        currentUserId: String,
    ): Boolean = getUnreadCount(room, pref, currentUserId) > 0

    fun sortRoomsWhatsAppStyle(
        rooms: List<ChatRoom>,
        prefsMap: Map<String, ChatRoomPrefEntity>,
    ): List<ChatRoom> {
        return rooms.sortedWith(
            compareByDescending<ChatRoom> { prefsMap[it.id]?.pinned == true }
                .thenByDescending { (it.lastMessageAt ?: it.updatedAt)?.seconds ?: 0L }
        )
    }

    fun buildForwardPreview(message: ChatMessage): String =
        when {
            message.messageType == "poll" -> "Poll: ${message.pollQuestion ?: message.text}".take(160)
            message.messageType == "location" -> "Location: ${message.locationLabel ?: "Shared Pin"}".take(160)
            message.messageType == "contact" -> "Contact: ${message.contactName ?: "Card"}".take(160)
            message.messageType == "document" -> "Document: ${message.documentName ?: "File"}".take(160)
            message.text.isNotBlank() -> message.text.take(160)
            message.messageType == "image" -> "Photo"
            message.messageType == "audio" -> "Voice note (${VoiceNoteAudioManager.formatDuration(message.audioDurationMs ?: 0L)})"
            message.messageType == "video" -> "Video (${VoiceNoteAudioManager.formatDuration(message.videoDurationMs ?: 0L)})"
            else -> "Message"
        }
}
