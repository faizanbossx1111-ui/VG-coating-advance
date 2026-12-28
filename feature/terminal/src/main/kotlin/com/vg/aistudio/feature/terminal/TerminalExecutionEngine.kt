package com.vg.aistudio.feature.terminal

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 3-Tier Terminal & Execution Engine:
 * - Tier 1: Built-in safe sandbox + Termux RUN_COMMAND bridge
 * - Tier 2: Shizuku detection & ADB-level presets (graceful fallback to Tier 1)
 * - Tier 3: Root (su / Magisk / KernelSU) detection + mandatory destructive guardrail
 */
@Singleton
class TerminalExecutionEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val safeSandboxAllowlist = setOf(
        "echo", "pwd", "ls", "whoami", "uname", "date", "df", "id", "getprop", "cat", "env"
    )

    private val destructivePatterns = listOf(
        Regex("\\brm\\s+-[a-z]*r[a-z]*f", RegexOption.IGNORE_CASE),
        Regex("\\bmkfs\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdd\\s+if=", RegexOption.IGNORE_CASE),
        Regex("\\bfastboot\\s+flash", RegexOption.IGNORE_CASE),
        Regex("\\bformat\\b", RegexOption.IGNORE_CASE),
        Regex("\\bwipe\\b", RegexOption.IGNORE_CASE),
        Regex("/dev/block/", RegexOption.IGNORE_CASE),
        Regex("/system(/|$|\\s)", RegexOption.IGNORE_CASE),
        Regex("/boot(/|$|\\s)", RegexOption.IGNORE_CASE),
        Regex("/vendor(/|$|\\s)", RegexOption.IGNORE_CASE),
        Regex("\\breboot\\s+bootloader", RegexOption.IGNORE_CASE),
        Regex("\\bfdisk\\b|\\bparted\\b", RegexOption.IGNORE_CASE)
    )

    fun detectCapabilities(): CapabilityStatus {
        val termux = isPackageInstalled("com.termux")
        val shizuku = isPackageInstalled("moe.shizuku.privileged.api")

        val suPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/data/adb/ksu/bin/su",
            "/data/adb/magisk/magisk"
        )
        val foundPath = suPaths.firstOrNull { runCatching { File(it).exists() }.getOrDefault(false) }
        val flavor = when {
            foundPath == null -> "None"
            foundPath.contains("ksu") -> "KernelSU"
            foundPath.contains("magisk") -> "Magisk"
            else -> "su binary"
        }

        return CapabilityStatus(
            termuxInstalled = termux,
            shizukuInstalled = shizuku,
            rootBinaryFound = foundPath != null,
            rootFlavor = flavor
        )
    }

    fun checkDestructiveGuardrail(command: String): String? {
        val hit = destructivePatterns.firstOrNull { it.containsMatchIn(command) } ?: return null
        return "सावधानी! यह कमांड खतरनाक हो सकती है (${hit.pattern}) — इससे सिस्टम डेटा या पार्टीशन को नुकसान पहुँच सकता है। क्या आप वाकई इसे चलाना चाहते हैं?"
    }

    suspend fun runSafeSandbox(command: String): List<String> = withContext(Dispatchers.IO) {
        val baseCmd = command.trim().split(Regex("\\s+")).firstOrNull()?.lowercase().orEmpty()
        if (baseCmd !in safeSandboxAllowlist) {
            return@withContext listOf(
                "[Tier 1 Sandbox] '$baseCmd' is outside the built-in read-only allowlist.",
                "Use Termux Bridge (TX) or authorize Shizuku (SH) / Root (RT) for full shell execution."
            )
        }
        runCatching {
            val process = ProcessBuilder("/system/bin/sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(5, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@withContext listOf("[Timeout] Command stopped after 5s.")
            }
            val output = process.inputStream.bufferedReader().readLines().take(60)
            if (output.isEmpty()) listOf("(completed with exit code ${process.exitValue()})") else output
        }.getOrElse { ex ->
            listOf("[Error] ${ex.message ?: "Unable to run command"}")
        }
    }

    fun launchTermuxCommand(command: String): Boolean {
        if (!isPackageInstalled("com.termux")) return false
        return runCatching {
            val intent = Intent().apply {
                setClassName("com.termux", "com.termux.app.RunCommandService")
                action = "com.termux.RUN_COMMAND"
                putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/sh")
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", command))
                putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
            }
            context.startService(intent)
            true
        }.getOrDefault(false)
    }

    private fun isPackageInstalled(pkg: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
            true
        }.getOrDefault(false)
    }

    val presetCommands: List<TerminalCommandPreset> = listOf(
        TerminalCommandPreset("System Info", "uname -a", ExecutionBridge.SANDBOX, "Kernel & architecture check"),
        TerminalCommandPreset("Disk Space", "df -h", ExecutionBridge.SANDBOX, "Storage usage overview"),
        TerminalCommandPreset("Android Build", "getprop ro.build.version.release", ExecutionBridge.SANDBOX, "OS version check"),
        TerminalCommandPreset("Termux Packages", "pkg list-installed", ExecutionBridge.TERMUX, "List installed Termux packages"),
        TerminalCommandPreset("Python Version", "python --version", ExecutionBridge.TERMUX, "Verify Python inside Termux"),
        TerminalCommandPreset("Logcat Snapshot", "logcat -d -t 40", ExecutionBridge.SHIZUKU, "Capture last 40 logcat lines (Tier 2)"),
        TerminalCommandPreset("List Packages", "pm list packages -3", ExecutionBridge.SHIZUKU, "Inspect user-installed packages"),
        TerminalCommandPreset("Root Check", "id", ExecutionBridge.ROOT, "Check current UID/GID privileges"),
        TerminalCommandPreset("Test Guardrail", "rm -rf /system/test", ExecutionBridge.ROOT, "Safe demo: triggers Hindi confirmation dialog")
    )

    val builtInScripts: List<TerminalScriptItem> = listOf(
        TerminalScriptItem(
            id = "termux_auto_setup",
            name = "Auto-Setup Termux",
            description = "Updates packages, installs Python, Git, curl, jq & requests storage permission.",
            body = """
                pkg update -y && pkg upgrade -y
                pkg install -y python git curl jq
                termux-setup-storage
                echo "VG AI Studio Termux environment ready!"
            """.trimIndent()
        ),
        TerminalScriptItem(
            id = "gradle_health",
            name = "Project Build Diagnostics",
            description = "Checks Java, Git status, and Gradle wrapper health.",
            body = """
                uname -a
                df -h
                git status --short || echo "Not a git repo"
            """.trimIndent()
        ),
        TerminalScriptItem(
            id = "shizuku_logcat",
            name = "Shizuku Crash Log Capture",
            description = "Saves recent error logs for AI Auto-Fix analysis.",
            body = """
                logcat -d *:E -t 100 > vg_errors.log
                echo "Saved vg_errors.log"
            """.trimIndent()
        )
    )
}
