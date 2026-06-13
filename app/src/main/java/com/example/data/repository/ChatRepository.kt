package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GenerationConfig
import com.example.data.api.InlineData
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.database.ChatDao
import com.example.data.database.ChatMessage
import com.example.data.database.Conversation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.InputStream

class ChatRepository(
    private val context: Context,
    private val chatDao: ChatDao
) {
    val allConversations: Flow<List<Conversation>> = chatDao.getAllConversations()

    fun getConversationById(id: Long): Flow<Conversation?> = chatDao.getConversationById(id)

    fun getMessagesForConversation(conversationId: Long): Flow<List<ChatMessage>> =
        chatDao.getMessagesForConversation(conversationId)

    suspend fun createConversation(title: String, persona: String): Long = withContext(Dispatchers.IO) {
        chatDao.insertConversation(Conversation(title = title, persona = persona))
    }

    suspend fun updateConversation(conversation: Conversation) = withContext(Dispatchers.IO) {
        chatDao.updateConversation(conversation)
    }

    suspend fun deleteConversation(id: Long) = withContext(Dispatchers.IO) {
        chatDao.deleteConversationById(id)
    }

    suspend fun saveMessage(message: ChatMessage): Long = withContext(Dispatchers.IO) {
        chatDao.insertMessage(message)
    }

    suspend fun deleteMessage(id: Long) = withContext(Dispatchers.IO) {
        chatDao.deleteMessageById(id)
    }

    suspend fun clearHistory(conversationId: Long) = withContext(Dispatchers.IO) {
        chatDao.clearMessagesForConversation(conversationId)
    }

    // Call Gemini API and return answer, saving both requested context and output to database
    suspend fun sendPromptToGemini(
        conversationId: Long,
        persona: String,
        userPrompt: String,
        imageUriString: String? = null,
        historyMessages: List<ChatMessage>
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey == "MY_GEMINI_API_KEY" || apiKey.isBlank()) {
            return@withContext "Kunci API (API Key) Gemini belum dikonfigurasi. Silakan tambahkan GEMINI_API_KEY Anda di panel Secrets di AI Studio."
        }

        // 1. Prepare system instruction based on persona
        val systemInstructionText = when (persona) {
            "ahli_kode" -> "Anda adalah Ahli Pemrograman Koding Pro. Berikan penjelasan kode yang jelas, efisien, terstruktur, lengkap dengan komentar/contoh kode menggunakan markdown format. Jawablah dalam bahasa Indonesia yang profesional."
            "penerjemah" -> "Anda adalah Penerjemah Serbabisa. Terjemahkan teks yang diberikan pengguna secara akurat ke bahasa Indonesia (atau dari bahasa Indonesia ke bahasa asing yang sesuai). Berikan juga penjelasan ringkas mengenai konteks atau budaya jika diperlukan."
            "penulis_kreatif" -> "Anda adalah Penulis Kreatif Profesional. Bantu pengguna menulis cerita, artikel, naskah iklan, puisi, atau esai kreatif. Tulis dengan kosakata yang indah, gaya tulisan menarik, berbobot, dan imajinatif dalam bahasa Indonesia."
            else -> "Anda adalah Riz AI, asisten pribadi cerdas yang ramah, sopan, dan siap membantu menjawab berbagai pertanyaan pengguna secara detail, faktual, dan bermakmat. Jawablah dalam bahasa Indonesia."
        }
        val systemInstruction = Content(
            parts = listOf(Part(text = systemInstructionText))
        )

        // 2. Prepare chat history contents for Gemini
        val contentsList = mutableListOf<Content>()

        // Add history turns (excluding current prompt which will be handled)
        // Ensure to alternate properly: user -> model
        historyMessages.forEach { hist ->
            val parts = mutableListOf<Part>()
            
            // Re-adding image content if there was a local image
            if (hist.imageUri != null) {
                val mediaData = getBase64FromUri(hist.imageUri)
                if (mediaData != null) {
                    parts.add(Part(inlineData = InlineData(mimeType = mediaData.first, data = mediaData.second)))
                }
            }
            
            parts.add(Part(text = hist.message))
            
            contentsList.add(
                Content(
                    role = hist.role,
                    parts = parts
                )
            )
        }

        // Add current item
        val currentParts = mutableListOf<Part>()
        if (imageUriString != null) {
            val mediaData = getBase64FromUri(imageUriString)
            if (mediaData != null) {
                currentParts.add(Part(inlineData = InlineData(mimeType = mediaData.first, data = mediaData.second)))
            }
        }
        currentParts.add(Part(text = userPrompt))
        contentsList.add(
            Content(
                role = "user",
                parts = currentParts
            )
        )

        // 3. Setup Request
        val request = GenerateContentRequest(
            contents = contentsList,
            generationConfig = GenerationConfig(
                temperature = 0.7f,
                topP = 0.95f
            ),
            systemInstruction = systemInstruction
        )

        try {
            // For general multimodality or text tasks, gemini-3.5-flash is extremely capable
            val modelName = "gemini-3.5-flash"
            val response = RetrofitClient.service.generateContent(modelName, apiKey, request)
            
            val aiResponseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "Tidak ada respons dari asisten."
            
            aiResponseText
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error calling Gemini API", e)
            "Maaf, terjadi kesalahan saat menghubungi asisten AI: ${e.localizedMessage ?: e.message}"
        }
    }

    // Helper to extract image mimeType & base64
    private fun getBase64FromUri(uriString: String): Pair<String, String>? {
        return try {
            val uri = Uri.parse(uriString)
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            val bytes = inputStream?.readBytes()
            inputStream?.close()
            if (bytes != null) {
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                Pair(mimeType, base64)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("ChatRepository", "Failed to parse uri image to base64", e)
            null
        }
    }
}
