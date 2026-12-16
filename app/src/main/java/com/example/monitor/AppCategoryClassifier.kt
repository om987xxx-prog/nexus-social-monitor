package com.example.monitor

import com.example.data.MonitoredAppCategory
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Classifies Android package names into digital behavior categories and
 * identifies which apps should have visible watched titles and search queries captured.
 */
object AppCategoryClassifier {

    private val socialMediaPackages = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically", // TikTok
        "com.ss.android.ugc.trill", // TikTok Intl
        "com.snapchat.android",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.twitter.android",
        "com.reddit.frontpage",
        "com.discord",
        "com.pinterest",
        "com.instagram.barcelona", // Threads
        "com.bereal.ft",
        "com.linkedin.android",
        "com.tumblr",
        "tv.twitch.android.app"
    )

    private val videoPackages = setOf(
        "com.google.android.youtube",
        "com.google.android.apps.youtube.kids",
        "com.google.android.apps.youtube.music",
        "com.netflix.mediaclient",
        "com.disney.disneyplus",
        "com.amazon.avod.thirdpartyclient",
        "com.hulu.plus",
        "com.vimeo.android.videoapp",
        "tv.twitch.android.app"
    )

    private val searchAndBrowserPackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.google.android.googlequicksearchbox", // Google Search App
        "org.mozilla.firefox",
        "com.microsoft.emmx", // Edge
        "com.duckduckgo.mobile.android",
        "com.sec.android.app.sbrowser", // Samsung Internet
        "com.brave.browser",
        "com.opera.browser",
        "com.bing.search"
    )

    private val messagingPackages = setOf(
        "com.whatsapp",
        "com.facebook.orca",
        "org.telegram.messenger",
        "com.google.android.apps.messaging",
        "org.thoughtcrime.securesms"
    )

    private val gamingPackages = setOf(
        "com.roblox.client",
        "com.mojang.minecraftpe",
        "com.supercell.brawlstars",
        "com.innersloth.spacemafia",
        "com.epicgames.fortnite"
    )

    fun classify(packageName: String, appLabel: String = ""): MonitoredAppCategory {
        val pkg = packageName.lowercase()
        val label = appLabel.lowercase()
        return when {
            pkg in videoPackages || label.contains("youtube") || label.contains("netflix") || label.contains("twitch") ->
                MonitoredAppCategory.VIDEO_STREAMING
            pkg in socialMediaPackages ||
                listOf("tiktok", "instagram", "snapchat", "reddit", "discord", "threads", "facebook", "x ").any { label.contains(it) } ->
                MonitoredAppCategory.SOCIAL_MEDIA
            pkg in searchAndBrowserPackages ||
                listOf("chrome", "browser", "firefox", "duckduckgo", "google", "search", "bing", "safari", "brave").any { label.contains(it) || pkg.contains(it) } ->
                MonitoredAppCategory.SEARCH_BROWSER
            pkg in messagingPackages || label.contains("whatsapp") || label.contains("telegram") ->
                MonitoredAppCategory.MESSAGING
            pkg in gamingPackages || label.contains("roblox") || label.contains("minecraft") ->
                MonitoredAppCategory.GAMING
            else -> MonitoredAppCategory.OTHER
        }
    }

    fun isContentCaptureTarget(packageName: String): Boolean {
        val category = classify(packageName)
        return category == MonitoredAppCategory.SOCIAL_MEDIA ||
            category == MonitoredAppCategory.VIDEO_STREAMING ||
            category == MonitoredAppCategory.SEARCH_BROWSER
    }

    /**
     * Extracts readable search terms if [rawText] looks like a search engine URL or query string.
     */
    fun extractSearchQueryFromUrlOrInput(rawText: String): String? {
        val trimmed = rawText.trim()
        if (trimmed.length < 2 || trimmed.length > 160) return null

        if (trimmed.contains("google.") || trimmed.contains("bing.") ||
            trimmed.contains("duckduckgo.") || trimmed.contains("youtube.") ||
            trimmed.contains("search_query=") || trimmed.contains("?q=") || trimmed.contains("&q=")
        ) {
            val queryPart = trimmed.substringAfter("?", "")
            if (queryPart.isEmpty()) return null
            val targetKeys = setOf("q", "search_query", "p", "query")
            val match = queryPart.split("&")
                .mapNotNull { param ->
                    val idx = param.indexOf('=')
                    if (idx <= 0) null else param.substring(0, idx) to param.substring(idx + 1)
                }
                .firstOrNull { (k, _) -> k in targetKeys }
                ?.second
                ?: return null
            return try {
                URLDecoder.decode(match, StandardCharsets.UTF_8.name())
                    .trim()
                    .takeIf { it.length >= 2 }
            } catch (_: Exception) {
                match.trim().takeIf { it.length >= 2 }
            }
        }

        // Ignore plain domains/URLs without search terms
        if (trimmed.contains(".") && !trimmed.contains(" ") && trimmed.length > 4) {
            return null
        }

        return trimmed
    }
}
