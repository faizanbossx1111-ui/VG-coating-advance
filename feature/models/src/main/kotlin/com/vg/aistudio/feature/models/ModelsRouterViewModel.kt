package com.vg.aistudio.feature.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vg.aistudio.core.database.dao.DiscoveredModelDao
import com.vg.aistudio.core.database.entity.DiscoveredModelEntity
import com.vg.aistudio.core.network.discovery.AiModelDiscoveryService
import com.vg.aistudio.core.network.model.AiModelCatalog
import com.vg.aistudio.core.network.model.AiModelInfo
import com.vg.aistudio.core.network.model.AiProviderType
import com.vg.aistudio.core.network.model.ModelSelectionMode
import com.vg.aistudio.core.network.model.ModelSpeedTier
import com.vg.aistudio.core.network.model.ModelVerificationStatus
import com.vg.aistudio.core.security.SecureVault
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModelsRouterState(
    val selectionMode: ModelSelectionMode = ModelSelectionMode.AUTO_BEST_FASTEST,
    val selectedProviderFilter: AiProviderType? = null,
    val searchQuery: String = "",
    val selectedModelId: String? = null,
    val isDiscovering: Boolean = false,
    val statusBanner: String? = null,
    val allModels: List<AiModelInfo> = AiModelCatalog.bundledModels
) {
    val autoBestModel: AiModelInfo?
        get() = AiModelCatalog.autoSelectBestFastest(
            selectedProviderFilter?.let { filter -> allModels.filter { it.provider == filter } } ?: allModels
        )

    val filteredModels: List<AiModelInfo>
        get() = allModels.filter { model ->
            val providerMatch = selectedProviderFilter == null || model.provider == selectedProviderFilter
            val query = searchQuery.trim().lowercase()
            val queryMatch = query.isEmpty() ||
                model.id.lowercase().contains(query) ||
                model.displayName.lowercase().contains(query) ||
                model.provider.displayName.lowercase().contains(query) ||
                model.capabilities.any { it.lowercase().contains(query) }
            providerMatch && queryMatch
        }
}

