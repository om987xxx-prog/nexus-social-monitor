package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexusDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexus_prefs")

/**
 * Local DataStore for minimal non-sensitive preferences and quiz progress only.
 * Private user messages and AI chat histories are never persisted to disk.
 */
class AppPreferences(private val context: Context) {

    private object Keys {
        val AI_CONSENT_GRANTED = booleanPreferencesKey("ai_consent_granted")
        val QUIZ_CORRECT_COUNT = intPreferencesKey("quiz_correct_count")
        val QUIZ_ANSWERED_COUNT = intPreferencesKey("quiz_answered_count")
    }

    val aiConsentGranted: Flow<Boolean> = context.nexusDataStore.data.map { prefs ->
        prefs[Keys.AI_CONSENT_GRANTED] ?: false
    }

    val quizProgress: Flow<Pair<Int, Int>> = context.nexusDataStore.data.map { prefs ->
        val correct = prefs[Keys.QUIZ_CORRECT_COUNT] ?: 0
        val answered = prefs[Keys.QUIZ_ANSWERED_COUNT] ?: 0
        correct to answered
    }

    suspend fun setAiConsentGranted(granted: Boolean) {
        context.nexusDataStore.edit { prefs ->
            prefs[Keys.AI_CONSENT_GRANTED] = granted
        }
    }

    suspend fun saveQuizProgress(correct: Int, answered: Int) {
        context.nexusDataStore.edit { prefs ->
            prefs[Keys.QUIZ_CORRECT_COUNT] = correct
            prefs[Keys.QUIZ_ANSWERED_COUNT] = answered
        }
    }

    suspend fun clearAllLocalData() {
        context.nexusDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
