package com.vg.aistudio.feature.terminal

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.StatusPill
import com.vg.aistudio.core.designsystem.components.VgScreenHeader
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgConsoleTextStyle
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald

@Composable
fun TerminalScreen(
    viewModel: TerminalViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current

    // Mandatory Hindi Safety Confirmation Dialog for destructive commands
    state.pendingDanger?.let { danger ->
        AlertDialog(
            onDismissRequest = viewModel::cancelPendingDanger,
            icon = { Icon(Icons.Rounded.Shield, contentDescription = null, tint = VgCoral) },
            title = { Text("खतरनाक कमांड चेतावनी") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(danger.reasonHindi)
                    Text(
                        text = "[${danger.bridge.shortCode}] ${danger.command}",
                        style = VgConsoleTextStyle,
                        color = VgCoral
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmPendingDanger,
                    colors = ButtonDefaults.buttonColors(containerColor = VgCoral)
                ) {
                    Text("हाँ, चलाएँ")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelPendingDanger) {
                    Text("रद्द करें")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        VgScreenHeader(
            title = "Terminal",
            subtitle = "Tier 1 Termux • Tier 2 Shizuku • Tier 3 Root",
            icon = Icons.Rounded.Terminal,
            badgeText = state.selectedBridge.tierLabel,
            badgeColor = VgEmerald
        )

        // Live TX / SH / RT Status Pills + Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(code = "TX", isOnline = state.capabilities.termuxInstalled)
                StatusPill(code = "SH", isOnline = state.capabilities.shizukuInstalled)
                StatusPill(code = "RT", isOnline = state.capabilities.rootBinaryFound)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::refreshCapabilities, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan Tiers", tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = viewModel::clearConsole, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = VgCoral, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Execution Backend Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ExecutionBridge.entries.forEach { bridge ->
                FilterChip(
                    selected = state.selectedBridge == bridge,
                    onClick = { viewModel.selectBridge(bridge) },
                    label = { Text("${bridge.shortCode} ${bridge.label}") }
                )
            }
        }

        // Console Output Window
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(state.history) { line ->
                    val color = when {
                        line.startsWith("$") -> VgEmerald
                        line.contains("Guardrail") || line.contains("Error") -> VgCoral
                        line.contains("Fallback") -> VgAmber
                        else -> palette.textPrimary
                    }
                    Text(text = line, style = VgConsoleTextStyle, color = color)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        // Command Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.commandInput,
                onValueChange = viewModel::updateCommand,
                placeholder = { Text("Enter command (single click stages, long press runs)...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { viewModel.executeCommand() }) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run command", tint = VgEmerald)
            }
        }

        state.statusMessage?.let { msg ->
            Text(text = msg, style = MaterialTheme.typography.labelSmall, color = palette.accent)
        }

        Spacer(modifier = Modifier.height(6.dp))
        // 5 Dedicated Sub-Tabs: History, Commands, Scripts, Tools, Help
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TerminalSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = state.selectedSubTab == tab,
                    onClick = { viewModel.selectSubTab(tab) },
                    label = { Text(tab.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            when (state.selectedSubTab) {
                TerminalSubTab.HISTORY -> HistoryTab(state.executedHistory, viewModel::stageCommand) {
                    viewModel.executeCommand(commandOverride = it)
                }
                TerminalSubTab.COMMANDS -> CommandsTab(
                    presets = viewModel.engine.presetCommands,
                    onStage = viewModel::stageCommand,
                    onRun = { viewModel.executeCommand(commandOverride = it) }
                )
                TerminalSubTab.SCRIPTS -> ScriptsTab(
                    scripts = viewModel.engine.builtInScripts,
                    onCopy = viewModel::copyText,
                    onRun = { viewModel.executeCommand(commandOverride = it) }
                )
                TerminalSubTab.TOOLS -> ToolsTab(
                    state = state,
                    onToggleTurbo = viewModel::toggleTurboSafeAutoRun,
                    onRescan = viewModel::refreshCapabilities
                )
                TerminalSubTab.HELP -> HelpTab()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommandsTab(
    presets: List<TerminalCommandPreset>,
    onStage: (String) -> Unit,
    onRun: (String) -> Unit
) {
    val palette = LocalVgPalette.current
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presets, key = { it.title }) { preset ->
            LiquidGlassCard(
                modifier = Modifier.combinedClickable(
                    onClick = { onStage(preset.command) },
                    onLongClick = { onRun(preset.command) }
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(preset.description, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Text(preset.command, style = VgConsoleTextStyle, color = palette.accent)
                    }
                    VgStatusChip(label = preset.tier.shortCode, color = palette.primary)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryTab(
    itemsList: List<String>,
    onStage: (String) -> Unit,
    onRun: (String) -> Unit
) {
    val palette = LocalVgPalette.current
    if (itemsList.isEmpty()) {
        LiquidGlassCard {
            Text("No command history yet.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(itemsList) { cmd ->
            LiquidGlassCard(
                modifier = Modifier.combinedClickable(
                    onClick = { onStage(cmd) },
                    onLongClick = { onRun(cmd) }
                )
            ) {
                Text(cmd, style = VgConsoleTextStyle, color = VgEmerald)
            }
        }
    }
}

@Composable
private fun ScriptsTab(
    scripts: List<TerminalScriptItem>,
    onCopy: (String, String) -> Unit,
    onRun: (String) -> Unit
) {
    val palette = LocalVgPalette.current
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(scripts, key = { it.id }) { script ->
            LiquidGlassCard {
                Text(script.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(script.description, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(script.body, style = VgConsoleTextStyle, color = palette.accent)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onCopy(script.name, script.body) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Copy")
                    }
                    Button(onClick = { onRun(script.body) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Run")
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun ToolsTab(
    state: TerminalState,
    onToggleTurbo: (Boolean) -> Unit,
    onRescan: () -> Unit
) {
    val palette = LocalVgPalette.current
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            LiquidGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Turbo / Auto-Run Safe Commands", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Destructive commands ALWAYS ask Hindi confirmation.", style = MaterialTheme.typography.labelSmall, color = VgAmber)
                    }
                    Switch(checked = state.turboSafeAutoRun, onCheckedChange = onToggleTurbo)
                }
            }
        }
        item {
            LiquidGlassCard {
                Text("Capability Summary", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("• Termux (TX): ${if (state.capabilities.termuxInstalled) "Installed" else "Not Found"}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Text("• Shizuku (SH): ${if (state.capabilities.shizukuInstalled) "Installed" else "Not Found"}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Text("• Root (RT): ${if (state.capabilities.rootBinaryFound) state.capabilities.rootFlavor else "Not Found"}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onRescan, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Text(" Rescan Device Tiers")
                }
            }
        }
    }
}

@Composable
private fun HelpTab() {
    val palette = LocalVgPalette.current
    LiquidGlassCard {
        Text("Terminal Controls & Safety Guide", style = MaterialTheme.typography.titleMedium, color = palette.primary)
        Spacer(modifier = Modifier.height(6.dp))
        Text("• Single click on any command chip = Stage in input bar.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        Text("• Long press on any command chip = Send + Enter (Execute).", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        Text("• Tier 1 (Standard / Termux): Safe on all Android 7–18+ devices.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        Text("• Tier 2 (Shizuku): ADB-level commands without Root.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        Text("• Tier 3 (Root): Optional su/Magisk/KernelSU with mandatory Hindi confirmation before destructive operations.", style = MaterialTheme.typography.bodyMedium, color = VgAmber)
    }
}
