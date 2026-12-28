package com.vg.aistudio.feature.models

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.components.GlowingActionButton
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgScreenHeader
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import com.vg.aistudio.core.network.model.AiModelInfo
import com.vg.aistudio.core.network.model.AiProviderType
import com.vg.aistudio.core.network.model.ModelSelectionMode
import com.vg.aistudio.core.network.model.ModelVerificationStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelsRouterScreen(
    onBack: (() -> Unit)? = null,
    viewModel: ModelsRouterViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary
                    )
                }
            }
            VgScreenHeader(
                title = "Smart Model Router",
                subtitle = "Auto-discovery, verification & catalog",
                icon = Icons.Rounded.Memory,
                badgeText = "${state.filteredModels.size} models",
                badgeColor = palette.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        // Selection Mode Toggle: Auto-Best-Fastest vs Manual
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModelSelectionMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.selectionMode == mode,
                    onClick = { viewModel.setSelectionMode(mode) },
                    label = {
                        Text(
                            if (mode == ModelSelectionMode.AUTO_BEST_FASTEST) "Auto Best & Fastest"
                            else "Manual Selector"
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.selectionMode == ModelSelectionMode.AUTO_BEST_FASTEST) {
            Spacer(modifier = Modifier.height(6.dp))
            state.autoBestModel?.let { best ->
                LiquidGlassCard(borderColor = VgEmerald.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Selected Best & Fastest",
                                style = MaterialTheme.typography.labelSmall,
                                color = VgEmerald
                            )
                            Text(
                                text = "${best.displayName} (${best.provider.displayName})",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = VgEmerald
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        GlowingActionButton(
            text = if (state.isDiscovering) "Discovering & Verifying..." else "Discover & Verify Live Models",
            onClick = viewModel::discoverAndVerifyAll,
            icon = Icons.Rounded.Sync,
            modifier = Modifier.fillMaxWidth()
        )

        state.statusBanner?.let { banner ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = banner,
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::updateSearchQuery,
            placeholder = { Text("Search model, provider, or tag (coding, vision, r1)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.selectedProviderFilter == null,
                onClick = { viewModel.selectProviderFilter(null) },
                label = { Text("All") }
            )
            AiProviderType.entries.filter { it != AiProviderType.LOCAL }.forEach { provider ->
                FilterChip(
                    selected = state.selectedProviderFilter == provider,
                    onClick = { viewModel.selectProviderFilter(provider) },
                    label = { Text(provider.displayName) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.filteredModels, key = { "${it.provider.name}::${it.id}" }) { model ->
                ModelCardItem(
                    model = model,
                    isSelected = state.selectedModelId == model.id &&
                        state.selectionMode == ModelSelectionMode.MANUAL,
                    onClick = { viewModel.selectManualModel(model) }
                )
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelCardItem(
    model: AiModelInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalVgPalette.current
    val statusColor = when (model.verificationStatus) {
        ModelVerificationStatus.VERIFIED -> VgEmerald
        ModelVerificationStatus.AVAILABLE -> palette.primary
        ModelVerificationStatus.DEPRECATED -> VgAmber
        ModelVerificationStatus.ERROR -> VgCoral
        ModelVerificationStatus.UNVERIFIED -> palette.textMuted
    }

    LiquidGlassCard(
        modifier = Modifier.clickable(onClick = onClick),
        borderColor = if (isSelected) VgEmerald else statusColor.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "${model.provider.displayName} • ${model.id}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VgStatusChip(
                    label = model.latencyMs?.let { "${model.verificationStatus.label} ${it}ms" }
                        ?: model.verificationStatus.label,
                    color = statusColor
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = VgEmerald
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VgStatusChip(label = model.speedTier.label, color = palette.secondary)
            model.capabilities.forEach { cap ->
                VgStatusChip(label = cap, color = palette.accent)
            }
        }
    }
}
