package com.vg.aistudio.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vg.aistudio.core.database.entity.BuildLogEntity
import com.vg.aistudio.core.database.entity.ChatMessageEntity
import com.vg.aistudio.core.database.entity.ChatSessionEntity
import com.vg.aistudio.core.database.entity.DiscoveredModelEntity
import com.vg.aistudio.core.database.entity.LocalModelEntity
import com.vg.aistudio.core.database.entity.PathBookmarkEntity
import com.vg.aistudio.core.database.entity.PromptPresetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<ChatSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)
}

@Dao
interface LocalModelDao {
    @Query("SELECT * FROM local_models ORDER BY importedAt DESC")
    fun observeModels(): Flow<List<LocalModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModel(model: LocalModelEntity)

    @Query("DELETE FROM local_models WHERE id = :modelId")
    suspend fun deleteModel(modelId: String)

    @Query("UPDATE local_models SET isActive = (id = :modelId)")
    suspend fun setActiveModel(modelId: String)

    @Query("UPDATE local_models SET isActive = 0")
    suspend fun clearActiveModels()
}

@Dao
interface BuildLogDao {
    @Query("SELECT * FROM build_logs ORDER BY timestamp DESC LIMIT 500")
    fun observeLogs(): Flow<List<BuildLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: BuildLogEntity): Long

    @Query("DELETE FROM build_logs")
    suspend fun clearLogs()
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM prompt_presets ORDER BY isBuiltIn DESC, name ASC")
    fun observePresets(): Flow<List<PromptPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: PromptPresetEntity): Long

    @Query("DELETE FROM prompt_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM path_bookmarks ORDER BY label ASC")
    fun observeBookmarks(): Flow<List<PathBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: PathBookmarkEntity): Long

    @Query("DELETE FROM path_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)
}

@Dao
interface DiscoveredModelDao {
    @Query("SELECT * FROM discovered_models ORDER BY providerName ASC, displayName ASC")
    fun observeAll(): Flow<List<DiscoveredModelEntity>>

    @Query("SELECT * FROM discovered_models WHERE providerName = :providerName ORDER BY displayName ASC")
    fun observeByProvider(providerName: String): Flow<List<DiscoveredModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(models: List<DiscoveredModelEntity>)

    @Query("DELETE FROM discovered_models WHERE providerName = :providerName")
    suspend fun clearProvider(providerName: String)
}
