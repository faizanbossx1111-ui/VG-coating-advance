package com.vg.aistudio.feature.models.local

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import com.vg.aistudio.core.database.dao.LocalModelDao
import com.vg.aistudio.core.database.entity.LocalModelEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface FlashProgress {
    data class Preparing(val fileName: String, val warning: String?) : FlashProgress
    data class Copying(val fileName: String, val progress: Float, val bytesCopied: Long, val totalBytes: Long) : FlashProgress
    data class Completed(val model: LocalModelEntity, val warning: String?) : FlashProgress
    data class Failed(val error: String) : FlashProgress
}

/**
 * Copies/flashes user-selected local model files (.gguf, .bin, .task, .tflite, .onnx, .zip)
 * into app-private models storage with live progress, SHA-256 verification, and RAM/storage checks.
 */
@Singleton
class LocalModelFlasher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val localModelDao: LocalModelDao
) {
    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }

    fun flashModel(uri: Uri): Flow<FlashProgress> = flow {
        val resolver = context.contentResolver
        var displayName = "local_model_${System.currentTimeMillis()}.bin"
        var totalBytes = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) displayName = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) totalBytes = cursor.getLong(sizeIdx)
            }
        }

        val format = displayName.substringAfterLast('.', "bin").uppercase()
        val warning = buildCompatibilityWarning(totalBytes)
        emit(FlashProgress.Preparing(displayName, warning))

        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(modelsDir, "${System.currentTimeMillis()}_$safeName")

        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var copied = 0L
            val buffer = ByteArray(1024 * 64)

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    var read: Int
                    var lastEmitPercent = -1
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        copied += read

                        val fraction = if (totalBytes > 0) (copied.toFloat() / totalBytes).coerceIn(0f, 1f) else 0.5f
                        val percent = (fraction * 100).toInt()
                        if (percent != lastEmitPercent) {
                            lastEmitPercent = percent
                            emit(FlashProgress.Copying(displayName, fraction, copied, totalBytes))
                        }
                    }
                    output.flush()
                }
            } ?: run {
                emit(FlashProgress.Failed("Unable to open selected file stream."))
                return@flow
            }

            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            val quant = detectQuantization(displayName)
            val ramTier = recommendedRamTier(copied)

            val entity = LocalModelEntity(
                id = UUID.randomUUID().toString(),
                name = displayName.substringBeforeLast('.'),
                format = format,
                filePath = destFile.absolutePath,
                sizeBytes = copied,
                quantization = quant,
                sha256Hash = sha256,
                recommendedRamTier = ramTier,
                isActive = false
            )
            localModelDao.upsertModel(entity)
            emit(FlashProgress.Completed(entity, warning))
        } catch (ex: Exception) {
            if (destFile.exists()) destFile.delete()
            emit(FlashProgress.Failed(ex.message ?: "Model flash failed"))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun deleteModel(model: LocalModelEntity) {
        runCatching {
            val file = File(model.filePath)
            if (file.exists()) file.delete()
        }
        localModelDao.deleteModel(model.id)
    }

    private fun buildCompatibilityWarning(sizeBytes: Long): String? {
        if (sizeBytes <= 0) return null
        val stat = StatFs(modelsDir.absolutePath)
        val freeStorage = stat.availableBlocksLong * stat.blockSizeLong
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val sizeMb = sizeBytes / (1024L * 1024L)
        val freeStorageMb = freeStorage / (1024L * 1024L)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)

        return when {
            sizeBytes > freeStorage -> "WARNING: Not enough storage ($freeStorageMb MB free, need $sizeMb MB)."
            sizeMb > (totalRamMb * 0.65) -> "WARNING: Model size ($sizeMb MB) may exceed safe RAM on this device ($totalRamMb MB total)."
            else -> null
        }
    }

    private fun detectQuantization(fileName: String): String {
        val upper = fileName.uppercase()
        return listOf("Q2_K", "Q3_K", "Q4_K_M", "Q4_K_S", "Q4_0", "Q5_K_M", "Q6_K", "Q8_0", "INT4", "INT8", "FP16")
            .firstOrNull { it in upper } ?: "AUTO"
    }

    private fun recommendedRamTier(sizeBytes: Long): String {
        val gb = sizeBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return when {
            gb < 0.8 -> "3 GB+ RAM"
            gb < 2.2 -> "4–6 GB RAM"
            gb < 4.5 -> "6–8 GB RAM"
            else -> "12 GB+ RAM"
        }
    }
}
