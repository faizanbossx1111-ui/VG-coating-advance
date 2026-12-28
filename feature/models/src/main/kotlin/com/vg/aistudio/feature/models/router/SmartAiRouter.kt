package com.vg.aistudio.feature.models.router

import com.vg.aistudio.core.database.entity.LocalModelEntity
import com.vg.aistudio.core.network.model.AiModelCatalog
import com.vg.aistudio.core.network.model.AiProviderType
import com.vg.aistudio.core.security.SecureVault
import javax.inject.Inject
import javax.inject.Singleton

enum class ThinkingLevel(val displayName: String, val description: String) {
    LOW("Low", "Fastest replies, minimal reasoning budget"),
    MEDIUM("Medium", "Balanced reasoning & speed"),
    HIGH("High", "Deep architectural analysis & debugging")
}

enum class TaskComplexity {
    FAST_LOG,
    BALANCED,
    DEEP_REASONING
}

data class RouteDecision(
    val provider: AiProviderType,
    val modelId: String,
    val displayName: String,
    val thinkingLevel: ThinkingLevel,
    val fallbackReason: String? = null,
    val isLocal: Boolean = false
)

/**
 * Smart Auto-Model Router & Fallback engine.
 * Routes lightweight tasks to fast models, complex debugging/architecture to reasoning models,
 * and falls back gracefully on HTTP 429, timeout, or missing API keys.
 */
