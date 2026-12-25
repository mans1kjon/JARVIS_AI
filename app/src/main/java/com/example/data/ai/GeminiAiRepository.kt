package com.example.data.ai

import android.util.Log
import com.example.core.localization.buildSystemPrompt
import com.example.domain.model.AppLanguage
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageSender
import com.example.domain.model.ResponseStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_MESSAGES = 20

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

interface AiAssistantClient {
    suspend fun streamReply(
        prompt: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        style: ResponseStyle,
        onChunk: (accumulatedText: String) -> Unit
    ): String
}

/**
 * Uses Firebase AI Logic with App Check attestation — zero API keys bundled in the app.
 * Pairs gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to gemini-3.5-flash-lite
 * (ThinkingLevel.MINIMAL) on transient timeouts, 429 quota, or 503/504 overload errors.
 */
class GeminiAiRepository : AiAssistantClient {

    private data class ModelConfigKey(val language: AppLanguage, val style: ResponseStyle)

    private data class ModelPair(
        val primary: GenerativeModel,
        val fallback: GenerativeModel
    )

    private val modelCache = mutableMapOf<ModelConfigKey, ModelPair>()

    private fun getOrCreateModelPair(language: AppLanguage, style: ResponseStyle): ModelPair {
        val key = ModelConfigKey(language, style)
        return modelCache.getOrPut(key) {
            val sysInstruction = content { text(buildSystemPrompt(language, style)) }
            ModelPair(
                primary = createModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysInstruction),
                fallback = createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysInstruction)
            )
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun buildHistoryContent(history: List<ChatMessage>): List<Content> {
        return history
            .asSequence()
            .filter { !it.isError && it.text.isNotBlank() }
            .toList()
            .takeLast(MAX_HISTORY_MESSAGES)
            .map { msg ->
                val role = if (msg.sender == MessageSender.USER) "user" else "model"
                content(role) { text(msg.text) }
            }
    }

    override suspend fun streamReply(
        prompt: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        style: ResponseStyle,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val pair = getOrCreateModelPair(language, style)
        val chatHistory = buildHistoryContent(history)

        return runWithFallback(pair.primary, pair.fallback) { model ->
            val accumulated = StringBuilder()
            val chat = model.startChat(history = chatHistory)
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
