package com.vg.aistudio.feature.settings.firebase

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.components.GlowingActionButton
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgConsoleTextStyle
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgCyan
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class FirebaseEcosystemUiState(
    val config: FirebaseWorkspaceConfig,
    val rawInput: String = "",
    val gcpProjectDraft: String = config.gcpProjectId,
    val gcpRegionDraft: String = config.gcpRegion,
    val validation: FirebaseValidationResult? = null,
    val guide: FirebaseInjectionGuide? = null,
    val statusMessage: String? = null
)

@HiltViewModel
class FirebaseEcosystemViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val manager: FirebaseWorkspaceManager,
    private val injector: FirebaseInjectorAssistant
) : ViewModel() {

    private val _state = MutableStateFlow(
        FirebaseEcosystemUiState(config = manager.loadConfig())
    )
    val state: StateFlow<FirebaseEcosystemUiState> = _state.asStateFlow()

    fun updateRawInput(text: String) {
        _state.update { it.copy(rawInput = text) }
    }

    fun loadConfigFromFile(uri: Uri) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text.isNullOrBlank()) {
            _state.update { it.copy(statusMessage = "Unable to read selected file.") }
            return
        }
        _state.update { it.copy(rawInput = text) }
        validateAndGenerate(text)
    }

    fun validateAndGenerate(inputOverride: String? = null) {
        val input = inputOverride ?: _state.value.rawInput
        val result = manager.validateInput(input)
        val guide = if (result.isValid) injector.generateGuide(result) else null

        if (result.isValid) {
            if (result.inputType == "google-services.json") {
                manager.saveFirebaseConfigJson(input)
            } else if (!result.databaseUrl.isNullOrBlank()) {
                manager.saveFirebaseDatabaseUrl(result.databaseUrl)
            }
        }

        _state.update {
            it.copy(
                config = manager.loadConfig(),
                validation = result,
                guide = guide,
                statusMessage = if (result.isValid) "Validated & saved encrypted in Keystore Vault." else "Validation failed — check errors below."
            )
        }
    }

    fun clearSavedConfig() {
        manager.clearFirebaseConfig()
        _state.update {
            it.copy(
                config = manager.loadConfig(),
                rawInput = "",
                validation = null,
                guide = null,
                statusMessage = "Firebase config cleared from local vault."
            )
        }
    }

    fun toggleCloudSync(enabled: Boolean) {
        manager.setCloudSyncEnabled(enabled)
        _state.update { it.copy(config = manager.loadConfig()) }
    }

    fun toggleStorage(enabled: Boolean) {
        manager.setStorageEnabled(enabled)
        _state.update { it.copy(config = manager.loadConfig()) }
    }

    fun toggleAppCheck(enabled: Boolean) {
        manager.setAppCheckEnabled(enabled)
        _state.update { it.copy(config = manager.loadConfig()) }
    }

    fun updateGcpProject(value: String) {
        _state.update { it.copy(gcpProjectDraft = value) }
    }

    fun updateGcpRegion(value: String) {
        _state.update { it.copy(gcpRegionDraft = value) }
    }

    fun saveGcpConfig() {
        val s = _state.value
        manager.saveGcpConfig(s.gcpProjectDraft, s.gcpRegionDraft)
        _state.update {
            it.copy(
                config = manager.loadConfig(),
                statusMessage = "Google Cloud / Cloud Run config saved encrypted."
            )
        }
    }

    fun toggleDevTools(enabled: Boolean) {
        manager.setDevToolsEnabled(enabled)
        _state.update { it.copy(config = manager.loadConfig()) }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        _state.update { it.copy(statusMessage = "Copied $label to clipboard.") }
    }
}

