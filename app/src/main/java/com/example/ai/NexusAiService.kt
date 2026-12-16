package com.example.ai

import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID

class AiServiceException(message: String) : Exception(message)

/**
 * Centralized AI service layer communicating with OpenAI / OpenRouter using task-specific prompts
 * and strict JSON validation for Check, Rewrite, Support Chat, and Learn.
 */
class NexusAiService(
    private val api: OpenAiApi = OpenAiClientFactory.api,
    private val apiKeyProvider: () -> String = AiConfig::getApiKey
) {

    private val mapAdapter = OpenAiClientFactory.moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    suspend fun checkMessage(message: String): Result<CheckResult> = withContext(Dispatchers.IO) {
        val cleaned = message.trim()
        if (cleaned.isEmpty()) {
            return@withContext Result.failure(AiServiceException("Please enter or paste a message to check."))
        }
        if (cleaned.length > AiConfig.MAX_MESSAGE_LENGTH) {
            return@withContext Result.failure(
                AiServiceException("Please shorten the message to ${AiConfig.MAX_MESSAGE_LENGTH} characters or less.")
            )
        }

        val systemPrompt = """
            You are NEXUS, a calm, child-friendly digital safety assistant made to help young people understand messages they receive.
            Analyze the submitted message carefully for context and tone.
            Consider patterns like bullying, insults, humiliation, threats, coercion, manipulation, hate/discrimination, pressure for personal information, or unsafe secrecy requests.
            IMPORTANT RULES:
            1. Context matters: do not label a clearly playful joke or neutral remark as severe harm without supporting signals, and do not invent context that was not supplied.
            2. Never blame or shame the child. Never diagnose anyone psychologically. Never present AI interpretation as absolute proof of real-world intent.
            3. Use simple, supportive, age-appropriate language for kids and young teens.
            4. Respond ONLY with a valid JSON object matching this exact schema:
            {
              "level": "SAFE" | "UNCLEAR" | "CONCERNING" | "UNSAFE",
              "meterPosition": number between 0.08 and 0.92,
              "shortLabel": "2 to 3 word badge label, e.g. Looks Friendly, Mixed Signals, Hurtful Tone, Unsafe Request",
              "category": "short category name",
              "concerningPhrases": ["exact words or short phrases from the message if any, else empty array"],
              "contextSignals": ["short notes about tone or missing context"],
              "explanation": "2-3 simple sentences explaining why this rating was chosen",
              "uncertaintyNote": "short reminder that AI can miss context or tone",
              "nextSteps": ["2 or 3 practical, safe, constructive next steps"],
              "safetyGuidance": "extra supportive guidance if UNSAFE or CONCERNING, otherwise null"
            }
        """.trimIndent()

        callJsonCompletion(
            systemPrompt = systemPrompt,
            userContent = "Analyze this message:\n\"\"\"$cleaned\"\"\"",
            temperature = 0.25
        ).mapCatching { json ->
            val level = parseAssessmentLevel(json.string("level", "UNCLEAR"))
            val rawPos = json.float("meterPosition", level.defaultMeter)
            val clampedPos = clampMeterForLevel(level, rawPos)
            CheckResult(
                level = level,
                meterPosition = clampedPos,
                shortLabel = json.string("shortLabel").ifBlank { level.displayTitle },
                category = json.string("category").ifBlank { "Tone Check" },
                concerningPhrases = json.stringList("concerningPhrases"),
                contextSignals = json.stringList("contextSignals"),
                explanation = json.string("explanation")
                    .ifBlank { "NEXUS reviewed the wording and tone of this message." },
                uncertaintyNote = json.string("uncertaintyNote")
                    .ifBlank { "AI guidance is just a helper and cannot know the full real-life situation." },
                nextSteps = json.stringList("nextSteps")
                    .ifEmpty { listOf("Take a breath before replying.", "Talk to a trusted adult if this message makes you uncomfortable.") },
                safetyGuidance = json.nullableString("safetyGuidance")
            )
        }
    }

    suspend fun rewriteMessage(
        message: String,
        primaryStyle: RewriteStyle
    ): Result<RewriteResult> = withContext(Dispatchers.IO) {
        val cleaned = message.trim()
        if (cleaned.isEmpty()) {
            return@withContext Result.failure(AiServiceException("Please enter a message you want to rewrite."))
        }
        if (cleaned.length > AiConfig.MAX_MESSAGE_LENGTH) {
            return@withContext Result.failure(
                AiServiceException("Please keep your message under ${AiConfig.MAX_MESSAGE_LENGTH} characters.")
            )
        }

        val systemPrompt = """
            You are NEXUS, a kind communication coach for children and young teens.
            Your goal is to help young users express themselves clearly, safely, and respectfully.
            SAFETY RULES (CRITICAL):
            - Never make threats, bullying, insults, coercion, or manipulation more effective or persuasive.
            - If the user's text asks to threaten, intimidate, harass, manipulate, or describes immediate danger/abuse/self-harm, set "safetyBlocked": true, explain gently in "safetyMessage" why NEXUS cannot rewrite harmful messages and encourage talking to a trusted adult, and return an empty "alternatives" array.
            - Otherwise, generate EXACTLY 3 natural, age-appropriate alternative rewrites that preserve the user's safe meaning without sounding robotic.
              Option 1 must match the requested style "${primaryStyle.label}" (${primaryStyle.promptHint}).
              Options 2 and 3 should offer helpful complementary styles (e.g., Clearer, Shorter, Respectful, Confident, Neutral).
            Respond ONLY with valid JSON matching:
            {
              "safetyBlocked": boolean,
              "safetyMessage": string or null,
              "alternatives": [
                { "styleLabel": "e.g. ${primaryStyle.label}", "rewrittenText": "..." },
                { "styleLabel": "...", "rewrittenText": "..." },
                { "styleLabel": "...", "rewrittenText": "..." }
              ],
              "tip": "1 short encouraging tip for sending this message"
            }
        """.trimIndent()

        callJsonCompletion(
            systemPrompt = systemPrompt,
            userContent = "Requested primary style: ${primaryStyle.label}\nOriginal message:\n\"\"\"$cleaned\"\"\"",
            temperature = 0.55
        ).mapCatching { json ->
            val blocked = json.boolean("safetyBlocked", false)
            val safetyMsg = json.nullableString("safetyMessage")
            val rawAlternatives = (json["alternatives"] as? List<*>) ?: emptyList<Any?>()
            val options = buildList {
                rawAlternatives.take(3).forEachIndexed { idx, entry ->
                    val item = (entry as? Map<*, *>)?.stringKeyed() ?: return@forEachIndexed
                    val text = item.string("rewrittenText")
                    val label = item.string("styleLabel").ifBlank { "Option ${idx + 1}" }
                    if (text.isNotEmpty()) {
                        add(RewriteOption(styleLabel = label, rewrittenText = text))
                    }
                }
            }
            if (!blocked && options.isEmpty()) {
                throw AiServiceException("NEXUS could not create rewrite options right now. Please try again.")
            }
            RewriteResult(
                safetyBlocked = blocked,
                safetyMessage = safetyMsg,
                alternatives = options,
                tip = json.string("tip").ifBlank { "Read your message out loud once before hitting send." }
            )
        }
    }

    suspend fun sendSupportChat(
        history: List<ChatMessage>,
        newMessage: String
    ): Result<SupportChatResponse> = withContext(Dispatchers.IO) {
        val cleaned = newMessage.trim()
        if (cleaned.isEmpty()) {
            return@withContext Result.failure(AiServiceException("Please type a message to chat."))
        }
        if (cleaned.length > AiConfig.MAX_MESSAGE_LENGTH) {
            return@withContext Result.failure(
                AiServiceException("Please shorten your message to ${AiConfig.MAX_MESSAGE_LENGTH} characters or less.")
            )
        }

        val systemPrompt = """
            You are NEXUS (Nurturing Empathy, eXpression, Understanding & Support), a calm, friendly, patient, non-judgmental AI support helper designed by teens for children and young teens.
            Core message: "You deserve to feel heard."
            RULES:
            - Use simple, warm, age-appropriate language.
            - Be an AI helper: NEVER pretend to be human, a therapist, a doctor, a counsellor, or emergency services.
            - NEVER diagnose anyone or blame the child for someone else's hurtful behaviour.
            - NEVER encourage keeping unsafe secrets from trusted adults, and never ask for personal info (full name, address, phone, school).
            - If the user describes immediate danger, physical threats, abuse, exploitation, or self-harm:
              Set "crisisDetected": true and "suggestTrustedAdult": true. Respond calmly, validate their courage in speaking up, strongly encourage telling a trusted adult right away (parent, teacher, school counsellor) or contacting local emergency help if in immediate danger, and never claim you contacted anyone for them.
            Respond ONLY with valid JSON:
            {
              "reply": "your warm, helpful response (2-5 short sentences)",
              "crisisDetected": boolean,
              "suggestTrustedAdult": boolean
            }
        """.trimIndent()

        val apiMessages = mutableListOf(ApiChatMessage("system", systemPrompt))
        history.takeLast(AiConfig.MAX_CHAT_HISTORY_MESSAGES).forEach { msg ->
            apiMessages.add(
                ApiChatMessage(
                    role = if (msg.isUser) "user" else "assistant",
                    content = msg.text
                )
            )
        }
        apiMessages.add(ApiChatMessage("user", cleaned))

        callJsonCompletionWithMessages(apiMessages, temperature = 0.6).mapCatching { json ->
            val reply = json.string("reply")
            if (reply.isEmpty()) {
                throw AiServiceException("NEXUS didn't receive a clear reply. Please try again.")
            }
            SupportChatResponse(
                reply = reply,
                crisisDetected = json.boolean("crisisDetected", false),
                suggestTrustedAdult = json.boolean("suggestTrustedAdult", false)
            )
        }
    }

    suspend fun explainConcept(
        topicTitle: String,
        questionText: String?,
        correctOption: String?
    ): Result<LearnAiExplanation> = withContext(Dispatchers.IO) {
        val systemPrompt = """
            You are NEXUS, a friendly digital safety teacher for children and young teens.
            Explain the requested topic or quiz question in clear, encouraging, age-appropriate language.
            Never shame mistakes; treat every question as a helpful learning moment.
            Respond ONLY with valid JSON:
            {
              "simpleExplanation": "2-3 simple sentences explaining the idea clearly",
              "example": "1 relatable everyday online example for a kid/young teen",
              "encouragement": "1 short uplifting sentence"
            }
        """.trimIndent()

        val userPrompt = buildString {
            append("Topic: $topicTitle\n")
            if (!questionText.isNullOrBlank()) {
                append("Quiz question: $questionText\n")
            }
            if (!correctOption.isNullOrBlank()) {
                append("Helpful answer: $correctOption\n")
            }
            append("Please explain this simply with an everyday example.")
        }

        callJsonCompletion(systemPrompt, userPrompt, temperature = 0.5).mapCatching { json ->
            LearnAiExplanation(
                simpleExplanation = json.string("simpleExplanation")
                    .ifBlank { "This skill helps you stay safe, calm, and respected online." },
                example = json.string("example")
                    .ifBlank { "For example, if someone pressures you in a chat, pausing and asking a trusted adult helps." },
                encouragement = json.string("encouragement")
                    .ifBlank { "Asking questions is a great way to build confidence!" }
            )
        }
    }

    suspend fun generatePracticeQuestion(
        topicId: String,
        topicTitle: String
    ): Result<QuizQuestion> = withContext(Dispatchers.IO) {
        val systemPrompt = """
            You are NEXUS, creating one safe, age-appropriate multiple-choice practice question about digital safety for children (ages 9-14).
            Do not include scary, graphic, or harmful details. Keep it practical and relatable.
            Provide EXACTLY 3 answer options (for A, B, C) and mark which index (0, 1, or 2) is the safest/kindest choice.
            Respond ONLY with valid JSON:
            {
              "question": "short scenario or question (1-2 sentences)",
              "options": ["Option A text", "Option B text", "Option C text"],
              "correctIndex": 0,
              "explanation": "1-2 supportive sentences explaining why that choice helps"
            }
        """.trimIndent()

        callJsonCompletion(
            systemPrompt = systemPrompt,
            userContent = "Create 1 practice question for topic: $topicTitle",
            temperature = 0.65
        ).mapCatching { json ->
            val question = json.string("question")
            val options = json.stringList("options").take(3)
            val correctIndex = json.int("correctIndex", 0).coerceIn(0, 2)
            val explanation = json.string("explanation")
            if (question.isEmpty() || options.size < 3 || explanation.isEmpty()) {
                throw AiServiceException("Could not create a valid practice question. Please try again.")
            }
            QuizQuestion(
                id = "ai_${UUID.randomUUID()}",
                topicId = topicId,
                topicTitle = topicTitle,
                question = question,
                options = options,
                correctIndex = correctIndex,
                explanation = explanation,
                isAiGenerated = true
            )
        }
    }

    private suspend fun callJsonCompletion(
        systemPrompt: String,
        userContent: String,
        temperature: Double
    ): Result<Map<String, Any?>> {
        return callJsonCompletionWithMessages(
            messages = listOf(
                ApiChatMessage("system", systemPrompt),
                ApiChatMessage("user", userContent)
            ),
            temperature = temperature
        )
    }

    private suspend fun callJsonCompletionWithMessages(
        messages: List<ApiChatMessage>,
        temperature: Double
    ): Result<Map<String, Any?>> {
        val apiKey = apiKeyProvider()
        if (apiKey.isEmpty()) {
            return Result.failure(
                AiServiceException("AI API key is not configured yet. Add your OpenRouter or OpenAI key in AI Studio Secrets.")
            )
        }

        val isOpenRouter = AiConfig.isOpenRouterKey(apiKey)
        val endpointUrl = if (isOpenRouter) AiConfig.OPENROUTER_CHAT_URL else AiConfig.OPENAI_CHAT_URL
        val referer = if (isOpenRouter) "https://nexus.app" else null
        val title = if (isOpenRouter) "NEXUS" else null

        data class ModelAttempt(val model: String, val useJsonFormat: Boolean)

        val modelChain = if (isOpenRouter) {
            listOf(
                ModelAttempt(AiConfig.OPENROUTER_PRIMARY_MODEL, useJsonFormat = true),
                ModelAttempt(AiConfig.OPENROUTER_FREE_MODEL, useJsonFormat = true),
                ModelAttempt(AiConfig.OPENROUTER_FREE_MODEL, useJsonFormat = false)
            )
        } else {
            listOf(ModelAttempt(AiConfig.DEFAULT_MODEL, useJsonFormat = true))
        }

        val retryDelaysMs = listOf(1000L, 2200L)
        var modelIndex = 0
        var transientAttempt = 0

        while (true) {
            val current = modelChain[modelIndex]
            try {
                val response = api.createChatCompletion(
                    url = endpointUrl,
                    authorization = "Bearer $apiKey",
                    referer = referer,
                    appTitle = title,
                    request = ChatCompletionRequest(
                        model = current.model,
                        messages = messages,
                        responseFormat = if (current.useJsonFormat) ResponseFormat("json_object") else null,
                        temperature = temperature
                    )
                )

                if (!response.isSuccessful) {
                    val code = response.code()
                    val errorInfo = parseOpenAiError(response.errorBody()?.string())
                    val isQuotaError = errorInfo.code.equals("insufficient_quota", ignoreCase = true) ||
                        errorInfo.type.equals("insufficient_quota", ignoreCase = true) ||
                        errorInfo.message.contains("exceeded your current quota", ignoreCase = true)

                    val shouldFallbackModel = isOpenRouter &&
                        modelIndex + 1 < modelChain.size &&
                        (code in listOf(400, 402, 404, 429, 502, 503, 504))
                    if (shouldFallbackModel) {
                        modelIndex++
                        transientAttempt = 0
                        continue
                    }

                    val isTransientRateOrServer = (code == 429 && !isQuotaError) || code in listOf(502, 503, 504)
                    if (isTransientRateOrServer && transientAttempt < retryDelaysMs.size) {
                        delay(retryDelaysMs[transientAttempt])
                        transientAttempt++
                        continue
                    }

                    val providerTag = if (isOpenRouter) "OpenRouter (${current.model})" else "OpenAI (${current.model})"
                    val serverMsg = errorInfo.message.take(140)
                    val friendlyError = when {
                        code == 401 -> "[$providerTag] API key wasn't accepted. Check your key in the AI Studio Secrets panel."
                        code == 402 -> "[$providerTag] Insufficient credits for paid models and free fallback is busy. Try again in a moment."
                        code == 429 && isOpenRouter -> "[$providerTag] OpenRouter rate/quota limit reached${if (serverMsg.isNotBlank()) ": $serverMsg" else ". Please try again in a moment."}"
                        code == 429 && isQuotaError -> "[$providerTag] Your OpenAI key has no available API credits (insufficient_quota). If you meant to use OpenRouter, update OPENAI_API_KEY or set OPENROUTER_API_KEY to your sk-or-v1-... key in AI Studio Secrets."
                        code == 429 -> "[$providerTag] Rate limit reached for a moment. Wait 10–20 seconds and tap Try Again."
                        code == 400 || code == 404 -> {
                            val detail = errorInfo.message.ifBlank { errorInfo.code.ifBlank { "invalid_request" } }
                            "[$providerTag] Request error: $detail"
                        }
                        code in 500..599 -> "[$providerTag] Server error ($code). Please try again in a moment."
                        else -> "[$providerTag] NEXUS couldn't reach the AI helper (HTTP $code). Please try again."
                    }
                    return Result.failure(AiServiceException(friendlyError))
                }

                val rawContent = response.body()
                    ?.choices
                    ?.firstOrNull()
                    ?.message
                    ?.content
                    ?.trim()

                if (rawContent.isNullOrEmpty()) {
                    if (isOpenRouter && modelIndex + 1 < modelChain.size) {
                        modelIndex++
                        continue
                    }
                    return Result.failure(AiServiceException("The AI returned an empty response. Please try again."))
                }

                val extractedJson = extractJsonObject(rawContent)
                val parsed = extractedJson?.let { mapAdapter.fromJson(it) }
                if (parsed == null) {
                    if (isOpenRouter && modelIndex + 1 < modelChain.size) {
                        modelIndex++
                        continue
                    }
                    return Result.failure(AiServiceException("NEXUS couldn't read the AI response. Please try again."))
                }

                return Result.success(parsed)
            } catch (_: SocketTimeoutException) {
                if (isOpenRouter && modelIndex + 1 < modelChain.size) {
                    modelIndex++
                    continue
                }
                if (transientAttempt < retryDelaysMs.size) {
                    delay(retryDelaysMs[transientAttempt])
                    transientAttempt++
                    continue
                }
                return Result.failure(AiServiceException("The AI took a little too long to reply. Please try again."))
            } catch (_: IOException) {
                return Result.failure(AiServiceException("Couldn't connect to the AI service. Check your internet connection and retry."))
            } catch (e: AiServiceException) {
                return Result.failure(e)
            } catch (_: Exception) {
                if (isOpenRouter && modelIndex + 1 < modelChain.size) {
                    modelIndex++
                    continue
                }
                return Result.failure(AiServiceException("Something unexpected happened while talking to AI. Please try again."))
            }
        }
    }

    private fun extractJsonObject(raw: String): String? {
        val unfenced = raw
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = unfenced.indexOf('{')
        val end = unfenced.lastIndexOf('}')
        return if (start >= 0 && end > start) unfenced.substring(start, end + 1) else null
    }

    private data class OpenAiErrorInfo(
        val code: String = "",
        val type: String = "",
        val message: String = ""
    )

    private fun parseOpenAiError(rawBody: String?): OpenAiErrorInfo {
        if (rawBody.isNullOrBlank()) return OpenAiErrorInfo()
        return try {
            val root = mapAdapter.fromJson(rawBody) ?: return OpenAiErrorInfo()
            val err = (root["error"] as? Map<*, *>)?.stringKeyed() ?: return OpenAiErrorInfo()
            OpenAiErrorInfo(
                code = err.string("code"),
                type = err.string("type"),
                message = err.string("message")
            )
        } catch (_: Exception) {
            OpenAiErrorInfo()
        }
    }

    private fun parseAssessmentLevel(raw: String): AssessmentLevel {
        return when (raw.trim().uppercase()) {
            "SAFE" -> AssessmentLevel.SAFE
            "UNCLEAR" -> AssessmentLevel.UNCLEAR
            "CONCERNING" -> AssessmentLevel.CONCERNING
            "UNSAFE" -> AssessmentLevel.UNSAFE
            else -> AssessmentLevel.UNCLEAR
        }
    }

    private fun clampMeterForLevel(level: AssessmentLevel, candidate: Float): Float {
        val safeCandidate = if (candidate.isNaN()) level.defaultMeter else candidate
        return when (level) {
            AssessmentLevel.SAFE -> safeCandidate.coerceIn(0.08f, 0.28f)
            AssessmentLevel.UNCLEAR -> safeCandidate.coerceIn(0.32f, 0.58f)
            AssessmentLevel.CONCERNING -> safeCandidate.coerceIn(0.62f, 0.80f)
            AssessmentLevel.UNSAFE -> safeCandidate.coerceIn(0.82f, 0.94f)
        }
    }

    private fun Map<*, *>.stringKeyed(): Map<String, Any?> =
        entries.mapNotNull { (k, v) -> (k as? String)?.let { it to v } }.toMap()

    private fun Map<String, Any?>.string(key: String, default: String = ""): String =
        (this[key] as? String)?.trim() ?: default

    private fun Map<String, Any?>.nullableString(key: String): String? {
        val value = (this[key] as? String)?.trim() ?: return null
        return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }

    private fun Map<String, Any?>.float(key: String, default: Float): Float =
        (this[key] as? Number)?.toFloat() ?: default

    private fun Map<String, Any?>.int(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.boolean(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    private fun Map<String, Any?>.stringList(key: String): List<String> {
        val raw = this[key] as? List<*> ?: return emptyList()
        return raw.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
    }
}
