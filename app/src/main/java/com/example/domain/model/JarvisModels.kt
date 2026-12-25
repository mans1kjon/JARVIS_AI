package com.example.domain.model

enum class AppLanguage(val code: String, val localeTag: String, val displayName: String) {
    ENGLISH("en", "en-US", "English"),
    RUSSIAN("ru", "ru-RU", "Русский");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ResponseStyle(val id: String) {
    CONCISE("concise"),
    BALANCED("balanced"),
    DETAILED("detailed");

    companion object {
        fun fromId(id: String?): ResponseStyle =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class JarvisStatus {
    ONLINE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

enum class MessageSender {
    USER,
    ASSISTANT
}

enum class AppScreen {
    HOME,
    SETTINGS
}

data class ChatMessage(
    val id: Long = 0L,
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

data class JarvisSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val autoSpeak: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 0.92f,
    val responseStyle: ResponseStyle = ResponseStyle.BALANCED,
    val hapticFeedback: Boolean = true
)

data class JarvisUiState(
    val status: JarvisStatus = JarvisStatus.ONLINE,
    val statusDetail: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val streamingText: String = "",
    val partialTranscript: String = "",
    val inputText: String = "",
    val audioLevel: Float = 0f,
    val settings: JarvisSettings = JarvisSettings(),
    val isSpeechAvailable: Boolean = true,
    val isTtsReady: Boolean = false,
    val speakingMessageId: Long? = null,
    val lastErrorMessage: String? = null,
    val currentScreen: AppScreen = AppScreen.HOME,
    val coreExpanded: Boolean = true
)
