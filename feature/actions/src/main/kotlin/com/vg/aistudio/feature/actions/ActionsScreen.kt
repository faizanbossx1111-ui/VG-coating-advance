package com.vg.aistudio.feature.actions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.components.GlowingActionButton
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgScreenHeader
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgConsoleTextStyle
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald

@Composable
fun ActionsScreen(
    viewModel: ActionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current
    val consoleListState = rememberLazyListState()

    LaunchedEffect(state.filteredLogs.size, state.autoScrollEnabled) {
        if (state.autoScrollEnabled && state.filteredLogs.isNotEmpty()) {
            consoleListState.animateScrollToItem(state.filteredLogs.lastIndex)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            VgScreenHeader(
                title = "Actions",
                subtitle = "Live 4-Stage Build & Auto-Fix Console",
                icon = Icons.Rounded.Bolt,
                badgeText = "${state.logs.size} lines",
                badgeColor = VgAmber
            )
        }

        // 4-Stage Live Pipeline Tracker
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.stages.forEach { stage ->
                    PipelineStagePill(stage = stage)
                }
            }
        }

        // Pipeline Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlowingActionButton(
                    text = if (state.isPipelineRunning) "Running..." else "Run Build",
                    onClick = { viewModel.runSamplePipeline(simulateError = false) },
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { viewModel.runSamplePipeline(simulateError = true) },
                    enabled = !state.isPipelineRunning
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = VgCoral)
                    Text(" Test Error")
                }
            }
        }

        state.statusBanner?.let { banner ->
            item {
                Text(text = banner, style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
        }

        // Pinned Error Banner with One-Tap Auto-Fix
        state.pinnedError?.let { pinned ->
            item {
                LiquidGlassCard(borderColor = VgCoral) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PINNED ERROR • ${pinned.fileName}:${pinned.lineNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VgCoral
                            )
                            Text(
                                text = pinned.message,
                                style = VgConsoleTextStyle,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Retries: ${state.autoFixRetryCount}/${state.maxAutoFixRetries}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = viewModel::triggerAutoFix) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Auto-Fix")
                        }
                    }
                }
            }
        }

        // UI Snapshot Preview Strip
        item {
            Column {
                Text(
                    text = "UI Snapshot Strip",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.uiSnapshots.forEach { snap ->
                        Column(
                            modifier = Modifier
                                .width(132.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.glassTint.copy(alpha = 0.65f))
                                .border(1.dp, palette.borderHighlight, RoundedCornerShape(14.dp))
                                .padding(10.dp)
                        ) {
                            VgStatusChip(label = snap.tag, color = palette.accent)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(snap.label, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1)
                            Text(snap.timestampLabel, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                }
            }
        }

        // Filter Chips + Auto-Scroll + Expand
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ConsoleFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.selectedFilter == filter,
                            onClick = { viewModel.selectFilter(filter) },
                            label = { Text(filter.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-scroll", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(checked = state.autoScrollEnabled, onCheckedChange = { viewModel.toggleAutoScroll() })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = viewModel::copyLogsToClipboard) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Logs", tint = palette.accent)
                        }
                        IconButton(onClick = { viewModel.exportLogsToFile("log") }) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = "Export .log", tint = palette.primary)
                        }
                        IconButton(onClick = viewModel::clearLogs) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = VgCoral)
                        }
                        IconButton(onClick = viewModel::toggleConsoleExpanded) {
                            Icon(
                                imageVector = if (state.isConsoleExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.OpenInFull,
                                contentDescription = "Expand Console",
                                tint = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Wide, Tall, Scrollable Real-Time Streaming Console Box
        item {
            val consoleHeight = if (state.isConsoleExpanded) 460.dp else 280.dp
            LiquidGlassCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(consoleHeight)
                ) {
                    if (state.filteredLogs.isEmpty()) {
                        Text(
                            text = "No logs in '${state.selectedFilter.label}'. Tap 'Run Build' to stream live Gradle / GitHub Actions events.",
                            style = VgConsoleTextStyle,
                            color = palette.textSecondary
                        )
                    } else {
                        LazyColumn(
                            state = consoleListState,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.filteredLogs, key = { it.id }) { line ->
                                val levelColor = when (line.level) {
                                    "ERROR" -> VgCoral
                                    "SUCCESS" -> VgEmerald
                                    "WARN" -> VgAmber
                                    else -> palette.accent
                                }
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "[${line.timestampLabel}] ",
                                        style = VgConsoleTextStyle,
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = "[${line.source}] ",
                                        style = VgConsoleTextStyle,
                                        color = levelColor
                                    )
                                    Text(
                                        text = line.message,
                                        style = VgConsoleTextStyle,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Glowing Artifact Ready Card
        state.readyArtifact?.let { artifact ->
            item {
                LiquidGlassCard(borderColor = VgEmerald) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Build, contentDescription = null, tint = VgEmerald)
                            Column {
                                Text("Artifact Ready", style = MaterialTheme.typography.titleMedium, color = VgEmerald)
                                Text(
                                    text = "${artifact.fileName} • ${artifact.sizeBytes / (1024 * 1024)} MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary
                                )
                            }
                        }
                        VgStatusChip(label = artifact.format, color = VgEmerald)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "SHA-256: ${artifact.sha256Checksum}",
                        style = VgConsoleTextStyle,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { viewModel.exportLogsToFile("txt") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Save")
                        }
                        OutlinedButton(onClick = { /* Authorized package installer hook */ }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Install")
                        }
                        Button(onClick = { viewModel.shareArtifactText(artifact) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Share")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun PipelineStagePill(stage: PipelineStage) {
    val palette = LocalVgPalette.current
    val statusColor = when (stage.status) {
        PipelineStageStatus.SUCCESS -> VgEmerald
        PipelineStageStatus.RUNNING -> VgAmber
        PipelineStageStatus.ERROR -> VgCoral
        PipelineStageStatus.IDLE -> palette.textMuted
    }

    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(statusColor.copy(alpha = 0.14f))
            .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Text(
                text = "Stage ${stage.index}",
                style = MaterialTheme.typography.labelSmall,
                color = statusColor
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(stage.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1)
        Text(stage.subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
    }
}
