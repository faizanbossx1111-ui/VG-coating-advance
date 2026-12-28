package com.vg.aistudio.feature.files_git

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Generates line-by-line visual diffs, applies direct patches with automatic backup snapshots,
 * and supports one-tap revert.
 */
@Singleton
class PatchDiffEngine @Inject constructor(
    private val scannerEngine: ProjectScannerEngine
) {
    fun buildUnifiedDiff(original: String, modified: String): List<DiffLine> {
        val oldLines = original.lines()
        val newLines = modified.lines()
        val maxLen = maxOf(oldLines.size, newLines.size)
        val result = mutableListOf<DiffLine>()

        for (i in 0 until maxLen) {
            val oldLine = oldLines.getOrNull(i)
            val newLine = newLines.getOrNull(i)
            when {
                oldLine == newLine && oldLine != null -> {
                    result.add(DiffLine(lineNumber = i + 1, type = DiffLineType.CONTEXT, text = oldLine))
                }
                else -> {
                    if (oldLine != null) {
                        result.add(DiffLine(lineNumber = i + 1, type = DiffLineType.REMOVED, text = oldLine))
                    }
                    if (newLine != null) {
                        result.add(DiffLine(lineNumber = i + 1, type = DiffLineType.ADDED, text = newLine))
                    }
                }
            }
        }
        return result
    }

    suspend fun applyPatch(proposal: PatchProposal): Result<PatchProposal> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(proposal.absolutePath)
            val backup = if (target.exists()) scannerEngine.createBackupSnapshot(target) else null
            target.parentFile?.mkdirs()
            target.writeText(proposal.modifiedContent)
            proposal.copy(backupPath = backup, isApplied = true)
        }
    }

    suspend fun revertPatch(proposal: PatchProposal): Result<PatchProposal> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(proposal.absolutePath)
            val backupFile = proposal.backupPath?.let { File(it) }
            if (backupFile != null && backupFile.exists()) {
                backupFile.copyTo(target, overwrite = true)
            } else {
                target.writeText(proposal.originalContent)
            }
            proposal.copy(isApplied = false)
        }
    }
}