@HiltViewModel
class ModelsRouterViewModel @Inject constructor(
    private val discoveryService: AiModelDiscoveryService,
    private val discoveredModelDao: DiscoveredModelDao,
    private val secureVault: SecureVault
) : ViewModel() {

    private val _state = MutableStateFlow(ModelsRouterState())
    val state: StateFlow<ModelsRouterState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            discoveredModelDao.observeAll().collect { persisted ->
                val discoveredInfos = persisted.mapNotNull { entity -> entity.toModelInfo() }
                val merged = mergeModels(AiModelCatalog.bundledModels, discoveredInfos)
                _state.update { it.copy(allModels = merged) }
            }
        }
    }

    fun setSelectionMode(mode: ModelSelectionMode) {
        _state.update { it.copy(selectionMode = mode) }
    }

    fun selectProviderFilter(provider: AiProviderType?) {
        _state.update { it.copy(selectedProviderFilter = provider) }
    }

    fun updateSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun selectManualModel(model: AiModelInfo) {
        _state.update {
            it.copy(
                selectionMode = ModelSelectionMode.MANUAL,
                selectedModelId = model.id,
                statusBanner = "Active model set: ${model.displayName} (${model.provider.displayName})"
            )
        }
    }

    fun discoverAndVerifyAll() {
        if (_state.value.isDiscovering) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isDiscovering = true,
                    statusBanner = "Scanning configured provider APIs for live models..."
                )
            }

            val targetProviders = _state.value.selectedProviderFilter?.let { listOf(it) }
                ?: listOf(
                    AiProviderType.GEMINI,
                    AiProviderType.ANTHROPIC,
                    AiProviderType.OPENAI,
                    AiProviderType.GROQ,
                    AiProviderType.DEEPSEEK,
                    AiProviderType.OPENROUTER,
                    AiProviderType.MISTRAL,
                    AiProviderType.XAI,
                    AiProviderType.CUSTOM
                )

            var discoveredCount = 0
            var skippedCount = 0
            var failedProviders = 0

            for (provider in targetProviders) {
                val key = apiKeyFor(provider)
                if (key.isNullOrBlank()) {
                    skippedCount++
                    continue
                }
                val customUrl = if (provider == AiProviderType.CUSTOM) {
                    secureVault.getSecret(SecureVault.KEY_CUSTOM_BASE_URL)
                } else {
                    null
                }
                val result = discoveryService.discoverModels(provider, key, customUrl)
                if (result.error == null && result.models.isNotEmpty()) {
                    discoveredModelDao.upsertAll(result.models.map { it.toEntity() })
                    discoveredCount += result.models.size
                } else {
                    failedProviders++
                }
            }

            val summary = when {
                discoveredCount > 0 -> "Verified & saved $discoveredCount live models ($skippedCount skipped, $failedProviders failed)."
                skippedCount == targetProviders.size -> "No API keys found in Security Vault. Showing offline catalog (${AiModelCatalog.bundledModels.size} models)."
                else -> "Discovery complete: 0 new live models ($failedProviders failed). Offline catalog active."
            }

            _state.update {
                it.copy(
                    isDiscovering = false,
                    statusBanner = summary
                )
            }
        }
    }

    private fun apiKeyFor(provider: AiProviderType): String? = when (provider) {
        AiProviderType.GEMINI -> secureVault.getSecret(SecureVault.KEY_GEMINI_API)
        AiProviderType.ANTHROPIC -> secureVault.getSecret(SecureVault.KEY_ANTHROPIC_API)
        AiProviderType.OPENAI -> secureVault.getSecret(SecureVault.KEY_OPENAI_API)
        AiProviderType.GROQ -> secureVault.getSecret(SecureVault.KEY_GROQ_API)
        AiProviderType.DEEPSEEK -> secureVault.getSecret(SecureVault.KEY_DEEPSEEK_API)
        AiProviderType.OPENROUTER -> secureVault.getSecret(SecureVault.KEY_OPENROUTER_API)
        AiProviderType.MISTRAL -> secureVault.getSecret(SecureVault.KEY_MISTRAL_API)
        AiProviderType.XAI -> secureVault.getSecret(SecureVault.KEY_XAI_API)
        AiProviderType.CUSTOM -> secureVault.getSecret(SecureVault.KEY_CUSTOM_API)
        AiProviderType.LOCAL -> null
    }

    private fun mergeModels(
        catalog: List<AiModelInfo>,
        discovered: List<AiModelInfo>
    ): List<AiModelInfo> {
        val map = LinkedHashMap<String, AiModelInfo>()
        catalog.forEach { map["${it.provider.name}::${it.id}"] = it }
        discovered.forEach { map["${it.provider.name}::${it.id}"] = it }
        return map.values.toList()
    }

    private fun AiModelInfo.toEntity() = DiscoveredModelEntity(
        compositeKey = "${provider.name}::$id",
        modelId = id,
        displayName = displayName,
        providerName = provider.name,
        capabilitiesCsv = capabilities.joinToString(","),
        speedTierName = speedTier.name,
        verificationStatusName = verificationStatus.name,
        latencyMs = latencyMs,
        isDiscoveredFromApi = isDiscoveredFromApi,
        isLegacy = isLegacy
    )

    private fun DiscoveredModelEntity.toModelInfo(): AiModelInfo? {
        val provider = AiProviderType.entries.firstOrNull { it.name == providerName } ?: return null
        val speed = ModelSpeedTier.entries.firstOrNull { it.name == speedTierName } ?: ModelSpeedTier.BALANCED
        val status = ModelVerificationStatus.entries.firstOrNull { it.name == verificationStatusName }
            ?: ModelVerificationStatus.VERIFIED
        return AiModelInfo(
            id = modelId,
            displayName = displayName,
            provider = provider,
            capabilities = capabilitiesCsv.split(",").filter { it.isNotBlank() },
            speedTier = speed,
            verificationStatus = status,
            latencyMs = latencyMs,
            isDiscoveredFromApi = isDiscoveredFromApi,
            isLegacy = isLegacy
        )
    }
}
