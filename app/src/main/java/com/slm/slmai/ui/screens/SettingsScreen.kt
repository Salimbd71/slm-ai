package com.slm.slmai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.slm.slmai.R
import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.domain.model.AssistantSettings
import com.slm.slmai.domain.model.AssistantThemeStyle
import com.slm.slmai.ui.components.GlassCard
import com.slm.slmai.ui.components.SampleAiNoticeBanner
import com.slm.slmai.ui.theme.LocalSlmColors
import com.slm.slmai.ui.viewmodel.ApiKeyTestState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AssistantSettings,
    apiKeyTestState: ApiKeyTestState,
    onBack: () -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSelectGeminiModel: (String) -> Unit,
    onTestApiKey: (String, String) -> Unit,
    onGenderSelected: (AssistantGender) -> Unit,
    onThemeSelected: (AssistantThemeStyle) -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onAutoSpeakChanged: (Boolean) -> Unit,
    onLocalFirstChanged: (Boolean) -> Unit,
    onHapticChanged: (Boolean) -> Unit,
    onNavigateVoiceSelection: () -> Unit,
    onNavigateLanguage: () -> Unit,
    onNavigatePermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slmColors = LocalSlmColors.current
    var apiKeyDraft by remember { mutableStateOf(settings.geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    LaunchedEffect(settings.geminiApiKey) {
        if (apiKeyDraft.isEmpty() && settings.geminiApiKey.isNotEmpty()) {
            apiKeyDraft = settings.geminiApiKey
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CenterAlignedTopAppBar(
            title = { Text("Assistant Settings", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
        )

        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (settings.geminiApiKey.isBlank()) {
                SampleAiNoticeBanner()
            }

            // Gemini API Key Configuration Card
            GlassCard(
                borderColor = if (settings.geminiApiKey.isNotBlank()) {
                    slmColors.successGlow.copy(alpha = 0.55f)
                } else {
                    slmColors.neonPrimary.copy(alpha = 0.5f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = slmColors.neonPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gemini AI API Key", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (settings.geminiApiKey.isNotBlank()) "Configured" else "Not Set",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.geminiApiKey.isNotBlank()) {
                                slmColors.successGlow
                            } else {
                                slmColors.warningGlow
                            },
                        )
                    }

                    Text(
                        text = "Enter your Gemini API key (stored locally on your device) to enable live Bangla & English Gemini intelligence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text("Gemini API Key (AIza...)") },
                        placeholder = { Text("Paste your Gemini API key") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier.testTag("toggle_api_key_visibility"),
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_api_key_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("gemini-2.5-flash", "gemini-2.5-flash-lite").forEach { model ->
                            FilterChip(
                                selected = settings.geminiModel == model,
                                onClick = { onSelectGeminiModel(model) },
                                label = { Text(model, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onSaveApiKey(apiKeyDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = slmColors.neonPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_api_key_button"),
                        ) {
                            Text("Save Key", color = MaterialTheme.colorScheme.onPrimary)
                        }

                        OutlinedButton(
                            onClick = { onTestApiKey(apiKeyDraft, settings.geminiModel) },
                            enabled = apiKeyDraft.isNotBlank() && apiKeyTestState !is ApiKeyTestState.Testing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_api_key_button"),
                        ) {
                            if (apiKeyTestState is ApiKeyTestState.Testing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("Test Key")
                            }
                        }

                        if (apiKeyDraft.isNotBlank() || settings.geminiApiKey.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    apiKeyDraft = ""
                                    onSaveApiKey("")
                                },
                                modifier = Modifier.testTag("clear_api_key_button"),
                            ) {
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    when (apiKeyTestState) {
                        is ApiKeyTestState.Success -> {
                            Text(
                                text = apiKeyTestState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = slmColors.successGlow,
                            )
                        }
                        is ApiKeyTestState.Error -> {
                            Text(
                                text = apiKeyTestState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        else -> Unit
                    }
                }
            }

            // Assistant Gender Persona Selection
            Text(
                text = "Assistant Persona",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AssistantGender.entries.forEach { gender ->
                    val selected = settings.gender == gender
                    val avatarRes = if (gender == AssistantGender.FEMALE) {
                        R.drawable.img_avatar_female
                    } else {
                        R.drawable.img_avatar_male
                    }
                    GlassCard(
                        borderColor = if (selected) slmColors.neonPrimary else slmColors.glassBorder,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onGenderSelected(gender) }
                            .testTag("gender_card_${gender.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(id = avatarRes),
                                contentDescription = gender.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape),
                            )
                            Text(
                                text = gender.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) slmColors.neonPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = gender.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Navigation links to Voice Selection, Language, Permissions
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsNavRow(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = "Voice Selection",
                        subtitle = settings.selectedVoiceName ?: "Auto-matched (${settings.gender.label})",
                        onClick = onNavigateVoiceSelection,
                        testTag = "nav_voice_selection",
                    )
                    SettingsNavRow(
                        icon = Icons.Rounded.Language,
                        title = "Language & Banglish Mode",
                        subtitle = settings.language.displayName,
                        onClick = onNavigateLanguage,
                        testTag = "nav_language",
                    )
                    SettingsNavRow(
                        icon = Icons.Rounded.Security,
                        title = "Permissions & Accessibility",
                        subtitle = "Microphone, Accessibility service, notifications & speech engine",
                        onClick = onNavigatePermissions,
                        testTag = "nav_permissions",
                    )
                }
            }

            // Speaking Speed Slider
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = slmColors.neonPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Speaking Speed", style = MaterialTheme.typography.titleMedium)
                        }
                        val rounded = (settings.speakingSpeed * 100).roundToInt() / 100f
                        Text(
                            text = "${rounded}x",
                            style = MaterialTheme.typography.labelLarge,
                            color = slmColors.neonPrimary,
                        )
                    }
                    Slider(
                        value = settings.speakingSpeed,
                        onValueChange = onSpeedChanged,
                        valueRange = 0.6f..1.8f,
                        steps = 5,
                        modifier = Modifier.testTag("speaking_speed_slider"),
                    )
                }
            }

            // Theme Picker
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = slmColors.neonSecondary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Visual Theme", style = MaterialTheme.typography.titleMedium)
                    }
                    AssistantThemeStyle.entries.forEach { style ->
                        val selected = settings.themeStyle == style
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                slmColors.neonPrimary.copy(alpha = 0.14f)
                            } else {
                                Color.Transparent
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) slmColors.neonPrimary else slmColors.glassBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onThemeSelected(style) }
                                .testTag("theme_option_${style.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        style.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = slmColors.neonPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Behavior Toggles
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsToggleRow(
                        title = "Auto-Speak Responses",
                        subtitle = "Read replies aloud automatically using TTS",
                        checked = settings.autoSpeakReplies,
                        onCheckedChange = onAutoSpeakChanged,
                        testTag = "toggle_auto_speak",
                    )
                    SettingsToggleRow(
                        title = "Local Commands First",
                        subtitle = "Match apps, YouTube & utilities locally before Gemini AI",
                        checked = settings.localCommandsFirst,
                        onCheckedChange = onLocalFirstChanged,
                        testTag = "toggle_local_first",
                    )
                    SettingsToggleRow(
                        title = "Haptic Orb Feedback",
                        subtitle = "Subtle vibration when tapping the microphone orb",
                        checked = settings.hapticFeedback,
                        onCheckedChange = onHapticChanged,
                        testTag = "toggle_haptics",
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val slmColors = LocalSlmColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = slmColors.neonPrimary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
