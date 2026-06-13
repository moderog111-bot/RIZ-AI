package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.ChatDatabase
import com.example.data.database.ChatMessage
import com.example.data.database.Conversation
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class ChatViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val database = ChatDatabase.getDatabase(application)
    private val repository = ChatRepository(application, database.chatDao)

    // TextToSpeech Engine
    private var tts: TextToSpeech? = null
    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady = _isTtsReady.asStateFlow()

    // UI Status
    val conversations: StateFlow<List<Conversation>> = repository.allConversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentConversationId = MutableStateFlow<Long?>(null)
    val currentConversationId: StateFlow<Long?> = _currentConversationId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentMessages: StateFlow<List<ChatMessage>> = _currentConversationId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getMessagesForConversation(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentConversation: StateFlow<Conversation?> = _currentConversationId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getConversationById(id)
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // User Text input
    private val _textInput = MutableStateFlow("")
    val textInput = _textInput.asStateFlow()

    // User Image selected
    private val _selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImageUri = _selectedImageUri.asStateFlow()

    // Loading State
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    // Error Events
    private val _errorEvents = MutableSharedFlow<String>()
    val errorEvents: SharedFlow<String> = _errorEvents.asSharedFlow()

    init {
        // Initialize TTS asynchronously to prevent main/UI thread blocking and ensure blazing-fast app startup
        viewModelScope.launch {
            try {
                tts = TextToSpeech(application, this@ChatViewModel)
            } catch (e: Exception) {
                Log.e("ChatViewModel", "TTS Init failed", e)
            }
        }

        // Initialize active conversation if none selected in lists
        viewModelScope.launch {
            repository.allConversations.collect { list ->
                if (_currentConversationId.value == null && list.isNotEmpty()) {
                    _currentConversationId.value = list.first().id
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("id", "ID")) // Default to Indonesian
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Fallback to English US
                tts?.language = Locale.US
            }
            _isTtsReady.value = true
        } else {
            _isTtsReady.value = false
        }
    }

    fun speakText(text: String) {
        if (_isTtsReady.value) {
            // Stop current speech first if playing
            tts?.stop()
            // Speak
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aura_tts_id")
        }
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun setTextInput(input: String) {
        _textInput.value = input
    }

    fun setSelectedImageUri(uri: Uri?) {
        _selectedImageUri.value = uri
    }

    fun selectConversation(id: Long) {
        stopSpeaking()
        _currentConversationId.value = id
    }

    fun createNewChat(title: String, persona: String) {
        viewModelScope.launch {
            val finalTitle = title.ifBlank {
                when (persona) {
                    "ahli_kode" -> "Asisten Pemrograman baru"
                    "penerjemah" -> "Translasi Bahasa baru"
                    "penulis_kreatif" -> "Tulisan Kreatif baru"
                    else -> "Obrolan Cerdas baru"
                }
            }
            val newId = repository.createConversation(finalTitle, persona)
            selectConversation(newId)
        }
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            repository.deleteConversation(id)
            if (_currentConversationId.value == id) {
                _currentConversationId.value = null
            }
        }
    }

    fun clearChatHistory() {
        val convId = _currentConversationId.value ?: return
        viewModelScope.launch {
            repository.clearHistory(convId)
        }
    }

    fun updateConversationTitle(id: Long, newTitle: String) {
        viewModelScope.launch {
            val currentConv = conversations.value.find { it.id == id } ?: return@launch
            repository.updateConversation(currentConv.copy(title = newTitle))
        }
    }

    fun sendMessage() {
        val convId = _currentConversationId.value
        val prompt = _textInput.value.trim()
        val imageUri = _selectedImageUri.value

        // Require at least prompt text or an image
        if (prompt.isEmpty() && imageUri == null) return

        viewModelScope.launch {
            var activeConvId = convId
            
            // If there's no conversation yet, create a default one
            if (activeConvId == null) {
                val defaultPersona = "asisten_umum"
                val defaultTitle = if (prompt.length > 20) prompt.take(18) + "..." else prompt.ifEmpty { "Pertanyaan Visual" }
                activeConvId = repository.createConversation(defaultTitle, defaultPersona)
                _currentConversationId.value = activeConvId
            }

            // Retrieve conversation's persona
            val currentConv = conversations.value.find { it.id == activeConvId }
            val persona = currentConv?.persona ?: "asisten_umum"

            // Save user message in DB
            val userMsg = ChatMessage(
                conversationId = activeConvId,
                role = "user",
                message = prompt,
                imageUri = imageUri?.toString(),
                timestamp = System.currentTimeMillis()
            )
            repository.saveMessage(userMsg)

            // Clear inputs and set loading
            _textInput.value = ""
            _selectedImageUri.value = null
            _isLoading.value = true

            // Gather context messages (history)
            // Send previous turns as history contexts
            val existingMessages = currentMessages.value.filter { !it.isPending }

            // Temporary pending/writing message from model to show custom typing/writing bubble
            val pendingModelMsgId = repository.saveMessage(
                ChatMessage(
                    conversationId = activeConvId,
                    role = "model",
                    message = "Riz AI sedang mengetik...",
                    timestamp = System.currentTimeMillis() + 10,
                    isPending = true
                )
            )

            // Call repository prompt to Gemini
            val responseString = repository.sendPromptToGemini(
                conversationId = activeConvId,
                persona = persona,
                userPrompt = prompt,
                imageUriString = imageUri?.toString(),
                historyMessages = existingMessages
            )

            // Delete pending message and insert real response
            repository.deleteMessage(pendingModelMsgId)
            repository.saveMessage(
                ChatMessage(
                    conversationId = activeConvId,
                    role = "model",
                    message = responseString,
                    timestamp = System.currentTimeMillis() + 50
                )
            )

            // Update conversation title if it was default
            if (currentConv != null && (currentConv.title.startsWith("Obrolan Cerdas baru") ||
                        currentConv.title.startsWith("Asisten Pemrograman baru") ||
                        currentConv.title.startsWith("Tulisan Kreatif baru") ||
                        currentConv.title.startsWith("Translasi Bahasa baru"))) {
                val newTitle = if (prompt.length > 25) prompt.take(22) + "..." else prompt.ifEmpty { "Analisis Gambar" }
                repository.updateConversation(currentConv.copy(title = newTitle))
            }

            _isLoading.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            Log.e("ChatViewModel", "TTS Shutdown failed", e)
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
                return ChatViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
