package com.kvrae.gainy.domain.repository

import com.kvrae.gainy.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

interface AiRepository {
    fun generateResponse(prompt: String): Flow<String>
    fun getChatHistory(): List<ChatMessage>
    fun clearChat()
    fun isModelAvailable(): Boolean
}
