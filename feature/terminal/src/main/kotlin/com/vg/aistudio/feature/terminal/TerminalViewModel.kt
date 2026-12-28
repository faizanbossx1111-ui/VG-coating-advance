package com.vg.aistudio.feature.terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TerminalState(
    val selectedBridge: ExecutionBridge = ExecutionBridge.SANDBOX,
    val selectedSubTab: TerminalSubTab = TerminalSubTab.COMMANDS,
    val capabilities: CapabilityStatus = CapabilityStatus(),
    val turboSafeAutoRun: Boolean = false,
    val commandInput: String = "",
    val history: List<String> = listOf(
        "VG AI Studio 3-Tier Terminal ready.",
        "Tier 1 (Standard/Termux) | Tier 2 (Shizuku) | Tier 3 (Root)"
    ),
    val executedHistory: List<String> = emptyList(),
    val pendingDanger: PendingDangerConfirmation? = null,
    val statusMessage: String? = null
)

@HiltViewModel
class TerminalViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    val engine: TerminalExecutionEngine
) : ViewModel() {

    private val _state = MutableStateFlow(
        TerminalState(capabilities = engine.detectCapabilities())
    )
    val state: StateFlow<TerminalState> = _state.asStateFlow()

    fun refreshCapabilities() {
        val caps = engine.detectCapabilities()
        _state.update {
            it.copy(
                capabilities = caps,
                statusMessage = "Detected: TX=${caps.termuxInstalled} | SH=${caps.shizukuInstalled} | RT=${caps.rootFlavor}"
            )
        }
    }

    fun selectBridge(bridge: ExecutionBridge) {
        val caps = _state.value.capabilities
        val effectiveBridge = when (bridge) {
            ExecutionBridge.SHIZUKU -> if (caps.shizukuInstalled) bridge else ExecutionBridge.SANDBOX
            ExecutionBridge.TERMUX -> if (caps.termuxInstalled) bridge else ExecutionBridge.SANDBOX
            ExecutionBridge.ROOT -> if (caps.rootBinaryFound) bridge else ExecutionBridge.SANDBOX
            ExecutionBridge.SANDBOX -> bridge
        }
        val fallbackNote = if (effectiveBridge != bridge) {
            "${bridge.label} unavailable — gracefully fell back to ${effectiveBridge.label} (Tier 1)."
        } else {
            "Switched execution backend → ${effectiveBridge.label} (${effectiveBridge.tierLabel})"
        }
        _state.update {
            it.copy(
                selectedBridge = effectiveBridge,
                history = it.history + fallbackNote,
                statusMessage = fallbackNote
            )
        }
    }

    fun selectSubTab(tab: TerminalSubTab) {
        _state.update { it.copy(selectedSubTab = tab) }
    }

    fun toggleTurboSafeAutoRun(enabled: Boolean) {
        _state.update {
            it.copy(
                turboSafeAutoRun = enabled,
                statusMessage = if (enabled) "Turbo ON (destructive guardrail ALWAYS active)." else "Turbo OFF."
            )
        }
    }

    fun updateCommand(value: String) {
        _state.update { it.copy(commandInput = value) }
    }

    fun stageCommand(command: String) {
        _state.update {
            it.copy(
                commandInput = command,
                statusMessage = "Staged command (long press chip for Send + Enter)."
            )
        }
    }

    fun executeCommand(commandOverride: String? = null, bypassGuardrail: Boolean = false) {
        val cmd = (commandOverride ?: _state.value.commandInput).trim()
        if (cmd.isEmpty()) return
        val bridge = _state.value.selectedBridge

        // MANDATORY safety guardrail: ALWAYS confirm destructive commands in Hindi, even in Turbo mode!
        if (!bypassGuardrail) {
            val dangerReason = engine.checkDestructiveGuardrail(cmd)
            if (dangerReason != null) {
                _state.update {
                    it.copy(
                        pendingDanger = PendingDangerConfirmation(
                            command = cmd,
                            bridge = bridge,
                            reasonHindi = dangerReason
                        )
                    )
                }
                return
            }
        }

        _state.update {
            it.copy(
                commandInput = if (commandOverride == null) "" else it.commandInput,
                executedHistory = (listOf(cmd) + it.executedHistory).distinct().take(40),
                history = it.history + "$ [${bridge.shortCode}] $cmd"
            )
        }

        viewModelScope.launch {
            when (bridge) {
                ExecutionBridge.SANDBOX -> {
                    val out = engine.runSafeSandbox(cmd)
                    _state.update { it.copy(history = it.history + out) }
                }
                ExecutionBridge.TERMUX -> {
                    val launched = engine.launchTermuxCommand(cmd)
                    val msg = if (launched) {
                        "Dispatched to Termux RUN_COMMAND bridge."
                    } else {
                        "Termux not installed or RUN_COMMAND permission needed — fallback to Standard Tier 1."
                    }
                    _state.update { it.copy(history = it.history + msg) }
                }
                ExecutionBridge.SHIZUKU -> {
                    val caps = _state.value.capabilities
                    val msg = if (caps.shizukuInstalled) {
                        "[Shizuku Tier 2] Ready to execute elevated ADB command (authorize inside Shizuku app if prompted)."
                    } else {
                        "[Fallback → Tier 1] Shizuku not detected on this device."
                    }
                    _state.update { it.copy(history = it.history + msg) }
                }
                ExecutionBridge.ROOT -> {
                    val caps = _state.value.capabilities
                    val msg = if (caps.rootBinaryFound) {
                        "[Root Tier 3 • ${caps.rootFlavor}] Binary detected. Guardrail cleared."
                    } else {
                        "[Fallback → Tier 1] Root binary not found on this device."
                    }
                    _state.update { it.copy(history = it.history + msg) }
                }
            }
        }
    }

    fun confirmPendingDanger() {
        val pending = _state.value.pendingDanger ?: return
        _state.update { it.copy(pendingDanger = null) }
        executeCommand(commandOverride = pending.command, bypassGuardrail = true)
    }

    fun cancelPendingDanger() {
        _state.update {
            it.copy(
                pendingDanger = null,
                history = it.history + "[Guardrail] Destructive command cancelled by user."
            )
        }
    }

    fun copyText(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        _state.update { it.copy(statusMessage = "Copied $label to clipboard.") }
    }

    fun clearConsole() {
        _state.update { it.copy(history = listOf("Console cleared.")) }
    }
}
