package com.kvrae.gainy.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Thin client for the Gemini REST API (generateContent). Replaces the Android-only
 * Google AI client SDK so the same code runs on Android and iOS.
 */
class GeminiApi(
    private val apiKey: String,
    private val model: String = DEFAULT_MODEL,
    private val client: HttpClient = defaultClient()
) {
    val isConfigured: Boolean get() = apiKey.isNotBlank()

    suspend fun generateContent(contents: List<GeminiContent>): String {
        val response = client.post("$BASE_URL/models/$model:generateContent") {
            header("x-goog-api-key", apiKey)
            contentType(ContentType.Application.Json)
            setBody(GenerateContentRequest(contents))
        }
        if (!response.status.isSuccess()) {
            throw GeminiException("Gemini request failed (${response.status.value}): ${response.bodyAsText()}")
        }
        val body = response.body<GenerateContentResponse>()
        return body.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.mapNotNull { it.text }
            ?.joinToString("")
            ?.takeIf { it.isNotBlank() }
            ?: "No response from AI."
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"

        fun defaultClient(): HttpClient = HttpClient {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true; explicitNulls = false })
            }
        }
    }
}

class GeminiException(message: String) : Exception(message)

@Serializable
data class GeminiContent(val role: String, val parts: List<GeminiPart>)

@Serializable
data class GeminiPart(val text: String? = null)

@Serializable
private data class GenerateContentRequest(val contents: List<GeminiContent>)

@Serializable
private data class GenerateContentResponse(val candidates: List<Candidate> = emptyList()) {
    @Serializable
    data class Candidate(val content: GeminiContent? = null)
}
