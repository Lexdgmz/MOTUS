package com.alexchavarin.motus

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Optional local Spanish speech prompts. No microphone, network or AI credentials.
 * Instantiates Android TTS lazily, on first enabled announcement.
 * It is owned by MotusApp, so navigating across screens never creates extra voices.
 */
class MotusVoiceCoach(private val context: Context) {
    private var engine: TextToSpeech? = null
    private var ready = false
    private var failed = false
    private var queued: String? = null

    fun say(message: String) {
        if (failed || message.isBlank()) return
        val normalized = message.trim().take(220)
        if (engine == null) {
            queued = normalized
            engine = TextToSpeech(context.applicationContext) { result ->
                if (result == TextToSpeech.SUCCESS) {
                    val instance = engine
                    if (instance != null) {
                        val preferred = instance.setLanguage(Locale.forLanguageTag("es-MX"))
                        val language = if (preferred == TextToSpeech.LANG_NOT_SUPPORTED ||
                            preferred == TextToSpeech.LANG_MISSING_DATA) {
                            instance.setLanguage(Locale.forLanguageTag("es"))
                        } else preferred
                        ready = language != TextToSpeech.LANG_NOT_SUPPORTED &&
                            language != TextToSpeech.LANG_MISSING_DATA
                        if (ready) {
                            instance.setSpeechRate(0.95f)
                            instance.setPitch(1f)
                            instance.setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            queued?.let {
                                queued = null
                                speakReady(it)
                            }
                        } else {
                            failed = true
                            queued = null
                        }
                    }
                } else {
                    failed = true
                    queued = null
                }
            }
        } else if (ready) speakReady(normalized)
        else queued = normalized
    }

    private fun speakReady(message: String) {
        engine?.speak(message, TextToSpeech.QUEUE_FLUSH, null,
            "motus_coach_" + System.nanoTime())
    }

    fun stop() {
        queued = null
        engine?.stop()
    }

    fun close() {
        stop()
        engine?.shutdown()
        engine = null
        ready = false
    }
}
