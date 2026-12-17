package com.example.data

import java.util.UUID

enum class Sender {
    USER, ASSISTANT
}

enum class ResponseLength {
    CONCISE, DETAILED
}

enum class AiMode {
    CLOUD_GEMINI_WITH_FALLBACK,
    LOCAL_DEMO_ONLY
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: Sender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)
