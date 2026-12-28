package com.vg.aistudio.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val providerId: String,
    val modelId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val isVoiceTranscript: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_models")
data class LocalModelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val format: String, // "GGUF", "BIN", "TASK", "TFLITE", "ONNX", "ZIP"
    val filePath: String,
    val sizeBytes: Long,
    val quantization: String,
    val sha256Hash: String = "",
    val recommendedRamTier: String = "4 GB+",
    val isActive: Boolean = false,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "build_logs")
data class BuildLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskName: String,
    val level: String, // "INFO", "WARN", "ERROR", "SUCCESS"
    val message: String,
    val source: String, // "GRADLE", "GITHUB_ACTIONS", "TERMUX", "SHIZUKU", "ROOT"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "prompt_presets")
data class PromptPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val systemPrompt: String,
    val temperature: Float = 0.7f,
    val isBuiltIn: Boolean = false
)

@Entity(tableName = "path_bookmarks")
data class PathBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val absolutePath: String,
    val type: String, // "LOCAL_DIR", "GIT_REPO", "MODEL_DIR"
    val lastScannedAt: Long? = null
)

@Entity(tableName = "discovered_models")
data class DiscoveredModelEntity(
    @PrimaryKey val compositeKey: String, // "${providerName}::${modelId}"
    val modelId: String,
    val displayName: String,
    val providerName: String,
    val capabilitiesCsv: String,
    val speedTierName: String,
    val verificationStatusName: String,
    val latencyMs: Long? = null,
    val isDiscoveredFromApi: Boolean = true,
    val isLegacy: Boolean = false,
    val verifiedAt: Long = System.currentTimeMillis()
)
