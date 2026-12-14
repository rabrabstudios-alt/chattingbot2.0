package com.example.data.sql

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

data class SqlVaultSummary(
    val chatTurnCount: Int = 0,
    val documentCount: Int = 0,
    val knowledgeCount: Int = 0,
    val savedPlaceCount: Int = 0,
    val svgProjectCount: Int = 0,
)

@Database(
    entities = [
        AiMessageEntity::class,
        AnalyzedDocEntity::class,
        KnowledgeItemEntity::class,
        SavedPlaceEntity::class,
        SvgLayerProjectEntity::class,
        ChatRoomPrefEntity::class,
        StarredMessageEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun studioDao(): StudioSqlDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "chatting_bot_studio.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

class StudioSqlRepository(private val dao: StudioSqlDao) {
    fun observeMessages(scope: String = "default"): Flow<List<AiMessageEntity>> = dao.observeMessages(scope)
    val documents: Flow<List<AnalyzedDocEntity>> = dao.observeDocuments()
    val knowledgeItems: Flow<List<KnowledgeItemEntity>> = dao.observeKnowledgeItems()
    val savedPlaces: Flow<List<SavedPlaceEntity>> = dao.observeSavedPlaces()
    val svgProjects: Flow<List<SvgLayerProjectEntity>> = dao.observeSvgProjects()

    fun observeVaultSummary(scope: String = "default"): Flow<SqlVaultSummary> = combine(
        dao.observeMessages(scope),
        dao.observeDocuments(),
        dao.observeKnowledgeItems(),
        dao.observeSavedPlaces(),
        dao.observeSvgProjects(),
    ) { msgs, docs, knowledge, places, svgs ->
        SqlVaultSummary(
            chatTurnCount = msgs.size,
            documentCount = docs.size,
            knowledgeCount = knowledge.size,
            savedPlaceCount = places.size,
            svgProjectCount = svgs.size,
        )
    }

    suspend fun saveMessage(message: AiMessageEntity) = dao.insertMessage(message)
    suspend fun clearMessages(scope: String = "default") = dao.clearMessages(scope)

    suspend fun saveDocument(doc: AnalyzedDocEntity) {
        dao.insertDocument(doc)
        dao.insertKnowledgeItem(
            KnowledgeItemEntity(
                id = "doc_${doc.id}",
                title = doc.fileName,
                category = "Document",
                body = "${doc.extractedSummary}\n${doc.previewSnippet}".take(1600),
                tags = doc.mimeType,
                timestampMillis = doc.timestampMillis,
            )
        )
    }

    suspend fun deleteDocument(id: String) {
        dao.deleteDocument(id)
        dao.deleteKnowledgeItem("doc_$id")
    }

    suspend fun addKnowledgeItem(title: String, category: String, body: String, tags: String = ""): KnowledgeItemEntity {
        val item = KnowledgeItemEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            category = category.trim().ifBlank { "Note" },
            body = body.trim(),
            tags = tags.trim(),
        )
        dao.insertKnowledgeItem(item)
        return item
    }

    suspend fun deleteKnowledgeItem(id: String) = dao.deleteKnowledgeItem(id)
    suspend fun getAllKnowledge(): List<KnowledgeItemEntity> = dao.getAllKnowledgeItems()
    suspend fun searchKnowledgeSql(query: String): List<KnowledgeItemEntity> = dao.searchKnowledgeSql(query)

    suspend fun savePlace(place: SavedPlaceEntity) {
        dao.insertSavedPlace(place)
        dao.insertKnowledgeItem(
            KnowledgeItemEntity(
                id = "place_${place.id}",
                title = place.title,
                category = "Place",
                body = "Saved place from query: ${place.queryText}. Link: ${place.uri}",
                tags = "maps,location,${place.placeId}",
                timestampMillis = place.timestampMillis,
            )
        )
    }

    suspend fun deleteSavedPlace(id: String) {
        dao.deleteSavedPlace(id)
        dao.deleteKnowledgeItem("place_$id")
    }

    suspend fun saveSvgProject(project: SvgLayerProjectEntity) = dao.insertSvgProject(project)
    suspend fun deleteSvgProject(id: String) = dao.deleteSvgProject(id)

    suspend fun ensureSeedKnowledge() {
        if (dao.countKnowledgeItems() > 0) return
        dao.insertKnowledgeItems(
            listOf(
                KnowledgeItemEntity(
                    id = "seed_sim_calls",
                    title = "SIM Signal & HD Call Optimization",
                    category = "Calls & Network",
                    body = "Chatting Bot adapts 16 kHz wideband voice gain and 720p/480p/320p video resolution based on real-time SIM 5G/4G/Wi-Fi signal strength and Data Saver mode.",
                    tags = "sim,signal,hd voice,video call,4g,5g,data saver",
                ),
                KnowledgeItemEntity(
                    id = "seed_ig_reels",
                    title = "Instagram Reels & Graph API Sync",
                    category = "Social & Reels",
                    body = "Connect an Instagram Business/Creator Graph token with auto-update sync or share public Instagram Reel links directly in Chatting Bot.",
                    tags = "instagram,reels,social,caption,sync",
                ),
                KnowledgeItemEntity(
                    id = "seed_guest_mode",
                    title = "Offline Guest Access & Google Upgrade",
                    category = "Account",
                    body = "Use Gemini AI chat, live voice, docs analysis, and ringtone/theme customization instantly as a Guest, or connect Google Sign-In in 1 tap for multi-phone calls.",
                    tags = "guest,google sign in,no signup,security",
                ),
                KnowledgeItemEntity(
                    id = "seed_live_translate",
                    title = "Real-Time Gemini Live Translation",
                    category = "Voice & AI",
                    body = "Bidirectional Gemini Live native audio streams microphone speech and speaks translated audio back in real time with live transcripts.",
                    tags = "live,voice,translation,interpreter,speech",
                ),
            )
        )
    }

    // --- WhatsApp Room Preferences & Starred Messages ---

    val roomPrefs: Flow<List<ChatRoomPrefEntity>> = dao.observeRoomPrefs()
    val starredMessages: Flow<List<StarredMessageEntity>> = dao.observeStarredMessages()

    suspend fun markRoomRead(
        roomId: String,
        readAtMillis: Long = System.currentTimeMillis(),
        messageCount: Int = 0,
    ) {
        val existing = dao.getRoomPref(roomId) ?: ChatRoomPrefEntity(roomId = roomId)
        val nextTs = maxOf(existing.lastReadAtMillis, readAtMillis)
        val nextCount = maxOf(existing.lastReadMessageCount, messageCount)
        dao.upsertRoomPref(
            existing.copy(
                lastReadAtMillis = nextTs,
                lastReadMessageCount = nextCount,
            )
        )
    }

    suspend fun toggleRoomPinned(roomId: String): Boolean {
        val existing = dao.getRoomPref(roomId) ?: ChatRoomPrefEntity(roomId = roomId)
        val next = !existing.pinned
        dao.upsertRoomPref(existing.copy(pinned = next))
        return next
    }

    suspend fun toggleRoomArchived(roomId: String): Boolean {
        val existing = dao.getRoomPref(roomId) ?: ChatRoomPrefEntity(roomId = roomId)
        val next = !existing.archived
        dao.upsertRoomPref(existing.copy(archived = next))
        return next
    }

    suspend fun toggleRoomMuted(roomId: String): Boolean {
        val existing = dao.getRoomPref(roomId) ?: ChatRoomPrefEntity(roomId = roomId)
        val next = !existing.muted
        dao.upsertRoomPref(existing.copy(muted = next))
        return next
    }

    suspend fun setRoomWallpaper(roomId: String, wallpaperId: String) {
        val existing = dao.getRoomPref(roomId) ?: ChatRoomPrefEntity(roomId = roomId)
        dao.upsertRoomPref(existing.copy(wallpaperId = wallpaperId))
    }

    suspend fun toggleStarMessage(
        messageId: String,
        roomId: String,
        roomTitle: String,
        senderName: String,
        previewText: String,
        messageType: String,
        timestampMillis: Long,
    ): Boolean {
        val existing = dao.getStarredMessage(messageId)
        return if (existing != null) {
            dao.deleteStarredMessage(messageId)
            false
        } else {
            dao.upsertStarredMessage(
                StarredMessageEntity(
                    messageId = messageId,
                    roomId = roomId,
                    roomTitle = roomTitle,
                    senderName = senderName,
                    previewText = previewText.take(240),
                    messageType = messageType,
                    timestampMillis = timestampMillis,
                )
            )
            true
        }
    }

    suspend fun removeStarredMessage(messageId: String) = dao.deleteStarredMessage(messageId)
}

