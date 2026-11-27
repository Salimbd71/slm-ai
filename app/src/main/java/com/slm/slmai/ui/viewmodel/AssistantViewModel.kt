package com.slm.slmai.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.slm.slmai.data.ai.AiAssistantRepository
import com.slm.slmai.data.ai.GeminiIntentType
import com.slm.slmai.data.ai.HybridAiAssistantRepository
import com.slm.slmai.data.local.AppDatabase
import com.slm.slmai.data.local.ConversationRepository
import com.slm.slmai.data.local.SettingsDataStore
import com.slm.slmai.domain.command.AssistantIntentAction
import com.slm.slmai.domain.command.CommandResolution
import com.slm.slmai.domain.command.FuzzyMatcher
import com.slm.slmai.domain.command.LocalCommandEngine
import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.domain.model.AssistantLanguage
import com.slm.slmai.domain.model.AssistantSettings
import com.slm.slmai.domain.model.AssistantThemeStyle
import com.slm.slmai.domain.model.CommandExecutionType
import com.slm.slmai.domain.model.ConversationEntry
import com.slm.slmai.domain.model.InstalledAppInfo
import com.slm.slmai.domain.model.TtsVoiceOption
import com.slm.slmai.domain.model.VoiceState
import com.slm.slmai.platform.AppLauncherService
import com.slm.slmai.platform.SlmAccessibilityService
import com.slm.slmai.platform.VoiceRecognizerManager
import com.slm.slmai.platform.VoiceTtsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AssistantViewModel"

sealed interface ApiKeyTestState {
    data object Idle : ApiKeyTestState
    data object Testing : ApiKeyTestState
    data class Success(val message: String) : ApiKeyTestState
    data class Error(val message: String) : ApiKeyTestState
}

