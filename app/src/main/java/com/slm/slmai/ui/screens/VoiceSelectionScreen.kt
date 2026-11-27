package com.slm.slmai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.domain.model.AssistantSettings
import com.slm.slmai.domain.model.TtsVoiceOption
import com.slm.slmai.ui.components.GlassCard
import com.slm.slmai.ui.theme.LocalSlmColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSelectionScreen(
    settings: AssistantSettings,
    voices: List<TtsVoiceOption>,
    onBack: () -> Unit,
    onGenderSelected: (AssistantGender) -> Unit,
    onVoiceSelected: (String?) -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onPitchOffsetChanged: (Float) -> Unit,
    onPreviewVoice: (String?) -> Unit,
    onRefreshVoices: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slmColors = LocalSlmColors.current

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CenterAlignedTopAppBar(
            title = { Text("Voice Selection", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("voice_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = onRefreshVoices,
                    modifier = Modifier.testTag("refresh_voices_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh TTS voices")
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Voice Persona & Tuning", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AssistantGender.entries.forEach { gender ->
                                val selected = settings.gender == gender
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        slmColors.neonPrimary.copy(alpha = 0.16f)
                                    } else {
                                        Color.Transparent
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) slmColors.neonPrimary else slmColors.glassBorder,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onGenderSelected(gender) }
                                        .testTag("voice_gender_${gender.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = gender.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) slmColors.neonPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Speed", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${(settings.speakingSpeed * 100).roundToInt() / 100f}x",
                                style = MaterialTheme.typography.labelLarge,
                                color = slmColors.neonPrimary,
                            )
                        }
                        Slider(
                            value = settings.speakingSpeed,
                            onValueChange = onSpeedChanged,
                            valueRange = 0.6f..1.8f,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Pitch Fine-Tune", style = MaterialTheme.typography.bodyMedium)
                            val pitchVal = (settings.gender.defaultPitch + settings.voicePitchOffset)
                            Text(
                                "${(pitchVal * 100).roundToInt() / 100f}",
                                style = MaterialTheme.typography.labelLarge,
                                color = slmColors.neonSecondary,
                            )
                        }
                        Slider(
                            value = settings.voicePitchOffset,
                            onValueChange = onPitchOffsetChanged,
                            valueRange = -0.25f..0.25f,
                        )

                        Button(
                            onClick = { onPreviewVoice(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = slmColors.neonPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("preview_voice_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Preview Active Voice",
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }

            item {
                val isAuto = settings.selectedVoiceName == null
                GlassCard(
                    borderColor = if (isAuto) slmColors.neonPrimary else slmColors.glassBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onVoiceSelected(null) }
                        .testTag("voice_auto_option"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Auto-Select Voice", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Automatically picks the best Bangla or English system voice matching your persona.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isAuto) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = slmColors.neonPrimary,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Installed System Voices (${voices.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (voices.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Using Default TTS Engine", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "No extra Bangla/English voice packs were enumerated yet. Tap Refresh above or use Smart Auto-Select.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(voices, key = { it.name }) { voice ->
                    val selected = settings.selectedVoiceName == voice.name
                    GlassCard(
                        borderColor = if (selected) slmColors.neonPrimary else slmColors.glassBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onVoiceSelected(voice.name) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (selected) slmColors.neonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(voice.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    buildString {
                                        append(voice.localeTag)
                                        voice.inferredGender?.let { append(" • ${it.name.lowercase().replaceFirstChar { c -> c.uppercase() }}") }
                                        if (voice.isNetworkRequired) append(" • Cloud") else append(" • Offline")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onPreviewVoice(voice.name) }) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Preview ${voice.displayName}",
                                    tint = slmColors.neonPrimary,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
