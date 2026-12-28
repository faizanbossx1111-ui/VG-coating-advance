package com.vg.aistudio.feature.actions

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vg.aistudio.core.database.dao.BuildLogDao
import com.vg.aistudio.core.database.entity.BuildLogEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class ActionsState(
    val stages: List<PipelineStage> = defaultStages(),
    val logs: List<ConsoleLogLine> = emptyList(),
    val selectedFilter: ConsoleFilter = ConsoleFilter.ALL,
    val autoScrollEnabled: Boolean = true,
    val isConsoleExpanded: Boolean = false,
    val isPipelineRunning: Boolean = false,
    val pinnedError: PinnedError? = null,
    val autoFixRetryCount: Int = 0,
    val maxAutoFixRetries: Int = 3,
    val uiSnapshots: List<UiSnapshotItem> = listOf(
        UiSnapshotItem("snap_1", "LiquidGlass TopBar", "Compose", "15:52"),
        UiSnapshotItem("snap_2", "5-Voice Settings", "UI Diff", "15:53"),
        UiSnapshotItem("snap_3", "Files & Diff Tab", "Preview", "15:54")
    ),
    val readyArtifact: BuildArtifact? = null,
    val statusBanner: String? = null
) {
    val filteredLogs: List<ConsoleLogLine>
        get() = when (selectedFilter) {
            ConsoleFilter.ALL -> logs
            else -> logs.filter { it.category == selectedFilter }
        }

    companion object {
        fun defaultStages() = listOf(
            PipelineStage(1, "Code Gen", "AI edits & files", PipelineStageStatus.IDLE),
            PipelineStage(2, "Sync & Push", "GitHub / Firebase", PipelineStageStatus.IDLE),
            PipelineStage(3, "Compile & Build", "Gradle / Actions", PipelineStageStatus.IDLE),
            PipelineStage(4, "Package & Sign", "APK / ZIP + SHA-256", PipelineStageStatus.IDLE)
        )
    }
}

