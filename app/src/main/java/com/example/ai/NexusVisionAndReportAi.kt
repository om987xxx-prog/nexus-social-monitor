package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.BehaviorRiskLevel
import com.example.data.BehavioralReportInsight
import com.example.data.CapturedContentEvent
import com.example.data.MonitoredAppUsage
import com.example.data.UserRole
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
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.auth
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "NexusVisionAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val AGE_ADULT_THRESHOLD = 16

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

data class FaceScanResult(
    val faceDetected: Boolean,
    val estimatedAge: Int,
    val detectedRole: UserRole,
    val summary: String
)

/**
 * Uses Firebase AI Logic (Gemini 4 Hydrogen + 3.5 Flash Lite failover) for:
 * 1. Face-scan apparent age estimation (<16 CHILD, >=16 PARENT)
 * 2. Behavioral analysis of monitored social media, video, and search engine activity
 */
class NexusVisionAndReportAi {

    private val mapAdapter = OpenAiClientFactory.moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    private val faceScanSchema = Schema.obj(
        properties = mapOf(
            "faceDetected" to Schema.boolean("True only if a clear human face is visible in the photo."),
            "estimatedAge" to Schema.integer("Estimated apparent age in years (0 if no face detected)."),
            "ageGroup" to Schema.enumeration(
                values = listOf("UNDER_16", "SIXTEEN_OR_OVER"),
                description = "UNDER_16 if apparent age is strictly below 16; SIXTEEN_OR_OVER if 16 or above."
            ),
            "summary" to Schema.string("Brief, neutral 1-sentence observation about face visibility and age estimate.")
        )
    )

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "overallBehaviorSummary" to Schema.string("2-3 calm, objective sentences summarizing the child's digital habits."),
            "riskLevel" to Schema.enumeration(
                values = listOf("LOW", "MODERATE", "ELEVATED"),
                description = "LOW for balanced safe habits, MODERATE for heavy social/late activity, ELEVATED if harmful/unsafe themes appear."
            ),
            "behaviorSignals" to Schema.array(
                items = Schema.string(),
                description = "2-4 concise behavioral themes based only on observed apps, watched titles, and searches."
            ),
            "parentTips" to Schema.array(
                items = Schema.string(),
                description = "2-3 supportive, non-punitive parent conversation tips."
            )
        )
    )

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    // Face scan is a latency-sensitive visual classification flow: run Flash-Lite MINIMAL first (~<1s)
    // and fall back to Gemini 4 Hydrogen LOW on transient errors/timeouts.
    private val primaryFaceModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, faceScanSchema, maxTokens = 2048)
    }

    private val fallbackFaceModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, faceScanSchema, maxTokens = 2048)
    }

    private val primaryReportModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, reportSchema)
    }

    private val fallbackReportModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, reportSchema)
    }

    /**
     * Pre-warms App Check + Firebase Auth tokens and initializes model handles in the background
     * while the user is framing their face, removing 400-1200ms from the tap-to-result path.
     */
    suspend fun warmUpSession() = withContext(Dispatchers.IO) {
        try {
            primaryFaceModel
            ensureFirebaseTokensReady()
        } catch (_: CancellationException) {
            throw CancellationException("Warmup cancelled")
        } catch (e: Exception) {
            Log.d(TAG, "Non-fatal token warmup note: ${e.message}")
        }
    }

    suspend fun analyzeFaceForAge(bitmap: Bitmap): Result<FaceScanResult> = withContext(Dispatchers.IO) {
        val scaled = scaleBitmapIfNeeded(bitmap, maxSide = 384)
        val prompt = content {
            image(scaled)
            text(
                "Age check: is a real human face clearly visible (not blank/covered/object)? If yes, estimate apparent age in years and classify UNDER_16 (<16) or SIXTEEN_OR_OVER (>=16). JSON only."
            )
        }

        try {
            ensureFirebaseTokensReady()
            val jsonText = runWithFallback(
                primary = primaryFaceModel,
                fallback = fallbackFaceModel,
                primaryTimeoutMs = 12_000L,
                fallbackTimeoutMs = 20_000L
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonText.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Face scan returned an empty response."))
            }
            val parsed = mapAdapter.fromJson(jsonText)
                ?: return@withContext Result.failure(IllegalStateException("Could not parse face scan response."))

            val faceDetected = parsed["faceDetected"] as? Boolean ?: false
            val estimatedAge = (parsed["estimatedAge"] as? Number)?.toInt()?.coerceIn(0, 120) ?: 0
            val summary = (parsed["summary"] as? String)?.trim().orEmpty()
                .ifBlank { if (faceDetected) "Face verified cleanly." else "No clear face detected." }

            if (!faceDetected || estimatedAge <= 0) {
                return@withContext Result.success(
                    FaceScanResult(
                        faceDetected = false,
                        estimatedAge = 0,
                        detectedRole = UserRole.CHILD,
                        summary = summary.ifBlank { "Please center your face clearly in good lighting and scan again." }
                    )
                )
            }

            val isAdult = estimatedAge >= AGE_ADULT_THRESHOLD
            val role = if (isAdult) UserRole.PARENT else UserRole.CHILD
            Result.success(
                FaceScanResult(
                    faceDetected = true,
                    estimatedAge = estimatedAge,
                    detectedRole = role,
                    summary = summary
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Face scan timed out", e)
            Result.failure(Exception("Face verification timed out. Please try again in good lighting."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Face scan analysis failed", e)
            Result.failure(Exception(formatFirebaseError(e, "Face scan failed. Please check connection and retry.")))
        }
    }

    suspend fun analyzeChildBehavior(
        childName: String,
        apps: List<MonitoredAppUsage>,
        watchedItems: List<CapturedContentEvent>,
        searchQueries: List<CapturedContentEvent>
    ): Result<BehavioralReportInsight> = withContext(Dispatchers.IO) {
        if (apps.isEmpty() && watchedItems.isEmpty() && searchQueries.isEmpty()) {
            return@withContext Result.success(
                BehavioralReportInsight(
                    summary = "Monitoring is connected for $childName, but no social media, video, or search activity has been recorded yet today.",
                    riskLevel = BehaviorRiskLevel.LOW,
                    signals = listOf("Waiting for daily app and content activity"),
                    parentTips = listOf("Make sure Usage Access and Accessibility Monitor are both turned on on the child device.")
                )
            )
        }

        val appsBlock = apps.take(15).joinToString("\n") {
            "- ${it.appName} [${it.category.displayName}]: ${it.minutesUsed}m across ${it.launchCount} opens"
        }.ifBlank { "None recorded yet." }

        val watchBlock = watchedItems.take(20).joinToString("\n") {
            val masked = SafetyGuardrails.redactSensitiveInfo(it.content).redactedText
            "- [${it.appName}] $masked"
        }.ifBlank { "None captured yet." }

        val searchBlock = searchQueries.take(20).joinToString("\n") {
            val masked = SafetyGuardrails.redactSensitiveInfo(it.content).redactedText
            "- [${it.appName}] searched: $masked"
        }.ifBlank { "None captured yet." }

        val prompt = """
            You are NEXUS Parental Insights, analyzing real device usage, watched content titles, and search queries for a child ($childName).
            Provide an objective, calm, child-safe behavioral report for their parent. Do NOT invent apps, searches, or videos not listed below.
            Highlight:
            - Social media, video/streaming, and search habits
            - Interests or mood/attention themes visible from watched titles and searches
            - Any potential safety flags (cyberbullying, mature themes, risky challenges, self-harm, excessive doomscrolling) -> raise riskLevel to MODERATE or ELEVATED accordingly.
            
            Apps Used Today:
            $appsBlock
            
            Watched / Viewed Content Titles:
            $watchBlock
            
            Search Queries:
            $searchBlock
            
            Return ONLY valid JSON matching the schema.
        """.trimIndent()

        try {
            ensureFirebaseTokensReady()
            val jsonText = runWithFallback(primaryReportModel, fallbackReportModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI report returned an empty response."))
            }
            val parsed = mapAdapter.fromJson(jsonText)
                ?: return@withContext Result.failure(IllegalStateException("Could not parse behavioral insight JSON."))

            val summary = (parsed["overallBehaviorSummary"] as? String)?.trim().orEmpty()
                .ifBlank { "Summary generated from recorded app and content activity." }
                .take(950)
            val risk = BehaviorRiskLevel.fromWire(parsed["riskLevel"] as? String)
            val signals = (parsed["behaviorSignals"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty)?.take(220) }
                ?.take(8)
                .orEmpty()
            val tips = (parsed["parentTips"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty)?.take(220) }
                ?.take(8)
                .orEmpty()

            Result.success(
                BehavioralReportInsight(
                    summary = summary,
                    riskLevel = risk,
                    signals = signals,
                    parentTips = tips
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Behavior insight timed out", e)
            Result.failure(Exception("Report analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Behavior insight failed", e)
            Result.failure(Exception(formatFirebaseError(e, "Couldn't generate AI behavioral insights.")))
        }
    }

    /**
     * Explicitly obtains App Check & Auth tokens before invoking Firebase.ai so that any underlying
     * reCAPTCHA / DebugAppCheck provider exception is surfaced directly instead of being masked
     * by a dummy error token into "Firebase App Check token is invalid".
     */
    private suspend fun ensureFirebaseTokensReady() = coroutineScope {
        val initErr = AppCheckDiagnostics.initError
        if (!initErr.isNullOrBlank()) {
            throw IllegalStateException(
                "App Check setup failed (${AppCheckDiagnostics.activeProvider}): $initErr"
            )
        }
        val appCheckDeferred = async {
            try {
                val token = FirebaseAppCheck.getInstance().getAppCheckToken(false).await()
                if (token.token.isBlank()) {
                    throw IllegalStateException("App Check returned an empty token (${AppCheckDiagnostics.activeProvider}).")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "App Check token retrieval failed [${AppCheckDiagnostics.activeProvider}]", e)
                throw IllegalStateException(
                    "App Check [${AppCheckDiagnostics.activeProvider}] failed: ${e.localizedMessage ?: e.javaClass.simpleName}",
                    e
                )
            }
        }

        val currentUser = Firebase.auth.currentUser
        val authDeferred = if (currentUser != null) {
            async {
                try {
                    currentUser.getIdToken(false).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Firebase Auth ID token refresh failed", e)
                    throw IllegalStateException(
                        "Google/Firebase sign-in token expired (${e.localizedMessage ?: e.javaClass.simpleName}). Tap 'Switch account' and sign in again.",
                        e
                    )
                }
            }
        } else {
            null
        }

        appCheckDeferred.await()
        authDeferred?.await()
    }

    private fun formatFirebaseError(e: Exception, fallback: String): String {
        val raw = e.localizedMessage?.trim().orEmpty().ifBlank { fallback }
        val lower = raw.lowercase()
        return if ("app check" in lower || ("token" in lower && "invalid" in lower)) {
            "$raw [Provider: ${AppCheckDiagnostics.activeProvider}]"
        } else {
            raw
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    private fun scaleBitmapIfNeeded(source: Bitmap, maxSide: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxSide && height <= maxSide) return source
        val scale = maxSide.toFloat() / maxOf(width, height).toFloat()
        val newW = (width * scale).toInt().coerceAtLeast(1)
        val newH = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }
}