@Composable
fun FirebaseEcosystemScreen(
    onBack: () -> Unit,
    onOpenAiProviders: () -> Unit = {},
    viewModel: FirebaseEcosystemViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current

    val jsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.loadConfigFromFile(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Firebase & Google Ecosystem", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                    Text("Zero sign-up • Encrypted local vault", style = MaterialTheme.typography.labelSmall, color = VgEmerald)
                }
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Text(msg, style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
        }

        // 1. VG AI Studio Anonymous Workspace Card (NO LOGIN)
        item {
            LiquidGlassCard(borderColor = VgEmerald.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Anonymous Workspace (No Login)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    VgStatusChip(label = state.config.deviceWorkspaceId, color = VgEmerald)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Optional cloud sync using your device workspace ID or your own Firebase config. Never requires Google Sign-In.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cloud Sync (Firestore / RTDB)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Themes, presets, build summaries & metadata", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Switch(checked = state.config.isCloudSyncEnabled, onCheckedChange = viewModel::toggleCloudSync)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Firebase Storage", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Optional artifact & backup storage", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Switch(checked = state.config.isStorageEnabled, onCheckedChange = viewModel::toggleStorage)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Firebase App Check", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Protect endpoints from unauthorized abuse", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Switch(checked = state.config.isAppCheckEnabled, onCheckedChange = viewModel::toggleAppCheck)
                }
            }
        }

        // 2. Target-App Firebase Injector Assistant
        item {
            LiquidGlassCard {
                Text("Target-App Firebase Injector Assistant", style = MaterialTheme.typography.titleMedium, color = palette.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Drop google-services.json or paste a Firebase DB URL to validate, get Gradle deps, Security Rules, and Hindi setup steps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.rawInput,
                    onValueChange = viewModel::updateRawInput,
                    placeholder = { Text("Paste google-services.json or https://...firebasedatabase.app") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { jsonPicker.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Text(" Pick JSON")
                    }
                    GlowingActionButton(
                        text = "Validate",
                        onClick = { viewModel.validateAndGenerate() },
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.config.hasSavedConfig) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = viewModel::clearSavedConfig) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = VgCoral)
                        Text(" Clear Saved Config")
                    }
                }
            }
        }

        state.validation?.let { valRes ->
            item {
                LiquidGlassCard(borderColor = if (valRes.isValid) VgEmerald else VgCoral) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Validation: ${valRes.inputType}", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        VgStatusChip(
                            label = if (valRes.isValid) "VALID" else "INVALID",
                            color = if (valRes.isValid) VgEmerald else VgCoral
                        )
                    }
                    valRes.projectId?.let { Text("Project ID: $it", style = MaterialTheme.typography.labelSmall, color = VgEmerald) }
                    valRes.packageName?.let { Text("Package: $it", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary) }
                    valRes.databaseUrl?.let { Text("DB URL: $it", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary) }
                    valRes.errors.forEach { err ->
                        Text("• $err", style = MaterialTheme.typography.labelSmall, color = VgCoral)
                    }
                    valRes.warnings.forEach { warn ->
                        Text("⚠ $warn", style = MaterialTheme.typography.labelSmall, color = VgAmber)
                    }
                }
            }
        }

        state.guide?.let { guide ->
            item {
                LiquidGlassCard {
                    Text("Setup Checklist (Hindi)", style = MaterialTheme.typography.titleMedium, color = palette.accent)
                    Spacer(modifier = Modifier.height(6.dp))
                    guide.hindiChecklist.forEach { step ->
                        Text(step, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SnippetBlock(
                        title = "Gradle Dependencies (${guide.placementPath})",
                        code = guide.gradleSnippet,
                        onCopy = { viewModel.copyToClipboard("Gradle Snippet", guide.gradleSnippet) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SnippetBlock(
                        title = "Firestore Security Rules",
                        code = guide.firestoreRulesTemplate,
                        onCopy = { viewModel.copyToClipboard("Firestore Rules", guide.firestoreRulesTemplate) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SnippetBlock(
                        title = "Storage Security Rules",
                        code = guide.storageRulesTemplate,
                        onCopy = { viewModel.copyToClipboard("Storage Rules", guide.storageRulesTemplate) }
                    )
                }
            }
        }

        // 3. Separate Google Cloud & Ecosystem Plugin Cards
        item {
            Text("Google Cloud & Ecosystem Plugins", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        }

        // Card A: Google Cloud / Cloud Run
        item {
            LiquidGlassCard(borderColor = VgCyan.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Cloud, contentDescription = null, tint = VgCyan)
                    Text("Google Cloud / Cloud Run", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Deploy web apps & APIs to Cloud Run. Stored encrypted locally.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.gcpProjectDraft,
                    onValueChange = viewModel::updateGcpProject,
                    label = { Text("GCP Project ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.gcpRegionDraft,
                    onValueChange = viewModel::updateGcpRegion,
                    label = { Text("Preferred Region (e.g. us-east1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = viewModel::saveGcpConfig, modifier = Modifier.fillMaxWidth()) {
                    Text("Save Cloud Run Config")
                }
            }
        }

        // Card B: Gemini API / Google AI Studio
        item {
            LiquidGlassCard(borderColor = VgEmerald.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VgEmerald)
                        Text("Gemini API / Google AI Studio", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    VgStatusChip(
                        label = if (state.config.isGeminiKeySet) "Key Set" else "Missing",
                        color = if (state.config.isGeminiKeySet) VgEmerald else VgAmber
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("AI reasoning & multimodal coding powered via your encrypted API key.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onOpenAiProviders, modifier = Modifier.fillMaxWidth()) {
                    Text("Manage Key in AI API Keys & Providers")
                }
            }
        }

        // Card C: Chrome DevTools
        item {
            LiquidGlassCard(borderColor = VgAmber.copy(alpha = 0.45f)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, tint = VgAmber)
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text("Chrome DevTools", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Web debugging, DOM audit & performance notes", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Switch(checked = state.config.isDevToolsEnabled, onCheckedChange = viewModel::toggleDevTools)
                }
            }
        }

        // Security reminder banner
        item {
            LiquidGlassCard(borderColor = VgCoral.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = VgCoral)
                    Text(
                        "All API keys, PATs, and Firebase JSON configs stay encrypted in Android Keystore and are NEVER committed to public GitHub repos.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun SnippetBlock(
    title: String,
    code: String,
    onCopy: () -> Unit
) {
    val palette = LocalVgPalette.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = palette.primary)
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.accent)
            }
        }
        Text(code, style = VgConsoleTextStyle, color = palette.textSecondary)
    }
}
