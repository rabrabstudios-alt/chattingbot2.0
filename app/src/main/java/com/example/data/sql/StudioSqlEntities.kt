package com.example.data.sql

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_chat_turns")
data class AiMessageEntity(
    @PrimaryKey val id: String,
    val sessionScope: String = "default",
    val isUser: Boolean,
    val text: String,
    val modelId: String = "gemini-4-hydrogen",
    val personaId: String = "assistant",
    val searchSourcesJson: String = "[]",
    val mapSourcesJson: String = "[]",
    val searchEntryHtml: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "analyzed_documents")
data class AnalyzedDocEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val extractedSummary: String,
    val extractedJson: String,
    val previewSnippet: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "knowledge_items")
data class KnowledgeItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val body: String,
    val tags: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey val id: String,
    val title: String,
    val placeId: String = "",
    val uri: String = "",
    val queryText: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "svg_layer_projects")
data class SvgLayerProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val prompt: String,
    val svgXml: String,
    val layerCount: Int,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_room_prefs")
data class ChatRoomPrefEntity(
    @PrimaryKey val roomId: String,
    val lastReadAtMillis: Long = 0L,
    val lastReadMessageCount: Int = 0,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val muted: Boolean = false,
    val wallpaperId: String = "",
)

@Entity(tableName = "starred_messages")
data class StarredMessageEntity(
    @PrimaryKey val messageId: String,
    val roomId: String,
    val roomTitle: String,
    val senderName: String,
    val previewText: String,
    val messageType: String = "text",
    val timestampMillis: Long = System.currentTimeMillis(),
)

