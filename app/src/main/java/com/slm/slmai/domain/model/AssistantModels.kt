package com.slm.slmai.domain.model

enum class AssistantGender(val label: String, val subtitle: String, val defaultPitch: Float) {
    FEMALE(
        label = "Nova (Female)",
        subtitle = "Warm, expressive bilingual voice",
        defaultPitch = 1.08f,
    ),
    MALE(
        label = "Orion (Male)",
        subtitle = "Calm, resonant neural voice",
        defaultPitch = 0.88f,
    ),
}

enum class AssistantLanguage(
    val displayName: String,
    val nativeLabel: String,
    val recognizerLocale: String,
    val description: String,
) {
    AUTO_BILINGUAL(
        displayName = "Auto Bilingual (Bangla + English)",
        nativeLabel = "বাংলা + English",
        recognizerLocale = "bn-BD",
        description = "Understands natural Bangla, English, and mixed Banglish seamlessly.",
    ),
    ENGLISH(
        displayName = "English",
        nativeLabel = "English (US)",
        recognizerLocale = "en-US",
        description = "Optimized for English voice commands and conversations.",
    ),
    BANGLA(
        displayName = "Bangla",
        nativeLabel = "বাংলা (BD)",
        recognizerLocale = "bn-BD",
        description = "Optimized for Bangla speech recognition and Bengali responses.",
    ),
}

enum class AssistantThemeStyle(val displayName: String, val description: String) {
    NEON_OBSIDIAN("Neon Obsidian", "Deep obsidian glass with electric cyan & violet"),
    MIDNIGHT_CYBER("Midnight Cyber", "Ultra-dark indigo with cyber plasma glow"),
    AURORA_LIGHT("Aurora Light", "Luminous frosted glass with crisp blue accents"),
}

data class AssistantSettings(
    val gender: AssistantGender = AssistantGender.FEMALE,
    val selectedVoiceName: String? = null,
    val language: AssistantLanguage = AssistantLanguage.AUTO_BILINGUAL,
    val themeStyle: AssistantThemeStyle = AssistantThemeStyle.NEON_OBSIDIAN,
    val speakingSpeed: Float = 1.0f,
    val voicePitchOffset: Float = 0.0f,
    val autoSpeakReplies: Boolean = true,
    val localCommandsFirst: Boolean = true,
    val hapticFeedback: Boolean = true,
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-2.5-flash",
    val onboardingCompleted: Boolean = false,
)

enum class CommandExecutionType(val badgeLabel: String) {
    OPEN_APP("App Launched"),
    YOUTUBE_PLAY_SEARCH("YouTube"),
    DEVICE_UTILITY("Smart Utility"),
    ACCESSIBILITY_ACTION("Voice Control"),
    WEB_SEARCH("Web Search"),
    AI_RESPONSE("AI Assistant"),
    ERROR("Notice"),
}

enum class VoiceState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR,
}

data class ConversationEntry(
    val id: Long = 0,
    val userText: String,
    val assistantReply: String,
    val executionType: CommandExecutionType,
    val actionLabel: String,
    val isSampleAi: Boolean = false,
    val languageTag: String = "en",
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val normalizedName: String,
)

data class TtsVoiceOption(
    val name: String,
    val localeTag: String,
    val displayName: String,
    val inferredGender: AssistantGender?,
    val isNetworkRequired: Boolean,
)