data class AssistantUiState(
    val voiceState: VoiceState = VoiceState.IDLE,
    val textInput: String = "",
    val lastUserQuery: String = "",
    val lastReply: ConversationEntry? = null,
    val statusMessage: String = "Tap the glowing orb or type a command in Bangla or English",
    val errorMessage: String? = null,
    val installedAppsCount: Int = 0,
    val speechRecognitionAvailable: Boolean = true,
    val hasSystemVoiceDialog: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val settingsLoaded: Boolean = false,
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsDataStore(application)
    private val conversationRepository = ConversationRepository(
        AppDatabase.getInstance(application).conversationDao(),
    )
    private val aiRepository: AiAssistantRepository = HybridAiAssistantRepository()
    private val commandEngine = LocalCommandEngine()
    private val appLauncher = AppLauncherService(application)
    private val recognizer = VoiceRecognizerManager(application)
    private val ttsManager = VoiceTtsManager(application)

    private val _settingsLoaded = MutableStateFlow(false)

    val settings: StateFlow<AssistantSettings> = settingsStore.settingsFlow
        .also { flow ->
            viewModelScope.launch {
                flow.collect {
                    _settingsLoaded.value = true
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssistantSettings())

    val history: StateFlow<List<ConversationEntry>> = conversationRepository.allEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val availableVoices: StateFlow<List<TtsVoiceOption>> = ttsManager.availableVoices
    val rmsLevel: StateFlow<Float> = recognizer.rmsLevel
    val partialTranscript: StateFlow<String> = recognizer.partialTranscript
    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking

    private val _apiKeyTestState = MutableStateFlow<ApiKeyTestState>(ApiKeyTestState.Idle)
    val apiKeyTestState: StateFlow<ApiKeyTestState> = _apiKeyTestState.asStateFlow()

    private val _launchSystemVoiceEvent = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val launchSystemVoiceEvent: SharedFlow<Intent> = _launchSystemVoiceEvent.asSharedFlow()

    private val installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())

    private val _uiState = MutableStateFlow(
        AssistantUiState(
            speechRecognitionAvailable = recognizer.isAvailable(),
            hasSystemVoiceDialog = recognizer.hasSystemVoiceDialog(),
            accessibilityEnabled = SlmAccessibilityService.isServiceEnabled(application),
        ),
    )

    val uiState: StateFlow<AssistantUiState> = combine(
        _uiState,
        recognizer.isListening,
        ttsManager.isSpeaking,
        _settingsLoaded,
    ) { state, listening, speaking, loaded ->
        val derivedVoiceState = when {
            listening -> VoiceState.LISTENING
            state.voiceState == VoiceState.PROCESSING -> VoiceState.PROCESSING
            speaking -> VoiceState.SPEAKING
            state.errorMessage != null -> VoiceState.ERROR
            else -> VoiceState.IDLE
        }
        state.copy(
            voiceState = derivedVoiceState,
            settingsLoaded = loaded,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _uiState.value)

    init {
        refreshSystemStatus()
    }

    fun refreshSystemStatus() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                appLauncher.getInstalledLaunchableApps()
            }
            installedApps.value = apps
            val accEnabled = SlmAccessibilityService.isServiceEnabled(getApplication())
            _uiState.update {
                it.copy(
                    installedAppsCount = apps.size,
                    speechRecognitionAvailable = recognizer.isAvailable(),
                    hasSystemVoiceDialog = recognizer.hasSystemVoiceDialog(),
                    accessibilityEnabled = accEnabled,
                )
            }
        }
    }

    fun onTextInputChange(text: String) {
        _uiState.update { it.copy(textInput = text, errorMessage = null) }
    }

    fun submitTextCommand() {
        val query = _uiState.value.textInput.trim()
        if (query.isEmpty()) return
        _uiState.update { it.copy(textInput = "", errorMessage = null) }
        processCommandHypotheses(listOf(query))
    }

    fun runQuickCommand(command: String) {
        _uiState.update { it.copy(errorMessage = null) }
        processCommandHypotheses(listOf(command))
    }

    fun toggleVoiceListening() {
        if (recognizer.isListening.value) {
            recognizer.stopListening()
            _uiState.update {
                it.copy(
                    voiceState = VoiceState.IDLE,
                    statusMessage = "Listening stopped",
                )
            }
            return
        }

        if (ttsManager.isSpeaking.value) {
            ttsManager.stop()
        }

        val currentLang = settings.value.language
        _uiState.update {
            it.copy(
                errorMessage = null,
                statusMessage = if (currentLang == AssistantLanguage.BANGLA) {
                    "শুনছি… বাংলা বা ইংরেজিতে বলুন"
                } else {
                    "Listening… Speak in Bangla, English, or mixed"
                },
            )
        }

        recognizer.startListening(
            language = currentLang,
            onResult = { hypotheses ->
                processCommandHypotheses(hypotheses)
            },
            onError = { errMsg ->
                _uiState.update {
                    it.copy(
                        voiceState = VoiceState.ERROR,
                        errorMessage = errMsg,
                        statusMessage = errMsg,
                    )
                }
            },
            onRequestSystemDialogFallback = {
                _uiState.update {
                    it.copy(
                        voiceState = VoiceState.IDLE,
                        errorMessage = null,
                        statusMessage = "Opening voice input dialog…",
                    )
                }
                _launchSystemVoiceEvent.tryEmit(
                    recognizer.createSystemVoiceIntent(currentLang),
                )
            },
        )
    }

    fun launchSystemVoiceDialog() {
        if (ttsManager.isSpeaking.value) {
            ttsManager.stop()
        }
        val intent = recognizer.createSystemVoiceIntent(settings.value.language)
        _launchSystemVoiceEvent.tryEmit(intent)
    }

    fun onSystemVoiceResults(matches: List<String>) {
        if (matches.isNotEmpty()) {
            processCommandHypotheses(matches)
        }
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun replayReply(entry: ConversationEntry) {
        ttsManager.speak(entry.assistantReply, settings.value, entry.languageTag)
    }

    private fun processCommandHypotheses(hypotheses: List<String>) {
        val primaryQuery = hypotheses.firstOrNull().orEmpty()
        if (primaryQuery.isBlank()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    voiceState = VoiceState.PROCESSING,
                    lastUserQuery = primaryQuery,
                    statusMessage = "Analyzing command…",
                    errorMessage = null,
                )
            }

            try {
                if (installedApps.value.isEmpty()) {
                    installedApps.value = withContext(Dispatchers.IO) {
                        appLauncher.getInstalledLaunchableApps()
                    }
                }

                val currentSettings = settings.value
                val resolution = if (currentSettings.localCommandsFirst) {
                    commandEngine.resolveBestHypothesis(hypotheses, installedApps.value)
                } else {
                    CommandResolution.NeedsAiFallback(
                        query = primaryQuery,
                        isBangla = FuzzyMatcher.containsBanglaScript(primaryQuery),
                    )
                }

                val entry = when (resolution) {
                    is CommandResolution.LocalAction -> {
                        val isBangla = resolution.languageTag == "bn"
                        val outcome = appLauncher.execute(resolution.action, isBangla)
                        val replyText = if (resolution.spokenReply.isNotBlank() && outcome.success) {
                            resolution.spokenReply
                        } else {
                            outcome.message
                        }
                        ConversationEntry(
                            userText = primaryQuery,
                            assistantReply = replyText,
                            executionType = if (outcome.success) {
                                resolution.executionType
                            } else {
                                CommandExecutionType.ERROR
                            },
                            actionLabel = resolution.actionLabel,
                            isSampleAi = false,
                            languageTag = resolution.languageTag,
                        )
                    }

                    is CommandResolution.NeedsAiFallback -> {
                        val aiReply = aiRepository.generateReply(
                            query = resolution.query,
                            languageMode = currentSettings.language,
                            gender = currentSettings.gender,
                            recentHistory = history.value.take(6),
                            apiKey = currentSettings.geminiApiKey,
                            model = currentSettings.geminiModel,
                        )

                        // Execute smart action if Gemini inferred an app launch / YouTube / Web search
                        val isBangla = aiReply.languageTag == "bn"
                        var executionType = if (aiReply.errorDetail != null) {
                            CommandExecutionType.ERROR
                        } else {
                            CommandExecutionType.AI_RESPONSE
                        }
                        var actionLabel = when {
                            aiReply.errorDetail != null -> "API Notice"
                            aiReply.isSampleResponse -> "Sample AI"
                            else -> "Gemini AI"
                        }
                        var finalReply = aiReply.text

                        when (aiReply.intentType) {
                            GeminiIntentType.YOUTUBE_SEARCH if aiReply.intentTarget.isNotBlank() -> {
                                val outcome = appLauncher.execute(
                                    AssistantIntentAction.YouTubeSearchAndPlay(aiReply.intentTarget),
                                    isBangla,
                                )
                                if (outcome.success) {
                                    executionType = CommandExecutionType.YOUTUBE_PLAY_SEARCH
                                    actionLabel = "Gemini → YouTube"
                                }
                            }
                            GeminiIntentType.OPEN_APP if aiReply.intentTarget.isNotBlank() -> {
                                val matchedApp = commandEngine.findBestInstalledApp(
                                    aiReply.intentTarget,
                                    installedApps.value,
                                )
                                if (matchedApp != null) {
                                    val outcome = appLauncher.execute(
                                        AssistantIntentAction.LaunchApp(matchedApp),
                                        isBangla,
                                    )
                                    if (outcome.success) {
                                        executionType = CommandExecutionType.OPEN_APP
                                        actionLabel = "Gemini → ${matchedApp.appName}"
                                    }
                                } else {
                                    finalReply = if (isBangla) {
                                        "${aiReply.text} (ডিভাইসে ${aiReply.intentTarget} অ্যাপটি পাওয়া যায়নি)"
                                    } else {
                                        "${aiReply.text} (${aiReply.intentTarget} is not installed on this device.)"
                                    }
                                }
                            }
                            GeminiIntentType.WEB_SEARCH if aiReply.intentTarget.isNotBlank() -> {
                                val outcome = appLauncher.execute(
                                    AssistantIntentAction.WebSearch(aiReply.intentTarget),
                                    isBangla,
                                )
                                if (outcome.success) {
                                    executionType = CommandExecutionType.WEB_SEARCH
                                    actionLabel = "Gemini → Web"
                                }
                            }
                            else -> Unit
                        }

                        ConversationEntry(
                            userText = primaryQuery,
                            assistantReply = finalReply,
                            executionType = executionType,
                            actionLabel = actionLabel,
                            isSampleAi = aiReply.isSampleResponse,
                            languageTag = aiReply.languageTag,
                        )
                    }
                }

                conversationRepository.saveEntry(entry)
                _uiState.update {
                    it.copy(
                        voiceState = VoiceState.IDLE,
                        lastReply = entry,
                        statusMessage = entry.actionLabel,
                    )
                }

                if (currentSettings.autoSpeakReplies) {
                    ttsManager.speak(entry.assistantReply, currentSettings, entry.languageTag)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error processing command", e)
                _uiState.update {
                    it.copy(
                        voiceState = VoiceState.ERROR,
                        errorMessage = e.localizedMessage ?: "Failed to process command.",
                        statusMessage = "Error occurred",
                    )
                }
            }
        }
    }

    fun setGender(gender: AssistantGender) {
        viewModelScope.launch { settingsStore.setGender(gender) }
    }

    fun setSelectedVoice(voiceName: String?) {
        viewModelScope.launch { settingsStore.setSelectedVoice(voiceName) }
    }

    fun setLanguage(language: AssistantLanguage) {
        viewModelScope.launch { settingsStore.setLanguage(language) }
    }

    fun setThemeStyle(style: AssistantThemeStyle) {
        viewModelScope.launch { settingsStore.setThemeStyle(style) }
    }

    fun setSpeakingSpeed(speed: Float) {
        viewModelScope.launch { settingsStore.setSpeakingSpeed(speed) }
    }

    fun setVoicePitchOffset(offset: Float) {
        viewModelScope.launch { settingsStore.setVoicePitchOffset(offset) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoSpeak(enabled) }
    }

    fun setLocalCommandsFirst(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setLocalCommandsFirst(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setHapticFeedback(enabled) }
    }

    fun saveGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            settingsStore.setGeminiApiKey(apiKey)
            _apiKeyTestState.value = if (apiKey.isBlank()) {
                ApiKeyTestState.Idle
            } else {
                ApiKeyTestState.Success("API key saved locally on device.")
            }
        }
    }

    fun setGeminiModel(model: String) {
        viewModelScope.launch { settingsStore.setGeminiModel(model) }
    }

    fun testGeminiApiKey(apiKey: String, model: String) {
        viewModelScope.launch {
            _apiKeyTestState.value = ApiKeyTestState.Testing
            val result = aiRepository.testApiKey(apiKey, model)
            _apiKeyTestState.value = result.fold(
                onSuccess = { msg ->
                    settingsStore.setGeminiApiKey(apiKey)
                    settingsStore.setGeminiModel(model)
                    ApiKeyTestState.Success(msg)
                },
                onFailure = { err ->
                    ApiKeyTestState.Error(err.localizedMessage ?: "Connection failed.")
                },
            )
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsStore.setOnboardingCompleted(true)
        }
    }

    fun previewVoice(customVoiceName: String? = null) {
        val current = settings.value
        val previewSettings = if (customVoiceName != null) {
            current.copy(selectedVoiceName = customVoiceName)
        } else {
            current
        }
        val name = if (previewSettings.gender == AssistantGender.FEMALE) "Nova" else "Orion"
        val sample = when (previewSettings.language) {
            AssistantLanguage.BANGLA ->
                "হ্যালো! আমি $name, আপনার বাংলা ও ইংরেজি এআই ভয়েস অ্যাসিস্ট্যান্ট।"
            AssistantLanguage.ENGLISH ->
                "Hello! I am $name, your SLM AI voice assistant. Ready for your command."
            AssistantLanguage.AUTO_BILINGUAL ->
                "Hello! I am $name. আমি বাংলা ও ইংরেজি দুটোতেই সাহায্য করতে পারি।"
        }
        ttsManager.speak(sample, previewSettings)
    }

    fun refreshTtsVoices() {
        ttsManager.refreshVoices()
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { conversationRepository.deleteEntry(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            conversationRepository.clearAll()
            _uiState.update { it.copy(lastReply = null) }
        }
    }

    fun onAppPaused() {
        if (recognizer.isListening.value) {
            recognizer.stopListening()
        }
    }

    override fun onCleared() {
        super.onCleared()
        recognizer.destroy()
        ttsManager.shutdown()
    }
}
