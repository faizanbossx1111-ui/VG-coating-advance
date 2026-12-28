package com.vg.aistudio.feature.models.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vg.aistudio.core.database.dao.LocalModelDao
import com.vg.aistudio.core.database.entity.LocalModelEntity
import com.vg.aistudio.core.designsystem.components.GlowingActionButton
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import com.vg.aistudio.feature.models.local.DefaultLocalInferenceEngine
import com.vg.aistudio.feature.models.local.FlashProgress
import com.vg.aistudio.feature.models.local.LocalModelFlasher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LocalModelsUiStatus(
    val isFlashing: Boolean = false,
    val progress: Float = 0f,
    val message: String? = null,
    val warning: String? = null,
    val error: String? = null
)

@HiltViewModel
class LocalModelsViewModel @Inject constructor(
    private val localModelDao: LocalModelDao,
    private val flasher: LocalModelFlasher,
    private val inferenceEngine: DefaultLocalInferenceEngine
) : ViewModel() {

    val models: StateFlow<List<LocalModelEntity>> = localModelDao.observeModels().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _status = MutableStateFlow(LocalModelsUiStatus())
    val status: StateFlow<LocalModelsUiStatus> = _status.asStateFlow()

    val hardwareInfo = inferenceEngine.detectHardwareSupport("GGUF")

    fun flashModelUri(uri: Uri) {
        viewModelScope.launch {
            flasher.flashModel(uri).collect { event ->
                when (event) {
                    is FlashProgress.Preparing -> _status.value = LocalModelsUiStatus(
                        isFlashing = true,
                        progress = 0.05f,
                        message = "Preparing ${event.fileName}...",
                        warning = event.warning
                    )
                    is FlashProgress.Copying -> _status.value = LocalModelsUiStatus(
                        isFlashing = true,
                        progress = event.progress,
                        message = "Flashing ${event.fileName} (${(event.progress * 100).toInt()}%)...",
                        warning = _status.value.warning
                    )
                    is FlashProgress.Completed -> _status.value = LocalModelsUiStatus(
                        isFlashing = false,
                        progress = 1f,
                        message = "Verified & flashed ${event.model.name}.${event.model.format.lowercase()} (SHA-256: ${event.model.sha256Hash.take(12)}…)",
                        warning = event.warning
                    )
                    is FlashProgress.Failed -> _status.value = LocalModelsUiStatus(
                        isFlashing = false,
                        error = event.error
                    )
                }
            }
        }
    }

    fun activateModel(model: LocalModelEntity) {
        viewModelScope.launch {
            localModelDao.setActiveModel(model.id)
            val result = inferenceEngine.loadModel(model)
            _status.value = LocalModelsUiStatus(message = result.getOrNull())
        }
    }

    fun unloadAllModels() {
        viewModelScope.launch {
            localModelDao.clearActiveModels()
            inferenceEngine.unloadModel()
            _status.value = LocalModelsUiStatus(message = "Local model unloaded. RAM released.")
        }
    }

    fun deleteModel(model: LocalModelEntity) {
        viewModelScope.launch {
            if (model.isActive) inferenceEngine.unloadModel()
            flasher.deleteModel(model)
            _status.value = LocalModelsUiStatus(message = "Deleted ${model.name} and freed storage.")
        }
    }
}

@Composable
fun LocalModelsScreen(
    onBack: () -> Unit,
    viewModel: LocalModelsViewModel = hiltViewModel()
) {
    val models by viewModel.models.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.flashModelUri(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Column {
                Text("Local Model Flasher", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Text("Import .gguf, .bin, .task, .tflite, .onnx, .zip", style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LiquidGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Device Runtime Check", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                VgStatusChip(
                    label = viewModel.hardwareInfo.primaryAbi,
                    color = if (viewModel.hardwareInfo.isRuntimeBundled) VgEmerald else VgAmber
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "RAM: ${viewModel.hardwareInfo.availableRamMb} MB free / ${viewModel.hardwareInfo.totalRamMb} MB total",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = viewModel.hardwareInfo.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        GlowingActionButton(
            text = if (status.isFlashing) "Flashing Model..." else "Import / Flash Model File",
            onClick = { if (!status.isFlashing) filePicker.launch(arrayOf("*/*")) },
            icon = Icons.Rounded.UploadFile,
            modifier = Modifier.fillMaxWidth()
        )

        if (status.isFlashing) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { status.progress },
                modifier = Modifier.fillMaxWidth()
            )
        }

        status.warning?.let { warn ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(warn, style = MaterialTheme.typography.labelSmall, color = VgAmber)
        }
        status.error?.let { err ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(err, style = MaterialTheme.typography.labelSmall, color = VgCoral)
        }
        status.message?.let { msg ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(msg, style = MaterialTheme.typography.labelSmall, color = VgEmerald)
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Flashed Model Registry (${models.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            if (models.any { it.isActive }) {
                OutlinedButton(onClick = viewModel::unloadAllModels) { Text("Unload Active") }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (models.isEmpty()) {
                item {
                    LiquidGlassCard {
                        Text(
                            text = "No local models flashed yet. Tap 'Import / Flash Model File' to register an offline model.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                items(models, key = { it.id }) { model ->
                    val sizeMb = model.sizeBytes / (1024L * 1024L)
                    LiquidGlassCard(
                        borderColor = if (model.isActive) VgEmerald else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Memory, contentDescription = null, tint = if (model.isActive) VgEmerald else palette.primary)
                                Column {
                                    Text(model.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "${model.format} • ${sizeMb} MB • Quant: ${model.quantization} • ${model.recommendedRamTier}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                    if (model.sha256Hash.isNotBlank()) {
                                        Text(
                                            text = "SHA-256: ${model.sha256Hash.take(16)}…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                            }
                            if (model.isActive) {
                                VgStatusChip(label = "ACTIVE", color = VgEmerald)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.activateModel(model) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Text(if (model.isActive) " Loaded" else " Activate")
                            }
                            OutlinedButton(onClick = { viewModel.deleteModel(model) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                                Text(" Delete")
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}