@HiltViewModel
class ActionsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val buildLogDao: BuildLogDao
) : ViewModel() {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val _state = MutableStateFlow(ActionsState())
    val state: StateFlow<ActionsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            buildLogDao.observeLogs().collect { entities ->
                if (entities.isNotEmpty() && _state.value.logs.isEmpty()) {
                    val mapped = entities.reversed().map { entity ->
                        ConsoleLogLine(
                            id = entity.id,
                            timestampLabel = timeFormat.format(Date(entity.timestamp)),
                            level = entity.level,
                            category = classifyCategory(entity.source, entity.level, entity.message),
                            source = entity.source,
                            taskName = entity.taskName,
                            message = entity.message
                        )
                    }
                    _state.update { it.copy(logs = mapped) }
                }
            }
        }
    }

    fun selectFilter(filter: ConsoleFilter) {
        _state.update { it.copy(selectedFilter = filter) }
    }

    fun toggleAutoScroll() {
        _state.update { it.copy(autoScrollEnabled = !it.autoScrollEnabled) }
    }

    fun toggleConsoleExpanded() {
        _state.update { it.copy(isConsoleExpanded = !it.isConsoleExpanded) }
    }

    fun setMaxAutoFixRetries(limit: Int) {
        _state.update { it.copy(maxAutoFixRetries = limit.coerceIn(1, 5)) }
    }

    fun runSamplePipeline(simulateError: Boolean = false) {
        if (_state.value.isPipelineRunning) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isPipelineRunning = true,
                    pinnedError = null,
                    readyArtifact = null,
                    stages = ActionsState.defaultStages(),
                    statusBanner = "Pipeline started..."
                )
            }

            // Stage 1: Code Gen
            updateStage(1, PipelineStageStatus.RUNNING)
            emitLog("CODE", ":ai:codegen", "INFO", ConsoleFilter.CODE, "Generated ChatScreen.kt + LiquidGlassTopBar.kt diff.")
            emitLog("UI", ":ui:preview", "INFO", ConsoleFilter.UI_PREVIEW, "Captured layout snapshot: LiquidGlass TopBar v2.")
            delay(300)
            updateStage(1, PipelineStageStatus.SUCCESS)

            // Stage 2: Sync & Push
            updateStage(2, PipelineStageStatus.RUNNING)
            emitLog("GITHUB", ":git:push", "INFO", ConsoleFilter.BUILD_LOGS, "Committed 4 files to branch main (sync ready).")
            delay(300)
            updateStage(2, PipelineStageStatus.SUCCESS)

            // Stage 3: Compile & Build
            updateStage(3, PipelineStageStatus.RUNNING)
            emitLog("GRADLE", ":app:compileDebugKotlin", "INFO", ConsoleFilter.BUILD_LOGS, "Compiling 11 modules with Kotlin 2.1.20 + AGP 8.9.2...")
            delay(350)

            if (simulateError) {
                val errLine = "e: file://ChatScreen.kt:155:21 Unresolved reference 'SendIcon'."
                emitLog("GRADLE", ":app:compileDebugKotlin", "ERROR", ConsoleFilter.ERRORS, errLine)
                updateStage(3, PipelineStageStatus.ERROR)
                _state.update {
                    it.copy(
                        isPipelineRunning = false,
                        pinnedError = PinnedError(
                            fileName = "ChatScreen.kt",
                            lineNumber = 155,
                            message = "Unresolved reference 'SendIcon'.",
                            rawLog = errLine
                        ),
                        statusBanner = "Build failed — Error pinned at top. Tap Auto-Fix to patch & retry."
                    )
                }
                return@launch
            }

            emitLog("GRADLE", ":app:compileDebugKotlin", "SUCCESS", ConsoleFilter.BUILD_LOGS, "All 11 modules compiled cleanly.")
            updateStage(3, PipelineStageStatus.SUCCESS)

            // Stage 4: Package & Sign
            updateStage(4, PipelineStageStatus.RUNNING)
            emitLog("GRADLE", ":app:packageDebug", "INFO", ConsoleFilter.BUILD_LOGS, "Packaging universal APK (arm64-v8a, armeabi-v7a, x86_64)...")
            delay(300)

            val sha = computeSha256("vg-ai-studio-debug-${System.currentTimeMillis()}")
            val artifact = BuildArtifact(
                fileName = "vg-ai-studio-debug.apk",
                format = "APK",
                sizeBytes = 24L * 1024L * 1024L,
                sha256Checksum = sha,
                localPath = File(context.filesDir, "exports/vg-ai-studio-debug.apk").absolutePath
            )
            emitLog("SIGNER", ":app:assembleDebug", "SUCCESS", ConsoleFilter.BUILD_LOGS, "Artifact ready: ${artifact.fileName} (SHA-256: ${sha.take(16)}…)")
            updateStage(4, PipelineStageStatus.SUCCESS)

            _state.update {
                it.copy(
                    isPipelineRunning = false,
                    readyArtifact = artifact,
                    statusBanner = "Build completed successfully! Artifact ready."
                )
            }
        }
    }

    fun triggerAutoFix() {
        val error = _state.value.pinnedError ?: return
        val currentRetry = _state.value.autoFixRetryCount
        if (currentRetry >= _state.value.maxAutoFixRetries) {
            _state.update {
                it.copy(statusBanner = "Max Auto-Fix retries (${it.maxAutoFixRetries}) reached.")
            }
            return
        }

        viewModelScope.launch {
            val nextRetry = currentRetry + 1
            _state.update {
                it.copy(
                    autoFixRetryCount = nextRetry,
                    statusBanner = "Auto-Fix #$nextRetry/${it.maxAutoFixRetries}: Sending ${error.fileName}:${error.lineNumber} to AI Router..."
                )
            }
            emitLog(
                source = "AI_ROUTER",
                taskName = ":autofix:retry$nextRetry",
                level = "WARN",
                category = ConsoleFilter.CODE,
                message = "Auto-Fix patched ${error.fileName}:${error.lineNumber} (${error.message}). Retrying pipeline..."
            )
            delay(300)
            runSamplePipeline(simulateError = false)
        }
    }

    fun copyLogsToClipboard() {
        val text = buildLogText()
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("VG Build Logs", text))
        _state.update { it.copy(statusBanner = "Copied ${it.logs.size} log lines to clipboard.") }
    }

    fun exportLogsToFile(extension: String = "log") {
        val exportDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(exportDir, "vg_actions_${System.currentTimeMillis()}.$extension")
        runCatching {
            file.writeText(buildLogText())
        }.onSuccess {
            _state.update { it.copy(statusBanner = "Exported logs to ${file.name}") }
        }.onFailure { ex ->
            _state.update { it.copy(statusBanner = "Export failed: ${ex.message}") }
        }
    }

    fun shareArtifactText(artifact: BuildArtifact) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "VG AI Studio Build Ready\nFile: ${artifact.fileName}\nSize: ${artifact.sizeBytes / (1024 * 1024)} MB\nSHA-256: ${artifact.sha256Checksum}"
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share Artifact").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            _state.update { it.copy(statusBanner = "Share sheet unavailable.") }
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            buildLogDao.clearLogs()
            _state.update {
                it.copy(
                    logs = emptyList(),
                    pinnedError = null,
                    readyArtifact = null,
                    autoFixRetryCount = 0,
                    stages = ActionsState.defaultStages(),
                    statusBanner = "Console cleared."
                )
            }
        }
    }

    private fun updateStage(index: Int, status: PipelineStageStatus) {
        _state.update { s ->
            s.copy(
                stages = s.stages.map { stage ->
                    if (stage.index == index) stage.copy(status = status) else stage
                }
            )
        }
    }

    private suspend fun emitLog(
        source: String,
        taskName: String,
        level: String,
        category: ConsoleFilter,
        message: String
    ) {
        val now = System.currentTimeMillis()
        val id = buildLogDao.insertLog(
            BuildLogEntity(
                taskName = taskName,
                level = level,
                message = message,
                source = source,
                timestamp = now
            )
        )
        val line = ConsoleLogLine(
            id = id,
            timestampLabel = timeFormat.format(Date(now)),
            level = level,
            category = category,
            source = source,
            taskName = taskName,
            message = message
        )
        _state.update { it.copy(logs = it.logs + line) }
    }

    private fun classifyCategory(source: String, level: String, message: String): ConsoleFilter {
        return when {
            level == "ERROR" -> ConsoleFilter.ERRORS
            source.contains("UI", ignoreCase = true) || message.contains("snapshot", ignoreCase = true) -> ConsoleFilter.UI_PREVIEW
            source.contains("CODE", ignoreCase = true) || source.contains("AI", ignoreCase = true) -> ConsoleFilter.CODE
            else -> ConsoleFilter.BUILD_LOGS
        }
    }

    private fun buildLogText(): String =
        _state.value.logs.joinToString("\n") { line ->
            "[${line.timestampLabel}] [${line.source}] ${line.taskName} (${line.level}): ${line.message}"
        }

    private fun computeSha256(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(seed.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
