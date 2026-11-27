package com.slm.slmai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.slm.slmai.domain.model.VoiceState
import com.slm.slmai.ui.theme.LocalSlmColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class OrbitParticle(
    val baseAngle: Float,
    val radiusFraction: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val useSecondaryColor: Boolean,
)

@Composable
fun FuturisticMicOrb(
    voiceState: VoiceState,
    rmsLevel: Float,
    hapticEnabled: Boolean,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slmColors = LocalSlmColors.current
    val haptic = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "orb_effects")

    val particles = remember {
        List(22) { idx ->
            OrbitParticle(
                baseAngle = (idx * (360f / 22f)),
                radiusFraction = 0.64f + ((idx % 4) * 0.085f),
                speedFactor = if (idx % 2 == 0) 1f else -0.75f,
                sizeDp = 2.2f + (idx % 3) * 1.2f,
                useSecondaryColor = idx % 3 == 0,
            )
        }
    }

    val orbitPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit_phase",
    )

    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath_scale",
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    val smoothedRms by animateFloatAsState(
        targetValue = when (voiceState) {
            VoiceState.LISTENING -> rmsLevel.coerceIn(0.15f, 1f)
            VoiceState.SPEAKING -> 0.55f
            VoiceState.PROCESSING -> 0.35f
            else -> 0.08f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "smoothed_rms",
    )

    val orbScale by animateFloatAsState(
        targetValue = when (voiceState) {
            VoiceState.LISTENING -> 1.04f + (smoothedRms * 0.12f)
            VoiceState.SPEAKING -> breathScale * 1.04f
            VoiceState.PROCESSING -> 0.98f
            else -> breathScale
        },
        animationSpec = spring(dampingRatio = 0.65f),
        label = "orb_scale",
    )

    val corePrimaryColor by animateColorAsState(
        targetValue = when (voiceState) {
            VoiceState.LISTENING -> slmColors.neonPrimary
            VoiceState.SPEAKING -> slmColors.neonSecondary
            VoiceState.PROCESSING -> slmColors.neonAccent
            VoiceState.ERROR -> MaterialTheme.colorScheme.error
            VoiceState.IDLE -> slmColors.neonAccent
        },
        label = "core_primary_color",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(236.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Particle field & rotating holographic aura rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension / 2f

                // Outer diffused glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            corePrimaryColor.copy(alpha = 0.28f + smoothedRms * 0.16f),
                            slmColors.neonSecondary.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = maxRadius,
                    ),
                    radius = maxRadius,
                    center = center,
                )

                // Rotating sweep aura ring 1
                rotate(orbitPhase, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                corePrimaryColor.copy(alpha = 0.75f),
                                Color.Transparent,
                                slmColors.neonSecondary.copy(alpha = 0.65f),
                                Color.Transparent,
                            ),
                            center = center,
                        ),
                        radius = maxRadius * (0.62f + smoothedRms * 0.06f),
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }

                // Counter-rotating dashed-feel secondary ring
                rotate(-orbitPhase * 1.3f, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                slmColors.neonPrimary.copy(alpha = 0.45f),
                                Color.Transparent,
                                slmColors.neonSecondary.copy(alpha = 0.45f),
                            ),
                            center = center,
                        ),
                        radius = maxRadius * (0.74f + smoothedRms * 0.08f),
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }

                // Floating / orbiting particles
                particles.forEachIndexed { idx, particle ->
                    val angleRad = Math.toRadians(
                        (particle.baseAngle + orbitPhase * particle.speedFactor).toDouble(),
                    )
                    val wobble = sin(wavePhase + idx * 0.7f) * (6.dp.toPx() * smoothedRms)
                    val radius = maxRadius * particle.radiusFraction + wobble
                    val px = center.x + (cos(angleRad) * radius).toFloat()
                    val py = center.y + (sin(angleRad) * radius).toFloat()
                    val particleColor = if (particle.useSecondaryColor) {
                        slmColors.neonSecondary
                    } else {
                        slmColors.neonPrimary
                    }
                    val alpha = (0.35f + 0.55f * ((sin(wavePhase + idx) + 1f) / 2f))
                        .coerceIn(0.2f, 0.95f)
                    drawCircle(
                        color = particleColor.copy(alpha = alpha),
                        radius = particle.sizeDp.dp.toPx() * (0.85f + smoothedRms * 0.4f),
                        center = Offset(px, py),
                    )
                }
            }

            // Interactive Glowing Microphone Orb Button
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .scale(orbScale)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                corePrimaryColor,
                                slmColors.neonSecondary.copy(alpha = 0.92f),
                                Color(0xFF1E1B4B),
                            ),
                        ),
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.65f),
                                slmColors.neonPrimary.copy(alpha = 0.8f),
                            ),
                        ),
                        shape = CircleShape,
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = Color.White),
                        onClick = {
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onMicClick()
                        },
                    )
                    .testTag("mic_orb_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (voiceState) {
                        VoiceState.LISTENING -> Icons.Rounded.Stop
                        VoiceState.SPEAKING -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = when (voiceState) {
                        VoiceState.LISTENING -> "Stop listening"
                        VoiceState.SPEAKING -> "Assistant speaking, tap to interrupt"
                        else -> "Tap to speak"
                    },
                    tint = Color.White,
                    modifier = Modifier.size(46.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Dynamic Real-Time Audio Waveform Bar Visualizer
        AudioWaveformCanvas(
            voiceState = voiceState,
            amplitude = smoothedRms,
            wavePhase = wavePhase,
            primaryColor = slmColors.neonPrimary,
            secondaryColor = slmColors.neonSecondary,
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(38.dp),
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = when (voiceState) {
                VoiceState.IDLE -> "Tap orb to speak"
                VoiceState.LISTENING -> "Listening…"
                VoiceState.PROCESSING -> "Thinking…"
                VoiceState.SPEAKING -> "Speaking… Tap to interrupt"
                VoiceState.ERROR -> "Tap orb to retry"
            },
            style = MaterialTheme.typography.labelLarge,
            color = corePrimaryColor,
        )
    }
}

@Composable
private fun AudioWaveformCanvas(
    voiceState: VoiceState,
    amplitude: Float,
    wavePhase: Float,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val barCount = 29
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.48f).coerceAtLeast(3.dp.toPx())
        val midY = size.height / 2f
        val maxHalfHeight = size.height * 0.45f

        for (i in 0 until barCount) {
            val centerNorm = 1f - (kotlin.math.abs(i - barCount / 2f) / (barCount / 2f))
            val wave = if (voiceState == VoiceState.IDLE) {
                0.15f + 0.10f * sin(wavePhase + i * 0.45f)
            } else {
                val harmonic = (sin(wavePhase * 2f + i * 0.55f) + 1f) / 2f
                (0.18f + amplitude * 0.82f * (0.45f + 0.55f * harmonic))
            }
            val barHalfHeight = (maxHalfHeight * centerNorm.coerceAtLeast(0.22f) * wave)
                .coerceAtLeast(2.5.dp.toPx())

            val x = i * spacing + (spacing - barWidth) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(primaryColor, secondaryColor),
                ),
                topLeft = Offset(x, midY - barHalfHeight),
                size = Size(barWidth, barHalfHeight * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
