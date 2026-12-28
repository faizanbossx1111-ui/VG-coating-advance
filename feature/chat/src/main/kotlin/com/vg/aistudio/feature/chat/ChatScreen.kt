package com.vg.aistudio.feature.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.components.VgGlassCard
import com.vg.aistudio.core.designsystem.components.VgScreenHeader
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.components.liquidGlass
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import com.vg.aistudio.core.designsystem.theme.VgObsidian

@Composable
fun ChatScreen(
    onVoiceActivityChanged: (active: Boolean, level: Float) -> Unit = { _, _ -> },
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current
    var showModelMenu by remember { mutableStateOf(false) }

    val attachLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val name = uri?.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: return@rememberLauncherForActivityResult
        viewModel.onIntent(ChatIntent.AttachFileName(name))
    }

    LaunchedEffect(state.isJarvisListening, state.isSpeaking, state.voiceLevel) {
        onVoiceActivityChanged(state.isJarvisListening || state.isSpeaking, state.voiceLevel)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        VgScreenHeader(
            title = "AI Chat",
            subtitle = "Voice: ${state.activeVoiceName} • Multi-Provider",
            icon = Icons.Rounded.AutoAwesome,
            badgeText = state.activeProvider,
            badgeColor = palette.primary
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VgStatusChip(
                label = when {
                    state.isJarvisListening -> "Listening"
                    state.isSpeaking -> "Speaking"
                    else -> "Jarvis Standby"
                },
                color = when {
                    state.isJarvisListening || state.isSpeaking -> VgEmerald
                    else -> palette.secondary
                }
            )
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.primary.copy(alpha = 0.16f))
                        .clickable { showModelMenu = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.activeModel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = "Select Model",
                        tint = palette.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = showModelMenu,
                    onDismissRequest = { showModelMenu = false }
                ) {
                    state.availableModels.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (option.isLocal) "📱 ${option.label}" else "☁️ ${option.label} (${option.provider})"
                                )
                            },
                            onClick = {
                                viewModel.onIntent(ChatIntent.SelectModelOption(option))
                                showModelMenu = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    VgGlassCard(
                        modifier = Modifier.fillMaxWidth(0.88f),
                        borderColor = if (isUser) palette.primary.copy(alpha = 0.55f) else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    isUser && msg.isVoice -> "You (Voice)"
                                    isUser -> "You"
                                    else -> "VG Studio • ${state.activeVoiceName}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) palette.primary else palette.secondary
                            )
                            if (!isUser) {
                                IconButton(
                                    onClick = { viewModel.onIntent(ChatIntent.SpeakMessage(msg.content)) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Speak reply",
                                        tint = palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        if (state.attachedFileNames.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.attachedFileNames.forEach { fileName ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.accent.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(fileName, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove attachment",
                            tint = palette.accent,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { viewModel.onIntent(ChatIntent.RemoveAttachment(fileName)) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = RoundedCornerShape(24.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { attachLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AttachFile,
                    contentDescription = "Attach file",
                    tint = palette.accent
                )
            }
            IconButton(
                onClick = { viewModel.onIntent(ChatIntent.ToggleJarvisVoice) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.isJarvisListening) VgEmerald.copy(alpha = 0.25f)
                        else palette.secondary.copy(alpha = 0.20f)
                    )
            ) {
                Icon(
                    imageVector = if (state.isJarvisListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = "Jarvis Voice (Barge-in)",
                    tint = if (state.isJarvisListening) VgEmerald else palette.secondary
                )
            }
            if (state.isSpeaking) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = { viewModel.onIntent(ChatIntent.StopSpeaking) },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(VgCoral.copy(alpha = 0.22f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Interrupt / Stop",
                        tint = VgCoral,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            OutlinedTextField(
                value = state.inputText,
                onValueChange = { viewModel.onIntent(ChatIntent.UpdateInput(it)) },
                placeholder = { Text("Ask VG AI Studio...") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.primary),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = { viewModel.onIntent(ChatIntent.SendMessage) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = VgObsidian,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}
