package com.nammapustaka.utils

import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeminiService {
    private val generativeModel = GenerativeModel(
        modelName = "gemini-1.5-flash",
        apiKey = Constants.GEMINI_API_KEY
    )

    suspend fun generateBookSummary(title: String, author: String): String? = withContext(Dispatchers.IO) {
        if (Constants.GEMINI_API_KEY == "YOUR_GEMINI_API_KEY") {
            return@withContext "API Key not configured. Please add your Gemini API key in Constants.kt"
        }
        
        try {
            val prompt = String.format(Constants.SUMMARY_PROMPT, title, author)
            val response = generativeModel.generateContent(prompt)
            response.text
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun getAiAssistance(title: String, author: String): Triple<String, String, String>? = withContext(Dispatchers.IO) {
        if (Constants.GEMINI_API_KEY == "YOUR_GEMINI_API_KEY") return@withContext null
        
        try {
            val prompt = String.format(Constants.AI_ASSISTANT_PROMPT, title, author)
            val response = generativeModel.generateContent(prompt)
            val parts = response.text?.split("|") ?: return@withContext null
            if (parts.size >= 3) {
                Triple(parts[0].trim(), parts[1].trim(), parts[2].trim())
            } else null
        } catch (e: Exception) {
            null
        }
    }
}
