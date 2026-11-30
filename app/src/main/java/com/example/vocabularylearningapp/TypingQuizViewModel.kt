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

data class IncorrectItem(
    val vocabulary: Vocabulary,
    val userAnswer: String
)

class TypingQuizViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VocabRepository

    private val _vocabularies = MutableStateFlow<List<Vocabulary>>(emptyList())
    val vocabularies: StateFlow<List<Vocabulary>> = _vocabularies.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isAnswerChecked = MutableStateFlow(false)
    val isAnswerChecked: StateFlow<Boolean> = _isAnswerChecked.asStateFlow()

    private val _isCorrect = MutableStateFlow(false)
    val isCorrect: StateFlow<Boolean> = _isCorrect.asStateFlow()

    private val _userAnswerText = MutableStateFlow("")
    val userAnswerText: StateFlow<String> = _userAnswerText.asStateFlow()

    private val _correctCount = MutableStateFlow(0)
    val correctCount: StateFlow<Int> = _correctCount.asStateFlow()

    private val _incorrectList = MutableStateFlow<List<IncorrectItem>>(emptyList())
    val incorrectList: StateFlow<List<IncorrectItem>> = _incorrectList.asStateFlow()

    private val _isSessionFinished = MutableStateFlow(false)
    val isSessionFinished: StateFlow<Boolean> = _isSessionFinished.asStateFlow()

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
            _isAnswerChecked.value = false
            _isSessionFinished.value = false
            _isLoading.value = false
        }
    }

    fun checkAnswer(inputAnswer: String) {
        val list = _vocabularies.value
        val index = _currentIndex.value
        if (index in list.indices) {
            val vocab = list[index]
            val formattedInput = inputAnswer.trim()
            val expected = vocab.word.trim()

            _userAnswerText.value = formattedInput
            _isAnswerChecked.value = true

            val matches = formattedInput.equals(expected, ignoreCase = true)
            _isCorrect.value = matches

            viewModelScope.launch(Dispatchers.IO) {
                repository.updateLearnedStatus(vocab.id, matches)
            }

            if (matches) {
                _correctCount.value += 1
            } else {
                val currentIncorrect = _incorrectList.value.toMutableList()
                if (currentIncorrect.none { it.vocabulary.id == vocab.id }) {
                    currentIncorrect.add(IncorrectItem(vocab, formattedInput))
                    _incorrectList.value = currentIncorrect
                }
            }
        }
    }

    fun skipQuestion() {
        checkAnswer("")
    }

    fun nextQuestion() {
        val list = _vocabularies.value
        if (list.isNotEmpty()) {
            if (_currentIndex.value + 1 < list.size) {
                _currentIndex.value += 1
                _isAnswerChecked.value = false
                _userAnswerText.value = ""
            } else {
                _isSessionFinished.value = true
            }
        }
    }

    fun restartSession() {
        _currentIndex.value = 0
        _isAnswerChecked.value = false
        _isCorrect.value = false
        _userAnswerText.value = ""
        _correctCount.value = 0
        _incorrectList.value = emptyList()
        _isSessionFinished.value = false
    }
}