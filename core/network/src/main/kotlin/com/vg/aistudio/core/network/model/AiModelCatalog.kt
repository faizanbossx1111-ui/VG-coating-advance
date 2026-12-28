package com.vg.aistudio.core.network.model

/**
 * Bundled offline/fallback catalog covering all major AI providers including
 * current, reasoning, vision, coding, fast/mini, preview, and legacy variants.
 */
object AiModelCatalog {

    val bundledModels: List<AiModelInfo> = listOf(
        // Google Gemini
        m("gemini-2.5-pro", "Gemini 2.5 Pro", AiProviderType.GEMINI, listOf("reasoning", "coding", "vision", "audio"), ModelSpeedTier.BALANCED),
        m("gemini-2.5-flash", "Gemini 2.5 Flash", AiProviderType.GEMINI, listOf("fast", "vision", "coding", "reasoning"), ModelSpeedTier.ULTRA_FAST),
        m("gemini-2.5-flash-lite", "Gemini 2.5 Flash-Lite", AiProviderType.GEMINI, listOf("fast", "mini", "text"), ModelSpeedTier.ULTRA_FAST),
        m("gemini-2.0-flash", "Gemini 2.0 Flash", AiProviderType.GEMINI, listOf("fast", "vision", "coding"), ModelSpeedTier.ULTRA_FAST),
        m("gemini-2.0-flash-lite", "Gemini 2.0 Flash-Lite", AiProviderType.GEMINI, listOf("fast", "mini"), ModelSpeedTier.ULTRA_FAST),
        m("gemini-2.0-pro-exp", "Gemini 2.0 Pro (Preview)", AiProviderType.GEMINI, listOf("preview", "reasoning", "coding"), ModelSpeedTier.BALANCED),
        m("gemini-1.5-pro", "Gemini 1.5 Pro", AiProviderType.GEMINI, listOf("vision", "long-context", "legacy"), ModelSpeedTier.BALANCED, isLegacy = true),
        m("gemini-1.5-flash", "Gemini 1.5 Flash", AiProviderType.GEMINI, listOf("fast", "vision", "legacy"), ModelSpeedTier.FAST, isLegacy = true),
        m("gemini-1.5-flash-8b", "Gemini 1.5 Flash 8B", AiProviderType.GEMINI, listOf("mini", "fast", "legacy"), ModelSpeedTier.ULTRA_FAST, isLegacy = true),

        // Anthropic Claude
        m("claude-opus-4-20250514", "Claude Opus 4", AiProviderType.ANTHROPIC, listOf("reasoning", "coding", "vision"), ModelSpeedTier.HEAVY),
        m("claude-sonnet-4-20250514", "Claude Sonnet 4", AiProviderType.ANTHROPIC, listOf("coding", "vision", "balanced"), ModelSpeedTier.FAST),
        m("claude-3-7-sonnet-20250219", "Claude 3.7 Sonnet", AiProviderType.ANTHROPIC, listOf("reasoning", "coding", "vision"), ModelSpeedTier.FAST),
        m("claude-3-5-sonnet-20241022", "Claude 3.5 Sonnet v2", AiProviderType.ANTHROPIC, listOf("coding", "vision"), ModelSpeedTier.FAST),
        m("claude-3-5-haiku-20241022", "Claude 3.5 Haiku", AiProviderType.ANTHROPIC, listOf("fast", "mini", "coding"), ModelSpeedTier.ULTRA_FAST),
        m("claude-3-opus-20240229", "Claude 3 Opus", AiProviderType.ANTHROPIC, listOf("reasoning", "legacy"), ModelSpeedTier.HEAVY, isLegacy = true),
        m("claude-3-haiku-20240307", "Claude 3 Haiku", AiProviderType.ANTHROPIC, listOf("fast", "mini", "legacy"), ModelSpeedTier.ULTRA_FAST, isLegacy = true),

        // OpenAI
        m("gpt-4.1", "GPT-4.1", AiProviderType.OPENAI, listOf("coding", "vision", "long-context"), ModelSpeedTier.FAST),
        m("gpt-4.1-mini", "GPT-4.1 Mini", AiProviderType.OPENAI, listOf("fast", "mini", "vision"), ModelSpeedTier.ULTRA_FAST),
        m("gpt-4.1-nano", "GPT-4.1 Nano", AiProviderType.OPENAI, listOf("fast", "mini"), ModelSpeedTier.ULTRA_FAST),
        m("gpt-4o", "GPT-4o", AiProviderType.OPENAI, listOf("vision", "audio", "coding"), ModelSpeedTier.FAST),
        m("gpt-4o-mini", "GPT-4o Mini", AiProviderType.OPENAI, listOf("fast", "mini", "vision"), ModelSpeedTier.ULTRA_FAST),
        m("o3", "OpenAI o3", AiProviderType.OPENAI, listOf("reasoning", "coding"), ModelSpeedTier.HEAVY),
        m("o3-mini", "OpenAI o3-mini", AiProviderType.OPENAI, listOf("reasoning", "fast", "coding"), ModelSpeedTier.FAST),
        m("o4-mini", "OpenAI o4-mini", AiProviderType.OPENAI, listOf("reasoning", "fast", "vision"), ModelSpeedTier.FAST),
        m("o1", "OpenAI o1", AiProviderType.OPENAI, listOf("reasoning", "legacy"), ModelSpeedTier.HEAVY, isLegacy = true),
        m("o1-mini", "OpenAI o1-mini", AiProviderType.OPENAI, listOf("reasoning", "mini", "legacy"), ModelSpeedTier.FAST, isLegacy = true),
        m("gpt-4-turbo", "GPT-4 Turbo", AiProviderType.OPENAI, listOf("vision", "legacy"), ModelSpeedTier.BALANCED, isLegacy = true),
        m("gpt-3.5-turbo", "GPT-3.5 Turbo", AiProviderType.OPENAI, listOf("fast", "legacy"), ModelSpeedTier.ULTRA_FAST, isLegacy = true),

        // Groq
        m("llama-3.3-70b-versatile", "Llama 3.3 70B Versatile", AiProviderType.GROQ, listOf("fast", "coding"), ModelSpeedTier.ULTRA_FAST),
        m("llama-3.1-8b-instant", "Llama 3.1 8B Instant", AiProviderType.GROQ, listOf("fast", "mini"), ModelSpeedTier.ULTRA_FAST),
        m("deepseek-r1-distill-llama-70b", "DeepSeek R1 Distill 70B", AiProviderType.GROQ, listOf("reasoning", "fast"), ModelSpeedTier.ULTRA_FAST),
        m("qwen-qwq-32b", "Qwen QwQ 32B", AiProviderType.GROQ, listOf("reasoning", "coding"), ModelSpeedTier.ULTRA_FAST),
        m("mixtral-8x7b-32768", "Mixtral 8x7B", AiProviderType.GROQ, listOf("fast", "legacy"), ModelSpeedTier.ULTRA_FAST, isLegacy = true),
        m("gemma2-9b-it", "Gemma 2 9B IT", AiProviderType.GROQ, listOf("fast", "mini"), ModelSpeedTier.ULTRA_FAST),

        // DeepSeek
        m("deepseek-chat", "DeepSeek V3 (Chat)", AiProviderType.DEEPSEEK, listOf("coding", "balanced"), ModelSpeedTier.FAST),
        m("deepseek-reasoner", "DeepSeek R1 (Reasoner)", AiProviderType.DEEPSEEK, listOf("reasoning", "coding"), ModelSpeedTier.BALANCED),

        // OpenRouter
        m("openrouter/auto", "OpenRouter Auto Best", AiProviderType.OPENROUTER, listOf("auto", "coding", "reasoning"), ModelSpeedTier.FAST),
        m("google/gemini-2.5-flash", "OR: Gemini 2.5 Flash", AiProviderType.OPENROUTER, listOf("fast", "vision", "coding"), ModelSpeedTier.ULTRA_FAST),
        m("anthropic/claude-sonnet-4", "OR: Claude Sonnet 4", AiProviderType.OPENROUTER, listOf("coding", "vision"), ModelSpeedTier.FAST),
        m("openai/gpt-4.1-mini", "OR: GPT-4.1 Mini", AiProviderType.OPENROUTER, listOf("fast", "mini"), ModelSpeedTier.ULTRA_FAST),
        m("deepseek/deepseek-r1", "OR: DeepSeek R1", AiProviderType.OPENROUTER, listOf("reasoning", "coding"), ModelSpeedTier.BALANCED),
        m("meta-llama/llama-3.3-70b-instruct", "OR: Llama 3.3 70B", AiProviderType.OPENROUTER, listOf("coding", "fast"), ModelSpeedTier.FAST),
        m("qwen/qwen-2.5-coder-32b-instruct", "OR: Qwen 2.5 Coder 32B", AiProviderType.OPENROUTER, listOf("coding", "fast"), ModelSpeedTier.FAST),

        // Mistral AI
        m("mistral-large-latest", "Mistral Large Latest", AiProviderType.MISTRAL, listOf("reasoning", "coding"), ModelSpeedTier.BALANCED),
        m("codestral-latest", "Codestral Latest", AiProviderType.MISTRAL, listOf("coding", "fast"), ModelSpeedTier.ULTRA_FAST),
        m("pixtral-large-latest", "Pixtral Large", AiProviderType.MISTRAL, listOf("vision", "coding"), ModelSpeedTier.BALANCED),
        m("mistral-small-latest", "Mistral Small Latest", AiProviderType.MISTRAL, listOf("fast", "mini"), ModelSpeedTier.ULTRA_FAST),
        m("ministral-8b-latest", "Ministral 8B", AiProviderType.MISTRAL, listOf("fast", "mini"), ModelSpeedTier.ULTRA_FAST),

        // xAI (Grok)
        m("grok-3", "Grok 3", AiProviderType.XAI, listOf("reasoning", "coding"), ModelSpeedTier.BALANCED),
        m("grok-3-mini", "Grok 3 Mini", AiProviderType.XAI, listOf("reasoning", "fast", "mini"), ModelSpeedTier.ULTRA_FAST),
        m("grok-2-vision-1212", "Grok 2 Vision", AiProviderType.XAI, listOf("vision", "legacy"), ModelSpeedTier.FAST, isLegacy = true),
        m("grok-2-1212", "Grok 2", AiProviderType.XAI, listOf("text", "legacy"), ModelSpeedTier.FAST, isLegacy = true)
    )

