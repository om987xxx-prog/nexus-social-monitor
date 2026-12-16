package com.example

import com.example.ai.AiConfig
import com.example.ai.ApiChatMessage
import com.example.ai.AssessmentLevel
import com.example.ai.ChatCompletionRequest
import com.example.ai.ChatCompletionResponse
import com.example.ai.NexusAiService
import com.example.ai.OpenAiApi
import com.example.ai.RewriteStyle
import com.example.data.OfflineLearningBank
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ExampleUnitTest {

    @Test
    fun offlineLearningBank_hasAllTenTopicsAndValidQuestions() {
        assertEquals(10, OfflineLearningBank.topics.size)
        assertTrue(OfflineLearningBank.offlineQuestions.size >= 10)
        OfflineLearningBank.offlineQuestions.forEach { q ->
            assertEquals(3, q.options.size)
            assertTrue(q.correctIndex in 0..2)
            assertTrue(q.explanation.isNotBlank())
        }
        assertTrue(OfflineLearningBank.trustedAdults.isNotEmpty())
        assertTrue(OfflineLearningBank.safetyGuides.isNotEmpty())
        assertTrue(OfflineLearningBank.encouragements.isNotEmpty())
    }

    @Test
    fun checkAndRewrite_rejectEmptyOrOversizedInput() = runBlocking {
        val service = NexusAiService()

        val emptyCheck = service.checkMessage("   ")
        assertTrue(emptyCheck.isFailure)

        val longText = "a".repeat(AiConfig.MAX_MESSAGE_LENGTH + 1)
        val longCheck = service.checkMessage(longText)
        assertTrue(longCheck.isFailure)

        val emptyRewrite = service.rewriteMessage("", RewriteStyle.KINDER)
        assertTrue(emptyRewrite.isFailure)

        val emptyChat = service.sendSupportChat(emptyList(), "   ")
        assertTrue(emptyChat.isFailure)
    }

    @Test
    fun aiConfig_detectsOpenRouterKeyAndExcludesPlaceholder() {
        assertFalse(AiConfig.getApiKey().contains("MY_OPENAI_API_KEY"))
        assertTrue(AiConfig.isOpenRouterKey("sk-or-v1-abc123"))
        assertFalse(AiConfig.isOpenRouterKey("sk-proj-abc123"))
        assertEquals("gpt-4o-mini", AiConfig.DEFAULT_MODEL)
        assertEquals(4, AssessmentLevel.entries.size)
        assertEquals(7, RewriteStyle.entries.size)
    }

    @Test
    fun transientRateLimit429_retriesAndSucceeds() = runBlocking {
        var calls = 0
        val fakeApi = object : OpenAiApi {
            override suspend fun createChatCompletion(
                url: String,
                authorization: String,
                referer: String?,
                appTitle: String?,
                request: ChatCompletionRequest
            ): Response<ChatCompletionResponse> {
                calls++
                assertEquals(AiConfig.OPENAI_CHAT_URL, url)
                return if (calls == 1) {
                    val body = """{"error":{"message":"Rate limit reached","type":"requests","code":"rate_limit_exceeded"}}"""
                        .toResponseBody("application/json".toMediaType())
                    Response.error(429, body)
                } else {
                    val json = """
                        {
                          "level": "CONCERNING",
                          "meterPosition": 0.75,
                          "shortLabel": "Hurtful Tone",
                          "category": "Insult",
                          "concerningPhrases": ["ur trash"],
                          "contextSignals": ["Unkind language"],
                          "explanation": "This message uses mean words.",
                          "uncertaintyNote": "AI cannot see the full context.",
                          "nextSteps": ["Take a break", "Tell a trusted adult"],
                          "safetyGuidance": "You deserve respect."
                        }
                    """.trimIndent()
                    Response.success(
                        ChatCompletionResponse(
                            choices = listOf(
                                ChatCompletionResponse.Choice(
                                    message = ApiChatMessage(role = "assistant", content = json)
                                )
                            )
                        )
                    )
                }
            }
        }

        val service = NexusAiService(api = fakeApi, apiKeyProvider = { "sk-test-openai" })
        val result = service.checkMessage("i hate u. ur trash")
        assertTrue(result.isSuccess)
        assertEquals(2, calls)
        assertEquals(AssessmentLevel.CONCERNING, result.getOrThrow().level)
    }

    @Test
    fun insufficientQuota429_reportsBillingErrorWithoutRetrying() = runBlocking {
        var calls = 0
        val fakeApi = object : OpenAiApi {
            override suspend fun createChatCompletion(
                url: String,
                authorization: String,
                referer: String?,
                appTitle: String?,
                request: ChatCompletionRequest
            ): Response<ChatCompletionResponse> {
                calls++
                val body = """{"error":{"message":"You exceeded your current quota, please check your plan and billing details.","type":"insufficient_quota","code":"insufficient_quota"}}"""
                    .toResponseBody("application/json".toMediaType())
                return Response.error(429, body)
            }
        }

        val service = NexusAiService(api = fakeApi, apiKeyProvider = { "sk-test-openai" })
        val result = service.checkMessage("hello")
        assertTrue(result.isFailure)
        assertEquals(1, calls)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("insufficient_quota"))
    }

    @Test
    fun openRouterKey_routesToOpenRouterAndFallsBackToFreeModelOn402() = runBlocking {
        val seenUrls = mutableListOf<String>()
        val seenModels = mutableListOf<String>()
        val fakeApi = object : OpenAiApi {
            override suspend fun createChatCompletion(
                url: String,
                authorization: String,
                referer: String?,
                appTitle: String?,
                request: ChatCompletionRequest
            ): Response<ChatCompletionResponse> {
                seenUrls.add(url)
                seenModels.add(request.model)
                return if (request.model == AiConfig.OPENROUTER_PRIMARY_MODEL) {
                    val body = """{"error":{"message":"Insufficient credits","code":402}}"""
                        .toResponseBody("application/json".toMediaType())
                    Response.error(402, body)
                } else {
                    val json = """
                        {
                          "level": "CONCERNING",
                          "meterPosition": 0.74,
                          "shortLabel": "Hurtful Tone",
                          "category": "Insult",
                          "concerningPhrases": ["trash"],
                          "contextSignals": ["Unkind language"],
                          "explanation": "Calling someone trash is hurtful.",
                          "uncertaintyNote": "AI cannot see the full context.",
                          "nextSteps": ["Take a break", "Talk to a trusted adult"],
                          "safetyGuidance": "You deserve respect."
                        }
                    """.trimIndent()
                    Response.success(
                        ChatCompletionResponse(
                            choices = listOf(
                                ChatCompletionResponse.Choice(
                                    message = ApiChatMessage(role = "assistant", content = json)
                                )
                            )
                        )
                    )
                }
            }
        }

        val service = NexusAiService(api = fakeApi, apiKeyProvider = { "sk-or-v1-test123" })
        val result = service.checkMessage("you are trash")
        assertTrue(result.isSuccess)
        assertEquals(listOf(AiConfig.OPENROUTER_CHAT_URL, AiConfig.OPENROUTER_CHAT_URL), seenUrls)
        assertEquals(listOf(AiConfig.OPENROUTER_PRIMARY_MODEL, AiConfig.OPENROUTER_FREE_MODEL), seenModels)
    }

    @Test
    fun childIdGenerator_buildsValidInitialsAndRandomDigits() {
        val (code1, init1) = com.example.data.ChildIdGenerator.generateUniqueChildCode("Aarav Sharma")
        assertEquals("AS", init1)
        assertTrue(code1.startsWith("AS-"))
        assertTrue(com.example.data.ChildIdGenerator.isValidCode(code1))

        val (code2, init2) = com.example.data.ChildIdGenerator.generateUniqueChildCode("Maya")
        assertEquals("MA", init2)
        assertTrue(com.example.data.ChildIdGenerator.isValidCode(code2))
        assertTrue(com.example.data.ChildIdGenerator.isValidCode(" as-123456 "))
        assertFalse(com.example.data.ChildIdGenerator.isValidCode("BAD"))
    }

    @Test
    fun appCategoryClassifier_and_reportCodec_roundTripCorrectly() {
        assertEquals(
            com.example.data.MonitoredAppCategory.SOCIAL_MEDIA,
            com.example.monitor.AppCategoryClassifier.classify("com.instagram.android")
        )
        assertEquals(
            com.example.data.MonitoredAppCategory.VIDEO_STREAMING,
            com.example.monitor.AppCategoryClassifier.classify("com.google.android.youtube")
        )
        assertEquals(
            com.example.data.MonitoredAppCategory.SEARCH_BROWSER,
            com.example.monitor.AppCategoryClassifier.classify("com.android.chrome")
        )
        assertTrue(com.example.monitor.AppCategoryClassifier.isContentCaptureTarget("com.zhiliaoapp.musically"))
        assertEquals(
            "solar system facts",
            com.example.monitor.AppCategoryClassifier.extractSearchQueryFromUrlOrInput(
                "https://www.google.com/search?q=solar+system+facts"
            )
        )
        assertEquals(
            null,
            com.example.monitor.AppCategoryClassifier.extractSearchQueryFromUrlOrInput("www.example.com")
        )

        val appItem = com.example.data.MonitoredAppUsage(
            packageName = "com.instagram.android",
            appName = "Instagram",
            category = com.example.data.MonitoredAppCategory.SOCIAL_MEDIA,
            minutesUsed = 35L,
            launchCount = 6,
            lastUsedTimeMs = 1000L
        )
        val encoded = com.example.data.ReportCodec.encodeAppUsage(appItem)
        val decoded = com.example.data.ReportCodec.decodeAppUsage(encoded)!!
        assertEquals("Instagram", decoded.appName)
        assertEquals(com.example.data.MonitoredAppCategory.SOCIAL_MEDIA, decoded.category)
        assertEquals(35L, decoded.minutesUsed)
        assertEquals(6, decoded.launchCount)
    }
}
