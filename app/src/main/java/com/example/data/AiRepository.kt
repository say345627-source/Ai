package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class AiRepository {
    private val TAG = "AiRepository"

    private val primaryModel: GenerativeModel? by lazy {
        try {
            Firebase.ai.generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.LOW
                    }
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize primary Gemini model", e)
            null
        }
    }

    private val fallbackModel: GenerativeModel? by lazy {
        try {
            Firebase.ai.generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.MINIMAL
                    }
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize fallback Gemini model", e)
            null
        }
    }

    /**
     * دالة منفصلة وواضحة للاتصال بالـ API الخارجي مدمجة مع دستور المساعد الطبي
     */
    suspend fun fetchApiResponse(prompt: String, length: ResponseLength): String? = withContext(Dispatchers.IO) {
        val rules = LocalAiEngine.assistantRules
        val lengthInstruction = if (length == ResponseLength.CONCISE) {
            " [الرجاء الرد بشكل مختصر ومركز ودون حشو زايد]."
        } else {
            " [الرجاء الرد بشكل مفصل ومعمق مع ذكر المصادر الموثوقة والخطوات]."
        }
        val fullPrompt = "$rules\n\nسؤال المستخدم: $prompt $lengthInstruction"

        try {
            val model = primaryModel ?: return@withContext null
            val response = withTimeout(20_000L) {
                model.generateContent(fullPrompt)
            }
            val text = response.text
            if (!text.isNullOrBlank()) return@withContext text
        } catch (e: Exception) {
            Log.w(TAG, "Primary API call failed", e)
        }

        try {
            val model = fallbackModel ?: return@withContext null
            val response = withTimeout(25_000L) {
                model.generateContent(fullPrompt)
            }
            val text = response.text
            if (!text.isNullOrBlank()) return@withContext text
        } catch (e: Exception) {
            Log.w(TAG, "Fallback API call failed", e)
        }

        return@withContext null
    }

    suspend fun getAiResponse(
        prompt: String,
        length: ResponseLength,
        aiMode: AiMode
    ): Result<String> = withContext(Dispatchers.IO) {
        if (aiMode == AiMode.LOCAL_DEMO_ONLY) {
            val localReply = LocalAiEngine.generateLocalResponse(prompt, length)
            return@withContext Result.success(localReply)
        }

        val apiResult = fetchApiResponse(prompt, length)
        if (!apiResult.isNullOrBlank()) {
            return@withContext Result.success(apiResult)
        }

        try {
            val localReply = LocalAiEngine.generateLocalResponse(prompt, length)
            return@withContext Result.success(
                localReply + "\n\n*(ملاحظة طبية: تم الاعتماد على محرك المعرفة المحلي نظراً لتعذر الاتصال بالخدمة السحابية)*"
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
