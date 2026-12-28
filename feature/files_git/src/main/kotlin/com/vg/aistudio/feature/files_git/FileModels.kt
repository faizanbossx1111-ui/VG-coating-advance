package com.vg.aistudio.feature.files_git

import androidx.compose.runtime.Immutable

enum class AttachmentCategory(val displayName: String, val extensions: Set<String>) {
    SOURCE_CODE(
        "Source Code",
        setOf("kt", "java", "py", "cpp", "c", "h", "js", "ts", "html", "css", "xml", "json", "yaml", "yml", "sh", "gradle", "kts")
    ),
    ARCHIVE("Archive", setOf("zip", "gz", "tar")),
    ANDROID_PACKAGE("Android Pkg", setOf("apk", "aab")),
    MEDIA("Media", setOf("png", "jpg", "jpeg", "webp", "gif", "mp4", "mkv", "mov")),
    CONFIG("Config", setOf("env", "properties", "toml", "ini"))
}

@Immutable
data class AttachedFileItem(
    val id: String,
    val name: String,
    val uriString: String,
    val sizeBytes: Long,
    val category: AttachmentCategory,
    val extension: String,
    val sha256Prefix: String = ""
)

@Immutable
data class ProjectScanResult(
    val rootPath: String,
    val totalFiles: Int,
    val frameworksDetected: List<String>,
    val buildScripts: List<String>,
    val keyFiles: List<String>,
    val lastBackupPath: String? = null,
    val error: String? = null
)

enum class DiffLineType {
    CONTEXT,
    ADDED,
    REMOVED
}

@Immutable
data class DiffLine(
    val lineNumber: Int,
    val type: DiffLineType,
    val text: String
)

@Immutable
data class PatchProposal(
    val fileName: String,
    val absolutePath: String,
    val originalContent: String,
    val modifiedContent: String,
    val backupPath: String? = null,
    val diffLines: List<DiffLine> = emptyList(),
    val isApplied: Boolean = false
)

@Immutable
data class HardeningTemplate(
    val id: String,
    val title: String,
    val language: String,
    val description: String,
    val code: String
)
