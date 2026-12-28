package com.vg.aistudio.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.vg.aistudio.core.database.dao.BookmarkDao
import com.vg.aistudio.core.database.dao.BuildLogDao
import com.vg.aistudio.core.database.dao.ChatDao
import com.vg.aistudio.core.database.dao.DiscoveredModelDao
import com.vg.aistudio.core.database.dao.LocalModelDao
import com.vg.aistudio.core.database.dao.PresetDao
import com.vg.aistudio.core.database.entity.BuildLogEntity
import com.vg.aistudio.core.database.entity.ChatMessageEntity
import com.vg.aistudio.core.database.entity.ChatSessionEntity
import com.vg.aistudio.core.database.entity.DiscoveredModelEntity
import com.vg.aistudio.core.database.entity.LocalModelEntity
import com.vg.aistudio.core.database.entity.PathBookmarkEntity
import com.vg.aistudio.core.database.entity.PromptPresetEntity

@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        LocalModelEntity::class,
        BuildLogEntity::class,
        PromptPresetEntity::class,
        PathBookmarkEntity::class,
        DiscoveredModelEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class VgDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun localModelDao(): LocalModelDao
    abstract fun buildLogDao(): BuildLogDao
    abstract fun presetDao(): PresetDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun discoveredModelDao(): DiscoveredModelDao
}
