package com.vg.aistudio.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.components.isHardwareBlurSupported
import com.vg.aistudio.core.designsystem.theme.DayNightMode
import com.vg.aistudio.core.designsystem.theme.GlassIntensity
import com.vg.aistudio.core.designsystem.theme.GlassMode
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import com.vg.aistudio.core.designsystem.theme.VgThemeId
import com.vg.aistudio.core.designsystem.theme.resolveVgPalette

@Composable
fun AppearanceSettingsScreen(
    onBack: () -> Unit,
    viewModel: AppearanceViewModel = hiltViewModel()
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Appearance & Glass Engine",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isHardwareBlurSupported()) "Hardware Blur Ready (API 31+)"
                        else "Smooth Scrim Fallback Active (API 24–30)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
            }
        }

        // Glass Engine Mode A vs Mode B
        item {
            LiquidGlassCard {
                Text(
                    text = "Dual Liquid Glass Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassMode.entries.forEach { mode ->
                        val selected = config.mode == mode
                        SelectablePill(
                            label = mode.displayName,
                            selected = selected,
                            onClick = { viewModel.setGlassMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = config.mode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        }

        // Intensity Selector: LOW / MEDIUM / HIGH
        item {
            LiquidGlassCard {
                Text(
                    text = "Glass Intensity",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassIntensity.entries.forEach { intensity ->
                        SelectablePill(
                            label = intensity.displayName,
                            selected = config.intensity == intensity,
                            onClick = { viewModel.setGlassIntensity(intensity) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Morning / Night / Auto Toggle
        item {
            LiquidGlassCard {
                Text(
                    text = "Morning / Night Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayNightMode.entries.forEach { mode ->
                        SelectablePill(
                            label = mode.displayName,
                            selected = config.dayNightMode == mode,
                            onClick = { viewModel.setDayNightMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Battery Saver Glow & Animations Toggle
        item {
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Glow & Animations",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Disable to save battery on older Android 7–10 devices",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = config.glowAndAnimationsEnabled,
                        onCheckedChange = viewModel::setGlowAndAnimationsEnabled
                    )
                }
            }
        }

        // 10 Themes Live Preview Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "10 Signature Themes",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                VgStatusChip(label = config.themeId.displayName, color = palette.primary)
            }
        }

        items(VgThemeId.entries.chunked(2).size) { rowIndex ->
            val pair = VgThemeId.entries.chunked(2)[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { themeId ->
                    ThemePreviewCard(
                        themeId = themeId,
                        isDarkPreview = palette.isDark,
                        selected = config.themeId == themeId,
                        onClick = { viewModel.setTheme(themeId) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVgPalette.current
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(palette.primary, palette.secondary))
    } else {
        Brush.horizontalGradient(
            listOf(
                palette.textMuted.copy(alpha = 0.14f),
                palette.textMuted.copy(alpha = 0.10f)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.45f) else palette.textMuted.copy(alpha = 0.25f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) Color.White else palette.textPrimary
        )
    }
}

@Composable
private fun ThemePreviewCard(
    themeId: VgThemeId,
    isDarkPreview: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = resolveVgPalette(themeId, isDark = isDarkPreview)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(preview.backgroundTop, preview.backgroundMid, preview.backgroundBottom)
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) preview.primary else preview.borderHighlight,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(preview.primary))
                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(preview.secondary))
                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(preview.accent))
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = VgEmerald,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = preview.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = themeId.displayName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = preview.textPrimary
        )
        Text(
            text = themeId.tagline,
            style = MaterialTheme.typography.labelSmall,
            color = preview.textSecondary,
            maxLines = 1
        )
    }
}
