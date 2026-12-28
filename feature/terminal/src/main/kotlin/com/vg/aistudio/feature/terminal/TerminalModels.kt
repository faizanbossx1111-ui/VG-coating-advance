package com.vg.aistudio.feature.terminal

import androidx.compose.runtime.Immutable

enum class ExecutionBridge(val label: String, val shortCode: String, val tierLabel: String) {
    TERMUX("Termux", "TX", "Tier 1"),
    SHIZUKU("Shizuku", "SH", "Tier 2"),
    ROOT("Root (su)", "RT", "Tier 3"),
    SANDBOX("Standard", "STD", "Tier 1")
}

enum class TerminalSubTab(val label: String) {
    HISTORY("History"),
    COMMANDS("Commands"),
    SCRIPTS("Scripts"),
    TOOLS("Tools"),
    HELP("Help")
}

@Immutable
data class CapabilityStatus(
    val termuxInstalled: Boolean = false,
    val shizukuInstalled: Boolean = false,
    val rootBinaryFound: Boolean = false,
    val rootFlavor: String = "None"
)

@Immutable
data class TerminalCommandPreset(
    val title: String,
    val command: String,
    val tier: ExecutionBridge,
    val description: String
)

@Immutable
data class TerminalScriptItem(
    val id: String,
    val name: String,
    val description: String,
    val body: String
)

@Immutable
data class PendingDangerConfirmation(
    val command: String,
    val bridge: ExecutionBridge,
    val reasonHindi: String
)
