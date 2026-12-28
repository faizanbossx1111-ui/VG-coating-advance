package com.vg.aistudio.feature.models.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vg.aistudio.core.designsystem.components.GlowingActionButton
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import com.vg.aistudio.core.network.discovery.AiModelDiscoveryService
import com.vg.aistudio.core.network.model.AiModelCatalog
import com.vg.aistudio.core.network.model.AiProviderType
import com.vg.aistudio.core.security.SecureVault
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProviderUiConfig(
    val provider: AiProviderType,
    val vaultKey: String,
    val apiKey: String = "",
    val selectedModel: String = "",
    val customBaseUrl: String = "",
    val customModelName: String = "",
    val isTesting: Boolean = false,
    val testStatus: String? = null,
    val testSuccess: Boolean? = null
)

@HiltViewModel
class AiProvidersViewModel @Inject constructor(
    private val secureVault: SecureVault,
    private val discoveryService: AiModelDiscoveryService
) : ViewModel() {

    private val managedProviders = listOf(
        AiProviderType.GEMINI to SecureVault.KEY_GEMINI_API,
        AiProviderType.ANTHROPIC to SecureVault.KEY_ANTHROPIC_API,
        AiProviderType.DEEPSEEK to SecureVault.KEY_DEEPSEEK_API,
        AiProviderType.OPENAI to SecureVault.KEY_OPENAI_API,
        AiProviderType.OPENROUTER to SecureVault.KEY_OPENROUTER_API,
        AiProviderType.CUSTOM to SecureVault.KEY_CUSTOM_API
    )

    private val _providers = MutableStateFlow(loadInitial())
    val providers: StateFlow<List<ProviderUiConfig>> = _providers.asStateFlow()

    private fun loadInitial(): List<ProviderUiConfig> = managedProviders.map { (provider, keyName) ->
        val savedModel = when (provider) {
            AiProviderType.OPENROUTER -> secureVault.getSecret(SecureVault.KEY_OPENROUTER_MODEL_ID)
            AiProviderType.CUSTOM -> secureVault.getSecret(SecureVault.KEY_CUSTOM_MODEL_NAME)
            else -> secureVault.getSecret("${SecureVault.KEY_MODEL_PREFIX}${provider.name}")
        } ?: AiModelCatalog.modelsFor(provider).firstOrNull()?.id.orEmpty()

        ProviderUiConfig(
            provider = provider,
            vaultKey = keyName,
            apiKey = secureVault.getSecret(keyName).orEmpty(),
            selectedModel = savedModel,
            customBaseUrl = if (provider == AiProviderType.CUSTOM) {
                secureVault.getSecret(SecureVault.KEY_CUSTOM_BASE_URL).orEmpty()
            } else {
                ""
            },
            customModelName = if (provider == AiProviderType.CUSTOM) {
                secureVault.getSecret(SecureVault.KEY_CUSTOM_MODEL_NAME).orEmpty()
            } else {
                ""
            }
        )
    }

    fun updateApiKey(provider: AiProviderType, value: String) {
        _providers.update { list -> list.map { if (it.provider == provider) it.copy(apiKey = value) else it } }
    }

    fun updateModel(provider: AiProviderType, modelId: String) {
        _providers.update { list -> list.map { if (it.provider == provider) it.copy(selectedModel = modelId) else it } }
    }

    fun updateCustomUrl(value: String) {
        _providers.update { list -> list.map { if (it.provider == AiProviderType.CUSTOM) it.copy(customBaseUrl = value) else it } }
    }

    fun updateCustomModelName(value: String) {
        _providers.update { list ->
            list.map { if (it.provider == AiProviderType.CUSTOM) it.copy(customModelName = value, selectedModel = value) else it }
        }
    }

    fun saveProvider(config: ProviderUiConfig) {
        secureVault.putSecret(config.vaultKey, config.apiKey.trim())
        when (config.provider) {
            AiProviderType.OPENROUTER -> secureVault.putSecret(SecureVault.KEY_OPENROUTER_MODEL_ID, config.selectedModel.trim())
            AiProviderType.CUSTOM -> {
                secureVault.putSecret(SecureVault.KEY_CUSTOM_BASE_URL, config.customBaseUrl.trim())
                secureVault.putSecret(SecureVault.KEY_CUSTOM_MODEL_NAME, config.customModelName.trim())
            }
            else -> secureVault.putSecret("${SecureVault.KEY_MODEL_PREFIX}${config.provider.name}", config.selectedModel.trim())
        }
        _providers.update { list ->
            list.map {
                if (it.provider == config.provider) it.copy(testStatus = "Saved securely in Keystore Vault", testSuccess = true)
                else it
            }
        }
    }

    fun testConnection(config: ProviderUiConfig) {
        if (config.apiKey.isBlank() && config.provider != AiProviderType.CUSTOM) {
            _providers.update { list ->
                list.map {
                    if (it.provider == config.provider) it.copy(testStatus = "API key required to test", testSuccess = false)
                    else it
                }
            }
            return
        }

        viewModelScope.launch {
            _providers.update { list ->
                list.map {
                    if (it.provider == config.provider) it.copy(isTesting = true, testStatus = "Testing...") else it
                }
            }
            val result = discoveryService.discoverModels(
                provider = config.provider,
                apiKey = config.apiKey.trim(),
                customBaseUrl = config.customBaseUrl.trim().takeIf { it.isNotBlank() }
            )
            _providers.update { list ->
                list.map {
                    if (it.provider == config.provider) {
                        if (result.error == null) {
                            it.copy(
                                isTesting = false,
                                testSuccess = true,
                                testStatus = "Connected (${result.models.size} models, ${result.latencyMs}ms)"
                            )
                        } else {
                            it.copy(
                                isTesting = false,
                                testSuccess = false,
                                testStatus = "Failed: ${result.error}"
                            )
                        }
                    } else it
                }
            }
        }
    }
}

