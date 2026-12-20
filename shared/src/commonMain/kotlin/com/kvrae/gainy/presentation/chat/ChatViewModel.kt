package com.kvrae.gainy.presentation.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.domain.model.ChatUiState
import com.kvrae.gainy.domain.repository.AiRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ChatViewModel(private val repository: AiRepository) : ViewModel() {
    var uiState by mutableStateOf(ChatUiState(isModelLoaded = repository.isModelAvailable()))
        private set

    fun sendMessage(content: String) {
        if (content.isBlank()) return

        viewModelScope.launch {
            uiState = uiState.copy(isGenerating = true, error = null)
            
            repository.generateResponse(content)
                .catch { e ->
                    uiState = uiState.copy(
                        messages = repository.getChatHistory(),
                        isGenerating = false,
                        error = e.message
                    )
                }
                .collect { response ->
                    uiState = uiState.copy(
                        messages = repository.getChatHistory(),
                        isGenerating = false
                    )
                }
        }
    }

    fun clearChat() {
        repository.clearChat()
        uiState = uiState.copy(messages = emptyList())
    }

    fun refreshState() {
        uiState = uiState.copy(
            messages = repository.getChatHistory(),
            isModelLoaded = repository.isModelAvailable()
        )
    }
}
