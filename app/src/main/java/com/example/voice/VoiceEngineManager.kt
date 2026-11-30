package com.example.voice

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class VoiceStatus {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class VoiceEngineState(
    val status: VoiceStatus = VoiceStatus.IDLE,
    val isWakeStandbyActive: Boolean = false,
    val wakeDetectedRecently: Boolean = false,
    val partialTranscript: String = "",
    val audioLevel: Float = 0f,
    val isSpeakingPaused: Boolean = false,
    val lastSpokenText: String = "",
    val errorMessage: String? = null
)

/**
 * Headless-safe Android SpeechRecognizer + TextToSpeech manager.
 * Supports:
 * - EN-IN / HI-IN locales
 * - Real-time RMS audio levels for waveform reactivity
 * - Live partial transcripts + stop/pause/resume/cancel controls
 * - Real foreground-only "Hey Doctor" wake-word standby loop!
 */
class VoiceEngineManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false

    private var currentLocaleTag: String = "en-IN"
    private var ttsMuted: Boolean = false
    private var ttsRate: Float = 1.0f
    private var ttsVolume: Float = 1.0f

    // Foreground-only wake-word standby flags
    private var wakeStandbyDesired: Boolean = false
    private var isInWakeListenCycle: Boolean = false
    private var pendingStartActiveAfterTts: Boolean = false
    private var restartWakeRunnable: Runnable? = null

    private val _state = MutableStateFlow(VoiceEngineState())
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    init {
        initTtsSafely()
    }

    private fun initTtsSafely() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    applyTtsConfig()
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.update { it.copy(status = VoiceStatus.SPEAKING, isSpeakingPaused = false) }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                if (pendingStartActiveAfterTts) {
                                    pendingStartActiveAfterTts = false
                                    startListening()
                                    return@post
                                }
                                _state.update {
                                    if (it.status == VoiceStatus.SPEAKING) {
                                        it.copy(status = VoiceStatus.IDLE, audioLevel = 0f)
                                    } else {
                                        it
                                    }
                                }
                                if (wakeStandbyDesired) {
                                    scheduleWakeRestart(450L)
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                pendingStartActiveAfterTts = false
                                _state.update { it.copy(status = VoiceStatus.IDLE, audioLevel = 0f) }
                                if (wakeStandbyDesired) {
                                    scheduleWakeRestart(600L)
                                }
                            }
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS unavailable in current environment", e)
            ttsReady = false
        }
    }

    fun updateSettings(languageCode: String, muted: Boolean, rate: Float, volume: Float) {
        currentLocaleTag = if (languageCode == "hi") "hi-IN" else "en-IN"
        ttsMuted = muted
        ttsRate = rate.coerceIn(0.5f, 1.5f)
        ttsVolume = volume.coerceIn(0.1f, 1.0f)
        applyTtsConfig()
        if (muted && _state.value.status == VoiceStatus.SPEAKING) {
            stopSpeaking()
        }
    }

    private fun applyTtsConfig() {
        if (!ttsReady) return
        try {
            val locale = Locale.forLanguageTag(currentLocaleTag)
            tts?.language = locale
            tts?.setSpeechRate(ttsRate)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to apply TTS settings", e)
        }
    }

    /**
     * Enables or disables foreground-only "Hey Doctor" standby listening.
     * Automatically pauses during active listening, processing, speaking, or app backgrounding.
     */
    fun setWakeWordStandby(enabled: Boolean) {
        mainHandler.post {
            wakeStandbyDesired = enabled
            cancelPendingWakeRestart()
            if (!enabled) {
                if (isInWakeListenCycle) {
                    isInWakeListenCycle = false
                    destroyRecognizerSafely()
                }
                _state.update { it.copy(isWakeStandbyActive = false, wakeDetectedRecently = false) }
            } else {
                val status = _state.value.status
                if (status == VoiceStatus.IDLE || status == VoiceStatus.ERROR) {
                    startWakeListenCycle()
                } else {
                    _state.update { it.copy(isWakeStandbyActive = true) }
                }
            }
        }
    }

    private fun startWakeListenCycle() {
        if (!wakeStandbyDesired) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.update { it.copy(isWakeStandbyActive = false) }
            return
        }
        try {
            isInWakeListenCycle = true
            destroyRecognizerSafely()
            _state.update {
                it.copy(
                    status = VoiceStatus.IDLE,
                    isWakeStandbyActive = true,
                    errorMessage = null,
                    audioLevel = 0f
                )
            }

            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit

                    override fun onPartialResults(partialResults: Bundle?) {
                        if (!isInWakeListenCycle) return
                        val heard = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (WakeWordMatcher.containsWakePhrase(heard)) {
                            val remainder = WakeWordMatcher.stripWakePhrase(heard)
                            // If user just said "Hey Doctor", wake up immediately on partial result!
                            if (remainder.isBlank()) {
                                handleWakeTrigger(inlineRemainder = "")
                            }
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        if (!isInWakeListenCycle) return
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        val matchedText = matches.firstOrNull { WakeWordMatcher.containsWakePhrase(it) }
                        if (matchedText != null) {
                            val remainder = WakeWordMatcher.stripWakePhrase(matchedText)
                            handleWakeTrigger(inlineRemainder = remainder)
                        } else if (wakeStandbyDesired) {
                            scheduleWakeRestart(400L)
                        }
                    }

                    override fun onError(error: Int) {
                        if (!isInWakeListenCycle) return
                        isInWakeListenCycle = false
                        // Never spam UI errors in silent wake-word standby; just restart politely
                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            wakeStandbyDesired = false
                            _state.update { it.copy(isWakeStandbyActive = false) }
                        } else if (wakeStandbyDesired) {
                            val delayMs = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1200L else 650L
                            scheduleWakeRestart(delayMs)
                        }
                    }
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocaleTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Wake-word standby cycle failed to start", e)
            isInWakeListenCycle = false
            if (wakeStandbyDesired) scheduleWakeRestart(1500L)
        }
    }

    private fun handleWakeTrigger(inlineRemainder: String) {
        isInWakeListenCycle = false
        cancelPendingWakeRestart()
        destroyRecognizerSafely()

        if (inlineRemainder.isNotBlank()) {
            // User spoke full query right after "Hey Doctor" -> process immediately!
            _state.update {
                it.copy(
                    status = VoiceStatus.PROCESSING,
                    wakeDetectedRecently = true,
                    partialTranscript = inlineRemainder,
                    audioLevel = 0f,
                    errorMessage = null
                )
            }
            onFinalTranscript(inlineRemainder)
        } else {
            // Wake up cleanly into active listening!
            _state.update {
                it.copy(
                    wakeDetectedRecently = true,
                    partialTranscript = if (currentLocaleTag.startsWith("hi")) "जी, बोलिए..." else "Yes, listening...",
                    errorMessage = null
                )
            }
            if (!ttsMuted && ttsReady) {
                pendingStartActiveAfterTts = true
                val prompt = if (currentLocaleTag.startsWith("hi")) "जी, बोलिए" else "Yes, I'm listening"
                speak(prompt)
            } else {
                startListening()
            }
        }
    }

    private fun scheduleWakeRestart(delayMs: Long) {
        cancelPendingWakeRestart()
        val runnable = Runnable {
            val st = _state.value.status
            if (wakeStandbyDesired && (st == VoiceStatus.IDLE || st == VoiceStatus.ERROR)) {
                startWakeListenCycle()
            }
        }
        restartWakeRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelPendingWakeRestart() {
        restartWakeRunnable?.let { mainHandler.removeCallbacks(it) }
        restartWakeRunnable = null
    }

    fun startListening() {
        mainHandler.post {
            cancelPendingWakeRestart()
            isInWakeListenCycle = false
            pendingStartActiveAfterTts = false
            stopSpeakingInternal()

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.update {
                    it.copy(
                        status = VoiceStatus.ERROR,
                        errorMessage = "Speech recognition service is unavailable on this device. Please use the typing bar below."
                    )
                }
                return@post
            }
            try {
                destroyRecognizerSafely()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _state.update {
                                it.copy(
                                    status = VoiceStatus.LISTENING,
                                    partialTranscript = "",
                                    errorMessage = null,
                                    audioLevel = 0.14f
                                )
                            }
                        }

                        override fun onBeginningOfSpeech() {
                            _state.update { it.copy(status = VoiceStatus.LISTENING) }
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                            _state.update { it.copy(audioLevel = normalized) }
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            _state.update { it.copy(status = VoiceStatus.PROCESSING, audioLevel = 0f) }
                        }

                        override fun onError(error: Int) {
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check microphone access."
                                SpeechRecognizer.ERROR_NO_MATCH -> "Could not hear clearly. Tap Retry or type below."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap mic and try again."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                    "Offline speech recognizer unavailable — use typing bar below."
                                else -> "Voice capture interrupted. Tap Retry or type below."
                            }
                            _state.update {
                                it.copy(
                                    status = VoiceStatus.ERROR,
                                    audioLevel = 0f,
                                    wakeDetectedRecently = false,
                                    errorMessage = msg
                                )
                            }
                            if (wakeStandbyDesired && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                                scheduleWakeRestart(1800L)
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val rawText = matches?.firstOrNull()?.trim().orEmpty()
                            val cleanedText = if (WakeWordMatcher.containsWakePhrase(rawText)) {
                                WakeWordMatcher.stripWakePhrase(rawText).ifBlank { rawText }
                            } else {
                                rawText
                            }
                            if (cleanedText.isNotEmpty()) {
                                _state.update {
                                    it.copy(
                                        status = VoiceStatus.PROCESSING,
                                        partialTranscript = cleanedText,
                                        audioLevel = 0f,
                                        wakeDetectedRecently = false,
                                        errorMessage = null
                                    )
                                }
                                onFinalTranscript(cleanedText)
                            } else {
                                _state.update {
                                    it.copy(
                                        status = VoiceStatus.ERROR,
                                        audioLevel = 0f,
                                        wakeDetectedRecently = false,
                                        errorMessage = "Empty speech result. Tap Retry or type below."
                                    )
                                }
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val partial = matches?.firstOrNull()?.trim().orEmpty()
                            if (partial.isNotEmpty()) {
                                _state.update { it.copy(partialTranscript = partial) }
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocaleTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _state.update {
                    it.copy(status = VoiceStatus.LISTENING, partialTranscript = "", errorMessage = null)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                _state.update {
                    it.copy(
                        status = VoiceStatus.ERROR,
                        audioLevel = 0f,
                        errorMessage = "Voice input could not start. Use the typing fallback bar below."
                    )
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            _state.update {
                if (it.status == VoiceStatus.LISTENING) {
                    it.copy(status = VoiceStatus.PROCESSING, audioLevel = 0f)
                } else {
                    it
                }
            }
        }
    }

    fun cancelAll() {
        mainHandler.post {
            cancelPendingWakeRestart()
            isInWakeListenCycle = false
            pendingStartActiveAfterTts = false
            destroyRecognizerSafely()
            stopSpeakingInternal()
            _state.update {
                it.copy(
                    status = VoiceStatus.IDLE,
                    partialTranscript = "",
                    audioLevel = 0f,
                    isSpeakingPaused = false,
                    wakeDetectedRecently = false,
                    errorMessage = null
                )
            }
            if (wakeStandbyDesired) {
                scheduleWakeRestart(700L)
            }
        }
    }

    fun pauseForBackground() {
        mainHandler.post {
            cancelPendingWakeRestart()
            isInWakeListenCycle = false
            pendingStartActiveAfterTts = false
            destroyRecognizerSafely()
            _state.update {
                it.copy(
                    status = if (it.status == VoiceStatus.LISTENING) VoiceStatus.IDLE else it.status,
                    isWakeStandbyActive = false,
                    audioLevel = 0f
                )
            }
        }
    }

    fun markProcessing() {
        _state.update { it.copy(status = VoiceStatus.PROCESSING, errorMessage = null) }
    }

    fun markIdle() {
        _state.update { it.copy(status = VoiceStatus.IDLE, audioLevel = 0f, isSpeakingPaused = false) }
        if (wakeStandbyDesired) {
            scheduleWakeRestart(500L)
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            markIdle()
            return
        }
        cancelPendingWakeRestart()
        if (isInWakeListenCycle) {
            isInWakeListenCycle = false
            destroyRecognizerSafely()
        }
        _state.update { it.copy(lastSpokenText = clean, isSpeakingPaused = false) }
        if (ttsMuted || !ttsReady) {
            markIdle()
            return
        }
        try {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, ttsVolume)
            }
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, "mydoctor_${System.currentTimeMillis()}")
            _state.update { it.copy(status = VoiceStatus.SPEAKING, audioLevel = 0.45f) }
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak failed", e)
            markIdle()
        }
    }

    fun togglePauseResumeSpeaking() {
        val current = _state.value
        if (current.status == VoiceStatus.SPEAKING && !current.isSpeakingPaused) {
            stopSpeakingInternal()
            _state.update { it.copy(status = VoiceStatus.IDLE, isSpeakingPaused = true, audioLevel = 0f) }
        } else if (current.isSpeakingPaused && current.lastSpokenText.isNotBlank()) {
            speak(current.lastSpokenText)
        }
    }

    fun stopSpeaking() {
        stopSpeakingInternal()
        _state.update { it.copy(status = VoiceStatus.IDLE, isSpeakingPaused = false, audioLevel = 0f) }
        if (wakeStandbyDesired) {
            scheduleWakeRestart(500L)
        }
    }

    private fun stopSpeakingInternal() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    private fun destroyRecognizerSafely() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (_: Exception) {
        }
    }

    /** Headless-safe teardown guaranteed never to crash during dispose or backgrounding. */
    fun release() {
        mainHandler.post {
            wakeStandbyDesired = false
            cancelPendingWakeRestart()
            isInWakeListenCycle = false
            destroyRecognizerSafely()
            try {
                tts?.stop()
                tts?.shutdown()
                tts = null
                ttsReady = false
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        private const val TAG = "VoiceEngineManager"
    }
}

/**
 * Bilingual English / Hindi / Hinglish wake-word matcher for "Hey Doctor".
 */
object WakeWordMatcher {
    private val wakePatterns = listOf(
        "hey doctor",
        "hey dr",
        "he doctor",
        "hi doctor",
        "hello doctor",
        "hay doctor",
        "hey doc",
        "हे डॉक्टर",
        "हाय डॉक्टर",
        "हैलो डॉक्टर",
        "ए डॉक्टर"
    )

    fun containsWakePhrase(raw: String): Boolean {
        val lower = raw.lowercase().trim()
        return wakePatterns.any { lower.contains(it) }
    }

    fun stripWakePhrase(raw: String): String {
        var result = raw.trim()
        for (pattern in wakePatterns) {
            val idx = result.lowercase().indexOf(pattern)
            if (idx >= 0) {
                result = result.removeRange(idx, idx + pattern.length).trim()
                break
            }
        }
        return result.trimStart(',', '.', ':', '-', ' ')
    }
}