@Composable
fun AiProvidersScreen(
    onBack: () -> Unit,
    viewModel: AiProvidersViewModel = hiltViewModel()
) {
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current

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
                Text("AI API Keys & Providers", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Text("Stored encrypted locally via Android Keystore", style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(providers, key = { it.provider.name }) { item ->
                ProviderConfigCard(
                    config = item,
                    onKeyChange = { viewModel.updateApiKey(item.provider, it) },
                    onModelChange = { viewModel.updateModel(item.provider, it) },
                    onCustomUrlChange = { viewModel.updateCustomUrl(it) },
                    onCustomModelNameChange = { viewModel.updateCustomModelName(it) },
                    onSave = { viewModel.saveProvider(item) },
                    onTest = { viewModel.testConnection(item) }
                )
            }
            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun ProviderConfigCard(
    config: ProviderUiConfig,
    onKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onCustomUrlChange: (String) -> Unit,
    onCustomModelNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onTest: () -> Unit
) {
    val palette = LocalVgPalette.current
    var showKey by remember { mutableStateOf(false) }
    val catalogModels = remember(config.provider) {
        AiModelCatalog.modelsFor(config.provider).filter { !it.isLegacy }.take(5)
    }

    LiquidGlassCard(
        borderColor = when (config.testSuccess) {
            true -> VgEmerald.copy(alpha = 0.6f)
            false -> VgCoral.copy(alpha = 0.6f)
            null -> null
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = palette.primary)
                Text(config.provider.displayName, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            VgStatusChip(
                label = if (config.apiKey.isNotBlank()) "Key Set" else "No Key",
                color = if (config.apiKey.isNotBlank()) VgEmerald else palette.textMuted
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (config.provider == AiProviderType.CUSTOM) {
            OutlinedTextField(
                value = config.customBaseUrl,
                onValueChange = onCustomUrlChange,
                label = { Text("Base URL (e.g. https://host/v1/)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = config.customModelName,
                onValueChange = onCustomModelNameChange,
                label = { Text("Model Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        OutlinedTextField(
            value = config.apiKey,
            onValueChange = onKeyChange,
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showKey) "Hide key" else "Show key"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (config.provider == AiProviderType.OPENROUTER) {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = config.selectedModel,
                onValueChange = onModelChange,
                label = { Text("Custom OpenRouter Model ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (catalogModels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                catalogModels.forEach { model ->
                    FilterChip(
                        selected = config.selectedModel == model.id,
                        onClick = { onModelChange(model.id) },
                        label = { Text(model.displayName) }
                    )
                }
            }
        }

        config.testStatus?.let { status ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = if (config.testSuccess == true) VgEmerald else VgCoral
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlowingActionButton(
                text = "Save",
                onClick = onSave,
                icon = Icons.Rounded.Save,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onTest,
                enabled = !config.isTesting,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.WifiTethering, contentDescription = null)
                Text(if (config.isTesting) " Testing..." else " Test")
            }
        }
    }
}
