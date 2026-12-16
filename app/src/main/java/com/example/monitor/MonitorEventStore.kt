package com.example.monitor

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.CapturedContentEvent
import com.example.data.MonitoredAppCategory
import com.example.data.ReportCodec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.monitorStore: DataStore<Preferences> by preferencesDataStore(name = "nexus_monitor_events")

/**
 * Local ring-buffer DataStore holding recent real watched titles and search queries
 * captured by NexusMonitorAccessibilityService until synced to Firestore Parental Controls.
 */
class MonitorEventStore(private val context: Context) {

    private object Keys {
        val WATCHED_LINES = stringPreferencesKey("watched_lines_v1")
        val SEARCH_LINES = stringPreferencesKey("search_lines_v1")
    }

    suspend fun recordWatchedItem(appName: String, category: MonitoredAppCategory, title: String) {
        val cleaned = title.replace("|", " ").replace("\n", " ").trim()
        if (cleaned.length < 3) return
        val now = System.currentTimeMillis()
        val encoded = ReportCodec.encodeContentEvent(
            CapturedContentEvent(appName, category, "WATCHED", cleaned, now)
        )
        context.monitorStore.edit { prefs ->
            val current = prefs[Keys.WATCHED_LINES]?.split("\n")?.filter { it.isNotBlank() }.orEmpty()
            val deduplicated = current.filterNot { line ->
                val parts = line.split("|")
                val existingContent = parts.getOrNull(1)?.trim().orEmpty()
                existingContent.equals(cleaned, ignoreCase = true)
            }
            val updated = (listOf(encoded) + deduplicated).take(30)
            prefs[Keys.WATCHED_LINES] = updated.joinToString("\n")
        }
    }

    suspend fun recordSearchQuery(appName: String, category: MonitoredAppCategory, query: String) {
        val cleaned = query.replace("|", " ").replace("\n", " ").trim()
        if (cleaned.length < 2) return
        val now = System.currentTimeMillis()
        val encoded = ReportCodec.encodeContentEvent(
            CapturedContentEvent(appName, category, "SEARCH", cleaned, now)
        )
        context.monitorStore.edit { prefs ->
            val current = prefs[Keys.SEARCH_LINES]?.split("\n")?.filter { it.isNotBlank() }.orEmpty()
            val deduplicated = current.filterNot { line ->
                val parts = line.split("|")
                val existingContent = parts.getOrNull(1)?.trim().orEmpty()
                existingContent.equals(cleaned, ignoreCase = true)
            }
            val updated = (listOf(encoded) + deduplicated).take(30)
            prefs[Keys.SEARCH_LINES] = updated.joinToString("\n")
        }
    }

    suspend fun getRecentWatchedEvents(): List<CapturedContentEvent> {
        val raw = context.monitorStore.data.map { it[Keys.WATCHED_LINES].orEmpty() }.first()
        return raw.split("\n")
            .filter { it.isNotBlank() }
            .mapNotNull { ReportCodec.decodeContentEvent(it, kind = "WATCHED") }
    }

    suspend fun getRecentSearchEvents(): List<CapturedContentEvent> {
        val raw = context.monitorStore.data.map { it[Keys.SEARCH_LINES].orEmpty() }.first()
        return raw.split("\n")
            .filter { it.isNotBlank() }
            .mapNotNull { ReportCodec.decodeContentEvent(it, kind = "SEARCH") }
    }

    suspend fun clearAll() {
        context.monitorStore.edit { it.clear() }
    }
}
