package com.example.data.sql

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioSqlDao {
    @Query("SELECT * FROM ai_chat_turns WHERE sessionScope = :scope ORDER BY timestampMillis ASC")
    fun observeMessages(scope: String = "default"): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: AiMessageEntity)

    @Query("DELETE FROM ai_chat_turns WHERE sessionScope = :scope")
    suspend fun clearMessages(scope: String = "default")

    @Query("SELECT * FROM analyzed_documents ORDER BY timestampMillis DESC")
    fun observeDocuments(): Flow<List<AnalyzedDocEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: AnalyzedDocEntity)

    @Query("DELETE FROM analyzed_documents WHERE id = :id")
    suspend fun deleteDocument(id: String)

    @Query("SELECT * FROM knowledge_items ORDER BY timestampMillis DESC")
    fun observeKnowledgeItems(): Flow<List<KnowledgeItemEntity>>

    @Query("SELECT * FROM knowledge_items ORDER BY timestampMillis DESC")
    suspend fun getAllKnowledgeItems(): List<KnowledgeItemEntity>

    @Query(
        "SELECT * FROM knowledge_items " +
            "WHERE title LIKE '%' || :query || '%' OR body LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' " +
            "ORDER BY timestampMillis DESC"
    )
    suspend fun searchKnowledgeSql(query: String): List<KnowledgeItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKnowledgeItem(item: KnowledgeItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKnowledgeItems(items: List<KnowledgeItemEntity>)

    @Query("DELETE FROM knowledge_items WHERE id = :id")
    suspend fun deleteKnowledgeItem(id: String)

    @Query("SELECT COUNT(*) FROM knowledge_items")
    suspend fun countKnowledgeItems(): Int

    @Query("SELECT * FROM saved_places ORDER BY timestampMillis DESC")
    fun observeSavedPlaces(): Flow<List<SavedPlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPlace(place: SavedPlaceEntity)

    @Query("DELETE FROM saved_places WHERE id = :id")
    suspend fun deleteSavedPlace(id: String)

    @Query("SELECT * FROM svg_layer_projects ORDER BY timestampMillis DESC")
    fun observeSvgProjects(): Flow<List<SvgLayerProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSvgProject(project: SvgLayerProjectEntity)

    @Query("DELETE FROM svg_layer_projects WHERE id = :id")
    suspend fun deleteSvgProject(id: String)

    @Query("SELECT * FROM chat_room_prefs")
    fun observeRoomPrefs(): Flow<List<ChatRoomPrefEntity>>

    @Query("SELECT * FROM chat_room_prefs WHERE roomId = :roomId LIMIT 1")
    suspend fun getRoomPref(roomId: String): ChatRoomPrefEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoomPref(pref: ChatRoomPrefEntity)

    @Query("SELECT * FROM starred_messages ORDER BY timestampMillis DESC")
    fun observeStarredMessages(): Flow<List<StarredMessageEntity>>

    @Query("SELECT * FROM starred_messages WHERE messageId = :messageId LIMIT 1")
    suspend fun getStarredMessage(messageId: String): StarredMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStarredMessage(starred: StarredMessageEntity)

    @Query("DELETE FROM starred_messages WHERE messageId = :messageId")
    suspend fun deleteStarredMessage(messageId: String)
}

