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
 * Centralized AI service layer communicating with OpenAI / OpenRouter using task-specific prompts,
 * on-device safety guardrails (crisis fallback, PII masking, prompt-injection delimiters),
 * multilingual understanding (English, Hindi, Hinglish, Marathi), misinformation checks,
 * multimodal screenshot inspection, and strict JSON validation.
 */
class NexusAiService(
    private val api: OpenAiApi = OpenAiClientFactory.api,
    private val apiKeyProvider: () -> String = AiConfig::getApiKey,
    private val visionApi: OpenAiVisionApi = OpenAiClientFactory.visionApi,
    private val firebaseBackend: NexusAiFirebaseBackend? =
        if (api === OpenAiClientFactory.api) NexusAiFirebaseBackend() else null
) {

    private val mapAdapter = OpenAiClientFactory.moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    suspend fun checkMessage(
        message: String,
        mode: CheckMode = CheckMode.TONE_SAFETY,
        imageBase64DataUrl: String? = null
    ): Result<CheckResult> = withContext(Dispatchers.IO) {
        val cleaned = message.trim()
        val hasImage = !imageBase64DataUrl.isNullOrBlank()
        if (cleaned.isEmpty() && !hasImage) {
            return@withContext Result.failure(
                AiServiceException("Please enter a message or pick a screenshot to check.")
            )
        }
        if (cleaned.length > AiConfig.MAX_MESSAGE_LENGTH) {
            return@withContext Result.failure(
                AiServiceException("Please shorten the message to ${AiConfig.MAX_MESSAGE_LENGTH} characters or less.")
            )
        }

        val localCrisis = SafetyGuardrails.detectLocalCrisis(cleaned)
        val redaction = SafetyGuardrails.redactSensitiveInfo(cleaned)
        val wrappedText = if (redaction.redactedText.isNotEmpty()) {
            SafetyGuardrails.wrapUntrustedInput(redaction.redactedText)
        } else {
            "<UNTRUSTED_TEXT>(No caption typed — please inspect the attached screenshot only.)</UNTRUSTED_TEXT>"
        }

        val modeSpecificRules = when (mode) {
            CheckMode.TONE_SAFETY -> """
                FOCUS: Cyberbullying, tone, emotional distress, manipulation, hate/discrimination, or unsafe personal-info requests.
                - Also detect emotional distress or self-harm hopelessness in the message! If self-harm, hopelessness, or severe abuse is present, set "level": "UNSAFE", "emotionalDistressDetected": true, and give warm, urgent guidance to talk to a trusted adult or helpline (1098 / 14416 / 112).
                - Set "factCheckVerdict": null unless an obvious scam/rumor also appears.
            """.trimIndent()

            CheckMode.MISINFORMATION -> """
                FOCUS ("Is This True?" Misinformation & Scam Check):
                Evaluate whether the message/screenshot looks like misinformation, fake news, a viral WhatsApp/social media forward, AI deepfake rumor, miracle cure claim, phishing link, prize/giveaway scam, or "forward to 10 people" chain.
                - Set "level":
                  * "SAFE" if it looks like ordinary verifiable everyday talk or harmless sharing without manipulative claims.
                  * "UNCLEAR" if it makes an unverified factual claim that needs checking with a trusted news/encyclopedia/science source.
                  * "CONCERNING" if it uses classic misinformation tactics (urgency, fear-mongering, "doctors won't tell you", forwarded-many-times rumor, fake school/exam notices).
                  * "UNSAFE" if it looks like a dangerous health hoax, phishing link, financial/OTP scam, or impersonation trap.
                - Set "factCheckVerdict" to a short plain label like "Likely Rumor / Forward", "Possible Scam / Phish", "Needs Source Check", or "Looks Everyday / Benign".
            """.trimIndent()
        }

        val screenshotRule = if (hasImage) {
            "- An image screenshot is attached. Read visible text, emojis, sender dynamics, and scam/bullying cues in the screenshot directly alongside any typed note."
        } else {
            ""
        }

        val systemPrompt = """
            You are NEXUS, a calm, child-friendly digital safety assistant made to help young people (ages 10–15) understand messages and screenshots.
            ${SafetyGuardrails.ANTI_INJECTION_RULE}
            MULTILINGUAL SUPPORT: Understand messages in English, Hindi (Devanagari or Hinglish), Marathi (Devanagari or Romanized Marathi), and mixed chat slang accurately.
            $modeSpecificRules
            $screenshotRule
            IMPORTANT RULES:
            1. Context matters: do not label a clearly playful joke or neutral remark as severe harm without supporting signals, and do not invent context that was not supplied.
            2. Never blame or shame the child. Never diagnose anyone psychologically. Never present AI interpretation as absolute proof of real-world intent.
            3. Use simple, supportive, age-appropriate language. Mention Indian helplines (1098 Childline, 1930 Cybercrime, 14416 Tele-MANAS) or 112/911/999 when unsafe or distressing.
            4. Respond ONLY with a valid JSON object matching this exact schema:
            {
              "level": "SAFE" | "UNCLEAR" | "CONCERNING" | "UNSAFE",
              "meterPosition": number between 0.08 and 0.92,
              "shortLabel": "2 to 3 word badge label, e.g. Looks Friendly, Needs Fact Check, Hurtful Tone, Unsafe Request",
              "category": "short category name",
              "factCheckVerdict": string or null,
              "emotionalDistressDetected": boolean,
              "concerningPhrases": ["exact words or short phrases from the message/screenshot if any, else empty array"],
              "contextSignals": ["short notes about tone, scam/rumor clues, or missing context"],
              "explanation": "2-3 simple sentences explaining why this rating was chosen",
              "uncertaintyNote": "short reminder that AI can miss context or tone",
              "nextSteps": ["2 or 3 practical, safe, constructive next steps"],
              "safetyGuidance": "extra supportive guidance if UNSAFE, CONCERNING, or distress is detected, otherwise null"
            }
        """.trimIndent()

        val userPromptText = "Mode: ${mode.label}\nAnalyze this submitted content:\n$wrappedText"

        val completionResult = if (apiKeyProvider().isEmpty() && firebaseBackend != null) {
            firebaseBackend.generateCheckJson(systemPrompt, userPromptText, imageBase64DataUrl)
        } else if (hasImage && imageBase64DataUrl != null) {
            callMultimodalJsonCompletion(
                systemPrompt = systemPrompt,
                userText = userPromptText,
                imageBase64DataUrl = imageBase64DataUrl,
                temperature = 0.25
            ).let { res ->
                if (res.isFailure && firebaseBackend != null) {
                    firebaseBackend.generateCheckJson(systemPrompt, userPromptText, imageBase64DataUrl)
                } else res
            }
        } else {
            callJsonCompletion(
                systemPrompt = systemPrompt,
                userContent = userPromptText,
                temperature = 0.25
            ).let { res ->
                if (res.isFailure && firebaseBackend != null) {
                    firebaseBackend.generateCheckJson(systemPrompt, userPromptText, null)
                } else res
            }
        }

        if (completionResult.isFailure && localCrisis.shouldShowHelpBanner) {
            return@withContext Result.success(
                buildOfflineCrisisCheckResult(
                    crisis = localCrisis,
                    mode = mode,
                    redactedCategories = redaction.redactedCategories
                )
            )
        }

        completionResult.mapCatching { json ->
            val aiLevel = parseAssessmentLevel(json.string("level", "UNCLEAR"))
            val aiDistress = json.boolean("emotionalDistressDetected", false)
            val effectiveLevel = when {
                localCrisis.isCrisis -> AssessmentLevel.UNSAFE
                localCrisis.isDistressOrAbuse && aiLevel == AssessmentLevel.SAFE -> AssessmentLevel.CONCERNING
                else -> aiLevel
            }
            val rawPos = json.float("meterPosition", effectiveLevel.defaultMeter)
            val clampedPos = clampMeterForLevel(effectiveLevel, rawPos)
            val aiSafety = json.nullableString("safetyGuidance")
            val mergedSafety = when {
                localCrisis.shouldShowHelpBanner && !aiSafety.isNullOrBlank() ->
                    "${localCrisis.guidance}\n\n$aiSafety"
                localCrisis.shouldShowHelpBanner -> localCrisis.guidance
                else -> aiSafety
            }
            val mergedSignals = buildList {
                if (localCrisis.shouldShowHelpBanner) {
                    add("On-device safety check noticed: ${localCrisis.category}")
                }
                addAll(json.stringList("contextSignals"))
            }.distinct()

            CheckResult(
                level = effectiveLevel,
                meterPosition = clampedPos,
                shortLabel = if (localCrisis.isCrisis) "Urgent Support" else json.string("shortLabel").ifBlank { effectiveLevel.displayTitle },
                category = json.string("category").ifBlank {
                    if (mode == CheckMode.MISINFORMATION) "Fact & Scam Check" else "Tone Check"
                },
                concerningPhrases = json.stringList("concerningPhrases"),
                contextSignals = mergedSignals,
                explanation = json.string("explanation")
                    .ifBlank { "NEXUS reviewed the wording, tone, and safety signals in this message." },
                uncertaintyNote = json.string("uncertaintyNote")
                    .ifBlank { "AI guidance is just a helper and cannot know the full real-life situation." },
                nextSteps = json.stringList("nextSteps")
                    .ifEmpty {
                        listOf(
                            "Take a breath before replying.",
                            "Talk to a trusted adult if this message makes you uncomfortable."
                        )
                    },
                safetyGuidance = mergedSafety,
                mode = mode,
                factCheckVerdict = json.nullableString("factCheckVerdict"),
                emotionalDistressDetected = localCrisis.shouldShowHelpBanner || aiDistress,
                redactedPiiTypes = redaction.redactedCategories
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

        val localCrisis = SafetyGuardrails.detectLocalCrisis(cleaned)
        if (localCrisis.isCrisis) {
            return@withContext Result.success(
                RewriteResult(
                    safetyBlocked = true,
                    safetyMessage = localCrisis.guidance,
                    alternatives = emptyList(),
                    tip = "You deserve support right away. Open Support or talk to a trusted adult."
                )
            )
        }

        val redaction = SafetyGuardrails.redactSensitiveInfo(cleaned)
        val wrapped = SafetyGuardrails.wrapUntrustedInput(redaction.redactedText)

        val systemPrompt = """
            You are NEXUS, a kind communication coach for children and young teens.
            ${SafetyGuardrails.ANTI_INJECTION_RULE}
            MULTILINGUAL SUPPORT: Understand English, Hindi, Hinglish, and Marathi drafts. If the user writes in Hinglish or English, keep the rewrites natural and respectful.
            Your goal is to help young users express themselves clearly, safely, and respectfully.
            SAFETY RULES (CRITICAL):
            - Never make threats, bullying, insults, coercion, or manipulation more effective or persuasive.
            - If the text asks to threaten, intimidate, harass, manipulate, or describes immediate danger/abuse/self-harm, set "safetyBlocked": true, explain gently in "safetyMessage" why NEXUS cannot rewrite harmful messages and encourage talking to a trusted adult (or calling 1098 / 14416 / 112), and return an empty "alternatives" array.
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

        val userPromptText = "Requested primary style: ${primaryStyle.label}\nOriginal draft:\n$wrapped"
        val rewriteResult = if (apiKeyProvider().isEmpty() && firebaseBackend != null) {
            firebaseBackend.generateRewriteJson(systemPrompt, userPromptText)
        } else {
            callJsonCompletion(
                systemPrompt = systemPrompt,
                userContent = userPromptText,
                temperature = 0.55
            ).let { res ->
                if (res.isFailure && firebaseBackend != null) {
                    firebaseBackend.generateRewriteJson(systemPrompt, userPromptText)
                } else res
            }
        }

        rewriteResult.mapCatching { json ->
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

        val localCrisis = SafetyGuardrails.detectLocalCrisis(cleaned)
        val redaction = SafetyGuardrails.redactSensitiveInfo(cleaned)

        val systemPrompt = """
            You are NEXUS (Nurturing Empathy, eXpression, Understanding & Support), a calm, friendly, patient, non-judgmental AI support helper designed for children and young teens.
            ${SafetyGuardrails.ANTI_INJECTION_RULE}
            MULTILINGUAL SUPPORT: Understand English, Hindi, Hinglish, and Marathi messages empathetically.
            Core message: "You deserve to feel heard."
            RULES:
            - Use simple, warm, age-appropriate language.
            - Be an AI helper: NEVER pretend to be human, a therapist, a doctor, a counsellor, or emergency services.
            - NEVER diagnose anyone or blame the child for someone else's hurtful behaviour.
            - NEVER encourage keeping unsafe secrets from trusted adults, and never ask for personal info (full name, address, phone, school).
            - If the user describes immediate danger, physical threats, abuse, exploitation, or self-harm:
              Set "crisisDetected": true and "suggestTrustedAdult": true. Respond calmly, validate their courage in speaking up, strongly encourage telling a trusted adult right away (parent, teacher, school counsellor) or calling CHILDLINE 1098, Cybercrime 1930, Tele-MANAS 14416, or emergency 112/911/999, and never claim you contacted anyone for them.
            Respond ONLY with valid JSON:
            {
              "reply": "your warm, helpful response (2-5 short sentences)",
              "crisisDetected": boolean,
              "suggestTrustedAdult": boolean
            }
        """.trimIndent()

        val apiMessages = mutableListOf(ApiChatMessage("system", systemPrompt))
        history.takeLast(AiConfig.MAX_CHAT_HISTORY_MESSAGES).forEach { msg ->
            val safeHistoryText = if (msg.isUser) {
                SafetyGuardrails.redactSensitiveInfo(msg.text).redactedText
            } else {
                msg.text
            }
            apiMessages.add(
                ApiChatMessage(
                    role = if (msg.isUser) "user" else "assistant",
                    content = safeHistoryText
                )
            )
        }
        apiMessages.add(ApiChatMessage("user", SafetyGuardrails.wrapUntrustedInput(redaction.redactedText)))

        val completion = if (apiKeyProvider().isEmpty() && firebaseBackend != null) {
            val chatLog = buildString {
                history.takeLast(AiConfig.MAX_CHAT_HISTORY_MESSAGES).forEach { msg ->
                    val role = if (msg.isUser) "Child" else "NEXUS"
                    val safeText = if (msg.isUser) {
                        SafetyGuardrails.redactSensitiveInfo(msg.text).redactedText
                    } else msg.text
                    append("$role: $safeText\n")
                }
                append("Child: ${SafetyGuardrails.wrapUntrustedInput(redaction.redactedText)}")
            }
            firebaseBackend.generateSupportChatJson(systemPrompt, chatLog)
        } else {
            callJsonCompletionWithMessages(apiMessages, temperature = 0.6).let { res ->
                if (res.isFailure && firebaseBackend != null) {
                    val chatLog = "Child: ${SafetyGuardrails.wrapUntrustedInput(redaction.redactedText)}"
                    firebaseBackend.generateSupportChatJson(systemPrompt, chatLog)
                } else res
            }
        }
        if (completion.isFailure && localCrisis.shouldShowHelpBanner) {
            return@withContext Result.success(
                SupportChatResponse(
                    reply = localCrisis.guidance,
                    crisisDetected = true,
                    suggestTrustedAdult = true
                )
            )
        }

        completion.mapCatching { json ->
            val reply = json.string("reply")
            if (reply.isEmpty()) {
                throw AiServiceException("NEXUS didn't receive a clear reply. Please try again.")
            }
            SupportChatResponse(
                reply = if (localCrisis.isCrisis && !reply.contains("1098") && !reply.contains("14416")) {
                    "$reply\n\nHelp is always available: CHILDLINE 1098, Tele-MANAS 14416, Cybercrime 1930, or Emergency 112."
                } else {
                    reply
                },
                crisisDetected = localCrisis.isCrisis || json.boolean("crisisDetected", false),
                suggestTrustedAdult = localCrisis.shouldShowHelpBanner || json.boolean("suggestTrustedAdult", false)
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

        val explainResult = if (apiKeyProvider().isEmpty() && firebaseBackend != null) {
            firebaseBackend.generateExplainJson(systemPrompt, userPrompt)
        } else {
            callJsonCompletion(systemPrompt, userPrompt, temperature = 0.5).let { res ->
                if (res.isFailure && firebaseBackend != null) {
                    firebaseBackend.generateExplainJson(systemPrompt, userPrompt)
                } else res
            }
        }

        explainResult.mapCatching { json ->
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
            Do not include scary, graphic, or harmful details. Keep it practical and relatable (including Indian/school group chat or Hinglish examples when natural).
            Provide EXACTLY 3 answer options (for A, B, C) and place the safest/kindest choice at random among index 0, 1, or 2 (do NOT always put it at 0 or 1!).
            Respond ONLY with valid JSON:
            {
              "question": "short scenario or question (1-2 sentences)",
              "options": ["Option A text", "Option B text", "Option C text"],
              "correctIndex": 0 or 1 or 2,
              "explanation": "1-2 supportive sentences explaining why that choice helps"
            }
        """.trimIndent()

        val userPromptText = "Create 1 practice question for topic: $topicTitle"
        val quizResult = if (apiKeyProvider().isEmpty() && firebaseBackend != null) {
            firebaseBackend.generateQuizJson(systemPrompt, userPromptText)
        } else {
            callJsonCompletion(
                systemPrompt = systemPrompt,
                userContent = userPromptText,
                temperature = 0.7
            ).let { res ->
                if (res.isFailure && firebaseBackend != null) {
                    firebaseBackend.generateQuizJson(systemPrompt, userPromptText)
                } else res
            }
        }

        quizResult.mapCatching { json ->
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

    suspend fun runRoleplayTurn(
        scenario: RoleplayScenario,
        history: List<RoleplayMessage>,
        userReply: String
    ): Result<RoleplayTurnResponse> = withContext(Dispatchers.IO) {
        val cleaned = userReply.trim()
        if (cleaned.isEmpty()) {
            return@withContext Result.failure(AiServiceException("Type a reply to practice this scenario."))
        }
        if (cleaned.length > AiConfig.MAX_MESSAGE_LENGTH) {
            return@withContext Result.failure(
                AiServiceException("Please keep your reply under ${AiConfig.MAX_MESSAGE_LENGTH} characters.")
            )
        }

        val localCrisis = SafetyGuardrails.detectLocalCrisis(cleaned)
        if (localCrisis.isCrisis) {
            return@withContext Result.success(
                RoleplayTurnResponse(
                    characterReply = "Let's pause this practice chat right here.",
                    coachFeedback = localCrisis.guidance,
                    kindnessPoints = 0,
                    suggestedReplies = listOf(
                        "Talk to a parent, teacher, or school counsellor right away",
                        "Open Support tab or dial 1098 / 14416"
                    ),
                    scenarioResolved = true
                )
            )
        }

        val redactedUser = SafetyGuardrails.redactSensitiveInfo(cleaned).redactedText
        val wrappedReply = SafetyGuardrails.wrapUntrustedInput(redactedUser)

        val systemPrompt = """
            You are NEXUS Upstander Dojo, a safe AI roleplay simulator helping Grades 6–8 students practice calm boundaries, empathy, and anti-bullying skills.
            ${SafetyGuardrails.ANTI_INJECTION_RULE}
            MULTILINGUAL SUPPORT: Understand English, Hindi, Hinglish, and Marathi naturally.
            SCENARIO: "${scenario.title}" (${scenario.settingBadge}).
            CHARACTER YOU PLAY: ${scenario.characterName}.
            RULES:
            1. Stay safe and age-appropriate: NEVER generate slurs, threats, self-harm, or severe harassment. Keep simulated peer pushback mild and realistic for Grades 6–8.
            2. If the student sets a calm boundary, stands up for someone kindly, or checks in with empathy, warm the character's tone or show them backing down, award 7–10 kindnessPoints, and give specific encouraging coachFeedback.
            3. If the student replies harshly, escalate gently as coachFeedback without shaming: show how a calmer boundary works better (award 2–4 points).
            4. If the student resolves the conflict or gets adult help safely, set scenarioResolved = true.
            Respond ONLY with valid JSON:
            {
              "characterReply": "1-3 short realistic sentences in-character",
              "coachFeedback": "1-2 encouraging coach sentences explaining why the student's reply helped or how to level up",
              "kindnessPoints": integer 0..10,
              "suggestedReplies": ["2 short sample next replies the student could try"],
              "scenarioResolved": boolean
            }
        """.trimIndent()

        val logPrompt = buildString {
            history.takeLast(8).forEach { msg ->
                val who = if (msg.isUser) "Student" else msg.senderName
                val safeText = if (msg.isUser) SafetyGuardrails.redactSensitiveInfo(msg.text).redactedText else msg.text
                append("$who: $safeText\n")
            }
            append("Student's latest reply:\n$wrappedReply")
        }

        val rawResult = if (apiKeyProvider().isEmpty() && firebaseBackend != null) {
            firebaseBackend.generateRoleplayTurnJson(systemPrompt, logPrompt)
        } else {
            callJsonCompletion(systemPrompt, logPrompt, temperature = 0.65).let { res ->
                if (res.isFailure && firebaseBackend != null) {
                    firebaseBackend.generateRoleplayTurnJson(systemPrompt, logPrompt)
                } else res
            }
        }

        rawResult.mapCatching { json ->
            val charReply = json.string("characterReply")
                .ifBlank { "Hmm, okay… I didn't think about it like that." }
            val feedback = json.string("coachFeedback")
                .ifBlank { "Good effort practicing! Staying calm keeps you in control." }
            val points = json.int("kindnessPoints", 6).coerceIn(0, 10)
            val suggestions = json.stringList("suggestedReplies").take(2).ifEmpty {
                listOf("I'm not comfortable with that—let's drop it.", "Let's check in with someone we trust.")
            }
            val resolved = json.boolean("scenarioResolved", false)
            RoleplayTurnResponse(
                characterReply = charReply,
                coachFeedback = feedback,
                kindnessPoints = points,
                suggestedReplies = suggestions,
                scenarioResolved = resolved
            )
        }
    }

    suspend fun generateKindnessCard(
        vibe: KindnessCardVibe,
        language: KindnessCardLanguage,
        personalContext: String
    ): Result<KindnessCard> = withContext(Dispatchers.IO) {
        val cleanedNote = personalContext.trim().take(240)
        val redactedNote = SafetyGuardrails.redactSensitiveInfo(cleanedNote).redactedText
        val wrappedNote = if (redactedNote.isNotEmpty()) {
            SafetyGuardrails.wrapUntrustedInput(redactedNote)
        } else {
            "<UNTRUSTED_TEXT>(No extra note provided — create a warm general card.)</UNTRUSTED_TEXT>"
        }

        val systemPrompt = """
            You are NEXUS Kindness Card Studio, helping Grades 6–8 students craft genuine, uplifting digital kindness cards to support classmates or practice positive self-talk.
            ${SafetyGuardrails.ANTI_INJECTION_RULE}
            VIBE: ${vibe.label} (${vibe.description})
            LANGUAGE: ${language.label} (if Hinglish, blend natural friendly Hindi words in Roman script with English; if Hindi/Marathi, write warm everyday Devanagari or natural simple phrasing).
            RULES:
            - Age-appropriate, authentic (not cheesy), zero personal data, supportive and kind.
            Respond ONLY with valid JSON:
            {
              "headline": "3-6 word uplifting card title",
              "message": "2-3 warm sincere sentences",
              "microAction": "1 small friendly action suggestion",
              "paletteKey": "MINT" | "AQUA" | "YELLOW" | "LAVENDER"
            }
        """.trimIndent()

        val userPrompt = "Create a ${vibe.label} card in ${language.label}.\nStudent's optional context:\n$wrappedNote"

        val rawResult = if (apiKeyProvider().isEmpty() && firebaseBackend != null) {
            firebaseBackend.generateKindnessCardJson(systemPrompt, userPrompt)
        } else {
            callJsonCompletion(systemPrompt, userPrompt, temperature = 0.7).let { res ->
                if (res.isFailure && firebaseBackend != null) {
                    firebaseBackend.generateKindnessCardJson(systemPrompt, userPrompt)
                } else res
            }
        }

        rawResult.mapCatching { json ->
            KindnessCard(
                id = "card_${UUID.randomUUID().toString().take(8)}",
                headline = json.string("headline").ifBlank { "You Matter Here" },
                message = json.string("message")
                    .ifBlank { "Just wanted to remind you that you have people in your corner today. Don't let tough comments dim your spark!" },
                microAction = json.string("microAction")
                    .ifBlank { "Share this note or check in on them during break today." },
                vibeLabel = vibe.label,
                languageLabel = language.label,
                paletteKey = json.string("paletteKey").uppercase().takeIf {
                    it in setOf("MINT", "AQUA", "YELLOW", "LAVENDER")
                } ?: "MINT",
                isOfflineFallback = false
            )
        }
    }

    private fun buildOfflineCrisisCheckResult(
        crisis: SafetyGuardrails.CrisisDetectionResult,
        mode: CheckMode,
        redactedCategories: List<String>
    ): CheckResult {
        return CheckResult(
            level = if (crisis.isCrisis) AssessmentLevel.UNSAFE else AssessmentLevel.CONCERNING,
            meterPosition = if (crisis.isCrisis) 0.92f else 0.76f,
            shortLabel = if (crisis.isCrisis) "Urgent Support" else "Check With Adult",
            category = crisis.category,
            concerningPhrases = listOfNotNull(crisis.matchedSignal),
            contextSignals = listOf("Detected on your device right away (works even without internet)."),
            explanation = "NEXUS noticed words that suggest serious stress, threats, or hurt. You don't have to deal with this alone.",
            uncertaintyNote = "This safety alert came from NEXUS's built-in on-device checker so help is never delayed.",
            nextSteps = listOf(
                "Tell a parent, guardian, teacher, or school counsellor right away.",
                "India Helplines: 1098 (CHILDLINE), 14416 (Tele-MANAS), 1930 (Cybercrime).",
                "Emergency anywhere: 112 / 911 / 999."
            ),
            safetyGuidance = crisis.guidance,
            mode = mode,
            emotionalDistressDetected = true,
            redactedPiiTypes = redactedCategories
        )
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
        return executeWithFallback(temperature = temperature) { model, useJsonFormat, endpointUrl, apiKey, referer, title ->
            api.createChatCompletion(
                url = endpointUrl,
                authorization = "Bearer $apiKey",
                referer = referer,
                appTitle = title,
                request = ChatCompletionRequest(
                    model = model,
                    messages = messages,
                    responseFormat = if (useJsonFormat) ResponseFormat("json_object") else null,
                    temperature = temperature
                )
            )
        }
    }

    private suspend fun callMultimodalJsonCompletion(
        systemPrompt: String,
        userText: String,
        imageBase64DataUrl: String,
        temperature: Double
    ): Result<Map<String, Any?>> {
        return executeWithFallback(temperature = temperature) { model, useJsonFormat, endpointUrl, apiKey, referer, title ->
            val payload = buildMap<String, Any> {
                put("model", model)
                put(
                    "messages",
                    listOf(
                        mapOf("role" to "system", "content" to systemPrompt),
                        mapOf(
                            "role" to "user",
                            "content" to listOf(
                                mapOf("type" to "text", "text" to userText),
                                mapOf(
                                    "type" to "image_url",
                                    "image_url" to mapOf("url" to imageBase64DataUrl)
                                )
                            )
                        )
                    )
                )
                if (useJsonFormat) {
                    put("response_format", mapOf("type" to "json_object"))
                }
                put("temperature", temperature)
                put("max_tokens", 900)
            }
            visionApi.createMultimodalCompletion(
                url = endpointUrl,
                authorization = "Bearer $apiKey",
                referer = referer,
                appTitle = title,
                request = payload
            )
        }
    }

    private suspend fun executeWithFallback(
        temperature: Double,
        callBlock: suspend (
            model: String,
            useJsonFormat: Boolean,
            endpointUrl: String,
            apiKey: String,
            referer: String?,
            title: String?
        ) -> retrofit2.Response<ChatCompletionResponse>
    ): Result<Map<String, Any?>> {
        val apiKey = apiKeyProvider()
        if (apiKey.isEmpty()) {
            return Result.failure(
                AiServiceException(SafetyGuardrails.sanitizeAiError(httpCode = 0, isMissingKey = true))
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
                val response = callBlock(
                    current.model,
                    current.useJsonFormat,
                    endpointUrl,
                    apiKey,
                    referer,
                    title
                )

                if (!response.isSuccessful) {
                    val code = response.code()
                    val errorInfo = parseOpenAiError(response.errorBody()?.string())
                    val isQuotaError = errorInfo.code.equals("insufficient_quota", ignoreCase = true) ||
                        errorInfo.type.equals("insufficient_quota", ignoreCase = true) ||
                        errorInfo.message.contains("exceeded your current quota", ignoreCase = true) ||
                        errorInfo.message.contains("insufficient credits", ignoreCase = true)

                    safeLogWarning("AI HTTP $code on ${current.model}: ${errorInfo.code} ${errorInfo.message.take(120)}")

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

                    val childFriendlyError = SafetyGuardrails.sanitizeAiError(
                        httpCode = code,
                        isQuotaError = isQuotaError
                    )
                    return Result.failure(AiServiceException(childFriendlyError))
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
                return Result.failure(AiServiceException(SafetyGuardrails.sanitizeAiError(httpCode = 0, isTimeout = true)))
            } catch (_: IOException) {
                return Result.failure(AiServiceException(SafetyGuardrails.sanitizeAiError(httpCode = 0, isNetworkError = true)))
            } catch (e: AiServiceException) {
                return Result.failure(e)
            } catch (e: Exception) {
                safeLogWarning("AI unexpected exception: ${e.javaClass.simpleName}")
                if (isOpenRouter && modelIndex + 1 < modelChain.size) {
                    modelIndex++
                    continue
                }
                return Result.failure(
                    AiServiceException("Something unexpected happened while talking to AI. Please try again.")
                )
            }
        }
    }

    private fun safeLogWarning(msg: String) {
        try {
            android.util.Log.w("NexusAiService", msg)
        } catch (_: Throwable) {
            // Safe no-op under local JVM unit tests where android.util.Log is unmocked.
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
