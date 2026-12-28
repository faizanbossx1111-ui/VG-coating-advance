package com.vg.aistudio.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Resolves all 10 VG AI Studio signature themes for both Night and Morning modes.
 */
fun resolveVgPalette(themeId: VgThemeId, isDark: Boolean): VgThemePalette {
    val night = when (themeId) {
        VgThemeId.CYBER_PINK -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFFFF3CAC),
            secondary = Color(0xFF9B5DE5),
            accent = Color(0xFF00F5D4),
            backgroundTop = Color(0xFF14071E),
            backgroundMid = Color(0xFF210B2E),
            backgroundBottom = Color(0xFF0A0614),
            glassTint = Color(0xFF2A123B),
            borderHighlight = Color(0x88FF3CAC),
            textPrimary = Color(0xFFFDF4FA),
            textSecondary = Color(0xFFD6B9D9),
            textMuted = Color(0xFF8F7098)
        )
        VgThemeId.OBSIDIAN_BLACK -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFFE2E8F0),
            secondary = Color(0xFF64748B),
            accent = Color(0xFF38BDF8),
            backgroundTop = Color(0xFF020305),
            backgroundMid = Color(0xFF090C12),
            backgroundBottom = Color(0xFF000000),
            glassTint = Color(0xFF11151D),
            borderHighlight = Color(0x55FFFFFF),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFF94A3B8),
            textMuted = Color(0xFF64748B)
        )
        VgThemeId.CRIMSON_RED -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFFFF3B30),
            secondary = Color(0xFFFFB703),
            accent = Color(0xFFFF6B6B),
            backgroundTop = Color(0xFF1B0508),
            backgroundMid = Color(0xFF2B0A0F),
            backgroundBottom = Color(0xFF0C0305),
            glassTint = Color(0xFF301016),
            borderHighlight = Color(0x77FFB703),
            textPrimary = Color(0xFFFFF5F5),
            textSecondary = Color(0xFFE2B4B8),
            textMuted = Color(0xFF9C696E)
        )
        VgThemeId.ELECTRIC_CYAN -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFF0099FF),
            accent = Color(0xFF00E676),
            backgroundTop = Color(0xFF03131F),
            backgroundMid = Color(0xFF072235),
            backgroundBottom = Color(0xFF020A12),
            glassTint = Color(0xFF0D2B42),
            borderHighlight = Color(0x7700E5FF),
            textPrimary = Color(0xFFF0FBFF),
            textSecondary = Color(0xFF9AD5E8),
            textMuted = Color(0xFF5A92A8)
        )
        VgThemeId.ROYAL_INDIGO -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFF7C4DFF),
            secondary = Color(0xFF448AFF),
            accent = Color(0xFF00E5FF),
            backgroundTop = Color(0xFF0A0A24),
            backgroundMid = Color(0xFF15163B),
            backgroundBottom = Color(0xFF060616),
            glassTint = Color(0xFF1C1E4D),
            borderHighlight = Color(0x777C4DFF),
            textPrimary = Color(0xFFF3F4FF),
            textSecondary = Color(0xFFB5B8E6),
            textMuted = Color(0xFF7378A8)
        )
        VgThemeId.EMERALD_MATRIX -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFF00E676),
            secondary = Color(0xFF00BFA5),
            accent = Color(0xFF76FF03),
            backgroundTop = Color(0xFF03140B),
            backgroundMid = Color(0xFF072415),
            backgroundBottom = Color(0xFF020A06),
            glassTint = Color(0xFF0B2E1B),
            borderHighlight = Color(0x7700E676),
            textPrimary = Color(0xFFECFFF4),
            textSecondary = Color(0xFF9CD9B6),
            textMuted = Color(0xFF589172)
        )
        VgThemeId.SOLAR_GOLD -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFFFFC400),
            secondary = Color(0xFFFF8F00),
            accent = Color(0xFFFFE57F),
            backgroundTop = Color(0xFF140E02),
            backgroundMid = Color(0xFF231804),
            backgroundBottom = Color(0xFF0B0701),
            glassTint = Color(0xFF2B1E08),
            borderHighlight = Color(0x77FFC400),
            textPrimary = Color(0xFFFFFBF0),
            textSecondary = Color(0xFFE0CCA1),
            textMuted = Color(0xFF9C8860)
        )
        VgThemeId.FROST_ICE -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFF7DD3FC),
            secondary = Color(0xFFBAE6FD),
            accent = Color(0xFF38BDF8),
            backgroundTop = Color(0xFF0B192C),
            backgroundMid = Color(0xFF142B47),
            backgroundBottom = Color(0xFF07111F),
            glassTint = Color(0xFF1D3A5F),
            borderHighlight = Color(0x88BAE6FD),
            textPrimary = Color(0xFFF0F9FF),
            textSecondary = Color(0xFFBAE6FD),
            textMuted = Color(0xFF7CA4C4)
        )
        VgThemeId.NEBULA_PURPLE -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFFD946EF),
            secondary = Color(0xFF8B5CF6),
            accent = Color(0xFF22D3EE),
            backgroundTop = Color(0xFF140826),
            backgroundMid = Color(0xFF230F42),
            backgroundBottom = Color(0xFF0A0414),
            glassTint = Color(0xFF2E1454),
            borderHighlight = Color(0x88D946EF),
            textPrimary = Color(0xFFFAF5FF),
            textSecondary = Color(0xFFD8B4FE),
            textMuted = Color(0xFF906EA8)
        )
        VgThemeId.TITANIUM_SLATE -> VgThemePalette(
            id = themeId,
            isDark = true,
            primary = Color(0xFF94A3B8),
            secondary = Color(0xFF38BDF8),
            accent = Color(0xFFCBD5E1),
            backgroundTop = Color(0xFF0F172A),
            backgroundMid = Color(0xFF1E293B),
            backgroundBottom = Color(0xFF0B1120),
            glassTint = Color(0xFF263349),
            borderHighlight = Color(0x66CBD5E1),
            textPrimary = Color(0xFFF1F5F9),
            textSecondary = Color(0xFF94A3B8),
            textMuted = Color(0xFF64748B)
        )
    }

    if (isDark) return night

    // Dynamic Morning adaptation preserving each theme's signature hue & crisp readability
    val morningBgTop = lerp(Color(0xFFF7FAFF), night.primary, 0.12f)
    val morningBgMid = lerp(Color(0xFFEEF3FB), night.secondary, 0.08f)
    val morningBgBottom = lerp(Color(0xFFF8FBFF), night.accent, 0.07f)

    return night.copy(
        isDark = false,
        backgroundTop = morningBgTop,
        backgroundMid = morningBgMid,
        backgroundBottom = morningBgBottom,
        glassTint = Color(0xFFFFFFFF),
        borderHighlight = night.primary.copy(alpha = 0.42f),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF334155),
        textMuted = Color(0xFF64748B)
    )
}

