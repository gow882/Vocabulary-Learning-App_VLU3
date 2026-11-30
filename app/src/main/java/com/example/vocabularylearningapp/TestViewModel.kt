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

class TestViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VocabRepository

    private val _questions = MutableStateFlow<List<TestQuestion>>(emptyList())
    val questions: StateFlow<List<TestQuestion>> = _questions.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _selectedOptionIndex = MutableStateFlow(-1)
    val selectedOptionIndex: StateFlow<Int> = _selectedOptionIndex.asStateFlow()

    private val _isAnswered = MutableStateFlow(false)
    val isAnswered: StateFlow<Boolean> = _isAnswered.asStateFlow()

    private val _correctCount = MutableStateFlow(0)
    val correctCount: StateFlow<Int> = _correctCount.asStateFlow()

    private val _incorrectList = MutableStateFlow<List<Vocabulary>>(emptyList())
    val incorrectList: StateFlow<List<Vocabulary>> = _incorrectList.asStateFlow()

    private val _isTestFinished = MutableStateFlow(false)
    val isTestFinished: StateFlow<Boolean> = _isTestFinished.asStateFlow()

    init {
        val dao = AppDatabase.getDatabase(application).vocabDao()
        repository = VocabRepository(dao)
    }

    fun initTest(topicFilter: String, levelFilter: String, questionCount: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val allList = repository.allVocabularies.first()
            if (allList.isEmpty()) return@launch

            var candidates = allList
            if (topicFilter.isNotBlank() && topicFilter != "Tất cả" && !topicFilter.startsWith("Tất cả")) {
                candidates = candidates.filter { it.topic == topicFilter }
            }
            if (levelFilter.isNotBlank() && levelFilter != "Tất cả" && !levelFilter.startsWith("Tất cả")) {
                candidates = candidates.filter { it.level == levelFilter }
            }

            if (candidates.isEmpty()) {
                candidates = allList
            }

            val shuffledPool = candidates.shuffled()
            val targetCount = minOf(questionCount, shuffledPool.size)
            val selectedTargets = shuffledPool.take(targetCount)

            val generatedQuestions = selectedTargets.map { target ->
                val distractors = allList.filter { it.id != target.id }
                    .shuffled()
                    .take(3)
                    .map { it.word }

                val rawOptions = (distractors + target.word).shuffled()
                val correctIdx = rawOptions.indexOf(target.word)

                TestQuestion(
                    vocabulary = target,
                    options = rawOptions,
                    correctIndex = correctIdx
                )
            }

            _questions.value = generatedQuestions
            _currentIndex.value = 0
            _selectedOptionIndex.value = -1
            _isAnswered.value = false
            _correctCount.value = 0
            _incorrectList.value = emptyList()
            _isTestFinished.value = false
        }
    }

    fun selectOption(optionIndex: Int) {
        if (_isAnswered.value) return

        val qList = _questions.value
        val curIdx = _currentIndex.value

        if (curIdx in qList.indices) {
            val q = qList[curIdx]
            _selectedOptionIndex.value = optionIndex
            _isAnswered.value = true

            val isCorrect = (optionIndex == q.correctIndex)

            viewModelScope.launch(Dispatchers.IO) {
                repository.updateLearnedStatus(q.vocabulary.id, isCorrect)
            }

            if (isCorrect) {
                _correctCount.value += 1
            } else {
                val currentInc = _incorrectList.value.toMutableList()
                if (currentInc.none { it.id == q.vocabulary.id }) {
                    currentInc.add(q.vocabulary)
                    _incorrectList.value = currentInc
                }
            }
        }
    }

    fun nextQuestion() {
        val qList = _questions.value
        if (qList.isNotEmpty()) {
            if (_currentIndex.value + 1 < qList.size) {
                _currentIndex.value += 1
                _selectedOptionIndex.value = -1
                _isAnswered.value = false
            } else {
                _isTestFinished.value = true
            }
        }
    }

    fun restartTest(topicFilter: String, levelFilter: String, questionCount: Int) {
        initTest(topicFilter, levelFilter, questionCount)
    }

    fun calculateEstimatedLevel(): String {
        val total = _questions.value.size
        val correct = _correctCount.value
        if (total == 0) return "A1 - Sơ cấp"

        val pct = (correct * 100) / total
        return when {
            pct >= 90 -> "B2 - C1 (Thành thạo cao)"
            pct >= 75 -> "B1 - B2 (Trung cấp)"
            pct >= 50 -> "A2 (Sơ cấp nâng cao)"
            else -> "A1 (Cần ôn tập thêm)"
        }
    }
}