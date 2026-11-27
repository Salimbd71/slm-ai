package com.slm.slmai.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.slm.slmai.domain.model.AssistantSettings
import com.slm.slmai.domain.model.ConversationEntry
import com.slm.slmai.domain.model.VoiceState
import com.slm.slmai.ui.components.AssistantAvatarBadge
import com.slm.slmai.ui.components.ExecutionBadge
import com.slm.slmai.ui.components.FuturisticMicOrb
import com.slm.slmai.ui.components.GlassCard
import com.slm.slmai.ui.components.SampleAiNoticeBanner
import com.slm.slmai.ui.theme.LocalSlmColors
import com.slm.slmai.ui.viewmodel.AssistantUiState
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun HomeScreen(
    uiState: AssistantUiState,
    settings: AssistantSettings,
    rmsLevel: Float,
    partialTranscript: String,
    isSpeaking: Boolean,
    launchSystemVoiceEvent: SharedFlow<Intent>,
    onSystemVoiceResults: (List<String>) -> Unit,
    onLaunchSystemVoiceDialog: () -> Unit,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onTextChange: (String) -> Unit,
    onSubmitText: () -> Unit,
    onQuickCommand: (String) -> Unit,
    onToggleGender: () -> Unit,
    onReplayEntry: (ConversationEntry) -> Unit,
    onNavigateLanguage: () -> Unit,
    onNavigateHistory: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigatePermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionDeniedNotice by remember { mutableStateOf(false) }

    val systemVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.filter { it.isNotBlank() }
                .orEmpty()
            if (matches.isNotEmpty()) {
                onSystemVoiceResults(matches)
            }
        }
    }

    LaunchedEffect(launchSystemVoiceEvent) {
        launchSystemVoiceEvent.collect { intent ->
            runCatching { systemVoiceLauncher.launch(intent) }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            permissionDeniedNotice = false
            onMicClick()
        } else {
            permissionDeniedNotice = true
        }
    }

    val handleMicTap = {
        val grantedNow = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = grantedNow
        if (grantedNow) {
            onMicClick()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        val isWideScreen = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HomeTopHeader(
                settings = settings,
                voiceState = uiState.voiceState,
                onToggleGender = onToggleGender,
                onNavigateLanguage = onNavigateLanguage,
                onNavigateHistory = onNavigateHistory,
                onNavigateSettings = onNavigateSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .padding(top = 8.dp, bottom = 6.dp),
            )

            if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        FuturisticMicOrb(
                            voiceState = uiState.voiceState,
                            rmsLevel = rmsLevel,
                            hapticEnabled = settings.hapticFeedback,
                            onMicClick = handleMicTap,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ListeningTranscriptStrip(
                            voiceState = uiState.voiceState,
                            partialTranscript = partialTranscript,
                            statusMessage = uiState.statusMessage,
                            hasSystemVoiceDialog = uiState.hasSystemVoiceDialog,
                            showSystemFallbackButton = uiState.voiceState == VoiceState.ERROR || !uiState.speechRecognitionAvailable,
                            onLaunchSystemVoiceDialog = onLaunchSystemVoiceDialog,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (permissionDeniedNotice || !hasMicPermission) {
                            MicPermissionInlineBanner(
                                onGrantClick = {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onPermissionsScreenClick = onNavigatePermissions,
                            )
                        }
                        ResponseDisplayCard(
                            uiState = uiState,
                            hasApiKey = settings.geminiApiKey.isNotBlank(),
                            isSpeaking = isSpeaking,
                            onReplayEntry = onReplayEntry,
                            onStopSpeaking = onStopSpeaking,
                            onOpenSettings = onNavigateSettings,
                        )
                        QuickCommandStrip(onQuickCommand = onQuickCommand)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (permissionDeniedNotice || !hasMicPermission) {
                        MicPermissionInlineBanner(
                            onGrantClick = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onPermissionsScreenClick = onNavigatePermissions,
                        )
                    }

                    FuturisticMicOrb(
                        voiceState = uiState.voiceState,
                        rmsLevel = rmsLevel,
                        hapticEnabled = settings.hapticFeedback,
                        onMicClick = handleMicTap,
                    )

                    ListeningTranscriptStrip(
                        voiceState = uiState.voiceState,
                        partialTranscript = partialTranscript,
                        statusMessage = uiState.statusMessage,
                        hasSystemVoiceDialog = uiState.hasSystemVoiceDialog,
                        showSystemFallbackButton = uiState.voiceState == VoiceState.ERROR || !uiState.speechRecognitionAvailable,
                        onLaunchSystemVoiceDialog = onLaunchSystemVoiceDialog,
                    )

                    ResponseDisplayCard(
                        uiState = uiState,
                        hasApiKey = settings.geminiApiKey.isNotBlank(),
                        isSpeaking = isSpeaking,
                        onReplayEntry = onReplayEntry,
                        onStopSpeaking = onStopSpeaking,
                        onOpenSettings = onNavigateSettings,
                    )

                    QuickCommandStrip(onQuickCommand = onQuickCommand)

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            CommandInputBar(
                textInput = uiState.textInput,
                voiceState = uiState.voiceState,
                onTextChange = onTextChange,
                onSubmitText = onSubmitText,
                onMicClick = handleMicTap,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun HomeTopHeader(
    settings: AssistantSettings,
    voiceState: VoiceState,
    onToggleGender: () -> Unit,
    onNavigateLanguage: () -> Unit,
    onNavigateHistory: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slmColors = LocalSlmColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AssistantAvatarBadge(
            gender = settings.gender,
            voiceState = voiceState,
            onToggleGender = onToggleGender,
            avatarSize = 48.dp,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = slmColors.glassFill,
                border = BorderStroke(1.dp, slmColors.glassBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onNavigateLanguage)
                    .testTag("header_language_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = "Language settings",
                        tint = slmColors.neonPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (settings.language.name) {
                            "BANGLA" -> "বাংলা"
                            "ENGLISH" -> "EN"
                            else -> "BN/EN"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            IconButton(
                onClick = onNavigateHistory,
                modifier = Modifier.testTag("header_history_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "Conversation History",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }

            IconButton(
                onClick = onNavigateSettings,
                modifier = Modifier.testTag("header_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Composable
private fun ListeningTranscriptStrip(
    voiceState: VoiceState,
    partialTranscript: String,
    statusMessage: String,
    hasSystemVoiceDialog: Boolean,
    showSystemFallbackButton: Boolean,
    onLaunchSystemVoiceDialog: () -> Unit,
) {
    val slmColors = LocalSlmColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = slmColors.neonPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        voiceState == VoiceState.LISTENING && partialTranscript.isNotBlank() ->
                            "“$partialTranscript”"
                        else -> statusMessage
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (showSystemFallbackButton && hasSystemVoiceDialog) {
                OutlinedButton(
                    onClick = onLaunchSystemVoiceDialog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("system_voice_dialog_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Google Voice Popup")
                }
            }
        }
    }
}

@Composable
private fun ResponseDisplayCard(
    uiState: AssistantUiState,
    hasApiKey: Boolean,
    isSpeaking: Boolean,
    onReplayEntry: (ConversationEntry) -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val slmColors = LocalSlmColors.current
    val entry = uiState.lastReply

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (entry != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExecutionBadge(
                        type = entry.executionType,
                        label = entry.actionLabel,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isSpeaking) {
                            IconButton(
                                onClick = onStopSpeaking,
                                modifier = Modifier.testTag("stop_tts_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop speaking",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { onReplayEntry(entry) },
                                modifier = Modifier.testTag("replay_tts_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = "Speak reply again",
                                    tint = slmColors.neonPrimary,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "You: ${entry.userText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = entry.assistantReply,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                AnimatedVisibility(
                    visible = entry.isSampleAi && !hasApiKey,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    SampleAiNoticeBanner(
                        compact = true,
                        modifier = Modifier.clickable(onClick = onOpenSettings),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = slmColors.neonPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasApiKey) "SLM AI • Gemini Live" else "SLM AI Ready",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (hasApiKey) {
                        Text(
                            text = "API Connected",
                            style = MaterialTheme.typography.labelSmall,
                            color = slmColors.successGlow,
                        )
                    }
                }
                Text(
                    text = "Speak naturally in বাংলা, English, or mixed Banglish. Try opening any installed app or saying “Open YouTube and play Shah Rukh Khan songs”.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!hasApiKey) {
                    SampleAiNoticeBanner(
                        compact = true,
                        modifier = Modifier.clickable(onClick = onOpenSettings),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCommandStrip(
    onQuickCommand: (String) -> Unit,
) {
    val slmColors = LocalSlmColors.current
    val suggestions = remember {
        listOf(
            "Open YouTube and play Shah Rukh Khan songs",
            "ইউটিউবে অরিজিৎ সিং এর গান চালাও",
            "What time is it?",
            "আজকের তারিখ বলো",
            "Check battery",
            "Open Settings",
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Try smart commands",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            suggestions.forEachIndexed { idx, cmd ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = slmColors.glassFill,
                    border = BorderStroke(1.dp, slmColors.glassBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { onQuickCommand(cmd) }
                        .testTag("quick_command_$idx"),
                ) {
                    Text(
                        text = cmd,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MicPermissionInlineBanner(
    onGrantClick: () -> Unit,
    onPermissionsScreenClick: () -> Unit,
) {
    val slmColors = LocalSlmColors.current
    GlassCard(
        borderColor = slmColors.neonPrimary.copy(alpha = 0.55f),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Enable Microphone",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Allow mic access for hands-free Bangla & English voice commands.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onGrantClick,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = slmColors.neonPrimary),
                modifier = Modifier.testTag("grant_mic_inline_button"),
            ) {
                Text(
                    text = "Allow",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            IconButton(
                onClick = onPermissionsScreenClick,
                modifier = Modifier.testTag("permissions_info_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Permissions settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CommandInputBar(
    textInput: String,
    voiceState: VoiceState,
    onTextChange: (String) -> Unit,
    onSubmitText: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slmColors = LocalSlmColors.current
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onMicClick,
                modifier = Modifier.testTag("input_bar_mic_button"),
            ) {
                Icon(
                    imageVector = if (voiceState == VoiceState.LISTENING) {
                        Icons.Rounded.Stop
                    } else {
                        Icons.Rounded.Mic
                    },
                    contentDescription = "Voice input",
                    tint = if (voiceState == VoiceState.LISTENING) {
                        MaterialTheme.colorScheme.error
                    } else {
                        slmColors.neonPrimary
                    },
                )
            }

            OutlinedTextField(
                value = textInput,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = "Ask or say “Open YouTube…”",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSubmitText() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_text_input"),
            )

            Surface(
                shape = CircleShape,
                color = if (textInput.isNotBlank()) {
                    slmColors.neonPrimary
                } else {
                    slmColors.neonSecondary.copy(alpha = 0.28f)
                },
                modifier = Modifier
                    .size(44.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(enabled = textInput.isNotBlank(), onClick = onSubmitText)
                    .testTag("send_command_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send command",
                        tint = if (textInput.isNotBlank()) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
