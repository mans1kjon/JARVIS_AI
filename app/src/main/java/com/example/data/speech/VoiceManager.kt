package com.example.data.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.domain.model.AppLanguage
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceManager"

/**
 * Manages native Android SpeechRecognizer (with real-time RMS audio levels and partial results)
 * and TextToSpeech (supporting live English / Russian switching, rate, and pitch).
 */
class VoiceManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsInitialized = false
    private var currentSpeechLanguage: AppLanguage = AppLanguage.ENGLISH
    private var currentSpeechRate: Float = 1.0f
    private var currentSpeechPitch: Float = 0.92f

    var onListeningStarted: (() -> Unit)? = null
    var onPartialResult: ((String) -> Unit)? = null
    var onFinalResult: ((String) -> Unit)? = null
    var onAudioLevelChanged: ((Float) -> Unit)? = null
    var onSpeechError: ((Int) -> Unit)? = null
    var onListeningEnded: (() -> Unit)? = null

    var onTtsReadyChanged: ((Boolean) -> Unit)? = null
    var onSpeakingStateChanged: ((Boolean, String?) -> Unit)? = null

    val isSpeechRecognitionAvailable: Boolean
        get() = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    init {
        initializeTts()
    }

    private fun initializeTts() {
        try {
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                val ready = status == TextToSpeech.SUCCESS
                isTtsInitialized = ready
                if (ready) {
                    applyTtsConfiguration(currentSpeechLanguage, currentSpeechRate, currentSpeechPitch)
                    textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { onSpeakingStateChanged?.invoke(true, utteranceId) }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post { onSpeakingStateChanged?.invoke(false, utteranceId) }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post { onSpeakingStateChanged?.invoke(false, utteranceId) }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post { onSpeakingStateChanged?.invoke(false, utteranceId) }
                        }

                        override fun onStop(utteranceId: String?, interrupted: Boolean) {
                            mainHandler.post { onSpeakingStateChanged?.invoke(false, utteranceId) }
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech initialization returned status=$status")
                }
                mainHandler.post { onTtsReadyChanged?.invoke(ready) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
            isTtsInitialized = false
        }
    }

    fun updateVoiceSettings(language: AppLanguage, rate: Float, pitch: Float) {
        currentSpeechLanguage = language
        currentSpeechRate = rate.coerceIn(0.6f, 1.6f)
        currentSpeechPitch = pitch.coerceIn(0.7f, 1.4f)
        if (isTtsInitialized) {
            applyTtsConfiguration(currentSpeechLanguage, currentSpeechRate, currentSpeechPitch)
        }
    }

    private fun applyTtsConfiguration(language: AppLanguage, rate: Float, pitch: Float) {
        val tts = textToSpeech ?: return
        val locale = Locale.forLanguageTag(language.localeTag)
        val result = tts.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackLocale = Locale(language.code)
            val fallbackResult = tts.setLanguage(fallbackLocale)
            if (fallbackResult == TextToSpeech.LANG_MISSING_DATA || fallbackResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "TTS locale ${language.localeTag} not supported on this device")
            }
        }
        tts.setSpeechRate(rate)
        tts.setPitch(pitch)
    }

    fun speak(rawText: String, utteranceTag: String = UUID.randomUUID().toString()) {
        if (!isTtsInitialized) {
            Log.w(TAG, "TTS not ready yet; skipping speak()")
            return
        }
        val cleanText = sanitizeForSpeech(rawText)
        if (cleanText.isBlank()) return

        mainHandler.post {
            try {
                applyTtsConfiguration(currentSpeechLanguage, currentSpeechRate, currentSpeechPitch)
                textToSpeech?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceTag)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to speak text via TTS", e)
                onSpeakingStateChanged?.invoke(false, utteranceTag)
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            runCatching { textToSpeech?.stop() }
            onSpeakingStateChanged?.invoke(false, null)
        }
    }

    fun startListening(language: AppLanguage) {
        mainHandler.post {
            stopSpeaking()
            if (!isSpeechRecognitionAvailable) {
                onSpeechError?.invoke(ERROR_RECOGNIZER_UNAVAILABLE)
                return@post
            }

            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                        setRecognitionListener(createRecognitionListener())
                    }
                } else {
                    speechRecognizer?.cancel()
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                }

                speechRecognizer?.startListening(intent)
                onListeningStarted?.invoke()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start speech recognizer", e)
                onSpeechError?.invoke(SpeechRecognizer.ERROR_CLIENT)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            onAudioLevelChanged?.invoke(0f)
        }
    }

    fun cancelListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.cancel() }
            onAudioLevelChanged?.invoke(0f)
            onListeningEnded?.invoke()
        }
    }

    private fun createRecognitionListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            onListeningStarted?.invoke()
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            // Normalize typical SpeechRecognizer rmsdB range (-2..12) to [0f, 1f]
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            onAudioLevelChanged?.invoke(normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            onAudioLevelChanged?.invoke(0f)
        }

        override fun onError(error: Int) {
            onAudioLevelChanged?.invoke(0f)
            onSpeechError?.invoke(error)
            onListeningEnded?.invoke()
        }

        override fun onResults(results: Bundle?) {
            onAudioLevelChanged?.invoke(0f)
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val transcript = matches?.firstOrNull()?.trim().orEmpty()
            if (transcript.isNotEmpty()) {
                onFinalResult?.invoke(transcript)
            } else {
                onSpeechError?.invoke(SpeechRecognizer.ERROR_NO_MATCH)
            }
            onListeningEnded?.invoke()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                onPartialResult?.invoke(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
            .replace(Regex("\\*([^*]+)\\*"), "$1")
            .replace(Regex("^#{1,6}\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("^[-*]\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun release() {
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
            }
            textToSpeech = null
            isTtsInitialized = false
        }
    }

    companion object {
        const val ERROR_RECOGNIZER_UNAVAILABLE = -100
    }
}
