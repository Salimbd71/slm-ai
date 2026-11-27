package com.slm.slmai.data.ai

import android.util.Log
import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.domain.model.AssistantLanguage
import com.slm.slmai.domain.model.ConversationEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "GeminiApiClient"

enum class GeminiIntentType {
    CHAT,
    OPEN_APP,
    YOUTUBE_SEARCH,
    WEB_SEARCH,
}

data class GeminiStructuredResult(
    val intentType: GeminiIntentType,
    val target: String,
    val reply: String,
    val languageTag: String,
)

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun generateAssistantResponse(
        apiKey: String,
        model: String,
        query: String,
        languageMode: AssistantLanguage,
        gender: AssistantGender,
        recentHistory: List<ConversationEntry>,
    ): Result<GeminiStructuredResult> = withContext(Dispatchers.IO) {
        runCatching {
            val assistantName = if (gender == AssistantGender.FEMALE) "Nova" else "Orion"
            val langInstruction = when (languageMode) {
                AssistantLanguage.BANGLA ->
                    "Always reply in natural, friendly Bengali (বাংলা script)."
                AssistantLanguage.ENGLISH ->
                    "Always reply in clear, concise English."
                AssistantLanguage.AUTO_BILINGUAL ->
                    "Detect whether the user is speaking Bangla, English, or Banglish (Bengali written in Latin script). " +
                        "Reply in Bengali (বাংলা script) if they spoke Bangla or Banglish, or in English if they spoke English."
            }

            val systemPrompt = """
                You are $assistantName, the intelligent voice assistant of SLM AI.
                $langInstruction
                The user's voice transcript may contain unclear pronunciation, Bangla-English code-switching, or phonetic typos. Infer their true intent intelligently.
                Respond ONLY as valid JSON matching this schema:
                {
                  "intent": "CHAT" | "OPEN_APP" | "YOUTUBE_SEARCH" | "WEB_SEARCH",
                  "target": "app name or search query if intent != CHAT, else empty string",
                  "language": "bn" | "en",
                  "reply": "concise natural spoken response suitable for Text-to-Speech without markdown symbols"
                }
            """.trimIndent()

            val contentsArray = JSONArray()
            recentHistory.take(4).reversed().forEach { past ->
                contentsArray.put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", past.userText)))
                    },
                )
                contentsArray.put(
                    JSONObject().apply {
                        put("role", "model")
                        put("parts", JSONArray().put(JSONObject().put("text", past.assistantReply)))
                    },
                )
            }
            contentsArray.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", query)))
                },
            )

            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemPrompt)),
                    ),
                )
                put("contents", contentsArray)
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.5)
                        put("maxOutputTokens", 512)
                        put("responseMimeType", "application/json")
                    },
                )
            }

            val endpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/${model.trim()}:generateContent"
            val request = Request.Builder()
                .url(endpoint)
                .addHeader("x-goog-api-key", apiKey.trim())
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMessage = runCatching {
                        JSONObject(bodyString).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    throw IllegalStateException(
                        apiMessage?.takeIf { it.isNotBlank() }
                            ?: "Gemini API error (${response.code})",
                    )
                }

                val root = JSONObject(bodyString)
                val rawText = root
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                    .trim()

                if (rawText.isBlank()) {
                    throw IllegalStateException("Gemini returned an empty response.")
                }

                parseStructuredJson(rawText)
            }
        }.onFailure { err ->
            Log.e(TAG, "Gemini API call failed: ${err.message}")
        }
    }

    suspend fun testConnection(apiKey: String, model: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().apply {
                                put("role", "user")
                                put(
                                    "parts",
                                    JSONArray().put(JSONObject().put("text", "Reply with OK.")),
                                )
                            },
                        ),
                    )
                }
                val endpoint =
                    "https://generativelanguage.googleapis.com/v1beta/models/${model.trim()}:generateContent"
                val request = Request.Builder()
                    .url(endpoint)
                    .addHeader("x-goog-api-key", apiKey.trim())
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyString = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiMessage = runCatching {
                            JSONObject(bodyString).optJSONObject("error")?.optString("message")
                        }.getOrNull()
                        throw IllegalStateException(
                            apiMessage?.takeIf { it.isNotBlank() }
                                ?: "HTTP ${response.code}",
                        )
                    }
                    "Connected to $model successfully."
                }
            }
        }

    private fun parseStructuredJson(rawText: String): GeminiStructuredResult {
        val cleaned = rawText
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val json = runCatching { JSONObject(cleaned) }.getOrNull()
        if (json == null) {
            return GeminiStructuredResult(
                intentType = GeminiIntentType.CHAT,
                target = "",
                reply = rawText,
                languageTag = if (rawText.any { it in '\u0980'..'\u09FF' }) "bn" else "en",
            )
        }

        val intent = when (json.optString("intent").uppercase()) {
            "OPEN_APP" -> GeminiIntentType.OPEN_APP
            "YOUTUBE_SEARCH" -> GeminiIntentType.YOUTUBE_SEARCH
            "WEB_SEARCH" -> GeminiIntentType.WEB_SEARCH
            else -> GeminiIntentType.CHAT
        }
        val reply = json.optString("reply").ifBlank { cleaned }
        val lang = json.optString("language").takeIf { it == "bn" || it == "en" }
            ?: if (reply.any { it in '\u0980'..'\u09FF' }) "bn" else "en"

        return GeminiStructuredResult(
            intentType = intent,
            target = json.optString("target").trim(),
            reply = reply,
            languageTag = lang,
        )
    }
}
