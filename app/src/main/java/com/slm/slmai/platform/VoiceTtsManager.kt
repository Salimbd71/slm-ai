package com.slm.slmai.platform

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.slm.slmai.domain.command.FuzzyMatcher
import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.domain.model.AssistantLanguage
import com.slm.slmai.domain.model.AssistantSettings
import com.slm.slmai.domain.model.TtsVoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceTtsManager"

class VoiceTtsManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _isSpeaking.value = false
                    }
                },
            )
            refreshVoices()
        } else {
            Log.e(TAG, "TextToSpeech initialization failed with status=$status")
        }
    }

    fun refreshVoices() {
        val engine = tts ?: return
        if (!isReady) return
        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        _availableVoices.value = voices
            .filter { voice ->
                val lang = voice.locale?.language.orEmpty()
                lang == "en" || lang == "bn"
            }
            .sortedWith(compareBy({ it.locale.language }, { it.name }))
            .map { voice ->
                val tag = voice.locale.toLanguageTag()
                val inferred = inferGender(voice)
                val langLabel = if (voice.locale.language == "bn") "Bangla" else "English"
                val region = voice.locale.country.takeIf { it.isNotBlank() } ?: ""
                val shortCode = voice.name.takeLast(8)
                TtsVoiceOption(
                    name = voice.name,
                    localeTag = tag,
                    displayName = "$langLabel${if (region.isNotEmpty()) " ($region)" else ""} • $shortCode",
                    inferredGender = inferred,
                    isNetworkRequired = voice.isNetworkConnectionRequired,
                )
            }
    }

    fun speak(text: String, settings: AssistantSettings, languageHint: String? = null) {
        val engine = tts ?: return
        if (!isReady || text.isBlank()) return

        val cleanText = text
            .replace("[Sample AI]", "")
            .replace("[স্যাম্পল এআই]", "")
            .trim()

        val useBangla = when {
            languageHint == "bn" || FuzzyMatcher.containsBanglaScript(cleanText) -> true
            settings.language == AssistantLanguage.BANGLA -> true
            else -> false
        }

        val targetLocale = if (useBangla) Locale("bn", "BD") else Locale.US
        applyVoiceConfiguration(engine, targetLocale, settings)

        engine.setSpeechRate(settings.speakingSpeed.coerceIn(0.6f, 1.8f))
        val pitch = (settings.gender.defaultPitch + settings.voicePitchOffset).coerceIn(0.6f, 1.5f)
        engine.setPitch(pitch)

        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
        _isSpeaking.value = false
    }

    private fun applyVoiceConfiguration(
        engine: TextToSpeech,
        targetLocale: Locale,
        settings: AssistantSettings,
    ) {
        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val selectedCustom = settings.selectedVoiceName?.let { name ->
            voices.firstOrNull { it.name == name && it.locale.language == targetLocale.language }
        }
        if (selectedCustom != null) {
            engine.voice = selectedCustom
            return
        }

        val matchingLocaleVoices = voices.filter { it.locale.language == targetLocale.language }
        val genderMatched = matchingLocaleVoices.firstOrNull { inferGender(it) == settings.gender }
        if (genderMatched != null) {
            engine.voice = genderMatched
        } else {
            val langResult = engine.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                langResult == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                engine.setLanguage(Locale.US)
            }
        }
    }

    private fun inferGender(voice: Voice): AssistantGender? {
        val lower = voice.name.lowercase(Locale.ROOT)
        return when {
            lower.contains("female") || lower.contains("-f-") || lower.contains("#female") ||
                lower.contains("sfg") || lower.contains("tpf") || lower.contains("iob") -> AssistantGender.FEMALE
            lower.contains("male") || lower.contains("-m-") || lower.contains("#male") ||
                lower.contains("iom") || lower.contains("iol") -> AssistantGender.MALE
            else -> null
        }
    }
}