@Singleton
class SmartAiRouter @Inject constructor(
    private val secureVault: SecureVault
) {
    fun isAutoModelEnabled(): Boolean =
        secureVault.getSecret(SecureVault.KEY_AUTO_MODEL_ENABLED)?.toBooleanStrictOrNull() ?: true

    fun setAutoModelEnabled(enabled: Boolean) {
        secureVault.putSecret(SecureVault.KEY_AUTO_MODEL_ENABLED, enabled.toString())
    }

    fun getThinkingLevel(): ThinkingLevel {
        val raw = secureVault.getSecret(SecureVault.KEY_THINKING_LEVEL)
        return ThinkingLevel.entries.firstOrNull { it.name == raw } ?: ThinkingLevel.MEDIUM
    }

    fun setThinkingLevel(level: ThinkingLevel) {
        secureVault.putSecret(SecureVault.KEY_THINKING_LEVEL, level.name)
    }

    fun isFallbackOn429Enabled(): Boolean =
        secureVault.getSecret(SecureVault.KEY_FALLBACK_ON_429)?.toBooleanStrictOrNull() ?: true

    fun setFallbackOn429Enabled(enabled: Boolean) {
        secureVault.putSecret(SecureVault.KEY_FALLBACK_ON_429, enabled.toString())
    }

    fun isFallbackOnTimeoutEnabled(): Boolean =
        secureVault.getSecret(SecureVault.KEY_FALLBACK_ON_TIMEOUT)?.toBooleanStrictOrNull() ?: true

    fun setFallbackOnTimeoutEnabled(enabled: Boolean) {
        secureVault.putSecret(SecureVault.KEY_FALLBACK_ON_TIMEOUT, enabled.toString())
    }

    fun apiKeyFor(provider: AiProviderType): String? = when (provider) {
        AiProviderType.GEMINI -> secureVault.getSecret(SecureVault.KEY_GEMINI_API)
        AiProviderType.ANTHROPIC -> secureVault.getSecret(SecureVault.KEY_ANTHROPIC_API)
        AiProviderType.DEEPSEEK -> secureVault.getSecret(SecureVault.KEY_DEEPSEEK_API)
        AiProviderType.OPENAI -> secureVault.getSecret(SecureVault.KEY_OPENAI_API)
        AiProviderType.GROQ -> secureVault.getSecret(SecureVault.KEY_GROQ_API)
        AiProviderType.OPENROUTER -> secureVault.getSecret(SecureVault.KEY_OPENROUTER_API)
        AiProviderType.MISTRAL -> secureVault.getSecret(SecureVault.KEY_MISTRAL_API)
        AiProviderType.XAI -> secureVault.getSecret(SecureVault.KEY_XAI_API)
        AiProviderType.CUSTOM -> secureVault.getSecret(SecureVault.KEY_CUSTOM_API)
        AiProviderType.LOCAL -> null
    }

    fun classifyComplexity(prompt: String): TaskComplexity {
        val lower = prompt.lowercase()
        val deepHints = listOf("architecture", "refactor", "debug", "stacktrace", "crash", "deadlock", "security", "design")
        val fastHints = listOf("log", "summary", "rename", "format", "status", "ping", "hello", "hi")
        return when {
            deepHints.any { it in lower } || prompt.length > 300 -> TaskComplexity.DEEP_REASONING
            fastHints.any { it in lower } && prompt.length < 120 -> TaskComplexity.FAST_LOG
            else -> TaskComplexity.BALANCED
        }
    }

    fun resolveRoute(
        preferredProvider: AiProviderType,
        prompt: String,
        activeLocalModel: LocalModelEntity? = null,
        lastErrorCode: Int? = null,
        timedOut: Boolean = false
    ): RouteDecision {
        val thinking = getThinkingLevel()
        val complexity = classifyComplexity(prompt)

        // Direct local model route when user explicitly selected Local
        if (preferredProvider == AiProviderType.LOCAL && activeLocalModel != null) {
            return RouteDecision(
                provider = AiProviderType.LOCAL,
                modelId = activeLocalModel.id,
                displayName = "Local: ${activeLocalModel.name}",
                thinkingLevel = thinking,
                isLocal = true
            )
        }

        val orderedCandidates = listOf(
            AiProviderType.GEMINI,
            AiProviderType.ANTHROPIC,
            AiProviderType.DEEPSEEK,
            AiProviderType.OPENAI,
            AiProviderType.OPENROUTER,
            AiProviderType.GROQ,
            AiProviderType.CUSTOM
        )

        val preferredHasKey = !apiKeyFor(preferredProvider).isNullOrBlank()
        val needsFallback = !preferredHasKey ||
            (lastErrorCode == 429 && isFallbackOn429Enabled()) ||
            (timedOut && isFallbackOnTimeoutEnabled())

        val chosenProvider = if (!needsFallback) {
            preferredProvider
        } else {
            orderedCandidates.firstOrNull { it != preferredProvider && !apiKeyFor(it).isNullOrBlank() }
                ?: if (activeLocalModel != null) AiProviderType.LOCAL else preferredProvider
        }

        val fallbackReason = when {
            lastErrorCode == 429 -> "HTTP 429 rate limit — switched to ${chosenProvider.displayName}"
            timedOut -> "Timeout — switched to ${chosenProvider.displayName}"
            !preferredHasKey && chosenProvider != preferredProvider -> "Missing API key for ${preferredProvider.displayName} — fallback to ${chosenProvider.displayName}"
            !preferredHasKey -> "No API key configured for ${preferredProvider.displayName}"
            else -> null
        }

        if (chosenProvider == AiProviderType.LOCAL && activeLocalModel != null) {
            return RouteDecision(
                provider = AiProviderType.LOCAL,
                modelId = activeLocalModel.id,
                displayName = "Local: ${activeLocalModel.name}",
                thinkingLevel = thinking,
                fallbackReason = fallbackReason,
                isLocal = true
            )
        }

        val modelId = pickModelFor(chosenProvider, complexity, thinking)
        return RouteDecision(
            provider = chosenProvider,
            modelId = modelId,
            displayName = modelId,
            thinkingLevel = thinking,
            fallbackReason = fallbackReason
        )
    }

    private fun pickModelFor(
        provider: AiProviderType,
        complexity: TaskComplexity,
        thinking: ThinkingLevel
    ): String {
        val saved = secureVault.getSecret("${SecureVault.KEY_MODEL_PREFIX}${provider.name}")
        if (!isAutoModelEnabled() && !saved.isNullOrBlank()) return saved

        if (provider == AiProviderType.OPENROUTER) {
            val customOr = secureVault.getSecret(SecureVault.KEY_OPENROUTER_MODEL_ID)
            if (!customOr.isNullOrBlank()) return customOr
        }
        if (provider == AiProviderType.CUSTOM) {
            val customModel = secureVault.getSecret(SecureVault.KEY_CUSTOM_MODEL_NAME)
            if (!customModel.isNullOrBlank()) return customModel
        }

        val catalog = AiModelCatalog.modelsFor(provider)
        val wantReasoning = complexity == TaskComplexity.DEEP_REASONING || thinking == ThinkingLevel.HIGH
        val wantFast = complexity == TaskComplexity.FAST_LOG || thinking == ThinkingLevel.LOW

        return when {
            wantReasoning -> catalog.firstOrNull { "reasoning" in it.capabilities && !it.isLegacy }?.id
            wantFast -> catalog.firstOrNull { "fast" in it.capabilities && !it.isLegacy }?.id
            else -> catalog.firstOrNull { !it.isLegacy }?.id
        } ?: saved ?: catalog.firstOrNull()?.id ?: "auto"
    }
}
