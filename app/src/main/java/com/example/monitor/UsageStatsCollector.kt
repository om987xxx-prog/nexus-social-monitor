package com.example.monitor

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.MonitoredAppCategory
import com.example.data.MonitoredAppUsage
import java.util.Calendar

data class UsageCollectionSnapshot(
    val usageAccessEnabled: Boolean,
    val contentMonitorEnabled: Boolean,
    val totalMinutesToday: Long,
    val socialMediaMinutesToday: Long,
    val videoMinutesToday: Long,
    val searchBrowserMinutesToday: Long,
    val apps: List<MonitoredAppUsage>
)

/**
 * Reads genuine Android app usage statistics via UsageStatsManager and checks
 * Usage Access & Accessibility service activation states.
 */
class UsageStatsCollector(private val context: Context) {

    fun hasUsageAccessPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityMonitorEnabled(): Boolean {
        val expectedComponent = ComponentName(context, NexusMonitorAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabledServices.split(":")
            .mapNotNull { ComponentName.unflattenFromString(it) }
            .any { it == expectedComponent }
    }

    fun usageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun collectTodayUsageSnapshot(): UsageCollectionSnapshot {
        val usageEnabled = hasUsageAccessPermission()
        val accessibilityEnabled = isAccessibilityMonitorEnabled()

        if (!usageEnabled) {
            return UsageCollectionSnapshot(
                usageAccessEnabled = false,
                contentMonitorEnabled = accessibilityEnabled,
                totalMinutesToday = 0L,
                socialMediaMinutesToday = 0L,
                videoMinutesToday = 0L,
                searchBrowserMinutesToday = 0L,
                apps = emptyList()
            )
        }

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return UsageCollectionSnapshot(
                    usageAccessEnabled = true,
                    contentMonitorEnabled = accessibilityEnabled,
                    totalMinutesToday = 0L,
                    socialMediaMinutesToday = 0L,
                    videoMinutesToday = 0L,
                    searchBrowserMinutesToday = 0L,
                    apps = emptyList()
                )

        val now = System.currentTimeMillis()
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val launchCounts = countForegroundLaunches(usageStatsManager, startOfDay, now)
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
            .orEmpty()

        val pm = context.packageManager
        val mergedByPkg = mutableMapOf<String, Pair<Long, Long>>() // totalMs to lastTimeUsed
        for (item in stats) {
            val pkg = item.packageName ?: continue
            if (pkg == context.packageName) continue
            val fgMs = item.totalTimeInForeground
            if (fgMs < 15_000L) continue
            val prev = mergedByPkg[pkg]
            mergedByPkg[pkg] = (prev?.first ?: 0L) + fgMs to maxOf(prev?.second ?: 0L, item.lastTimeUsed)
        }

        val appList = mergedByPkg.entries.mapNotNull { (pkg, pair) ->
            val totalMinutes = (pair.first / 60_000L).coerceAtLeast(1L)
            val appName = resolveAppLabel(pm, pkg) ?: return@mapNotNull null
            val category = AppCategoryClassifier.classify(pkg, appName)
            MonitoredAppUsage(
                packageName = pkg,
                appName = appName,
                category = category,
                minutesUsed = totalMinutes,
                launchCount = (launchCounts[pkg] ?: 1).coerceAtLeast(1),
                lastUsedTimeMs = pair.second
            )
        }.sortedByDescending { it.minutesUsed }

        val totalMinutes = appList.sumOf { it.minutesUsed }
        val socialMinutes = appList.filter { it.category == MonitoredAppCategory.SOCIAL_MEDIA }.sumOf { it.minutesUsed }
        val videoMinutes = appList.filter { it.category == MonitoredAppCategory.VIDEO_STREAMING }.sumOf { it.minutesUsed }
        val searchMinutes = appList.filter { it.category == MonitoredAppCategory.SEARCH_BROWSER }.sumOf { it.minutesUsed }

        return UsageCollectionSnapshot(
            usageAccessEnabled = true,
            contentMonitorEnabled = accessibilityEnabled,
            totalMinutesToday = totalMinutes,
            socialMediaMinutesToday = socialMinutes,
            videoMinutesToday = videoMinutes,
            searchBrowserMinutesToday = searchMinutes,
            apps = appList.take(25)
        )
    }

    private fun countForegroundLaunches(
        manager: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        val events = manager.queryEvents(startMs, endMs) ?: return counts
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isResumed && event.packageName != null) {
                val pkg = event.packageName
                counts[pkg] = (counts[pkg] ?: 0) + 1
            }
        }
        return counts
    }

    private fun resolveAppLabel(pm: PackageManager, pkg: String): String? {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(pkg, 0)
            }
            pm.getApplicationLabel(info).toString().takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
