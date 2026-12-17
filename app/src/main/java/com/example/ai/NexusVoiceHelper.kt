package com.example.ai

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import java.util.UUID

/**
 * Zero-permission on-device Text-to-Speech helper so students can listen to calm rewrites,
 * safety guidance, and kindness cards read aloud.
 */
class NexusVoiceSpeaker(
    context: Context,
    private val onSpeakingStateChanged: (String?) -> Unit
) {
    private var ready = false
    private var pendingText: String? = null
    private var pendingId: String? = null

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            ttsOrNull()?.let { engine ->
                val localeResult = engine.setLanguage(Locale("en", "IN"))
                if (localeResult == TextToSpeech.LANG_MISSING_DATA || localeResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
                engine.setSpeechRate(0.95f)
            }
            val queuedText = pendingText
            val queuedId = pendingId
            pendingText = null
            pendingId = null
            if (!queuedText.isNullOrBlank() && queuedId != null) {
                speakNow(queuedId, queuedText)
            }
        }
    }.apply {
        setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onSpeakingStateChanged(utteranceId)
            }

            override fun onDone(utteranceId: String?) {
                onSpeakingStateChanged(null)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onSpeakingStateChanged(null)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                onSpeakingStateChanged(null)
            }
        })
    }

    private fun ttsOrNull(): TextToSpeech? = try {
        tts
    } catch (_: Exception) {
        null
    }

    fun toggleSpeak(id: String, text: String, currentlySpeakingId: String?) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        if (currentlySpeakingId == id) {
            stop()
            return
        }
        if (!ready) {
            pendingId = id
            pendingText = cleaned
            onSpeakingStateChanged(id)
            return
        }
        speakNow(id, cleaned)
    }

    private fun speakNow(id: String, text: String) {
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        } catch (_: Exception) {
            onSpeakingStateChanged(null)
        }
    }

    fun stop() {
        pendingId = null
        pendingText = null
        try {
            tts.stop()
        } catch (_: Exception) {
        }
        onSpeakingStateChanged(null)
    }

    fun release() {
        stop()
        try {
            tts.shutdown()
        } catch (_: Exception) {
        }
    }
}

@Composable
fun rememberNexusVoiceSpeaker(): Pair<String?, NexusVoiceSpeaker> {
    val context = LocalContext.current
    var activeUtteranceId by remember { mutableStateOf<String?>(null) }
    val speaker = remember(context) {
        NexusVoiceSpeaker(context) { id ->
            activeUtteranceId = id
        }
    }
    DisposableEffect(speaker) {
        onDispose { speaker.release() }
    }
    return activeUtteranceId to speaker
}

fun buildSpeakUtteranceId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(6)}"
