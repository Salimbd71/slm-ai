package com.slm.slmai.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.domain.model.AssistantLanguage
import com.slm.slmai.domain.model.AssistantSettings
import com.slm.slmai.domain.model.AssistantThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "slm_ai_settings",
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val GENDER = stringPreferencesKey("assistant_gender")
        val VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val LANGUAGE = stringPreferencesKey("assistant_language")
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val SPEAKING_SPEED = floatPreferencesKey("speaking_speed")
        val VOICE_PITCH_OFFSET = floatPreferencesKey("voice_pitch_offset")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val LOCAL_FIRST = booleanPreferencesKey("local_commands_first")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AssistantSettings> = context.settingsDataStore.data.map { prefs ->
        AssistantSettings(
            gender = prefs[Keys.GENDER]?.let { raw ->
                AssistantGender.entries.firstOrNull { it.name == raw }
            } ?: AssistantGender.FEMALE,
            selectedVoiceName = prefs[Keys.VOICE_NAME]?.takeIf { it.isNotBlank() },
            language = prefs[Keys.LANGUAGE]?.let { raw ->
                AssistantLanguage.entries.firstOrNull { it.name == raw }
            } ?: AssistantLanguage.AUTO_BILINGUAL,
            themeStyle = prefs[Keys.THEME_STYLE]?.let { raw ->
                AssistantThemeStyle.entries.firstOrNull { it.name == raw }
            } ?: AssistantThemeStyle.NEON_OBSIDIAN,
            speakingSpeed = (prefs[Keys.SPEAKING_SPEED] ?: 1.0f).coerceIn(0.6f, 1.8f),
            voicePitchOffset = (prefs[Keys.VOICE_PITCH_OFFSET] ?: 0.0f).coerceIn(-0.25f, 0.25f),
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            localCommandsFirst = prefs[Keys.LOCAL_FIRST] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            geminiModel = prefs[Keys.GEMINI_MODEL]?.takeIf { it.isNotBlank() } ?: "gemini-2.5-flash",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    suspend fun setGender(gender: AssistantGender) {
        context.settingsDataStore.edit { it[Keys.GENDER] = gender.name }
    }

    suspend fun setSelectedVoice(voiceName: String?) {
        context.settingsDataStore.edit {
            if (voiceName.isNullOrBlank()) {
                it.remove(Keys.VOICE_NAME)
            } else {
                it[Keys.VOICE_NAME] = voiceName
            }
        }
    }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeStyle(themeStyle: AssistantThemeStyle) {
        context.settingsDataStore.edit { it[Keys.THEME_STYLE] = themeStyle.name }
    }

    suspend fun setSpeakingSpeed(speed: Float) {
        context.settingsDataStore.edit { it[Keys.SPEAKING_SPEED] = speed.coerceIn(0.6f, 1.8f) }
    }

    suspend fun setVoicePitchOffset(offset: Float) {
        context.settingsDataStore.edit { it[Keys.VOICE_PITCH_OFFSET] = offset.coerceIn(-0.25f, 0.25f) }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setLocalCommandsFirst(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.LOCAL_FIRST] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.settingsDataStore.edit {
            val trimmed = apiKey.trim()
            if (trimmed.isEmpty()) {
                it.remove(Keys.GEMINI_API_KEY)
            } else {
                it[Keys.GEMINI_API_KEY] = trimmed
            }
        }
    }

    suspend fun setGeminiModel(model: String) {
        context.settingsDataStore.edit {
            it[Keys.GEMINI_MODEL] = model.ifBlank { "gemini-2.5-flash" }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
