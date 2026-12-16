package com.example.ai

import com.example.BuildConfig

/**
 * Centralized AI provider configuration for NEXUS.
 * Supports OPENROUTER_API_KEY (sk-or-...) and OPENAI_API_KEY (sk-... or sk-or-...).
 */
object AiConfig {
    const val OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions"
    const val OPENROUTER_CHAT_URL = "https://openrouter.ai/api/v1/chat/completions"

    const val DEFAULT_MODEL = "gpt-4o-mini"
    const val OPENROUTER_PRIMARY_MODEL = "openai/gpt-4o-mini"
    const val OPENROUTER_FREE_MODEL = "openrouter/free"

    const val MAX_MESSAGE_LENGTH = 1500
    const val MAX_CHAT_HISTORY_MESSAGES = 10
    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 35L
    const val WRITE_TIMEOUT_SECONDS = 20L

    private const val PLACEHOLDER_OPENAI_KEY = "MY_OPENAI_API_KEY"
    private const val PLACEHOLDER_OPENROUTER_KEY = "MY_OPENROUTER_API_KEY"

    fun getApiKey(): String {
        val openRouter = BuildConfig.OPENROUTER_API_KEY.trim()
            .takeIf { it.isNotEmpty() && it != PLACEHOLDER_OPENROUTER_KEY }
        if (openRouter != null) return openRouter

        val openAi = BuildConfig.OPENAI_API_KEY.trim()
            .takeIf { it.isNotEmpty() && it != PLACEHOLDER_OPENAI_KEY }
        return openAi ?: ""
    }

    fun isApiKeyConfigured(): Boolean = getApiKey().isNotEmpty()

    fun isOpenRouterKey(apiKey: String = getApiKey()): Boolean =
        apiKey.startsWith("sk-or-", ignoreCase = true) ||
            (BuildConfig.OPENROUTER_API_KEY.trim().let {
                it.isNotEmpty() && it != PLACEHOLDER_OPENROUTER_KEY && it == apiKey
            })
}
