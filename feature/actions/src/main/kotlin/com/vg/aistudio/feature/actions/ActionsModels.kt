package com.vg.aistudio.feature.actions

import androidx.compose.runtime.Immutable

enum class PipelineStageStatus {
    IDLE,
    RUNNING,
    SUCCESS,
    ERROR
}

@Immutable
data class PipelineStage(
    val index: Int,
    val title: String,
    val subtitle: String,
    val status: PipelineStageStatus = PipelineStageStatus.IDLE
)

enum class ConsoleFilter(val label: String) {
    ALL("All"),
    CODE("Code"),
    UI_PREVIEW("UI Preview"),
    ERRORS("Errors"),
    BUILD_LOGS("Build Logs")
}

@Immutable
data class PinnedError(
    val fileName: String,
    val lineNumber: Int,
    val message: String,
    val rawLog: String
)

@Immutable
data class UiSnapshotItem(
    val id: String,
    val label: String,
    val tag: String,
    val timestampLabel: String
)

@Immutable
data class BuildArtifact(
    val fileName: String,
    val format: String, // "APK", "ZIP", "WEB"
    val sizeBytes: Long,
    val sha256Checksum: String,
    val localPath: String
)

@Immutable
data class ConsoleLogLine(
    val id: Long,
    val timestampLabel: String,
    val level: String, // "INFO", "WARN", "ERROR", "SUCCESS"
    val category: ConsoleFilter,
    val source: String,
    val taskName: String,
    val message: String
)
