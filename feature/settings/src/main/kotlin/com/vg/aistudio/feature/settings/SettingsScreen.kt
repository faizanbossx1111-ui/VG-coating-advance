package com.vg.aistudio.feature.settings

import android.os.Build
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.vg.aistudio.core.designsystem.components.VgGlassCard
import com.vg.aistudio.core.designsystem.components.VgScreenHeader
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.components.isHardwareBlurSupported
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgCyan
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import com.vg.aistudio.core.designsystem.theme.VgViolet

enum class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val detailNotes: String
) {
    APPEARANCE_GLASS(
        title = "Appearance & Liquid Glass",
        subtitle = "10 Themes, Morning/Night, Liquid vs Blur, Low/Med/High",
        icon = Icons.Rounded.Palette,
        accent = Color(0xFFFF3CAC),
        detailNotes = "Hardware RenderEffect blur supported: ${if (isHardwareBlurSupported()) "YES (API 31+)" else "NO (Using graceful fallback)"}."
    ),
    AI_API_KEYS(
        title = "AI API Keys & Providers",
        subtitle = "Gemini, Claude, DeepSeek, OpenAI, OpenRouter, Custom",
        icon = Icons.Rounded.Key,
        accent = VgCyan,
        detailNotes = "Separate encrypted API key field, show/hide toggle, model selector, and connection test per provider."
    ),
    LOCAL_MODELS(
        title = "Local Model Flasher & Manager",
        subtitle = "Import .gguf / .bin / .task / .tflite / .onnx / .zip",
        icon = Icons.Rounded.Memory,
        accent = VgEmerald,
        detailNotes = "Flash local models with SHA-256 verification, RAM/storage checks, and one-tap activation."
    ),
    AUTO_ROUTER(
        title = "Auto-Router & Fallback Rules",
        subtitle = "Auto Model toggle, Thinking Level & 429 recovery",
        icon = Icons.Rounded.SwapHoriz,
        accent = VgAmber,
        detailNotes = "Smart task routing and automatic fallback on HTTP 429, timeout, or missing API keys."
    ),
    VOICE_JARVIS(
        title = "Voice & TTS Settings",
        subtitle = "5 voices, pitch, rate, live barge-in mode",
        icon = Icons.Rounded.Mic,
        accent = VgViolet,
        detailNotes = "Select Jarvis Core, Atlas Assistant, Nova Live, Aria Studio, or Echo Neutral with live language switching."
    ),
    FIREBASE_ECOSYSTEM(
        title = "Firebase & Google Ecosystem",
        subtitle = "Zero-login sync, Injector Assistant & Cloud Run",
        icon = Icons.Rounded.Cloud,
        accent = VgEmerald,
        detailNotes = "Anonymous device workspace ID, google-services.json validator, Hindi checklist, and Google Cloud/AI Studio/DevTools cards."
    ),
    GITHUB_CICD(
        title = "GitHub & CI/CD Connections",
        subtitle = "PAT auth, Secret Leak Scanner & Actions YAML",
        icon = Icons.Rounded.Code,
        accent = VgCyan,
        detailNotes = "Connect via encrypted GitHub PAT (no OAuth login wall), push files safely, and stream workflow runs to Actions tab."
    ),
    TERMINAL_PERMISSIONS(
        title = "Termux, Shizuku & Root Permissions",
        subtitle = "Tier 1/2/3 privileges & safety guardrail",
        icon = Icons.Rounded.Terminal,
        accent = VgAmber,
        detailNotes = "Destructive commands ALWAYS trigger a mandatory Hindi confirmation dialog, even when Turbo mode is ON. Configure and test each execution tier directly inside the Terminal tab."
    ),
    SECURITY_SHA256(
        title = "Security & SHA-256 Guard",
        subtitle = "Keystore vault, SHA-256 verify & R8 hardening",
        icon = Icons.Rounded.Security,
        accent = VgEmerald,
        detailNotes = "All API keys, GitHub PATs, and Firebase configs are encrypted locally using Android Keystore + EncryptedSharedPreferences. Zero cloud sign-in required. Use Files & Git → Security Guard to generate/verify SHA-256 fingerprints for your own apps."
    ),
    APP_INFO_STORAGE(
        title = "App Info & Storage Manager",
        subtitle = "VG AI Studio • API 24–36+ • Multi-ABI",
        icon = Icons.Rounded.Info,
        accent = VgViolet,
        detailNotes = "Version: 1.0.0 | Zero Sign-Up Architecture | Min SDK: Android 7.0 (API 24) | Compile/Target SDK: API 36 (Android 16+) | ABIs: arm64-v8a, armeabi-v7a, x86_64."
    )
}

@Composable
fun SettingsScreen(
    onOpenModelsRouter: () -> Unit = {},
    onOpenAiProviders: () -> Unit = {},
    onOpenLocalModels: () -> Unit = {},
    onOpenAutoRouter: () -> Unit = {},
    onOpenVoiceSettings: () -> Unit = {},
    onOpenFirebaseEcosystem: () -> Unit = {},
    onOpenGitHubControl: () -> Unit = {}
) {
    var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    val palette = LocalVgPalette.current

    when (val active = selectedCategory) {
        SettingsCategory.APPEARANCE_GLASS -> {
            AppearanceSettingsScreen(onBack = { selectedCategory = null })
        }
        null -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                VgScreenHeader(
                    title = "Settings",
                    subtitle = "10 strictly separated modular screens",
                    icon = Icons.Rounded.Settings,
                    badgeText = "${SettingsCategory.entries.size} modules",
                    badgeColor = palette.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(SettingsCategory.entries) { category ->
                        VgGlassCard(
                            modifier = Modifier.clickable {
                                when (category) {
                                    SettingsCategory.AI_API_KEYS -> onOpenAiProviders()
                                    SettingsCategory.LOCAL_MODELS -> onOpenLocalModels()
                                    SettingsCategory.AUTO_ROUTER -> onOpenAutoRouter()
                                    SettingsCategory.VOICE_JARVIS -> onOpenVoiceSettings()
                                    SettingsCategory.FIREBASE_ECOSYSTEM -> onOpenFirebaseEcosystem()
                                    SettingsCategory.GITHUB_CICD -> onOpenGitHubControl()
                                    else -> selectedCategory = category
                                }
                            },
                            borderColor = category.accent.copy(alpha = 0.42f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = category.title,
                                    tint = category.accent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = category.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open",
                                    tint = palette.textMuted
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
        else -> {
            SettingsSubPage(
                category = active,
                onBack = { selectedCategory = null },
                onOpenModelsRouter = onOpenModelsRouter
            )
        }
    }
}

@Composable
private fun SettingsSubPage(
    category: SettingsCategory,
    onBack: () -> Unit,
    onOpenModelsRouter: () -> Unit
) {
    val palette = LocalVgPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary
                )
            }
            Text(
                text = category.title,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        VgGlassCard(borderColor = category.accent.copy(alpha = 0.5f)) {
            Text(
                text = category.subtitle,
                style = MaterialTheme.typography.titleMedium,
                color = category.accent
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = category.detailNotes,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary
            )
            if (category == SettingsCategory.APP_INFO_STORAGE) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VgStatusChip(label = "Device API ${Build.VERSION.SDK_INT}", color = VgEmerald)
                    VgStatusChip(
                        label = if (isHardwareBlurSupported()) "RenderEffect ON" else "Fallback Blur",
                        color = palette.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .clickable { onOpenModelsRouter() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Smart Model Catalog & Discovery →", color = palette.accent)
                }
            }
        }
    }
}
