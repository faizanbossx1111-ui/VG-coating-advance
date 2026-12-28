package com.vg.aistudio.core.database.di

import android.content.Context
import androidx.room.Room
import com.vg.aistudio.core.database.VgDatabase
import com.vg.aistudio.core.database.dao.BookmarkDao
import com.vg.aistudio.core.database.dao.BuildLogDao
import com.vg.aistudio.core.database.dao.ChatDao
import com.vg.aistudio.core.database.dao.DiscoveredModelDao
import com.vg.aistudio.core.database.dao.LocalModelDao
import com.vg.aistudio.core.database.dao.PresetDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideVgDatabase(@ApplicationContext context: Context): VgDatabase {
        return Room.databaseBuilder(
            context,
            VgDatabase::class.java,
            "vg_ai_studio.db"
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides fun provideChatDao(db: VgDatabase): ChatDao = db.chatDao()
    @Provides fun provideLocalModelDao(db: VgDatabase): LocalModelDao = db.localModelDao()
    @Provides fun provideBuildLogDao(db: VgDatabase): BuildLogDao = db.buildLogDao()
    @Provides fun providePresetDao(db: VgDatabase): PresetDao = db.presetDao()
    @Provides fun provideBookmarkDao(db: VgDatabase): BookmarkDao = db.bookmarkDao()
    @Provides fun provideDiscoveredModelDao(db: VgDatabase): DiscoveredModelDao = db.discoveredModelDao()
}
