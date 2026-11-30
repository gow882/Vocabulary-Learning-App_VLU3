package com.example.vocabularylearningapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FlashcardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VocabRepository

    private val _vocabularies = MutableStateFlow<List<Vocabulary>>(emptyList())
    val vocabularies: StateFlow<List<Vocabulary>> = _vocabularies.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isFlipped = MutableStateFlow(false)
    val isFlipped: StateFlow<Boolean> = _isFlipped.asStateFlow()

    private val _isSessionFinished = MutableStateFlow(false)
    val isSessionFinished: StateFlow<Boolean> = _isSessionFinished.asStateFlow()

    private val _sessionLearnedCount = MutableStateFlow(0)
    val sessionLearnedCount: StateFlow<Int> = _sessionLearnedCount.asStateFlow()

    private val _unlearnedList = MutableStateFlow<List<Vocabulary>>(emptyList())
    val unlearnedList: StateFlow<List<Vocabulary>> = _unlearnedList.asStateFlow()

    var topicName: String = "Tất cả từ vựng"
        private set

    init {
        val dao = AppDatabase.getDatabase(application).vocabDao()
        repository = VocabRepository(dao)
    }

    fun initSession(topic: String) {
        topicName = topic
        _isLoading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val allList = repository.allVocabularies.first()
            val cleanTopic = topic.trim()
            val filtered = if (cleanTopic == "Tất cả từ vựng" || cleanTopic == "Tất cả") {
                allList
            } else {
                allList.filter { it.topic.trim().equals(cleanTopic, ignoreCase = true) }
            }

            _vocabularies.value = filtered
            _currentIndex.value = 0
            _isFlipped.value = false
            _isSessionFinished.value = false
            _isLoading.value = false
        }
    }

    fun flipCard() {
        _isFlipped.value = !_isFlipped.value
    }

    fun nextCard() {
        val list = _vocabularies.value
        if (list.isNotEmpty()) {
            if (_currentIndex.value + 1 < list.size) {
                _currentIndex.value += 1
                _isFlipped.value = false
            } else {
                _isSessionFinished.value = true
            }
        }
    }

    fun previousCard() {
        val list = _vocabularies.value
        if (list.isNotEmpty()) {
            if (_currentIndex.value > 0) {
                _currentIndex.value -= 1
                _isFlipped.value = false
            }
        }
    }

    fun markCurrentLearned(isLearned: Boolean) {
        val list = _vocabularies.value
        val index = _currentIndex.value

        if (index in list.indices) {
            val vocab = list[index]

            viewModelScope.launch(Dispatchers.IO) {
                repository.updateLearnedStatus(vocab.id, isLearned)
            }

            if (isLearned) {
                _sessionLearnedCount.value += 1
            } else {
                val currentUnlearned = _unlearnedList.value.toMutableList()
                if (currentUnlearned.none { it.id == vocab.id }) {
                    currentUnlearned.add(vocab)
                    _unlearnedList.value = currentUnlearned
                }
            }

            nextCard()
        }
    }

    fun restartSession() {
        _currentIndex.value = 0
        _isFlipped.value = false
        _isSessionFinished.value = false
        _sessionLearnedCount.value = 0
        _unlearnedList.value = emptyList()
    }
}