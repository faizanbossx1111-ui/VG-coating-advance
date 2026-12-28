package com.vg.aistudio.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vg.aistudio.core.database.dao.ChatDao
import com.vg.aistudio.core.database.dao.LocalModelDao
import com.vg.aistudio.core.database.entity.ChatMessageEntity
import com.vg.aistudio.core.database.entity.ChatSessionEntity
import com.vg.aistudio.feature.chat.voice.VgVoiceEngine
import com.vg.aistudio.feature.chat.voice.VoiceConfig
import com.vg.aistudio.feature.chat.voice.VoiceLiveState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatModelOption(
    val id: String,
    val label: String,
    val provider: String,
    val isLocal: Boolean = false
)

data class ChatUiItem(
    val id: Long,
    val role: String,
    val content: String,
    val isVoice: Boolean = false
)

data class ChatState(
    val activeProvider: String = "Gemini",
    val activeModel: String = "Auto Best & Fastest",
    val availableModels: List<ChatModelOption> = defaultCloudModels,
    val inputText: String = "",
    val isJarvisListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val voiceLevel: Float = 0f,
    val activeVoiceName: String = "Jarvis Core",
    val attachedFileNames: List<String> = emptyList(),
    val messages: List<ChatUiItem> = listOf(
        ChatUiItem(
            id = 1,
            role = "assistant",
            content = "VG AI Studio ready. Tap the Jarvis mic for hands-free voice with barge-in interrupt, or attach any file using the clip icon."
        )
    )
) {
    companion object {
        val defaultCloudModels = listOf(
            ChatModelOption("auto", "Auto Best & Fastest", "Auto Router"),
            ChatModelOption("gemini-2.5-flash", "Gemini 2.5 Flash", "Gemini"),
            ChatModelOption("gemini-2.5-pro", "Gemini 2.5 Pro", "Gemini"),
            ChatModelOption("claude-sonnet-4-20250514", "Claude Sonnet 4", "Claude"),
            ChatModelOption("deepseek-reasoner", "DeepSeek R1", "DeepSeek"),
            ChatModelOption("gpt-4.1-mini", "GPT-4.1 Mini", "OpenAI"),
            ChatModelOption("openrouter/auto", "OpenRouter Auto", "OpenRouter"),
            ChatModelOption("custom", "Custom Endpoint", "Custom")
        )
    }
}

sealed interface ChatIntent {
    data class UpdateInput(val text: String) : ChatIntent
    data object SendMessage : ChatIntent
    data object ToggleJarvisVoice : ChatIntent
    data class SpeakMessage(val text: String) : ChatIntent
    data object StopSpeaking : ChatIntent
    data class SelectModelOption(val option: ChatModelOption) : ChatIntent
    data class AttachFileName(val name: String) : ChatIntent
    data class RemoveAttachment(val name: String) : ChatIntent
}

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatDao: ChatDao,
    private val localModelDao: LocalModelDao,
    private val voiceEngine: VgVoiceEngine
) : ViewModel() {

    private val _state = MutableStateFlow(ChatState())
    val state: StateFlow<ChatState> = _state.asStateFlow()

    val voiceConfig: StateFlow<VoiceConfig> = voiceEngine.config
    val voiceLiveState: StateFlow<VoiceLiveState> = voiceEngine.liveState

    private var currentSessionId: Long? = null

    init {
        viewModelScope.launch {
            localModelDao.observeModels().collect { localModels ->
                val localOptions = localModels.map { model ->
                    ChatModelOption(
                        id = "local::${model.id}",
                        label = if (model.isActive) "Local: ${model.name} (Active)" else "Local: ${model.name}",
                        provider = "Local",
                        isLocal = true
                    )
                }
                _state.update { it.copy(availableModels = ChatState.defaultCloudModels + localOptions) }
            }
        }
        viewModelScope.launch {
            voiceEngine.config.collect { cfg ->
                _state.update { it.copy(activeVoiceName = cfg.selectedProfile.displayName) }
            }
        }
        viewModelScope.launch {
            voiceEngine.liveState.collect { live ->
                _state.update {
                    it.copy(
                        isJarvisListening = live.isListening,
                        isSpeaking = live.isSpeaking,
                        voiceLevel = live.rmsLevel
                    )
                }
            }
        }
    }

    fun onIntent(intent: ChatIntent) {
        when (intent) {
            is ChatIntent.UpdateInput -> _state.update { it.copy(inputText = intent.text) }
            ChatIntent.ToggleJarvisVoice -> toggleJarvisVoice()
            is ChatIntent.SpeakMessage -> voiceEngine.speak(intent.text, force = true)
            ChatIntent.StopSpeaking -> voiceEngine.stopSpeakingOnly()
            is ChatIntent.SelectModelOption -> _state.update {
                it.copy(
                    activeProvider = intent.option.provider,
                    activeModel = intent.option.label
                )
            }
            is ChatIntent.AttachFileName -> _state.update {
                it.copy(attachedFileNames = (it.attachedFileNames + intent.name).distinct())
            }
            is ChatIntent.RemoveAttachment -> _state.update {
                it.copy(attachedFileNames = it.attachedFileNames - intent.name)
            }
            ChatIntent.SendMessage -> sendMessage(_state.value.inputText, fromVoice = false)
        }
    }

    private fun toggleJarvisVoice() {
        val live = voiceEngine.liveState.value
        if (live.isListening) {
            voiceEngine.stopListening()
        } else {
            // Barge-in: interrupts any active speech immediately and listens
            voiceEngine.startListening { spoken ->
                sendMessage(spoken, fromVoice = true)
            }
        }
    }

    private fun sendMessage(rawText: String, fromVoice: Boolean) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        val userItem = ChatUiItem(
            id = System.nanoTime(),
            role = "user",
            content = text,
            isVoice = fromVoice
        )
        val replyText = "[${_state.value.activeProvider} • ${_state.value.activeModel}] Received: \"$text\""
        val replyItem = ChatUiItem(
            id = System.nanoTime() + 1,
            role = "assistant",
            content = replyText
        )

        _state.update {
            it.copy(
                inputText = if (fromVoice) it.inputText else "",
                messages = it.messages + userItem + replyItem
            )
        }

        // Auto-speak reply if enabled or if the turn came from hands-free voice
        if (fromVoice || voiceEngine.config.value.autoSpeakReplies) {
            voiceEngine.speak(replyText)
        }

        viewModelScope.launch {
            val sessionId = currentSessionId ?: chatDao.insertSession(
                ChatSessionEntity(
                    title = text.take(40),
                    providerId = _state.value.activeProvider,
                    modelId = _state.value.activeModel
                )
            ).also { currentSessionId = it }

            chatDao.insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "user",
                    content = text,
                    isVoiceTranscript = fromVoice
                )
            )
        }
    }
}
