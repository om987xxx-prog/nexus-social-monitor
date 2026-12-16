package com.example.monitor

import android.accessibilityservice.AccessibilityService
import android.content.pm.PackageManager
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.MonitoredAppCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Captures watched video/feed titles and search engine queries inside monitored
 * social media, video, and browser apps when explicitly enabled in Android Accessibility Settings.
 * Strictly ignores password inputs, system UI, and private NEXUS screens.
 */
class NexusMonitorAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var eventStore: MonitorEventStore
    private var lastProcessedMs = 0L
    private var lastCapturedTitle = ""
    private var lastCapturedQuery = ""

    override fun onCreate() {
        super.onCreate()
        eventStore = MonitorEventStore(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val ev = event ?: return
        val pkg = ev.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (!AppCategoryClassifier.isContentCaptureTarget(pkg)) return

        val now = System.currentTimeMillis()
        if (now - lastProcessedMs < 1400L) return
        lastProcessedMs = now

        val root = rootInActiveWindow ?: return
        val appName = resolveLabel(pkg)
        val category = AppCategoryClassifier.classify(pkg, appName)

        val foundSearch = mutableListOf<String>()
        val foundTitles = mutableListOf<String>()

        try {
            traverseNodes(root, depth = 0, maxNodes = intArrayOf(65), foundSearch, foundTitles, category)
        } finally {
            @Suppress("DEPRECATION")
            root.recycle()
        }

        val bestQuery = foundSearch.firstOrNull { !it.equals(lastCapturedQuery, ignoreCase = true) }
        val bestTitle = foundTitles.firstOrNull { !it.equals(lastCapturedTitle, ignoreCase = true) }

        if (bestQuery == null && bestTitle == null) return

        scope.launch {
            if (bestQuery != null) {
                lastCapturedQuery = bestQuery
                eventStore.recordSearchQuery(appName, category, bestQuery)
            }
            if (bestTitle != null) {
                lastCapturedTitle = bestTitle
                eventStore.recordWatchedItem(appName, category, bestTitle)
            }
        }
    }

    private fun traverseNodes(
        node: AccessibilityNodeInfo?,
        depth: Int,
        maxNodes: IntArray,
        foundSearch: MutableList<String>,
        foundTitles: MutableList<String>,
        category: MonitoredAppCategory
    ) {
        if (node == null || depth > 9 || maxNodes[0] <= 0) return
        maxNodes[0]--

        if (node.isPassword) return

        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()
        val className = node.className?.toString()?.lowercase().orEmpty()

        val isUrlOrSearchField = viewId.contains("search") ||
            viewId.contains("url") ||
            viewId.contains("omnibox") ||
            viewId.contains("query") ||
            className.contains("edittext")

        if (isUrlOrSearchField && text.length in 2..150) {
            val extracted = AppCategoryClassifier.extractSearchQueryFromUrlOrInput(text)
            if (extracted != null && !isGenericChromeLabel(extracted)) {
                foundSearch.add(extracted)
            }
        } else {
            val candidate = when {
                text.length in 10..130 && !isGenericChromeLabel(text) -> text
                desc.length in 10..130 && !isGenericChromeLabel(desc) -> desc
                else -> null
            }
            if (candidate != null && (category == MonitoredAppCategory.VIDEO_STREAMING ||
                    category == MonitoredAppCategory.SOCIAL_MEDIA ||
                    viewId.contains("title") || viewId.contains("caption"))
            ) {
                foundTitles.add(candidate)
            }
        }

        for (i in 0 until node.childCount) {
            if (maxNodes[0] <= 0) break
            val child = node.getChild(i)
            traverseNodes(child, depth + 1, maxNodes, foundSearch, foundTitles, category)
            if (child != null) {
                @Suppress("DEPRECATION")
                child.recycle()
            }
        }
    }

    private fun isGenericChromeLabel(text: String): Boolean {
        val lower = text.lowercase()
        val genericExact = setOf(
            "search", "search or type web address", "search youtube", "home",
            "shorts", "subscriptions", "library", "explore", "reels", "profile",
            "notifications", "share", "like", "comment", "subscribe", "more options",
            "navigate up", "back", "close"
        )
        return lower in genericExact ||
            lower.startsWith("search or type") ||
            lower.all { it.isDigit() || it == ':' || it == ' ' }
    }

    private fun resolveLabel(pkg: String): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    override fun onInterrupt() {
        // No pending audio/feedback streams to interrupt
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
