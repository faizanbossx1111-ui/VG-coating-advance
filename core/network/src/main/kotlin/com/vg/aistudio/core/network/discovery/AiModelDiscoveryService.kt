package com.vg.aistudio.core.network.discovery

import com.vg.aistudio.core.network.model.AiModelInfo
import com.vg.aistudio.core.network.model.AiProviderType
import com.vg.aistudio.core.network.model.ModelSpeedTier
import com.vg.aistudio.core.network.model.ModelVerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

data class DiscoveryResult(
    val provider: AiProviderType,
    val models: List<AiModelInfo>,
    val latencyMs: Long,
    val error: String? = null
)

/**
 * Dynamically discovers and verifies available models from any AI provider API.
 * Supports Gemini, Anthropic, OpenAI, Groq, DeepSeek, OpenRouter, Mistral, xAI, and custom OpenAI-compatible endpoints.
 */
@Singleton
class AiModelDiscoveryService @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    suspend fun discoverModels(
        provider: AiProviderType,
        apiKey: String,
        customBaseUrl: String? = null
    ): DiscoveryResult = withContext(Dispatchers.IO) {
        val baseUrl = (customBaseUrl?.takeIf { it.isNotBlank() } ?: provider.defaultBaseUrl)
            .let { if (it.endsWith("/")) it else "$it/" }

        val fullUrl = if (provider.authHeaderType == "query_key") {
            "$baseUrl${provider.modelsPath}?key=$apiKey"
        } else {
            "$baseUrl${provider.modelsPath}"
        }

        val requestBuilder = Request.Builder().url(fullUrl).get()
        when (provider.authHeaderType) {
            "bearer" -> if (apiKey.isNotBlank()) requestBuilder.addHeader("Authorization", "Bearer $apiKey")
            "x_api_key" -> {
                if (apiKey.isNotBlank()) requestBuilder.addHeader("x-api-key", apiKey)
                requestBuilder.addHeader("anthropic-version", "2023-06-01")
            }
        }

        val startedAt = System.currentTimeMillis()
        runCatching {
            okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                val latency = System.currentTimeMillis() - startedAt
                if (!response.isSuccessful) {
                    return@withContext DiscoveryResult(
                        provider = provider,
                        models = emptyList(),
                        latencyMs = latency,
                        error = "HTTP ${response.code}"
                    )
                }

                val body = response.body?.string().orEmpty()
                val parsed = parseProviderModels(provider, body, latency)
                DiscoveryResult(
                    provider = provider,
                    models = parsed,
                    latencyMs = latency
                )
            }
        }.getOrElse { ex ->
            DiscoveryResult(
                provider = provider,
                models = emptyList(),
                latencyMs = System.currentTimeMillis() - startedAt,
                error = ex.message ?: "Network error"
            )
        }
    }

    private fun parseProviderModels(
        provider: AiProviderType,
        rawJson: String,
        latencyMs: Long
    ): List<AiModelInfo> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val array = when (provider) {
            AiProviderType.GEMINI -> root["models"]?.jsonArray
            else -> root["data"]?.jsonArray
        } ?: return emptyList()

        return array.mapNotNull { element ->
            val obj = element.jsonObject
            val rawId = when (provider) {
                AiProviderType.GEMINI -> obj["name"]?.jsonPrimitive?.content?.removePrefix("models/")
                else -> obj["id"]?.jsonPrimitive?.content
            } ?: return@mapNotNull null

            val display = obj["displayName"]?.jsonPrimitive?.content
                ?: obj["name"]?.jsonPrimitive?.content
                ?: rawId

            val lower = rawId.lowercase()
            val speedTier = when {
                "flash" in lower || "mini" in lower || "nano" in lower || "haiku" in lower || "instant" in lower || "8b" in lower ->
                    ModelSpeedTier.ULTRA_FAST
                "turbo" in lower || "small" in lower || "sonnet" in lower || "chat" in lower ->
                    ModelSpeedTier.FAST
                "opus" in lower || "o1" in lower || "o3" in lower || "reasoner" in lower || "large" in lower ->
                    ModelSpeedTier.HEAVY
                else -> ModelSpeedTier.BALANCED
            }

            val caps = buildList {
                if ("vision" in lower || "4o" in lower || "gemini" in lower || "pixtral" in lower || "claude-3" in lower || "claude-4" in lower) add("vision")
                if ("coder" in lower || "codestral" in lower || "sonnet" in lower || "gpt-4" in lower || "gemini" in lower) add("coding")
                if ("r1" in lower || "reason" in lower || lower.startsWith("o1") || lower.startsWith("o3") || lower.startsWith("o4") || "qwq" in lower) add("reasoning")
                if (speedTier == ModelSpeedTier.ULTRA_FAST) add("fast")
            }

            AiModelInfo(
                id = rawId,
                displayName = display,
                provider = provider,
                capabilities = caps.ifEmpty { listOf("text") },
                speedTier = speedTier,
                verificationStatus = ModelVerificationStatus.VERIFIED,
                latencyMs = latencyMs,
                isDiscoveredFromApi = true
            )
        }
    }
}
