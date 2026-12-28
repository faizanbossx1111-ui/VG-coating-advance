package com.vg.aistudio.feature.chat.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.vg.aistudio.core.security.SecureVault
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Unified Dual-Mode Voice Engine combining:
 * - Android TextToSpeech with 5 tuned voice profiles + automatic fallback
 * - Android SpeechRecognizer for Hands-Free Live Mode with barge-in interrupt
 */
@Singleton
class VgVoiceEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val secureVault: SecureVault
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var transcriptCallback: ((String) -> Unit)? = null

    private val _config = MutableStateFlow(loadSavedConfig())
    val config: StateFlow<VoiceConfig> = _config.asStateFlow()

    private val _liveState = MutableStateFlow(VoiceLiveState())
    val liveState: StateFlow<VoiceLiveState> = _liveState.asStateFlow()

    init {
        initTts()
    }

    private fun loadSavedConfig(): VoiceConfig {
        val profile = secureVault.getSecret(KEY_PROFILE)
            ?.let { name -> VoiceProfile.entries.firstOrNull { it.name == name } }
            ?: VoiceProfile.JARVIS_CORE
        val lang = secureVault.getSecret(KEY_LANGUAGE)
            ?.let { name -> VoiceLanguage.entries.firstOrNull { it.name == name } }
            ?: VoiceLanguage.AUTO
        val pitch = secureVault.getSecret(KEY_PITCH)?.toFloatOrNull() ?: profile.defaultPitch
        val rate = secureVault.getSecret(KEY_RATE)?.toFloatOrNull() ?: profile.defaultRate
        val autoSpeak = secureVault.getSecret(KEY_AUTO_SPEAK)?.toBooleanStrictOrNull() ?: true
        val handsFree = secureVault.getSecret(KEY_HANDS_FREE)?.toBooleanStrictOrNull() ?: false

        return VoiceConfig(
            selectedProfile = profile,
            pitch = pitch.coerceIn(0.5f, 2.0f),
            speechRate = rate.coerceIn(0.5f, 2.0f),
            language = lang,
            autoSpeakReplies = autoSpeak,
            handsFreeLiveMode = handsFree
        )
    }

    private fun saveConfig(cfg: VoiceConfig) {
        secureVault.putSecret(KEY_PROFILE, cfg.selectedProfile.name)
        secureVault.putSecret(KEY_LANGUAGE, cfg.language.name)
        secureVault.putSecret(KEY_PITCH, cfg.pitch.toString())
        secureVault.putSecret(KEY_RATE, cfg.speechRate.toString())
        secureVault.putSecret(KEY_AUTO_SPEAK, cfg.autoSpeakReplies.toString())
        secureVault.putSecret(KEY_HANDS_FREE, cfg.handsFreeLiveMode.toString())
    }

    private fun initTts() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val installed = tts?.voices
                    ?.sortedBy { it.name }
                    ?.map { v ->
                        InstalledVoiceInfo(
                            name = v.name,
                            locale = v.locale?.toLanguageTag() ?: "default",
                            isNetworkRequired = v.isNetworkConnectionRequired
                        )
                    }.orEmpty()

                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _liveState.update { it.copy(isSpeaking = true, rmsLevel = 0.72f) }
                    }

                    override fun onDone(utteranceId: String?) {
                        _liveState.update { it.copy(isSpeaking = false, rmsLevel = 0f) }
                        if (_config.value.handsFreeLiveMode && transcriptCallback != null) {
                            mainHandler.post { startListening(transcriptCallback!!) }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _liveState.update { it.copy(isSpeaking = false, rmsLevel = 0f) }
                    }
                })

                _liveState.update {
                    it.copy(
                        isTtsReady = true,
                        installedVoices = installed,
                        statusMessage = "TTS Ready (${installed.size} installed voices)"
                    )
                }
                applyProfileToTts(_config.value)
            } else {
                _liveState.update {
                    it.copy(
                        isTtsReady = false,
                        statusMessage = "TTS engine unavailable on this device"
                    )
                }
            }
        }
    }

    fun selectProfile(profile: VoiceProfile) {
        val updated = _config.value.copy(
            selectedProfile = profile,
            pitch = profile.defaultPitch,
            speechRate = profile.defaultRate
        )
        _config.value = updated
        saveConfig(updated)
        applyProfileToTts(updated)
    }

    fun setPitch(pitch: Float) {
        val updated = _config.value.copy(pitch = pitch.coerceIn(0.5f, 2.0f))
        _config.value = updated
        saveConfig(updated)
        tts?.setPitch(updated.pitch)
    }

    fun setSpeechRate(rate: Float) {
        val updated = _config.value.copy(speechRate = rate.coerceIn(0.5f, 2.0f))
        _config.value = updated
        saveConfig(updated)
        tts?.setSpeechRate(updated.speechRate)
    }

    fun setLanguage(language: VoiceLanguage) {
        val updated = _config.value.copy(language = language)
        _config.value = updated
        saveConfig(updated)
        applyProfileToTts(updated)
    }

    fun setAutoSpeakReplies(enabled: Boolean) {
        val updated = _config.value.copy(autoSpeakReplies = enabled)
        _config.value = updated
        saveConfig(updated)
    }

    fun setHandsFreeLiveMode(enabled: Boolean) {
        val updated = _config.value.copy(handsFreeLiveMode = enabled)
        _config.value = updated
        saveConfig(updated)
        if (!enabled) stopListening()
    }

    private fun applyProfileToTts(cfg: VoiceConfig) {
        val engine = tts ?: return
        engine.setPitch(cfg.pitch)
        engine.setSpeechRate(cfg.speechRate)

        val targetLocale = when (cfg.language) {
            VoiceLanguage.AUTO -> Locale.getDefault()
            else -> Locale.forLanguageTag(cfg.language.localeTag)
        }
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.ENGLISH)
        }

        val matchingVoice = findBestVoice(engine.voices, cfg.selectedProfile, targetLocale)
        if (matchingVoice != null) {
            engine.voice = matchingVoice
            _liveState.update { it.copy(activeVoiceName = matchingVoice.name) }
        } else {
            _liveState.update {
                it.copy(
                    activeVoiceName = "Fallback (${targetLocale.toLanguageTag()})",
                    statusMessage = "Exact voice pack not installed — tuned fallback active"
                )
            }
        }
    }

    private fun findBestVoice(
        voices: Set<Voice>?,
        profile: VoiceProfile,
        locale: Locale
    ): Voice? {
        if (voices.isNullOrEmpty()) return null
        val localeTag = locale.language.lowercase()
        return voices
            .filter { !it.isNetworkConnectionRequired }
            .maxByOrNull { voice ->
                val lowerName = voice.name.lowercase()
                val localeBonus = if (voice.locale?.language?.lowercase() == localeTag) 20 else 0
                val keywordScore = profile.preferredKeywords.count { it in lowerName } * 10
                localeBonus + keywordScore
            } ?: voices.firstOrNull()
    }

    fun speak(text: String, force: Boolean = false) {
        if (text.isBlank()) return
        if (!force && !_config.value.autoSpeakReplies) return
        val engine = tts ?: return

        // Stop active recognition gracefully during playback unless user barges in
        applyProfileToTts(_config.value)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun testVoice() {
        val profile = _config.value.selectedProfile
        val sample = when (_config.value.language) {
            VoiceLanguage.HINDI -> "नमस्ते, मैं ${profile.displayName} हूँ। आपका VG AI Studio तैयार है।"
            VoiceLanguage.HINGLISH -> "Hello! Main ${profile.displayName} hoon. VG AI Studio voice system ready hai."
            else -> "Hello, I am ${profile.displayName}. VG AI Studio voice engine is online and calibrated."
        }
        speak(sample, force = true)
    }

    fun stopAll() {
        tts?.stop()
        stopListening()
        _liveState.update { it.copy(isSpeaking = false, isListening = false, rmsLevel = 0f) }
    }

    fun stopSpeakingOnly() {
        tts?.stop()
        _liveState.update { it.copy(isSpeaking = false, rmsLevel = 0f) }
    }

    fun startListening(onTranscript: (String) -> Unit) {
        transcriptCallback = onTranscript
        // Barge-in / Interrupt: immediately halt TTS when the user starts speaking
        if (_liveState.value.isSpeaking) {
            stopSpeakingOnly()
        }

        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _liveState.update {
                    it.copy(
                        isListening = false,
                        statusMessage = "Speech recognition service not available on this device"
                    )
                }
                return@post
            }

            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _liveState.update { it.copy(isListening = true, statusMessage = "Listening...") }
                        }

                        override fun onBeginningOfSpeech() {
                            if (_liveState.value.isSpeaking) stopSpeakingOnly()
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                            _liveState.update { it.copy(rmsLevel = normalized) }
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit
                        override fun onEndOfSpeech() {
                            _liveState.update { it.copy(isListening = false, rmsLevel = 0f) }
                        }

                        override fun onError(error: Int) {
                            _liveState.update {
                                it.copy(
                                    isListening = false,
                                    rmsLevel = 0f,
                                    statusMessage = "Mic paused (code $error)"
                                )
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            val spoken = results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                            _liveState.update {
                                it.copy(
                                    isListening = false,
                                    rmsLevel = 0f,
                                    lastTranscript = spoken
                                )
                            }
                            if (!spoken.isNullOrBlank()) {
                                transcriptCallback?.invoke(spoken)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) = Unit
                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }
            }

            val langTag = when (_config.value.language) {
                VoiceLanguage.AUTO -> Locale.getDefault().toLanguageTag()
                else -> _config.value.language.localeTag
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            runCatching { speechRecognizer?.startListening(intent) }
                .onFailure { ex ->
                    _liveState.update {
                        it.copy(isListening = false, statusMessage = ex.message ?: "Mic start failed")
                    }
                }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _liveState.update { it.copy(isListening = false, rmsLevel = 0f) }
        }
    }

    companion object {
        private const val KEY_PROFILE = "voice_profile_id"
        private const val KEY_LANGUAGE = "voice_language_id"
        private const val KEY_PITCH = "voice_pitch"
        private const val KEY_RATE = "voice_speech_rate"
        private const val KEY_AUTO_SPEAK = "voice_auto_speak"
        private const val KEY_HANDS_FREE = "voice_hands_free_live"
    }
}