@Composable
fun VgAiStudioTheme(
    glassConfig: GlassEngineConfig = GlassEngineConfig(),
    content: @Composable () -> Unit
) {
    val isDark = when (glassConfig.dayNightMode) {
        DayNightMode.MORNING -> false
        DayNightMode.NIGHT -> true
        DayNightMode.AUTO -> isSystemInDarkTheme()
    }

    val palette = resolveVgPalette(glassConfig.themeId, isDark)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color(0xFF070A12),
            secondary = palette.secondary,
            onSecondary = Color.White,
            tertiary = palette.accent,
            onTertiary = Color(0xFF070A12),
            background = palette.backgroundBottom,
            onBackground = palette.textPrimary,
            surface = palette.backgroundMid,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.glassTint,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderHighlight,
            error = VgCoral,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            secondary = palette.secondary,
            onSecondary = Color.White,
            tertiary = palette.accent,
            onTertiary = Color(0xFF0F172A),
            background = palette.backgroundTop,
            onBackground = palette.textPrimary,
            surface = Color(0xFFFFFFFF),
            onSurface = palette.textPrimary,
            surfaceVariant = palette.backgroundMid,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderHighlight,
            error = VgCoral,
            onError = Color.White
        )
    }

    CompositionLocalProvider(
        LocalGlassConfig provides glassConfig,
        LocalVgPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VgTypography,
            content = content
        )
    }
}
