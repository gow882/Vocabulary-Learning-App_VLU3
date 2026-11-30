package com.example.vocabularylearningapp

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LearningStats(
    val totalWords: Int = 0,
    val learnedWords: Int = 0,
    val unlearnedWords: Int = 0,
    val progressPercentage: Int = 0,
    val topicCount: Int = 0
)

class UtilityViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VocabRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = VocabRepository(database.vocabDao())
    }

    val stats: StateFlow<LearningStats> = repository.allVocabularies
        .map { list ->
            val total = list.size
            val learned = list.count { it.isLearned }
            val unlearned = total - learned
            val percentage = if (total > 0) (learned * 100) / total else 0
            val topicsCount = list.map { it.topic.ifEmpty { "Chung" } }.distinct().size

            LearningStats(
                totalWords = total,
                learnedWords = learned,
                unlearnedWords = unlearned,
                progressPercentage = percentage,
                topicCount = topicsCount
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LearningStats()
        )

    fun getFormattedStudyTime(context: Context): String {
        return StudyTimeManager.getFormattedStudyTime(context)
    }

    fun resetStudyTime(context: Context) {
        StudyTimeManager.resetStudyTime(context)
    }

    fun resetSampleData() {
        viewModelScope.launch(Dispatchers.IO) {
            val dao = AppDatabase.getDatabase(getApplication()).vocabDao()
            SampleDataLoader.resetData(getApplication(), dao)
        }
    }
}