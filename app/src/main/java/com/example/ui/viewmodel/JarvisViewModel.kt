package com.example.ui.viewmodel

import android.speech.SpeechRecognizer
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.localization.jarvisStringsFor
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.JarvisRepository
import com.example.data.speech.VoiceManager
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppScreen
import com.example.domain.model.ChatMessage
import com.example.domain.model.JarvisSettings
import com.example.domain.model.JarvisStatus
import com.example.domain.model.JarvisUiState
import com.example.domain.model.MessageSender
import com.example.domain.model.ResponseStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"

class JarvisViewModel(
    private val jarvisRepository: JarvisRepository,
    private val settingsRepository: SettingsRepository,
    private val voiceManager: VoiceManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        JarvisUiState(isSpeechAvailable = voiceManager.isSpeechRecognitionAvailable)
    )
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var lastFailedPrompt: String? = null

    init {
        bindVoiceCallbacks()
        observeMessages()
        observeSettings()
    }

    private fun bindVoiceCallbacks() {
        voiceManager.onListeningStarted = {
            _uiState.update { state ->
                val strings = jarvisStringsFor(state.settings.language)
                state.copy(
                    status = JarvisStatus.LISTENING,
                    statusDetail = strings.subtitleListeningHint,
                    partialTranscript = "",
                    lastErrorMessage = null
                )
            }
        }

        voiceManager.onPartialResult = { partial ->
            _uiState.update { state ->
                state.copy(
                    partialTranscript = partial,
                    statusDetail = partial
                )
            }
        }

        voiceManager.onFinalResult = { transcript ->
            _uiState.update { state ->
                state.copy(
                    partialTranscript = "",
                    inputText = ""
                )
            }
            sendMessage(transcript)
        }

        voiceManager.onAudioLevelChanged = { level ->
            _uiState.update { it.copy(audioLevel = level) }
        }

        voiceManager.onSpeechError = { errorCode ->
            val currentLang = _uiState.value.settings.language
            val strings = jarvisStringsFor(currentLang)
            val message = when (errorCode) {
                VoiceManager.ERROR_RECOGNIZER_UNAVAILABLE -> strings.speechUnavailable
                SpeechRecognizer.ERROR_NO_MATCH -> strings.speechNoMatch
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> strings.speechTimeout
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> strings.speechNetworkError
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> strings.micPermissionRequired
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> null
                else -> strings.speechGenericError
            }
            if (message != null) {
                _uiState.update { state ->
                    state.copy(
                        status = JarvisStatus.ERROR,
                        statusDetail = message,
                        lastErrorMessage = message,
                        partialTranscript = "",
                        audioLevel = 0f
                    )
                }
            }
        }

        voiceManager.onListeningEnded = {
            _uiState.update { state ->
                if (state.status == JarvisStatus.LISTENING) {
                    state.copy(
                        status = JarvisStatus.ONLINE,
                        statusDetail = "",
                        partialTranscript = "",
                        audioLevel = 0f
                    )
                } else {
                    state.copy(audioLevel = 0f)
                }
            }
        }

        voiceManager.onTtsReadyChanged = { ready ->
            _uiState.update { it.copy(isTtsReady = ready) }
        }

        voiceManager.onSpeakingStateChanged = { isSpeaking, utteranceTag ->
            _uiState.update { state ->
                val messageId = if (isSpeaking) utteranceTag?.toLongOrNull() else null
                val nextStatus = when {
                    isSpeaking -> JarvisStatus.SPEAKING
                    state.status == JarvisStatus.SPEAKING -> JarvisStatus.ONLINE
                    else -> state.status
                }
                state.copy(
                    status = nextStatus,
                    speakingMessageId = messageId,
                    statusDetail = if (isSpeaking) {
                        jarvisStringsFor(state.settings.language).subtitleTransmittingVoice
                    } else if (state.status == JarvisStatus.SPEAKING) {
                        ""
                    } else {
                        state.statusDetail
                    }
                )
            }
        }
    }

    private fun observeMessages() {
        viewModelScope.launch {
            jarvisRepository.messagesFlow.collect { history ->
                _uiState.update { state ->
                    state.copy(
                        messages = history,
                        coreExpanded = if (history.isEmpty()) true else state.coreExpanded
                    )
                }
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                voiceManager.updateVoiceSettings(
                    language = settings.language,
                    rate = settings.speechRate,
                    pitch = settings.speechPitch
                )
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    fun onInputTextChanged(value: String) {
        _uiState.update { it.copy(inputText = value) }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun toggleCoreExpanded() {
        _uiState.update { it.copy(coreExpanded = !it.coreExpanded) }
    }

    fun sendCurrentInput() {
        val prompt = _uiState.value.inputText.trim()
        if (prompt.isBlank()) return
        _uiState.update { it.copy(inputText = "") }
        sendMessage(prompt)
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank()) return
        if (_uiState.value.status == JarvisStatus.PROCESSING) return

        voiceManager.cancelListening()
        voiceManager.stopSpeaking()

        val settings = _uiState.value.settings
        val strings = jarvisStringsFor(settings.language)
        val historySnapshot = _uiState.value.messages

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    status = JarvisStatus.PROCESSING,
                    statusDetail = strings.subtitleAnalyzing,
                    streamingText = "",
                    lastErrorMessage = null,
                    coreExpanded = false
                )
            }

            try {
                jarvisRepository.saveMessage(
                    ChatMessage(sender = MessageSender.USER, text = prompt)
                )

                val fullReply = jarvisRepository.streamAiReply(
                    prompt = prompt,
                    history = historySnapshot,
                    language = settings.language,
                    style = settings.responseStyle,
                    onChunk = { accumulated ->
                        _uiState.update { state ->
                            state.copy(streamingText = accumulated)
                        }
                    }
                )

                if (fullReply.isNotBlank()) {
                    lastFailedPrompt = null
                    val savedId = jarvisRepository.saveMessage(
                        ChatMessage(sender = MessageSender.ASSISTANT, text = fullReply)
                    )
                    _uiState.update {
                        it.copy(
                            status = JarvisStatus.ONLINE,
                            statusDetail = "",
                            streamingText = "",
                            lastErrorMessage = null
                        )
                    }
                    if (settings.autoSpeak) {
                        voiceManager.speak(fullReply, utteranceTag = savedId.toString())
                    }
                } else {
                    lastFailedPrompt = prompt
                    val err = strings.aiEmptyResponse
                    jarvisRepository.saveMessage(
                        ChatMessage(sender = MessageSender.ASSISTANT, text = err, isError = true)
                    )
                    _uiState.update {
                        it.copy(
                            status = JarvisStatus.ERROR,
                            statusDetail = err,
                            streamingText = "",
                            lastErrorMessage = err
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini streaming timed out", e)
                lastFailedPrompt = prompt
                val err = strings.aiTimeoutError
                jarvisRepository.saveMessage(
                    ChatMessage(sender = MessageSender.ASSISTANT, text = err, isError = true)
                )
                _uiState.update {
                    it.copy(
                        status = JarvisStatus.ERROR,
                        statusDetail = err,
                        streamingText = "",
                        lastErrorMessage = err
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update {
                    it.copy(
                        status = JarvisStatus.ONLINE,
                        statusDetail = "",
                        streamingText = ""
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini AI request failed", e)
                lastFailedPrompt = prompt
                val err = e.localizedMessage?.takeIf { it.isNotBlank() } ?: strings.aiGenericError
                jarvisRepository.saveMessage(
                    ChatMessage(sender = MessageSender.ASSISTANT, text = err, isError = true)
                )
                _uiState.update {
                    it.copy(
                        status = JarvisStatus.ERROR,
                        statusDetail = err,
                        streamingText = "",
                        lastErrorMessage = err
                    )
                }
            }
        }
    }

    fun retryLastPrompt() {
        val retryPrompt = lastFailedPrompt ?: _uiState.value.messages
            .lastOrNull { it.sender == MessageSender.USER }?.text ?: return
        sendMessage(retryPrompt)
    }

    fun stopActiveAction() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        voiceManager.cancelListening()
        voiceManager.stopSpeaking()
        _uiState.update {
            it.copy(
                status = JarvisStatus.ONLINE,
                statusDetail = "",
                streamingText = "",
                partialTranscript = "",
                audioLevel = 0f,
                speakingMessageId = null
            )
        }
    }

    fun toggleListening() {
        when (_uiState.value.status) {
            JarvisStatus.LISTENING -> voiceManager.stopListening()
            JarvisStatus.PROCESSING -> stopActiveAction()
            JarvisStatus.SPEAKING -> {
                voiceManager.stopSpeaking()
                voiceManager.startListening(_uiState.value.settings.language)
            }
            else -> voiceManager.startListening(_uiState.value.settings.language)
        }
    }

    fun onMicPermissionDenied() {
        val message = jarvisStringsFor(_uiState.value.settings.language).micPermissionRequired
        _uiState.update {
            it.copy(
                status = JarvisStatus.ERROR,
                statusDetail = message,
                lastErrorMessage = message
            )
        }
    }

    fun dismissErrorStatus() {
        _uiState.update { state ->
            if (state.status == JarvisStatus.ERROR) {
                state.copy(status = JarvisStatus.ONLINE, statusDetail = "", lastErrorMessage = null)
            } else {
                state
            }
        }
    }

    fun speakMessage(message: ChatMessage) {
        if (_uiState.value.speakingMessageId == message.id) {
            voiceManager.stopSpeaking()
        } else {
            voiceManager.speak(message.text, utteranceTag = message.id.toString())
        }
    }

    fun testVoice() {
        val sample = jarvisStringsFor(_uiState.value.settings.language).testVoiceSample
        voiceManager.speak(sample, utteranceTag = "voice_test")
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepository.setLanguage(language) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        if (!enabled) voiceManager.stopSpeaking()
        viewModelScope.launch { settingsRepository.setAutoSpeak(enabled) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { settingsRepository.setSpeechRate(rate) }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch { settingsRepository.setSpeechPitch(pitch) }
    }

    fun setResponseStyle(style: ResponseStyle) {
        viewModelScope.launch { settingsRepository.setResponseStyle(style) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticFeedback(enabled) }
    }

    fun clearHistory() {
        stopActiveAction()
        viewModelScope.launch {
            jarvisRepository.clearHistory()
            lastFailedPrompt = null
            _uiState.update {
                it.copy(
                    status = JarvisStatus.ONLINE,
                    statusDetail = "",
                    lastErrorMessage = null,
                    coreExpanded = true
                )
            }
        }
    }

    override fun onCleared() {
        activeGenerationJob?.cancel()
        voiceManager.release()
        super.onCleared()
    }

    class Factory(
        private val jarvisRepository: JarvisRepository,
        private val settingsRepository: SettingsRepository,
        private val voiceManager: VoiceManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JarvisViewModel(jarvisRepository, settingsRepository, voiceManager) as T
        }
    }
}
