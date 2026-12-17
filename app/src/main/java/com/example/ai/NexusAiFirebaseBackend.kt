package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "NexusFirebaseAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Zero-API-key Firebase AI Logic backend (Gemini 4 Hydrogen + 3.5 Flash Lite failover)
 * powering Check (text, misinformation, screenshots), Rewrite, Support Chat, and Learn
 * whenever no custom OpenRouter / OpenAI key is configured in Secrets.
 */
class NexusAiFirebaseBackend {

    private val mapAdapter = OpenAiClientFactory.moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    private val checkSchema = Schema.obj(
        properties = mapOf(
            "level" to Schema.enumeration(listOf("SAFE", "UNCLEAR", "CONCERNING", "UNSAFE")),
            "meterPosition" to Schema.double("Number between 0.08 and 0.92 matching risk."),
            "shortLabel" to Schema.string("2 to 3 word badge label."),
            "category" to Schema.string("Short category name."),
            "factCheckVerdict" to Schema.string("Short fact/scam clue if checking misinformation, else null.", nullable = true),
            "emotionalDistressDetected" to Schema.boolean("True if self-harm, hopelessness, or severe distress appears."),
            "concerningPhrases" to Schema.array(Schema.string()),
            "contextSignals" to Schema.array(Schema.string()),
            "explanation" to Schema.string("2-3 simple, supportive sentences explaining the rating."),
            "uncertaintyNote" to Schema.string("Reminder that AI guidance cannot know full real-life context."),
            "nextSteps" to Schema.array(Schema.string()),
            "safetyGuidance" to Schema.string("Extra urgent guidance if UNSAFE, CONCERNING, or distress detected, else null.", nullable = true)
        ),
        optionalProperties = listOf("factCheckVerdict", "safetyGuidance")
    )

