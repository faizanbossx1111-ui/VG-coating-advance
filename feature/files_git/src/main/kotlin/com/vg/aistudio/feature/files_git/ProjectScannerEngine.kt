package com.vg.aistudio.feature.files_git

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Universal file inspector, path-based project scanner, backup snapshot creator,
 * and modified project ZIP exporter.
 */
@Singleton
class ProjectScannerEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val backupsRoot: File
        get() = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }

    private val exportsRoot: File
        get() = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }

    suspend fun inspectAttachment(uri: Uri): AttachedFileItem = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var name = "attachment_${System.currentTimeMillis()}"
        var size = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nIdx >= 0 && !cursor.isNull(nIdx)) name = cursor.getString(nIdx)
                if (sIdx >= 0 && !cursor.isNull(sIdx)) size = cursor.getLong(sIdx)
            }
        }

        val ext = name.substringAfterLast('.', "").lowercase()
        val category = classifyCategory(name, ext)
        val sha = runCatching { computeSha256(uri).take(12) }.getOrDefault("")

        AttachedFileItem(
            id = UUID.randomUUID().toString(),
            name = name,
            uriString = uri.toString(),
            sizeBytes = size,
            category = category,
            extension = ext,
            sha256Prefix = sha
        )
    }

    fun classifyCategory(fileName: String, ext: String): AttachmentCategory {
        val lower = fileName.lowercase()
        return when {
            lower == "google-services.json" || lower == "androidmanifest.xml" || lower == ".env" ->
                AttachmentCategory.CONFIG
            ext in AttachmentCategory.ANDROID_PACKAGE.extensions -> AttachmentCategory.ANDROID_PACKAGE
            ext in AttachmentCategory.ARCHIVE.extensions || lower.endsWith(".tar.gz") -> AttachmentCategory.ARCHIVE
            ext in AttachmentCategory.MEDIA.extensions -> AttachmentCategory.MEDIA
            ext in AttachmentCategory.CONFIG.extensions -> AttachmentCategory.CONFIG
            else -> AttachmentCategory.SOURCE_CODE
        }
    }

    suspend fun scanProjectPath(rawPath: String): ProjectScanResult = withContext(Dispatchers.IO) {
        val cleaned = rawPath.trim()
        if (cleaned.isEmpty()) {
            return@withContext ProjectScanResult(
                rootPath = "",
                totalFiles = 0,
                frameworksDetected = emptyList(),
                buildScripts = emptyList(),
                keyFiles = emptyList(),
                error = "Path is empty. Paste a valid folder or file path."
            )
        }

        val root = File(cleaned)
        if (!root.exists()) {
            return@withContext ProjectScanResult(
                rootPath = cleaned,
                totalFiles = 0,
                frameworksDetected = emptyList(),
                buildScripts = emptyList(),
                keyFiles = emptyList(),
                error = "Path not found or inaccessible: $cleaned"
            )
        }

        val allFiles = if (root.isFile) {
            listOf(root)
        } else {
            root.walkTopDown()
                .maxDepth(4)
                .filter { it.isFile && !it.path.contains("/.git/") && !it.path.contains("/build/") }
                .take(400)
                .toList()
        }

        val names = allFiles.map { it.name.lowercase() }.toSet()
        val exts = allFiles.map { it.extension.lowercase() }.toSet()

        val frameworks = buildList {
            if ("build.gradle.kts" in names || "build.gradle" in names || "androidmanifest.xml" in names) add("Android / Gradle")
            if ("pubspec.yaml" in names) add("Flutter / Dart")
            if ("package.json" in names || "ts" in exts || "js" in exts || "html" in exts) add("Web / React / JS")
            if ("requirements.txt" in names || "pyproject.toml" in names || "py" in exts) add("Python")
            if ("cmakelists.txt" in names || "cpp" in exts || "c" in exts) add("C / C++")
        }.ifEmpty { listOf("Generic Project") }

        val buildScriptNames = setOf(
            "build.gradle", "build.gradle.kts", "settings.gradle", "settings.gradle.kts",
            "cmakelists.txt", "package.json", "pubspec.yaml", "pyproject.toml", "makefile"
        )
        val buildScripts = allFiles
            .filter { it.name.lowercase() in buildScriptNames }
            .map { it.relativeToOrSelf(root).path }
            .take(12)

        val keyFiles = allFiles
            .filter {
                it.extension.lowercase() in setOf("kt", "java", "py", "cpp", "js", "ts", "xml", "json", "yaml")
            }
            .map { it.relativeToOrSelf(root).path }
            .take(20)

        ProjectScanResult(
            rootPath = root.absolutePath,
            totalFiles = allFiles.size,
            frameworksDetected = frameworks,
            buildScripts = buildScripts,
            keyFiles = keyFiles
        )
    }

    suspend fun createBackupSnapshot(targetFile: File): String? = withContext(Dispatchers.IO) {
        if (!targetFile.exists() || !targetFile.isFile) return@withContext null
        runCatching {
            val backupFile = File(backupsRoot, "${System.currentTimeMillis()}_${targetFile.name}.bak")
            targetFile.copyTo(backupFile, overwrite = true)
            backupFile.absolutePath
        }.getOrNull()
    }

    suspend fun exportToZip(sourcePath: String, outputName: String = "vg_modified_export"): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = File(sourcePath)
                val zipFile = File(exportsRoot, "${outputName}_${System.currentTimeMillis()}.zip")
                ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                    if (src.exists() && src.isFile) {
                        addFileToZip(zos, src, src.name)
                    } else if (src.exists() && src.isDirectory) {
                        src.walkTopDown()
                            .maxDepth(4)
                            .filter { it.isFile && !it.path.contains("/.git/") && !it.path.contains("/build/") }
                            .take(250)
                            .forEach { f ->
                                val rel = f.relativeTo(src).path
                                addFileToZip(zos, f, rel)
                            }
                    } else {
                        // Create a clean demo patch bundle if no local path is mounted
                        val entry = ZipEntry("PATCH_SUMMARY.txt")
                        zos.putNextEntry(entry)
                        zos.write("VG AI Studio Export Bundle\nGenerated at: ${System.currentTimeMillis()}\n".toByteArray())
                        zos.closeEntry()
                    }
                }
                zipFile
            }
        }

    suspend fun computeSha256(uri: Uri): String = withContext(Dispatchers.IO) {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        context.contentResolver.openInputStream(uri)?.use { input ->
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString(":") { "%02X".format(it) }
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryName: String) {
        FileInputStream(file).use { fis ->
            zos.putNextEntry(ZipEntry(entryName))
            fis.copyTo(zos)
            zos.closeEntry()
        }
    }
}
