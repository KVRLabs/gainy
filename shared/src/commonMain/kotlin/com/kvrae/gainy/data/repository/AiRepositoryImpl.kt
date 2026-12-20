package com.kvrae.gainy.data.repository

import com.kvrae.gainy.data.remote.GeminiApi
import com.kvrae.gainy.data.remote.GeminiContent
import com.kvrae.gainy.data.remote.GeminiPart
import com.kvrae.gainy.domain.model.ChatMessage
import com.kvrae.gainy.domain.model.MessageRole
import com.kvrae.gainy.domain.repository.AiRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AiRepositoryImpl(private val api: GeminiApi) : AiRepository {

    private val chatHistory = mutableListOf<ChatMessage>()

    override fun generateResponse(prompt: String): Flow<String> = flow {
        chatHistory.add(ChatMessage(content = prompt, role = MessageRole.USER))

        // Send the whole conversation so Gemini has context.
        val contents = chatHistory
            .filter { it.role != MessageRole.SYSTEM }
            .map { message ->
                GeminiContent(
                    role = if (message.role == MessageRole.USER) "user" else "model",
                    parts = listOf(GeminiPart(message.content))
                )
            }

        val responseText = api.generateContent(contents)
        chatHistory.add(ChatMessage(content = responseText, role = MessageRole.ASSISTANT))
        emit(responseText)
    }

    override fun getChatHistory(): List<ChatMessage> = chatHistory.toList()

    override fun clearChat() {
        chatHistory.clear()
    }

    override fun isModelAvailable(): Boolean = api.isConfigured
}
