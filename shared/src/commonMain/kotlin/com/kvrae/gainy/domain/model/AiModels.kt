package com.kvrae.gainy.domain.model

import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.core.randomId

data class ChatMessage(
    val id: String = randomId(),
    val content: String,
    val role: MessageRole,
    val timestamp: Long = currentTimeMillis()
)

enum class MessageRole {
    USER, ASSISTANT, SYSTEM
}

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val error: String? = null,
    val isModelLoaded: Boolean = false
)
