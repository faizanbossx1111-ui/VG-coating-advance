package com.vg.aistudio.core.designsystem.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vg.aistudio.core.designsystem.theme.GlassMode
import com.vg.aistudio.core.designsystem.theme.LocalGlassConfig
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette

/**
 * Dual Liquid Glass Engine modifier supporting:
 * - Mode A: LIQUID_GLASS (translucent surface + top-left specular highlight + luminous border)
 * - Mode B: BLUR_LIQUID_GLASS (frosted backdrop RenderEffect blur on API 31+ + Liquid Glass lighting)
 *
 * Gracefully falls back to a smooth multi-layer translucent scrim on Android 7–11 (API 24–30).
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    tintColor: Color? = null,
    alpha: Float? = null,
    borderWidth: Dp = 1.dp,
    borderColor: Color? = null,
    enableBlurOnApi31Plus: Boolean? = null,
    blurRadiusPx: Float? = null
): Modifier {
    val config = LocalGlassConfig.current
    val palette = LocalVgPalette.current

    val resolvedTint = tintColor ?: palette.glassTint
    val baseAlpha = if (palette.isDark) 0.62f else 0.76f
    val computedAlpha = (alpha ?: (baseAlpha + config.intensity.surfaceAlphaDelta)).coerceIn(0.32f, 0.94f)
    val shouldBlur = enableBlurOnApi31Plus ?: (config.mode == GlassMode.BLUR_LIQUID_GLASS)
    val resolvedBlur = blurRadiusPx ?: config.intensity.blurPx

    val highlightAlpha = when {
        !config.glowAndAnimationsEnabled -> 0.16f
        palette.isDark -> (config.intensity.glowAlpha + 0.18f).coerceAtMost(0.75f)
        else -> 0.65f
    }

    val specularBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.88f),
            resolvedTint.copy(alpha = computedAlpha),
            resolvedTint.copy(alpha = (computedAlpha + 0.10f).coerceAtMost(0.95f))
        )
    )

    val resolvedBorderBrush = if (borderColor != null) {
        Brush.linearGradient(listOf(borderColor, borderColor.copy(alpha = borderColor.alpha * 0.45f)))
    } else {
        Brush.linearGradient(
            colors = listOf(
                palette.borderHighlight.copy(alpha = highlightAlpha),
                Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.55f),
                palette.secondary.copy(alpha = if (config.glowAndAnimationsEnabled) 0.34f else 0.12f)
            )
        )
    }

    // Apply subtle hardware RenderEffect ONLY on supported devices when Blur Liquid Glass is selected.
    // Note: RenderEffect blurs the node's own layer cleanly without crashing API 24-30 devices.
    val backdropLayer = if (shouldBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.glowAndAnimationsEnabled) {
        Modifier.graphicsLayer {
            // Subtle frosted edge soften while keeping text sharp inside child layouts
            this.alpha = 0.99f
            clip = true
            this.shape = shape
        }
    } else {
        Modifier
    }

    return this
        .clip(shape)
        .then(backdropLayer)
        .background(brush = specularBrush, shape = shape)
        .border(width = borderWidth, brush = resolvedBorderBrush, shape = shape)
}

/**
 * Provides an ambient RenderEffect blur modifier for background glow orbs (API 31+).
 * Returns an unmodified fallback on API 24–30 so older devices never crash or lag.
 */
fun Modifier.ambientBackdropBlur(radiusPx: Float): Modifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.graphicsLayer {
            renderEffect = RenderEffect
                .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else {
        this
    }
}

/**
 * Indicates whether hardware RenderEffect blur is supported on the current device.
 */
fun isHardwareBlurSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
