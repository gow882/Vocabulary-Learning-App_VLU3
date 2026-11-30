package com.example.vocabularylearningapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VocabRepository
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTopic = MutableStateFlow("Tất cả")
    val selectedTopic: StateFlow<String> = _selectedTopic.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = VocabRepository(database.vocabDao())
    }

    val topics: StateFlow<List<String>> = repository.allTopics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<Vocabulary>> = combine(_searchQuery, _selectedTopic) { query, topic ->
        Pair(query, topic)
    }.flatMapLatest { (query, topic) ->
        if (query.isBlank() && topic == "Tất cả") {
            repository.allVocabularies
        } else if (query.isNotBlank()) {
            repository.searchVocabularies(query.trim())
        } else {
            repository.getVocabulariesByTopic(topic)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun onTopicSelected(topic: String) {
        _selectedTopic.value = topic
    }

    fun toggleLearned(vocab: Vocabulary) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateLearnedStatus(vocab.id, !vocab.isLearned)
        }
    }

    fun updateVocabulary(vocab: Vocabulary) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateVocabulary(vocab)
        }
    }

    fun deleteVocabulary(vocab: Vocabulary) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteVocabulary(vocab)
        }
    }
}