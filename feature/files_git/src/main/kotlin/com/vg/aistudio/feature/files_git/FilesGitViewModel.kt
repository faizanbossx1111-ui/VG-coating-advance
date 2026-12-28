package com.vg.aistudio.feature.files_git

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vg.aistudio.core.database.dao.BookmarkDao
import com.vg.aistudio.core.database.entity.PathBookmarkEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FilesGitTab(val label: String) {
    DROP_SCAN("Drop & Scan"),
    DIFF_PATCH("Diff & Patch"),
    SECURITY("Security Guard"),
    GIT("Git & CI")
}

data class FilesGitUiState(
    val selectedTab: FilesGitTab = FilesGitTab.DROP_SCAN,
    val pathInput: String = "",
    val attachments: List<AttachedFileItem> = emptyList(),
    val bookmarks: List<PathBookmarkEntity> = emptyList(),
    val scanResult: ProjectScanResult? = null,
    val isScanning: Boolean = false,
    val activePatch: PatchProposal? = null,
    val computedSha256: String = "",
    val expectedSha256: String = "",
    val shaVerifyMatch: Boolean? = null,
    val statusMessage: String? = null
)

@HiltViewModel
class FilesGitViewModel @Inject constructor(
    private val scannerEngine: ProjectScannerEngine,
    private val patchDiffEngine: PatchDiffEngine,
    val securityHardener: AppSecurityHardener,
    private val bookmarkDao: BookmarkDao
) : ViewModel() {

    private val _state = MutableStateFlow(
        FilesGitUiState(activePatch = buildSamplePatch())
    )
    val state: StateFlow<FilesGitUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            bookmarkDao.observeBookmarks().collect { items ->
                _state.update { it.copy(bookmarks = items) }
            }
        }
    }

    fun selectTab(tab: FilesGitTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun updatePathInput(value: String) {
        _state.update { it.copy(pathInput = value) }
    }

    fun attachFile(uri: Uri) {
        viewModelScope.launch {
            val item = scannerEngine.inspectAttachment(uri)
            _state.update {
                it.copy(
                    attachments = listOf(item) + it.attachments,
                    statusMessage = "Attached ${item.name} (${item.category.displayName})"
                )
            }
        }
    }

    fun removeAttachment(id: String) {
        _state.update { it.copy(attachments = it.attachments.filterNot { f -> f.id == id }) }
    }

    fun scanPath() {
        val raw = _state.value.pathInput.trim()
        viewModelScope.launch {
            _state.update { it.copy(isScanning = true, statusMessage = "Scanning project path...") }
            val result = scannerEngine.scanProjectPath(raw)
            if (result.error == null) {
                bookmarkDao.upsertBookmark(
                    PathBookmarkEntity(
                        label = raw.substringAfterLast('/').ifBlank { raw },
                        absolutePath = result.rootPath,
                        type = "LOCAL_DIR",
                        lastScannedAt = System.currentTimeMillis()
                    )
                )
            }
            _state.update {
                it.copy(
                    isScanning = false,
                    scanResult = result,
                    statusMessage = result.error ?: "Indexed ${result.totalFiles} files (${result.frameworksDetected.joinToString(", ")})"
                )
            }
        }
    }

    fun applyActivePatch() {
        val patch = _state.value.activePatch ?: return
        viewModelScope.launch {
            val result = patchDiffEngine.applyPatch(patch)
            result.onSuccess { applied ->
                _state.update {
                    it.copy(
                        activePatch = applied,
                        statusMessage = "Patch applied safely. Backup saved."
                    )
                }
            }.onFailure { ex ->
                _state.update { it.copy(statusMessage = "Apply preview only (${ex.message ?: "path not writable"})") }
            }
        }
    }

    fun revertActivePatch() {
        val patch = _state.value.activePatch ?: return
        viewModelScope.launch {
            val result = patchDiffEngine.revertPatch(patch)
            result.onSuccess { reverted ->
                _state.update {
                    it.copy(
                        activePatch = reverted,
                        statusMessage = "Reverted to original snapshot."
                    )
                }
            }.onFailure { ex ->
                _state.update { it.copy(statusMessage = "Revert failed: ${ex.message}") }
            }
        }
    }

    fun exportModifiedZip() {
        viewModelScope.launch {
            val src = _state.value.scanResult?.rootPath ?: _state.value.pathInput
            val result = scannerEngine.exportToZip(src)
            result.onSuccess { zip ->
                _state.update { it.copy(statusMessage = "Exported ZIP: ${zip.name} (${zip.length()} bytes)") }
            }.onFailure { ex ->
                _state.update { it.copy(statusMessage = "ZIP export failed: ${ex.message}") }
            }
        }
    }

    fun computeFingerprintFromFile(uri: Uri) {
        viewModelScope.launch {
            val sha = runCatching { scannerEngine.computeSha256(uri) }.getOrDefault("")
            val match = if (_state.value.expectedSha256.isNotBlank()) {
                securityHardener.verifyFingerprint(sha, _state.value.expectedSha256)
            } else {
                null
            }
            _state.update {
                it.copy(
                    computedSha256 = sha,
                    shaVerifyMatch = match,
                    statusMessage = if (sha.isNotBlank()) "SHA-256 fingerprint generated." else "Could not hash file."
                )
            }
        }
    }

    fun updateExpectedSha256(value: String) {
        val match = if (_state.value.computedSha256.isNotBlank() && value.isNotBlank()) {
            securityHardener.verifyFingerprint(_state.value.computedSha256, value)
        } else {
            null
        }
        _state.update { it.copy(expectedSha256 = value, shaVerifyMatch = match) }
    }

    private fun buildSamplePatch(): PatchProposal {
        val original = """
            fun buildReleaseConfig() {
                val isDebug = true
                val enableShrink = false
            }
        """.trimIndent()
        val modified = """
            fun buildReleaseConfig() {
                val isDebug = false
                val enableShrink = true
                val verifySha256 = true
            }
        """.trimIndent()
        return PatchProposal(
            fileName = "ReleaseConfig.kt",
            absolutePath = "/data/user/0/com.vg.aistudio/files/sample_patch/ReleaseConfig.kt",
            originalContent = original,
            modifiedContent = modified,
            diffLines = patchDiffEngine.buildUnifiedDiff(original, modified)
        )
    }
}
