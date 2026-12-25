package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageSender

@Entity(tableName = "jarvis_messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sender: String,
    val text: String,
    val timestamp: Long,
    val isError: Boolean = false
)

fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    sender = if (sender == MessageSender.USER.name) MessageSender.USER else MessageSender.ASSISTANT,
    text = text,
    timestamp = timestamp,
    isStreaming = false,
    isError = isError
)

fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
    id = id,
    sender = sender.name,
    text = text,
    timestamp = timestamp,
    isError = isError
)
