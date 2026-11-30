package com.example.vocabularylearningapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VocabRepository

    init {
        val dao = AppDatabase.getDatabase(application).vocabDao()
        repository = VocabRepository(dao)
    }

    val vocabularies: StateFlow<List<Vocabulary>> = repository.allVocabularies
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topicProgressList: StateFlow<List<TopicProgress>> = repository.allVocabularies
        .map { allList ->
            if (allList.isEmpty()) {
                emptyList()
            } else {
                val groups = allList.groupBy { it.topic.ifEmpty { "Chung" } }
                val topicList = groups.map { (topicName, list) ->
                    val total = list.size
                    val learned = list.count { it.isLearned }
                    TopicProgress(topicName, total, learned)
                }.sortedBy { it.topicName }

                val grandTotal = allList.size
                val grandLearned = allList.count { it.isLearned }
                val allTopicItem = TopicProgress("Tất cả từ vựng", grandTotal, grandLearned)

                listOf(allTopicItem) + topicList
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleLearned(vocab: Vocabulary) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateLearnedStatus(vocab.id, !vocab.isLearned)
        }
    }

    fun addVocabulary(
        word: String,
        phonetic: String?,
        meaning: String,
        example: String?,
        topic: String,
        onResult: (isSuccess: Boolean) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanWord = word.trim()
            val exists = repository.checkWordExists(cleanWord)
            if (exists) {
                onResult(false)
            } else {
                val formattedTopic = if (topic.isBlank()) "Chung" else topic.trim()
                val newVocab = Vocabulary(
                    word = cleanWord,
                    phonetic = phonetic?.trim()?.ifEmpty { null },
                    meaning = meaning.trim(),
                    example = example?.trim()?.ifEmpty { null },
                    topic = formattedTopic,
                    isLearned = false
                )
                repository.insertVocabulary(newVocab)
                onResult(true)
            }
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