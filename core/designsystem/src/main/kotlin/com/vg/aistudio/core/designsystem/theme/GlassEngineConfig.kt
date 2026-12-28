package com.vg.aistudio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class GlassMode(val displayName: String, val description: String) {
    LIQUID_GLASS(
        displayName = "Liquid Glass",
        description = "Translucent specular sheen with luminous edge border"
    ),
    BLUR_LIQUID_GLASS(
        displayName = "Blur Liquid Glass",
        description = "Frosted backdrop blur (API 31+) with Liquid Glass lighting"
    )
}

enum class GlassIntensity(val displayName: String, val surfaceAlphaDelta: Float, val blurPx: Float, val glowAlpha: Float) {
    LOW("Low", -0.10f, 10f, 0.16f),
    MEDIUM("Medium", 0.0f, 20f, 0.30f),
    HIGH("High", 0.12f, 34f, 0.48f)
}

enum class DayNightMode(val displayName: String) {
    MORNING("Morning"),
    NIGHT("Night"),
    AUTO("Auto")
}

enum class VgThemeId(val displayName: String, val tagline: String) {
    CYBER_PINK("Cyber Pink", "Vibrant Pink / Purple Neon Glass"),
    OBSIDIAN_BLACK("Obsidian Black", "Deep AMOLED Carbon Glass"),
    CRIMSON_RED("Crimson Red", "Dark Red & Gold Edge Glow"),
    ELECTRIC_CYAN("Electric Cyan", "Jarvis Cyan Hologram"),
    ROYAL_INDIGO("Royal Indigo", "Deep Violet & Blue Aurora"),
    EMERALD_MATRIX("Emerald Matrix", "Terminal Hacker Green Glass"),
    SOLAR_GOLD("Solar Gold", "Luxury Black & Warm Amber"),
    FROST_ICE("Frost Ice", "Crisp Sky-Blue Liquid Glass"),
    NEBULA_PURPLE("Nebula Purple", "Cosmic Magenta & Ultraviolet"),
    TITANIUM_SLATE("Titanium Slate", "Metallic Grey & Ice Blue")
}

@Immutable
data class GlassEngineConfig(
    val mode: GlassMode = GlassMode.LIQUID_GLASS,
    val intensity: GlassIntensity = GlassIntensity.MEDIUM,
    val dayNightMode: DayNightMode = DayNightMode.NIGHT,
    val themeId: VgThemeId = VgThemeId.CYBER_PINK,
    val glowAndAnimationsEnabled: Boolean = true
)

@Immutable
data class VgThemePalette(
    val id: VgThemeId,
    val isDark: Boolean,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val glassTint: Color,
    val borderHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

val LocalGlassConfig = staticCompositionLocalOf { GlassEngineConfig() }

val LocalVgPalette = staticCompositionLocalOf { resolveVgPalette(VgThemeId.CYBER_PINK, isDark = true) }
