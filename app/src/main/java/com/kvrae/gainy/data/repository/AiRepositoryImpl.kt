package com.kvrae.gainy.data.repository

import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.kvrae.gainy.BuildConfig
import com.kvrae.gainy.domain.model.ChatMessage
import com.kvrae.gainy.domain.model.MessageRole
import com.kvrae.gainy.domain.repository.AiRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

                                                                                                                                          class AiRepositoryImpl(apiKey: String = BuildConfig.GEMINI_API_KEY) : AiRepository {
    private val generativeModel = GenerativeModel(
        modelName = "gemini-1.5-flash",
        apiKey = apiKey
    )
    
    private val chatHistory = mutableListOf<ChatMessage>()

    override fun generateResponse(prompt: String): Flow<String> = flow {
        chatHistory.add(ChatMessage(content = prompt, role = MessageRole.USER))
        
        try {
            // Convert our chat history to Gemini's format
            val history = chatHistory.dropLast(1).map { message ->
                content(role = if (message.role == MessageRole.USER) "user" else "model") {
                    text(message.content)
                }
            }
            
            val chat = generativeModel.startChat(history)
            val response = chat.sendMessage(prompt)
            val responseText = response.text ?: "No response from AI."
            
            chatHistory.add(ChatMessage(content = responseText, role = MessageRole.ASSISTANT))
            emit(responseText)
        } catch (e: Exception) {
            emit("Error: ${e.message}")
        }
    }

    override fun getChatHistory(): List<ChatMessage> = chatHistory.toList()

    override fun clearChat() {
        chatHistory.clear()
    }

    override fun isModelAvailable(): Boolean {
        return generativeModel.apiKey.isNotBlank()
    }
}
