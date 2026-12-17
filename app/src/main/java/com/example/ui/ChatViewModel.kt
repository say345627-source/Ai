package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiMode
import com.example.data.AiRepository
import com.example.data.ChatMessage
import com.example.data.ResponseLength
import com.example.data.Sender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val aiRepository = AiRepository()
    private val prefs = application.getSharedPreferences("ai_chat_prefs", Context.MODE_PRIVATE)

    private val _messages = MutableStateFlow<List<ChatMessage>>(loadSavedMessages())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _responseLength = MutableStateFlow(ResponseLength.CONCISE)
    val responseLength: StateFlow<ResponseLength> = _responseLength.asStateFlow()

    private val _aiMode = MutableStateFlow(AiMode.CLOUD_GEMINI_WITH_FALLBACK)
    val aiMode: StateFlow<AiMode> = _aiMode.asStateFlow()

    fun setResponseLength(length: ResponseLength) {
        _responseLength.value = length
    }

    fun setAiMode(mode: AiMode) {
        _aiMode.value = mode
    }

    fun clearChat() {
        val initialMessage = ChatMessage(
            sender = Sender.ASSISTANT,
            text = "مرحباً بك في المساعد الطبي الذكي. تم مسح المحادثة. كيف يمكنني مساعدتك صحياً اليوم؟"
        )
        _messages.value = listOf(initialMessage)
        saveMessagesToPrefs(listOf(initialMessage))
    }

    fun sendMessage(text: String) {
        if (text.isBlank() || _isLoading.value) return

        val userMessage = ChatMessage(sender = Sender.USER, text = text.trim())
        _messages.update { current ->
            val updated = current + userMessage
            saveMessagesToPrefs(updated)
            updated
        }
        _isLoading.value = true

        viewModelScope.launch {
            val result = aiRepository.getAiResponse(
                prompt = text,
                length = _responseLength.value,
                aiMode = _aiMode.value
            )

            _isLoading.value = false
            result.fold(
                onSuccess = { reply ->
                    val assistantMessage = ChatMessage(sender = Sender.ASSISTANT, text = reply)
                    _messages.update { current ->
                        val updated = current + assistantMessage
                        saveMessagesToPrefs(updated)
                        updated
                    }
                },
                onFailure = { error ->
                    val errorMessage = ChatMessage(
                        sender = Sender.ASSISTANT,
                        text = "عذراً، حدث خطأ أثناء معالجة الطلب الطبي: ${error.localizedMessage ?: "خطأ غير معروف"}",
                        isError = true
                    )
                    _messages.update { current ->
                        val updated = current + errorMessage
                        saveMessagesToPrefs(updated)
                        updated
                    }
                }
            )
        }
    }

    private fun loadSavedMessages(): List<ChatMessage> {
        val jsonString = prefs.getString("saved_messages", null) ?: return listOf(
            ChatMessage(
                sender = Sender.ASSISTANT,
                text = "مرحباً بك في المساعد الطبي الذكي (حسب دستور المساعد). اطرح استفسارك الطبي وسأساعدك بإجابة دقيقة ومنظمة."
            )
        )
        try {
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<ChatMessage>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val senderName = obj.getString("sender")
                val sender = if (senderName == "USER") Sender.USER else Sender.ASSISTANT
                val text = obj.getString("text")
                val timestamp = obj.getLong("timestamp")
                val isError = obj.optBoolean("isError", false)
                list.add(ChatMessage(sender = sender, text = text, timestamp = timestamp, isError = isError))
            }
            if (list.isNotEmpty()) return list
        } catch (e: Exception) {
            // fallback
        }
        return listOf(
            ChatMessage(
                sender = Sender.ASSISTANT,
                text = "مرحباً بك في المساعد الطبي الذكي. اطرح استفسارك الطبي وسأساعدك بإجابة دقيقة ومنظمة."
            )
        )
    }

    private fun saveMessagesToPrefs(list: List<ChatMessage>) {
        try {
            val jsonArray = JSONArray()
            for (msg in list) {
                val obj = JSONObject().apply {
                    put("sender", msg.sender.name)
                    put("text", msg.text)
                    put("timestamp", msg.timestamp)
                    put("isError", msg.isError)
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString("saved_messages", jsonArray.toString()).apply()
        } catch (e: Exception) {
            // ignore
        }
    }
}
