package com.slm.slmai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.slm.slmai.domain.model.CommandExecutionType
import com.slm.slmai.ui.theme.LocalSlmColors

@Composable
fun FuturisticBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val slmColors = LocalSlmColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(slmColors.backgroundTop, slmColors.backgroundBottom),
                ),
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            slmColors.neonPrimary.copy(alpha = if (slmColors.isDark) 0.16f else 0.10f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.16f),
                        radius = size.maxDimension * 0.45f,
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.18f, size.height * 0.16f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            slmColors.neonSecondary.copy(alpha = if (slmColors.isDark) 0.18f else 0.10f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.62f),
                        radius = size.maxDimension * 0.5f,
                    ),
                    radius = size.maxDimension * 0.5f,
                    center = Offset(size.width * 0.85f, size.height * 0.62f),
                )
            },
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val slmColors = LocalSlmColors.current
    val resolvedBorder = borderColor ?: slmColors.glassBorder
    Surface(
        modifier = modifier,
        shape = shape,
        color = slmColors.glassFill,
        tonalElevation = 2.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    resolvedBorder,
                    slmColors.neonSecondary.copy(alpha = 0.22f),
                ),
            ),
        ),
    ) {
        Column(content = content)
    }
}

@Composable
fun SampleAiNoticeBanner(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val slmColors = LocalSlmColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = slmColors.warningGlow.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, slmColors.warningGlow.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "AI mode notice",
                tint = slmColors.warningGlow,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (compact) {
                    "Sample AI mode • Add your Gemini API key in Settings for live AI"
                } else {
                    "No Gemini API key configured yet — showing sample AI replies. Enter your Gemini API key below to unlock live bilingual Gemini conversations."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun ExecutionBadge(
    type: CommandExecutionType,
    label: String,
    modifier: Modifier = Modifier,
) {
    val slmColors = LocalSlmColors.current
    val (tint, icon) = when (type) {
        CommandExecutionType.OPEN_APP -> slmColors.neonPrimary to Icons.Rounded.Launch
        CommandExecutionType.YOUTUBE_PLAY_SEARCH -> Color(0xFFFF4D6D) to Icons.Rounded.PlayCircle
        CommandExecutionType.DEVICE_UTILITY -> slmColors.successGlow to Icons.Rounded.Tune
        CommandExecutionType.ACCESSIBILITY_ACTION -> slmColors.neonPrimary to Icons.Rounded.AccessibilityNew
        CommandExecutionType.WEB_SEARCH -> slmColors.neonAccent to Icons.Rounded.Public
        CommandExecutionType.AI_RESPONSE -> slmColors.neonSecondary to Icons.Rounded.AutoAwesome
        CommandExecutionType.ERROR -> MaterialTheme.colorScheme.error to Icons.Rounded.Info
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
            )
        }
    }
}
