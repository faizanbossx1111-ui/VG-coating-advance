package com.vg.aistudio.feature.models.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.components.GlowingActionButton
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import com.vg.aistudio.core.network.model.AiProviderType
import com.vg.aistudio.feature.models.router.SmartAiRouter
import com.vg.aistudio.feature.models.router.ThinkingLevel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class AutoRouterUiState(
    val autoModelEnabled: Boolean = true,
    val thinkingLevel: ThinkingLevel = ThinkingLevel.MEDIUM,
    val fallbackOn429: Boolean = true,
    val fallbackOnTimeout: Boolean = true,
    val simulationResult: String? = null
)

@HiltViewModel
class AutoRouterSettingsViewModel @Inject constructor(
    private val smartRouter: SmartAiRouter
) : ViewModel() {

    private val _state = MutableStateFlow(
        AutoRouterUiState(
            autoModelEnabled = smartRouter.isAutoModelEnabled(),
            thinkingLevel = smartRouter.getThinkingLevel(),
            fallbackOn429 = smartRouter.isFallbackOn429Enabled(),
            fallbackOnTimeout = smartRouter.isFallbackOnTimeoutEnabled()
        )
    )
    val state: StateFlow<AutoRouterUiState> = _state.asStateFlow()

    fun setAutoModel(enabled: Boolean) {
        smartRouter.setAutoModelEnabled(enabled)
        _state.update { it.copy(autoModelEnabled = enabled) }
    }

    fun setThinkingLevel(level: ThinkingLevel) {
        smartRouter.setThinkingLevel(level)
        _state.update { it.copy(thinkingLevel = level) }
    }

    fun setFallback429(enabled: Boolean) {
        smartRouter.setFallbackOn429Enabled(enabled)
        _state.update { it.copy(fallbackOn429 = enabled) }
    }

    fun setFallbackTimeout(enabled: Boolean) {
        smartRouter.setFallbackOnTimeoutEnabled(enabled)
        _state.update { it.copy(fallbackOnTimeout = enabled) }
    }

    fun simulate429Fallback() {
        val route = smartRouter.resolveRoute(
            preferredProvider = AiProviderType.GEMINI,
            prompt = "Debug architecture deadlock stacktrace",
            lastErrorCode = 429
        )
        _state.update {
            it.copy(
                simulationResult = "${route.fallbackReason ?: "Primary route"} → ${route.provider.displayName} / ${route.modelId} (Thinking: ${route.thinkingLevel.displayName})"
            )
        }
    }
}

@Composable
fun AutoRouterSettingsScreen(
    onBack: () -> Unit,
    viewModel: AutoRouterSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Column {
                Text("Auto-Router & Fallback Rules", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Text("Smart routing, Thinking Level & 429 recovery", style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
        }

        LiquidGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto Model Routing", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(
                        "Fast tasks/logs → lighter models; architecture & debugging → reasoning models.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
                Switch(checked = state.autoModelEnabled, onCheckedChange = viewModel::setAutoModel)
            }
        }

        LiquidGlassCard {
            Text("Thinking Level", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThinkingLevel.entries.forEach { level ->
                    FilterChip(
                        selected = state.thinkingLevel == level,
                        onClick = { viewModel.setThinkingLevel(level) },
                        label = { Text(level.displayName) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(state.thinkingLevel.description, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }

        LiquidGlassCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Fallback on HTTP 429", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text("Auto-switch provider on rate limit", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                Switch(checked = state.fallbackOn429, onCheckedChange = viewModel::setFallback429)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Fallback on Timeout", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text("Auto-switch provider on slow responses", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                Switch(checked = state.fallbackOnTimeout, onCheckedChange = viewModel::setFallbackTimeout)
            }
        }

        GlowingActionButton(
            text = "Simulate HTTP 429 Fallback",
            onClick = viewModel::simulate429Fallback,
            icon = Icons.Rounded.SwapHoriz,
            modifier = Modifier.fillMaxWidth()
        )

        state.simulationResult?.let { result ->
            LiquidGlassCard(borderColor = VgAmber.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VgStatusChip(label = "Fallback Active", color = VgAmber)
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VgEmerald)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(result, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            }
        }
    }
}