    private val rewriteSchema = Schema.obj(
        properties = mapOf(
            "safetyBlocked" to Schema.boolean("True if request threatens, harasses, or asks for self-harm."),
            "safetyMessage" to Schema.string("Gentle explanation if safetyBlocked is true, else null.", nullable = true),
            "alternatives" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "styleLabel" to Schema.string(),
                        "rewrittenText" to Schema.string()
                    )
                )
            ),
            "tip" to Schema.string("Short encouraging tip.")
        ),
        optionalProperties = listOf("safetyMessage")
    )

    private val supportChatSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string("Warm, age-appropriate AI support reply (2-5 short sentences)."),
            "crisisDetected" to Schema.boolean("True if danger, threats, abuse, or self-harm is mentioned."),
            "suggestTrustedAdult" to Schema.boolean("True if telling a trusted adult would help.")
        )
    )

    private val explainSchema = Schema.obj(
        properties = mapOf(
            "simpleExplanation" to Schema.string("2-3 clear sentences explaining the concept."),
            "example" to Schema.string("1 relatable everyday online example."),
            "encouragement" to Schema.string("1 short uplifting sentence.")
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string("Short safe scenario question (1-2 sentences)."),
            "options" to Schema.array(Schema.string(), "Exactly 3 choices for A, B, and C."),
            "correctIndex" to Schema.integer("Index 0, 1, or 2 of the safest choice."),
            "explanation" to Schema.string("1-2 supportive sentences explaining why.")
        )
    )

    private val roleplaySchema = Schema.obj(
        properties = mapOf(
            "characterReply" to Schema.string("Age-safe in-character response from the peer/friend (1-3 short sentences, never abusive or explicit)."),
            "coachFeedback" to Schema.string("Encouraging 1-2 sentence Upstander Coach note explaining what the student did well or could improve."),
            "kindnessPoints" to Schema.integer("Points awarded from 0 to 10 based on empathy, calm boundary setting, and safety."),
            "suggestedReplies" to Schema.array(Schema.string(), "Exactly 2 helpful, age-appropriate next reply ideas for the student."),
            "scenarioResolved" to Schema.boolean("True if the situation has reached a healthy, safe resolution or boundary.")
        )
    )

    private val kindnessCardSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string("Short uplifting card headline (3-6 words)."),
            "message" to Schema.string("Warm, sincere, age-appropriate 2-3 sentence note in the requested language."),
            "microAction" to Schema.string("One tiny kind next step (e.g., send with a smile or sit together at lunch)."),
            "paletteKey" to Schema.enumeration(listOf("MINT", "AQUA", "YELLOW", "LAVENDER"))
        )
    )

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        temperature: Float
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            this.temperature = temperature
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryCheckModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, checkSchema, 0.25f) }
    private val fallbackCheckModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, checkSchema, 0.25f) }

    private val primaryRewriteModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, rewriteSchema, 0.55f) }
    private val fallbackRewriteModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, rewriteSchema, 0.55f) }

    private val primaryChatModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, supportChatSchema, 0.6f) }
    private val fallbackChatModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, supportChatSchema, 0.6f) }

    private val primaryExplainModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, explainSchema, 0.5f) }
    private val fallbackExplainModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, explainSchema, 0.5f) }

    private val primaryQuizModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, quizSchema, 0.7f) }
    private val fallbackQuizModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, quizSchema, 0.7f) }

    private val primaryRoleplayModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, roleplaySchema, 0.65f) }
    private val fallbackRoleplayModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, roleplaySchema, 0.65f) }

    private val primaryCardModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, kindnessCardSchema, 0.7f) }
    private val fallbackCardModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, kindnessCardSchema, 0.7f) }

    suspend fun generateCheckJson(
        systemPrompt: String,
        userPromptText: String,
        imageBase64DataUrl: String?
    ): Result<Map<String, Any?>> {
        val bitmap = decodeDataUrlBitmap(imageBase64DataUrl)
        return try {
            val jsonText = runWithFallback(primaryCheckModel, fallbackCheckModel) { model ->
                val prompt = content {
                    if (bitmap != null) {
                        image(bitmap)
                    }
                    text("$systemPrompt\n\n$userPromptText")
                }
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            parseJsonMap(jsonText)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Check timed out", e)
            Result.failure(AiServiceException(SafetyGuardrails.sanitizeAiError(httpCode = 0, isTimeout = true)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Check failed on Firebase AI", e)
            Result.failure(AiServiceException(mapFriendlyFirebaseError(e)))
        } finally {
            if (bitmap != null && !bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    suspend fun generateRewriteJson(
        systemPrompt: String,
        userPromptText: String
    ): Result<Map<String, Any?>> = executeTextSchema(
        primary = primaryRewriteModel,
        fallback = fallbackRewriteModel,
        promptText = "$systemPrompt\n\n$userPromptText"
    )

    suspend fun generateSupportChatJson(
        systemPrompt: String,
        historyAndUserPrompt: String
    ): Result<Map<String, Any?>> = executeTextSchema(
        primary = primaryChatModel,
        fallback = fallbackChatModel,
        promptText = "$systemPrompt\n\n$historyAndUserPrompt"
    )

    suspend fun generateExplainJson(
        systemPrompt: String,
        userPrompt: String
    ): Result<Map<String, Any?>> = executeTextSchema(
        primary = primaryExplainModel,
        fallback = fallbackExplainModel,
        promptText = "$systemPrompt\n\n$userPrompt"
    )

    suspend fun generateQuizJson(
        systemPrompt: String,
        userPrompt: String
    ): Result<Map<String, Any?>> = executeTextSchema(
        primary = primaryQuizModel,
        fallback = fallbackQuizModel,
        promptText = "$systemPrompt\n\n$userPrompt"
    )

    suspend fun generateRoleplayTurnJson(
        systemPrompt: String,
        conversationLog: String
    ): Result<Map<String, Any?>> = executeTextSchema(
        primary = primaryRoleplayModel,
        fallback = fallbackRoleplayModel,
        promptText = "$systemPrompt\n\n$conversationLog"
    )

    suspend fun generateKindnessCardJson(
        systemPrompt: String,
        userPrompt: String
    ): Result<Map<String, Any?>> = executeTextSchema(
        primary = primaryCardModel,
        fallback = fallbackCardModel,
        promptText = "$systemPrompt\n\n$userPrompt"
    )

    private suspend fun executeTextSchema(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptText: String
    ): Result<Map<String, Any?>> {
        return try {
            val jsonText = runWithFallback(primary, fallback) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptText).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            parseJsonMap(jsonText)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firebase AI timed out", e)
            Result.failure(AiServiceException(SafetyGuardrails.sanitizeAiError(httpCode = 0, isTimeout = true)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI call failed", e)
            Result.failure(AiServiceException(mapFriendlyFirebaseError(e)))
        }
    }

    private fun parseJsonMap(jsonText: String): Result<Map<String, Any?>> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(AiServiceException("The AI returned an empty response. Please try again."))
        }
        val parsed = try {
            mapAdapter.fromJson(trimmed)
        } catch (_: Exception) {
            null
        }
        return if (parsed != null) {
            Result.success(parsed)
        } else {
            Result.failure(AiServiceException("NEXUS couldn't read the AI response. Please try again."))
        }
    }

    private fun decodeDataUrlBitmap(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val commaIdx = dataUrl.indexOf(',')
        val base64Part = if (commaIdx >= 0) dataUrl.substring(commaIdx + 1) else dataUrl
        return try {
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun mapFriendlyFirebaseError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        return when {
            raw.contains("403") || raw.contains("app check", ignoreCase = true) ->
                "AI verification had a temporary hiccup (${AppCheckDiagnostics.activeProvider}). Please try again."
            raw.contains("network", ignoreCase = true) || raw.contains("unable to resolve host", ignoreCase = true) ->
                SafetyGuardrails.sanitizeAiError(httpCode = 0, isNetworkError = true)
            else -> SafetyGuardrails.sanitizeAiError(httpCode = 503)
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
