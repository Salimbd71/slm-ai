package com.slm.slmai.data.ai

import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.domain.model.AssistantLanguage
import com.slm.slmai.domain.model.ConversationEntry
import kotlinx.coroutines.delay

data class AiReply(
    val text: String,
    val languageTag: String,
    val isSampleResponse: Boolean,
    val intentType: GeminiIntentType = GeminiIntentType.CHAT,
    val intentTarget: String = "",
    val errorDetail: String? = null,
)

interface AiAssistantRepository {
    suspend fun generateReply(
        query: String,
        languageMode: AssistantLanguage,
        gender: AssistantGender,
        recentHistory: List<ConversationEntry>,
        apiKey: String,
        model: String,
    ): AiReply

    suspend fun testApiKey(apiKey: String, model: String): Result<String>
}

class HybridAiAssistantRepository(
    private val geminiClient: GeminiApiClient = GeminiApiClient(),
    private val placeholder: PlaceholderAiAssistantRepository = PlaceholderAiAssistantRepository(),
) : AiAssistantRepository {

    override suspend fun generateReply(
        query: String,
        languageMode: AssistantLanguage,
        gender: AssistantGender,
        recentHistory: List<ConversationEntry>,
        apiKey: String,
        model: String,
    ): AiReply {
        if (apiKey.isNotBlank()) {
            val result = geminiClient.generateAssistantResponse(
                apiKey = apiKey,
                model = model,
                query = query,
                languageMode = languageMode,
                gender = gender,
                recentHistory = recentHistory,
            )
            result.onSuccess { structured ->
                return AiReply(
                    text = structured.reply,
                    languageTag = structured.languageTag,
                    isSampleResponse = false,
                    intentType = structured.intentType,
                    intentTarget = structured.target,
                )
            }
            val err = result.exceptionOrNull()?.localizedMessage ?: "Gemini API request failed."
            val isBn = languageMode == AssistantLanguage.BANGLA ||
                query.any { it in '\u0980'..'\u09FF' }
            val friendly = if (isBn) {
                "Gemini API সংযোগে সমস্যা হয়েছে: $err"
            } else {
                "Gemini API error: $err"
            }
            return AiReply(
                text = friendly,
                languageTag = if (isBn) "bn" else "en",
                isSampleResponse = false,
                errorDetail = err,
            )
        }

        return placeholder.generateReply(
            query = query,
            languageMode = languageMode,
            gender = gender,
            recentHistory = recentHistory,
            apiKey = apiKey,
            model = model,
        )
    }

    override suspend fun testApiKey(apiKey: String, model: String): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a Gemini API key first."))
        }
        return geminiClient.testConnection(apiKey, model)
    }
}

class PlaceholderAiAssistantRepository : AiAssistantRepository {

    override suspend fun generateReply(
        query: String,
        languageMode: AssistantLanguage,
        gender: AssistantGender,
        recentHistory: List<ConversationEntry>,
        apiKey: String,
        model: String,
    ): AiReply {
        delay(350)
        val hasBanglaScript = query.any { it in '\u0980'..'\u09FF' }
        val lower = query.lowercase()
        val isBanglish = !hasBanglaScript && BANGLISH_MARKERS.any { lower.contains(it) }
        val preferBangla = when (languageMode) {
            AssistantLanguage.BANGLA -> true
            AssistantLanguage.ENGLISH -> false
            AssistantLanguage.AUTO_BILINGUAL -> hasBanglaScript || isBanglish
        }

        val assistantName = if (gender == AssistantGender.FEMALE) "Nova" else "Orion"
        val text = if (preferBangla) {
            buildBanglaSampleReply(query, assistantName)
        } else {
            buildEnglishSampleReply(query, assistantName)
        }

        return AiReply(
            text = text,
            languageTag = if (preferBangla) "bn" else "en",
            isSampleResponse = true,
        )
    }

    override suspend fun testApiKey(apiKey: String, model: String): Result<String> =
        Result.failure(IllegalStateException("No API key provided."))

    private fun buildBanglaSampleReply(query: String, assistantName: String): String {
        val lower = query.lowercase()
        return when {
            lower.contains("কেমন আছ") || lower.contains("kemon acho") || lower.contains("kemon aso") ->
                "[স্যাম্পল এআই] আমি $assistantName, একদম ভালো আছি! আপনি Settings থেকে আপনার ফ্রি Gemini API Key যোগ করলে লাইভ এআই উত্তর পাবেন।"
            lower.contains("তোমার নাম") || lower.contains("tomar nam") ->
                "[স্যাম্পল এআই] আমার নাম $assistantName, আপনার বাংলা ও ইংরেজি ভয়েস অ্যাসিস্ট্যান্ট SLM AI।"
            lower.contains("ধন্যবাদ") || lower.contains("dhonnobad") ->
                "[স্যাম্পল এআই] আপনাকেও অনেক ধন্যবাদ! যেকোনো সময় বলুন।"
            else ->
                "[স্যাম্পল এআই] আপনি বলেছেন: \"$query\"। লাইভ Gemini উত্তরের জন্য Settings এ আপনার Gemini API Key দিন। তবে অ্যাপ খোলা ও ইউটিউব সার্চ সরাসরি কাজ করছে!"
        }
    }

    private fun buildEnglishSampleReply(query: String, assistantName: String): String {
        val lower = query.lowercase()
        return when {
            lower.contains("how are you") || lower.contains("hello") || lower == "hi" ->
                "[Sample AI] Hi! I am $assistantName, your SLM AI assistant. Add your Gemini API key in Settings for live AI answers—local commands and YouTube playback work right now!"
            lower.contains("your name") || lower.contains("who are you") ->
                "[Sample AI] I'm $assistantName on SLM AI. I understand Bangla, English, and mixed Banglish commands."
            lower.contains("thank") ->
                "[Sample AI] You're welcome! Tap the mic or type any command anytime."
            else ->
                "[Sample AI] Sample reply for \"$query\". Add your free Gemini API key in Settings to enable live Gemini responses."
        }
    }

    companion object {
        private val BANGLISH_MARKERS = listOf(
            "kemon", "acho", "aso", "tumi", "ami", "korcho", "ki", "koro",
            "bhalo", "tomar", "amar", "dhonnobad", "bolo", "shuno", "gaan",
        )
    }
}
