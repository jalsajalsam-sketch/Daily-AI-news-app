package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SavedPostEntity
import com.example.data.model.NewsDigest
import com.example.data.repository.NewsRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    object Idle : UiState<Nothing>
    object Loading : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class NewsViewModel(private val repository: NewsRepository) : ViewModel() {

    private val _selectedDate = MutableStateFlow("2026-06-08")
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _newsDigestState = MutableStateFlow<UiState<NewsDigest>>(UiState.Idle)
    val newsDigestState: StateFlow<UiState<NewsDigest>> = _newsDigestState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _generationState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val generationState: StateFlow<UiState<String>> = _generationState.asStateFlow()

    // Observable flows for DB content (MVI/Reactive)
    val savedPosts: StateFlow<List<SavedPostEntity>> = repository.savedPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedDigests: StateFlow<List<NewsDigest>> = repository.savedDigests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Fetch news for the default selected date automatically
        fetchNews("2026-06-08")
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        fetchNews(date)
    }

    fun fetchNews(date: String, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (forceRefresh) {
                _isRefreshing.value = true
            } else {
                _newsDigestState.value = UiState.Loading
            }
            
            try {
                val digest = repository.getNewsDigest(date, forceRefresh)
                _newsDigestState.value = UiState.Success(digest)
            } catch (e: Exception) {
                _newsDigestState.value = UiState.Error(e.message ?: "Unknown error while fetching news.")
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun generatePost(headline: String, summary: String, targetPersona: String) {
        viewModelScope.launch {
            _generationState.value = UiState.Loading
            try {
                val result = repository.generateLinkedInPost(headline, summary, targetPersona)
                _generationState.value = UiState.Success(result)
            } catch (e: Exception) {
                _generationState.value = UiState.Error(e.message ?: "Failed to generate LinkedIn post.")
            }
        }
    }

    fun clearPostGenerationState() {
        _generationState.value = UiState.Idle
    }

    fun savePost(title: String, content: String, sourceTopic: String) {
        viewModelScope.launch {
            val entity = SavedPostEntity(
                title = title,
                date = _selectedDate.value,
                content = content,
                sourceTopic = sourceTopic,
                timestamp = System.currentTimeMillis()
            )
            repository.savePost(entity)
        }
    }

    fun deletePost(id: Int) {
        viewModelScope.launch {
            repository.deletePost(id)
        }
    }

    fun updateSavedPost(post: SavedPostEntity) {
        viewModelScope.launch {
            repository.updatePost(post)
        }
    }
}

class NewsViewModelFactory(private val repository: NewsRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NewsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NewsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
