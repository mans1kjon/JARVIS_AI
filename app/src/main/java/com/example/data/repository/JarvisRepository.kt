package com.example.data.repository

import com.example.data.ai.AiAssistantClient
import com.example.data.local.MessageDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.ChatMessage
import com.example.domain.model.ResponseStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class JarvisRepository(
    private val messageDao: MessageDao,
    private val aiClient: AiAssistantClient
) {
    val messagesFlow: Flow<List<ChatMessage>> =
        messageDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun saveMessage(message: ChatMessage): Long =
        messageDao.insert(message.toEntity())

    suspend fun clearHistory() = messageDao.clearAll()

    suspend fun deleteMessage(id: Long) = messageDao.deleteById(id)

    suspend fun streamAiReply(
        prompt: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        style: ResponseStyle,
        onChunk: (String) -> Unit
    ): String = aiClient.streamReply(
        prompt = prompt,
        history = history,
        language = language,
        style = style,
        onChunk = onChunk
    )
}
