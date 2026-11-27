package com.slm.slmai.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.slm.slmai.domain.model.AssistantLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "VoiceRecognizerManager"

class VoiceRecognizerManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    fun isAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context) || hasSystemVoiceDialog()

    fun hasSystemVoiceDialog(): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return intent.resolveActivity(context.packageManager) != null
    }

    fun createSystemVoiceIntent(language: AssistantLanguage): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.recognizerLocale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.recognizerLocale)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                when (language) {
                    AssistantLanguage.BANGLA -> "বাংলায় বলুন…"
                    AssistantLanguage.ENGLISH -> "Speak in English…"
                    AssistantLanguage.AUTO_BILINGUAL -> "বাংলা বা ইংরেজিতে বলুন…"
                },
            )
        }
    }

    fun startListening(
        language: AssistantLanguage,
        onResult: (List<String>) -> Unit,
        onError: (String) -> Unit,
        onRequestSystemDialogFallback: () -> Unit,
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            if (hasSystemVoiceDialog()) {
                onRequestSystemDialogFallback()
            } else {
                onError(
                    if (language == AssistantLanguage.BANGLA) {
                        "এই ডিভাইসে Google Speech Service নেই। নিচের টেক্সট বক্সে বাংলা বা ইংরেজিতে লিখুন।"
                    } else {
                        "No speech recognition service is installed on this device. You can type commands below."
                    },
                )
            }
            return
        }

        val localeChain = buildLocaleFallbackChain(language)
        startListeningWithLocaleChain(
            localeChain = localeChain,
            attemptIndex = 0,
            language = language,
            onResult = onResult,
            onError = onError,
            onRequestSystemDialogFallback = onRequestSystemDialogFallback,
        )
    }

    private fun startListeningWithLocaleChain(
        localeChain: List<String>,
        attemptIndex: Int,
        language: AssistantLanguage,
        onResult: (List<String>) -> Unit,
        onError: (String) -> Unit,
        onRequestSystemDialogFallback: () -> Unit,
    ) {
        val currentLocale = localeChain.getOrElse(attemptIndex) { Locale.getDefault().toLanguageTag() }
        stopListeningInternal()

        val recognizer = createBestSpeechRecognizer()
        if (recognizer == null) {
            if (hasSystemVoiceDialog()) {
                onRequestSystemDialogFallback()
            } else {
                onError("Unable to initialize SpeechRecognizer on this device.")
            }
            return
        }
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _partialTranscript.value = ""
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _rmsLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    Log.w(TAG, "SpeechRecognizer error=$error locale=$currentLocale attempt=$attemptIndex")

                    val isLanguageOrNetworkError = error == 12 /* ERROR_LANGUAGE_NOT_SUPPORTED */ ||
                        error == 13 /* ERROR_LANGUAGE_UNAVAILABLE */ ||
                        error == SpeechRecognizer.ERROR_NETWORK ||
                        error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT

                    if (isLanguageOrNetworkError && attemptIndex + 1 < localeChain.size) {
                        mainHandler.post {
                            startListeningWithLocaleChain(
                                localeChain = localeChain,
                                attemptIndex = attemptIndex + 1,
                                language = language,
                                onResult = onResult,
                                onError = onError,
                                onRequestSystemDialogFallback = onRequestSystemDialogFallback,
                            )
                        }
                        return
                    }

                    val shouldLaunchDialogFallback = (
                        error == SpeechRecognizer.ERROR_CLIENT ||
                            error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                            error == SpeechRecognizer.ERROR_SERVER
                        ) && hasSystemVoiceDialog()

                    if (shouldLaunchDialogFallback) {
                        stopListeningInternal()
                        onRequestSystemDialogFallback()
                        return
                    }

                    onError(mapErrorMessage(error, language))
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.filter { it.isNotBlank() }
                        .orEmpty()
                    if (matches.isNotEmpty()) {
                        _partialTranscript.value = matches.first()
                        onResult(matches)
                    } else {
                        onError(
                            if (language == AssistantLanguage.BANGLA) {
                                "কোনো কথা বোঝা যায়নি, অনুগ্রহ করে আবার বলুন।"
                            } else {
                                "Didn't catch that. Please try speaking again."
                            },
                        )
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        _partialTranscript.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            },
        )

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLocale)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
        }

        mainHandler.post {
            runCatching {
                recognizer.startListening(intent)
            }.onFailure { e ->
                _isListening.value = false
                _rmsLevel.value = 0f
                Log.e(TAG, "Failed to start listening", e)
                if (hasSystemVoiceDialog()) {
                    onRequestSystemDialogFallback()
                } else {
                    onError(e.localizedMessage ?: "Failed to start microphone recognition.")
                }
            }
        }
    }

    private fun createBestSpeechRecognizer(): SpeechRecognizer? {
        val serviceIntent = Intent(RecognitionService.SERVICE_INTERFACE)
        val services = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentServices(
                serviceIntent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentServices(serviceIntent, 0)
        }

        val preferred = services.firstOrNull {
            val pkg = it.serviceInfo?.packageName.orEmpty()
            pkg.contains("google") || pkg.contains("tts") || pkg.contains("as")
        } ?: services.firstOrNull()

        return runCatching {
            if (preferred?.serviceInfo != null) {
                val component = ComponentName(
                    preferred.serviceInfo.packageName,
                    preferred.serviceInfo.name,
                )
                SpeechRecognizer.createSpeechRecognizer(context, component)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        }.getOrElse {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        }
    }

    private fun buildLocaleFallbackChain(language: AssistantLanguage): List<String> = when (language) {
        AssistantLanguage.BANGLA -> listOf("bn-BD", "bn-IN", "en-US")
        AssistantLanguage.AUTO_BILINGUAL -> listOf("bn-BD", "en-US", "bn-IN")
        AssistantLanguage.ENGLISH -> listOf("en-US", "en-GB")
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _isListening.value = false
            _rmsLevel.value = 0f
        }
    }

    fun destroy() {
        stopListeningInternal()
    }

    private fun stopListeningInternal() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    private fun mapErrorMessage(error: Int, language: AssistantLanguage): String {
        val isBn = language != AssistantLanguage.ENGLISH
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO ->
                if (isBn) "মাইক্রোফোন অডিও সমস্যা হয়েছে। আবার চেষ্টা করুন।" else "Audio recording error."
            SpeechRecognizer.ERROR_CLIENT ->
                if (isBn) "ভয়েস ইঞ্জিন শুরু হয়নি (Error 5)। সিস্টেম ভয়েস বা নিচের ইনপুট ব্যবহার করুন।" else "Voice client unavailable (Code 5). Try the voice dialog or text input."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                if (isBn) "মাইক্রোফোন অনুমতি প্রয়োজন।" else "Microphone permission is required."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                if (isBn) "স্পিচ সার্ভিসের জন্য ইন্টারনেট সংযোগ প্রয়োজন।" else "Network connection required for speech recognition."
            SpeechRecognizer.ERROR_NO_MATCH ->
                if (isBn) "স্পষ্ট শোনা যায়নি, আরেকবার বলুন।" else "Didn't catch that clearly. Please try again."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                if (isBn) "কোনো কথা শোনা যায়নি। মাইকে ট্যাপ করে বলুন।" else "No speech detected. Tap the orb and speak."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                if (isBn) "ভয়েস ইঞ্জিন ব্যস্ত, এক মুহূর্ত পর আবার বলুন।" else "Speech recognizer is busy. Try again."
            else ->
                if (isBn) "ভয়েস রিকগনিশন ব্যর্থ (কোড $error)।" else "Voice recognition error (code $error)."
        }
    }
}
