package com.slm.slmai.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.slm.slmai.domain.model.AssistantThemeStyle

private val NeonObsidianScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF0A324D),
    onPrimaryContainer = Color(0xFFCCF7FF),
    secondary = ElectricViolet,
    onSecondary = IceWhite,
    secondaryContainer = Color(0xFF2D164F),
    onSecondaryContainer = Color(0xFFEDD5FF),
    tertiary = ElectricBlue,
    onTertiary = IceWhite,
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = MutedSlate,
    outline = GlassBorderDark,
    error = CoralError,
    onError = IceWhite,
)

private val MidnightCyberScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = CyberBg,
    primaryContainer = Color(0xFF0C2D48),
    onPrimaryContainer = Color(0xFFD5F9FF),
    secondary = CyberPurple,
    onSecondary = IceWhite,
    secondaryContainer = Color(0xFF271447),
    onSecondaryContainer = Color(0xFFF3E8FF),
    tertiary = CyberIndigo,
    onTertiary = IceWhite,
    background = CyberBg,
    onBackground = IceWhite,
    surface = CyberSurface,
    onSurface = IceWhite,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = MutedSlate,
    outline = Color(0x336366F1),
    error = CoralError,
    onError = IceWhite,
)

private val AuroraLightScheme = lightColorScheme(
    primary = AuroraPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = AuroraSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = AuroraBg,
    onBackground = AuroraInk,
    surface = AuroraSurface,
    onSurface = AuroraInk,
    surfaceVariant = AuroraSurfaceElevated,
    onSurfaceVariant = AuroraMuted,
    outline = GlassBorderLight,
    error = Color(0xFFE11D48),
    onError = Color.White,
)

val SlmShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SlmAiTheme(
    themeStyle: AssistantThemeStyle = AssistantThemeStyle.NEON_OBSIDIAN,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeStyle) {
        AssistantThemeStyle.NEON_OBSIDIAN -> NeonObsidianScheme
        AssistantThemeStyle.MIDNIGHT_CYBER -> MidnightCyberScheme
        AssistantThemeStyle.AURORA_LIGHT -> AuroraLightScheme
    }

    val extendedColors = when (themeStyle) {
        AssistantThemeStyle.NEON_OBSIDIAN -> SlmExtendedColors(
            backgroundTop = ObsidianBg,
            backgroundBottom = Color(0xFF101330),
            glassFill = GlassFillDark,
            glassBorder = GlassBorderDark,
            neonPrimary = NeonCyan,
            neonSecondary = ElectricViolet,
            neonAccent = ElectricBlue,
            successGlow = EmeraldGlow,
            warningGlow = AmberGlow,
            isDark = true,
        )
        AssistantThemeStyle.MIDNIGHT_CYBER -> SlmExtendedColors(
            backgroundTop = CyberBg,
            backgroundBottom = Color(0xFF161036),
            glassFill = Color(0x990D1428),
            glassBorder = Color(0x406366F1),
            neonPrimary = CyberCyan,
            neonSecondary = CyberPurple,
            neonAccent = CyberIndigo,
            successGlow = EmeraldGlow,
            warningGlow = AmberGlow,
            isDark = true,
        )
        AssistantThemeStyle.AURORA_LIGHT -> SlmExtendedColors(
            backgroundTop = AuroraBg,
            backgroundBottom = Color(0xFFE2E8FA),
            glassFill = GlassFillLight,
            glassBorder = GlassBorderLight,
            neonPrimary = AuroraPrimary,
            neonSecondary = AuroraSecondary,
            neonAccent = Color(0xFF0284C7),
            successGlow = Color(0xFF059669),
            warningGlow = Color(0xFFD97706),
            isDark = false,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                    !extendedColors.isDark
            }
        }
    }

    CompositionLocalProvider(LocalSlmColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SlmTypography,
            shapes = SlmShapes,
            content = content,
        )
    }
}