    fun modelsFor(provider: AiProviderType): List<AiModelInfo> =
        bundledModels.filter { it.provider == provider }

    /**
     * Picks the best & fastest verified (or available non-legacy) model across a list.
     */
    fun autoSelectBestFastest(models: List<AiModelInfo>): AiModelInfo? {
        return models
            .filter { it.verificationStatus != ModelVerificationStatus.ERROR && !it.isLegacy }
            .maxByOrNull { model ->
                val verifiedBonus = if (model.verificationStatus == ModelVerificationStatus.VERIFIED) 100 else 0
                val latencyBonus = model.latencyMs?.let { (2000 - it.coerceIn(0, 2000)).toInt() / 100 } ?: 0
                val codingBonus = if ("coding" in model.capabilities) 10 else 0
                verifiedBonus + model.speedTier.score * 15 + latencyBonus + codingBonus
            } ?: models.firstOrNull()
    }

    private fun m(
        id: String,
        displayName: String,
        provider: AiProviderType,
        capabilities: List<String>,
        speedTier: ModelSpeedTier,
        isLegacy: Boolean = false
    ) = AiModelInfo(
        id = id,
        displayName = displayName,
        provider = provider,
        capabilities = capabilities,
        speedTier = speedTier,
        verificationStatus = if (isLegacy) ModelVerificationStatus.DEPRECATED else ModelVerificationStatus.AVAILABLE,
        isLegacy = isLegacy
    )
}
