package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom

enum class UserRole {
    CHILD,
    PARENT;

    companion object {
        fun fromWire(raw: String?): UserRole? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class BehaviorRiskLevel(val label: String) {
    LOW("Healthy Balance"),
    MODERATE("Needs Check-In"),
    ELEVATED("Needs Attention");

    companion object {
        fun fromWire(raw: String?): BehaviorRiskLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOW
    }
}

enum class MonitoredAppCategory(val displayName: String) {
    SOCIAL_MEDIA("Social Media"),
    VIDEO_STREAMING("Video & Streaming"),
    SEARCH_BROWSER("Search & Browsers"),
    MESSAGING("Messaging"),
    GAMING("Gaming"),
    OTHER("Other Apps");

    companion object {
        fun fromWire(raw: String?): MonitoredAppCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.displayName.equals(raw, ignoreCase = true) }
                ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "",
    val displayName: String = "",
    val estimatedAge: Long = 0L,
    val childCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LinkedChildRef(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val childCode: String = "",
    val childName: String = "",
    @ServerTimestamp val linkedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChildProfile(
    @DocumentId val id: String = "",
    val childCode: String = "",
    val childUid: String = "",
    val childName: String = "",
    val initials: String = "",
    val parentUids: List<String> = emptyList(),
    val usageAccessEnabled: Boolean = false,
    val contentMonitorEnabled: Boolean = false,
    val totalScreenMinutesToday: Long = 0L,
    val socialMediaMinutesToday: Long = 0L,
    val videoMinutesToday: Long = 0L,
    val searchBrowserMinutesToday: Long = 0L,
    val topAppsSummary: List<String> = emptyList(),
    val recentWatchedItems: List<String> = emptyList(),
    val recentSearchQueries: List<String> = emptyList(),
    val behaviorSummary: String = "",
    val behaviorRiskLevel: String = BehaviorRiskLevel.LOW.name,
    val behaviorSignals: List<String> = emptyList(),
    val parentTips: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyUsageReport(
    @DocumentId val id: String = "",
    val childCode: String = "",
    val childUid: String = "",
    val parentUids: List<String> = emptyList(),
    val reportDate: String = "",
    val totalScreenMinutes: Long = 0L,
    val socialMediaMinutes: Long = 0L,
    val videoMinutes: Long = 0L,
    val searchBrowserMinutes: Long = 0L,
    val topAppsSummary: List<String> = emptyList(),
    val watchedItems: List<String> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val behaviorSummary: String = "",
    val behaviorRiskLevel: String = BehaviorRiskLevel.LOW.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MonitoredAppUsage(
    val packageName: String,
    val appName: String,
    val category: MonitoredAppCategory,
    val minutesUsed: Long,
    val launchCount: Int,
    val lastUsedTimeMs: Long
)

data class CapturedContentEvent(
    val appName: String,
    val category: MonitoredAppCategory,
    val kind: String, // "WATCHED" or "SEARCH"
    val content: String,
    val timestampMs: Long
)

data class BehavioralReportInsight(
    val summary: String,
    val riskLevel: BehaviorRiskLevel,
    val signals: List<String>,
    val parentTips: List<String>
)

object ChildIdGenerator {
    private val random = SecureRandom()
    private val VALID_CODE_REGEX = Regex("^[A-Z]{1,3}-[0-9]{6}$")

    fun extractInitials(fullName: String): String {
        val parts = fullName.trim()
            .split(Regex("\\s+"))
            .map { word -> word.filter { it.isLetter() }.uppercase() }
            .filter { it.isNotEmpty() }

        if (parts.isEmpty()) return "NX"
        if (parts.size == 1) {
            return parts.first().take(2)
        }
        return parts.take(3).joinToString("") { it.first().toString() }
    }

    fun generateUniqueChildCode(fullName: String): Pair<String, String> {
        val initials = extractInitials(fullName)
        val digits = (100000 + random.nextInt(900000)).toString()
        return "$initials-$digits" to initials
    }

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "")

    fun isValidCode(code: String): Boolean =
        VALID_CODE_REGEX.matches(normalizeCode(code))
}

object ReportCodec {
    private fun sanitizeSegment(text: String, maxLen: Int): String =
        text.replace("|", " ").replace("\n", " ").trim().take(maxLen)

    fun encodeAppUsage(item: MonitoredAppUsage): String {
        val app = sanitizeSegment(item.appName, 60)
        val cat = sanitizeSegment(item.category.displayName, 30)
        return "$app|$cat|${item.minutesUsed.coerceAtLeast(0)}|${item.launchCount.coerceAtLeast(0)}"
            .take(240)
    }

    fun decodeAppUsage(line: String): MonitoredAppUsage? {
        val parts = line.split("|")
        if (parts.size < 3) return null
        val appName = parts[0].trim().ifBlank { return null }
        val category = MonitoredAppCategory.fromWire(parts[1].trim())
        val minutes = parts[2].trim().toLongOrNull() ?: 0L
        val launches = parts.getOrNull(3)?.trim()?.toIntOrNull() ?: 0
        return MonitoredAppUsage(
            packageName = "",
            appName = appName,
            category = category,
            minutesUsed = minutes,
            launchCount = launches,
            lastUsedTimeMs = 0L
        )
    }

    fun encodeContentEvent(event: CapturedContentEvent): String {
        val app = sanitizeSegment(event.appName, 40)
        val content = sanitizeSegment(event.content, 160)
        return "$app|$content|${event.timestampMs}".take(240)
    }

    fun decodeContentEvent(line: String, kind: String): CapturedContentEvent? {
        val parts = line.split("|")
        if (parts.size < 2) return null
        val app = parts[0].trim().ifBlank { "Monitored App" }
        val content = parts[1].trim().ifBlank { return null }
        val ts = parts.getOrNull(2)?.trim()?.toLongOrNull() ?: 0L
        return CapturedContentEvent(
            appName = app,
            category = MonitoredAppCategory.OTHER,
            kind = kind,
            content = content,
            timestampMs = ts
        )
    }
}
