package com.example.ai

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- OpenAI Wire Models ---

@JsonClass(generateAdapter = true)
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ApiChatMessage>,
    @Json(name = "response_format") val responseFormat: ResponseFormat? = null,
    val temperature: Double = 0.4,
    @Json(name = "max_tokens") val maxTokens: Int = 900
)

@JsonClass(generateAdapter = true)
data class ApiChatMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class ResponseFormat(
    val type: String = "json_object"
)

@JsonClass(generateAdapter = true)
data class ChatCompletionResponse(
    val choices: List<Choice> = emptyList()
) {
    @JsonClass(generateAdapter = true)
    data class Choice(
        val message: ApiChatMessage? = null
    )
}

// --- Structured App Models ---

enum class CheckMode(val label: String) {
    TONE_SAFETY("Tone & Bullying"),
    MISINFORMATION("Is This True?")
}

enum class AssessmentLevel(val displayTitle: String, val defaultMeter: Float) {
    SAFE("Looks Friendly", 0.14f),
    UNCLEAR("Mixed / Unclear", 0.46f),
    CONCERNING("Potentially Hurtful", 0.72f),
    UNSAFE("Unsafe — Get Support", 0.90f)
}

data class CheckResult(
    val level: AssessmentLevel,
    val meterPosition: Float,
    val shortLabel: String,
    val category: String,
    val concerningPhrases: List<String>,
    val contextSignals: List<String>,
    val explanation: String,
    val uncertaintyNote: String,
    val nextSteps: List<String>,
    val safetyGuidance: String?,
    val mode: CheckMode = CheckMode.TONE_SAFETY,
    val factCheckVerdict: String? = null,
    val emotionalDistressDetected: Boolean = false,
    val redactedPiiTypes: List<String> = emptyList()
)

enum class RewriteStyle(val label: String, val promptHint: String) {
    KINDER("Kinder", "warm, gentle, and considerate"),
    CLEARER("Clearer", "easy to understand and straightforward"),
    SHORTER("Shorter", "brief, simple, and to the point"),
    RESPECTFUL("Respectful", "polite and respectful even when disagreeing"),
    CONSTRUCTIVE("Constructive", "focused on solving the problem together"),
    CONFIDENT("Confident", "calm, clear, and standing up for yourself kindly"),
    NEUTRAL("Neutral", "calm and matter-of-fact without extra emotion")
}

data class RewriteOption(
    val styleLabel: String,
    val rewrittenText: String
)

data class RewriteResult(
    val safetyBlocked: Boolean,
    val safetyMessage: String?,
    val alternatives: List<RewriteOption>,
    val tip: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isCrisisGuidance: Boolean = false
)

data class SupportChatResponse(
    val reply: String,
    val crisisDetected: Boolean,
    val suggestTrustedAdult: Boolean
)

data class LearnAiExplanation(
    val simpleExplanation: String,
    val example: String,
    val encouragement: String
)

data class QuizQuestion(
    val id: String,
    val topicId: String,
    val topicTitle: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val isAiGenerated: Boolean = false
)

// --- AI Upstander Roleplay Dojo Models ---

data class RoleplayScenario(
    val id: String,
    val title: String,
    val settingBadge: String,
    val introPrompt: String,
    val characterName: String,
    val starterReplies: List<String>
)

data class RoleplayMessage(
    val id: String,
    val isUser: Boolean,
    val senderName: String,
    val text: String,
    val coachFeedback: String? = null,
    val kindnessPointsAwarded: Int = 0
)

data class RoleplayTurnResponse(
    val characterReply: String,
    val coachFeedback: String,
    val kindnessPoints: Int,
    val suggestedReplies: List<String>,
    val scenarioResolved: Boolean
)

// --- AI Kindness Card Studio Models ---

enum class KindnessCardVibe(val label: String, val description: String) {
    CHEER_UP("Cheer Up a Friend", "Warm support for someone having a rough day"),
    STAND_UP("Stand Up Kindly", "Let a classmate know you have their back"),
    SAY_SORRY("Make Things Right", "Sincere, gentle apology to repair a friendship"),
    SELF_CALM("Calm Self-Note", "Encouraging reminder for yourself after stress")
}

enum class KindnessCardLanguage(val label: String) {
    ENGLISH("English"),
    HINGLISH("Hinglish"),
    HINDI("Hindi"),
    MARATHI("Marathi")
}

data class KindnessCard(
    val id: String,
    val headline: String,
    val message: String,
    val microAction: String,
    val vibeLabel: String,
    val languageLabel: String,
    val paletteKey: String = "MINT",
    val isOfflineFallback: Boolean = false
)
