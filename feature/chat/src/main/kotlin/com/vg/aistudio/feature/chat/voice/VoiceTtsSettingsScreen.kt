package com.vg.aistudio.feature.chat.voice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class VoiceSettingsViewModel @Inject constructor(
    private val voiceEngine: VgVoiceEngine
) : ViewModel() {
    val config: StateFlow<VoiceConfig> = voiceEngine.config
    val liveState: StateFlow<VoiceLiveState> = voiceEngine.liveState

    fun selectProfile(profile: VoiceProfile) = voiceEngine.selectProfile(profile)
    fun setPitch(value: Float) = voiceEngine.setPitch(value)
    fun setSpeechRate(value: Float) = voiceEngine.setSpeechRate(value)
    fun setLanguage(language: VoiceLanguage) = voiceEngine.setLanguage(language)
    fun setAutoSpeak(enabled: Boolean) = voiceEngine.setAutoSpeakReplies(enabled)
    fun setHandsFree(enabled: Boolean) = voiceEngine.setHandsFreeLiveMode(enabled)
    fun testVoice() = voiceEngine.testVoice()
    fun stopAll() = voiceEngine.stopAll()
}

@Composable
fun VoiceTtsSettingsScreen(
    onBack: () -> Unit,
    viewModel: VoiceSettingsViewModel = hiltViewModel()
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current
    var genderFilter by remember { mutableStateOf<VoiceGender?>(null) }

    val filteredProfiles = remember(genderFilter) {
        if (genderFilter == null) VoiceProfile.entries
        else VoiceProfile.entries.filter { it.gender == genderFilter }
    }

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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Voice & TTS Settings", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                    Text(
                        text = liveState.statusMessage ?: "5-Voice Jarvis System",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (liveState.isTtsReady) VgEmerald else palette.accent
                    )
                }
            }
        }

        // Instant Language Switcher
        item {
            LiquidGlassCard {
                Text("Language Switcher", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VoiceLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = config.language == lang,
                            onClick = { viewModel.setLanguage(lang) },
                            label = { Text(lang.displayName) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Male / Female / General Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = genderFilter == null,
                    onClick = { genderFilter = null },
                    label = { Text("All (5)") }
                )
                VoiceGender.entries.forEach { gender ->
                    FilterChip(
                        selected = genderFilter == gender,
                        onClick = { genderFilter = gender },
                        label = { Text(gender.displayName) }
                    )
                }
            }
        }

        // 5 Voice Profiles List
        items(filteredProfiles, key = { it.name }) { profile ->
            val selected = config.selectedProfile == profile
            LiquidGlassCard(
                modifier = Modifier.clickable { viewModel.selectProfile(profile) },
                borderColor = if (selected) VgEmerald else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (selected) Icons.Rounded.GraphicEq else Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = if (selected) VgEmerald else palette.primary
                        )
                        Column {
                            Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(profile.tagline, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = VgEmerald)
                    } else {
                        VgStatusChip(label = profile.gender.displayName, color = palette.secondary)
                    }
                }
            }
        }

        // Pitch & Speech Rate Sliders
        item {
            LiquidGlassCard {
                Text(
                    text = "Pitch: ${String.format(Locale.US, "%.2f", config.pitch)}x",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Slider(
                    value = config.pitch,
                    onValueChange = viewModel::setPitch,
                    valueRange = 0.50f..2.00f
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Speech Rate: ${String.format(Locale.US, "%.2f", config.speechRate)}x",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Slider(
                    value = config.speechRate,
                    onValueChange = viewModel::setSpeechRate,
                    valueRange = 0.50f..2.00f
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlowingActionButton(
                        text = "Test Voice",
                        onClick = viewModel::testVoice,
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = viewModel::stopAll,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = VgCoral)
                        Text(" Stop")
                    }
                }
            }
        }

        // Auto-Speak & Hands-Free Live Mode
        item {
            LiquidGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Speak Replies", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Automatically speak every AI reply", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    Switch(checked = config.autoSpeakReplies, onCheckedChange = viewModel::setAutoSpeak)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hands-Free Live Mode", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Continuous STT → AI → TTS with barge-in interrupt", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    Switch(checked = config.handsFreeLiveMode, onCheckedChange = viewModel::setHandsFree)
                }
            }
        }

        // Installed Voices Inspector
        item {
            LiquidGlassCard {
                Text(
                    text = "Installed Voices (${liveState.installedVoices.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Active engine voice: ${liveState.activeVoiceName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VgEmerald
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (liveState.installedVoices.isEmpty()) {
                    Text(
                        text = "No offline voice packs reported yet — system fallback voice will be used automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    liveState.installedVoices.take(8).forEach { voice ->
                        Text(
                            text = "• ${voice.name} (${voice.locale})${if (voice.isNetworkRequired) " [Online]" else " [Offline]"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
