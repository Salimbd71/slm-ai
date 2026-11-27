package com.slm.slmai.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Neon Obsidian & Cyber Blue/Purple Palette
val ObsidianBg = Color(0xFF060914)
val ObsidianSurface = Color(0xFF0E1426)
val ObsidianSurfaceElevated = Color(0xFF151D36)
val NeonCyan = Color(0xFF00E5FF)
val ElectricBlue = Color(0xFF3B82F6)
val ElectricViolet = Color(0xFF9333EA)
val NeonMagenta = Color(0xFFD946EF)
val IceWhite = Color(0xFFF1F5F9)
val MutedSlate = Color(0xFF94A3B8)
val GlassBorderDark = Color(0x3360A5FA)
val GlassFillDark = Color(0x99111930)
val EmeraldGlow = Color(0xFF10B981)
val AmberGlow = Color(0xFFF59E0B)
val CoralError = Color(0xFFF43F5E)

// Midnight Cyber Palette
val CyberBg = Color(0xFF030712)
val CyberSurface = Color(0xFF0B1120)
val CyberSurfaceElevated = Color(0xFF131C31)
val CyberCyan = Color(0xFF22D3EE)
val CyberIndigo = Color(0xFF6366F1)
val CyberPurple = Color(0xFFA855F7)

// Aurora Light Palette
val AuroraBg = Color(0xFFF3F6FF)
val AuroraSurface = Color(0xFFFFFFFF)
val AuroraSurfaceElevated = Color(0xFFE9EFFD)
val AuroraPrimary = Color(0xFF2563EB)
val AuroraSecondary = Color(0xFF7C3AED)
val AuroraInk = Color(0xFF0F172A)
val AuroraMuted = Color(0xFF475569)
val GlassBorderLight = Color(0x403B82F6)
val GlassFillLight = Color(0xCCFFFFFF)

@Immutable
data class SlmExtendedColors(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val neonPrimary: Color,
    val neonSecondary: Color,
    val neonAccent: Color,
    val successGlow: Color,
    val warningGlow: Color,
    val isDark: Boolean,
)

val LocalSlmColors = staticCompositionLocalOf {
    SlmExtendedColors(
        backgroundTop = ObsidianBg,
        backgroundBottom = Color(0xFF0D1128),
        glassFill = GlassFillDark,
        glassBorder = GlassBorderDark,
        neonPrimary = NeonCyan,
        neonSecondary = ElectricViolet,
        neonAccent = ElectricBlue,
        successGlow = EmeraldGlow,
        warningGlow = AmberGlow,
        isDark = true,
    )
}
