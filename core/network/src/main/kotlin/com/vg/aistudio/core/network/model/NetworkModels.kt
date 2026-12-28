package com.vg.aistudio.core.network.model

import kotlinx.serialization.Serializable

@Serializable
enum class AiProviderType(
    val displayName: String,
    val defaultBaseUrl: String,
    val modelsPath: String,
    val authHeaderType: String
) {
    GEMINI("Google Gemini", "https://generativelanguage.googleapis.com/", "v1beta/models", "query_key"),
    ANTHROPIC("Anthropic Claude", "https://api.anthropic.com/", "v1/models", "x_api_key"),
    OPENAI("OpenAI", "https://api.openai.com/", "v1/models", "bearer"),
    GROQ("Groq", "https://api.groq.com/openai/", "v1/models", "bearer"),
    DEEPSEEK("DeepSeek", "https://api.deepseek.com/", "v1/models", "bearer"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/", "v1/models", "bearer"),
    MISTRAL("Mistral AI", "https://api.mistral.ai/", "v1/models", "bearer"),
    XAI("xAI (Grok)", "https://api.x.ai/", "v1/models", "bearer"),
    CUSTOM("Custom Endpoint", "http://127.0.0.1:8080/", "v1/models", "bearer"),
    LOCAL("Local On-Device", "http://127.0.0.1:8081/", "v1/models", "none")
}

@Serializable
enum class ModelVerificationStatus(val label: String) {
    VERIFIED("Verified"),
    AVAILABLE("Catalog"),
    UNVERIFIED("Unverified"),
    DEPRECATED("Legacy"),
    ERROR("Failed")
}

@Serializable
enum class ModelSpeedTier(val label: String, val score: Int) {
    ULTRA_FAST("Ultra Fast", 4),
    FAST("Fast", 3),
    BALANCED("Balanced", 2),
    HEAVY("Heavy", 1)
}

@Serializable
enum class ModelSelectionMode(val displayName: String) {
    AUTO_BEST_FASTEST("Auto-Select Best & Fastest"),
    MANUAL("Manual Model Selector")
}

@Serializable
data class AiModelInfo(
    val id: String,
    val displayName: String,
    val provider: AiProviderType,
    val capabilities: List<String> = emptyList(),
    val speedTier: ModelSpeedTier = ModelSpeedTier.BALANCED,
    val verificationStatus: ModelVerificationStatus = ModelVerificationStatus.AVAILABLE,
    val latencyMs: Long? = null,
    val isDiscoveredFromApi: Boolean = false,
    val isLegacy: Boolean = false
)

@Serializable
data class StreamChunk(
    val text: String,
    val isDone: Boolean = false,
    val error: String? = null
)

@Serializable
data class AiChatRequest(
    val provider: AiProviderType,
    val modelId: String,
    val systemPrompt: String,
    val prompt: String,
    val temperature: Float = 0.7f
)
