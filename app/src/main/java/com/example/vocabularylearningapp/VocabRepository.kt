package com.example.vocabularylearningapp

import kotlinx.coroutines.flow.Flow

class VocabRepository(private val vocabDao: VocabDao) {

    val allVocabularies: Flow<List<Vocabulary>> = vocabDao.getAllVocabularies()
    val allTopics: Flow<List<String>> = vocabDao.getAllTopics()
    val allLevels: Flow<List<String>> = vocabDao.getAllLevels()

    fun getVocabulariesByTopic(topic: String): Flow<List<Vocabulary>> {
        return vocabDao.getVocabulariesByTopic(topic)
    }

    fun getVocabulariesByLevel(level: String): Flow<List<Vocabulary>> {
        return vocabDao.getVocabulariesByLevel(level)
    }

    fun getVocabulariesByLearnedStatus(isLearned: Boolean): Flow<List<Vocabulary>> {
        return vocabDao.getVocabulariesByLearnedStatus(isLearned)
    }

    fun searchVocabularies(query: String): Flow<List<Vocabulary>> {
        return vocabDao.searchVocabularies(query)
    }

    suspend fun getVocabCount(): Int {
        return vocabDao.getVocabCount()
    }

    suspend fun getLearnedCount(): Int {
        return vocabDao.getLearnedCount()
    }

    suspend fun checkWordExists(word: String): Boolean {
        return vocabDao.checkWordExists(word) > 0
    }

    suspend fun getRandomVocabularies(limit: Int): List<Vocabulary> {
        return vocabDao.getRandomVocabularies(limit)
    }

    suspend fun getRandomVocabulariesByTopic(topic: String, limit: Int): List<Vocabulary> {
        return vocabDao.getRandomVocabulariesByTopic(topic, limit)
    }

    suspend fun getRandomVocabulariesByLevel(level: String, limit: Int): List<Vocabulary> {
        return vocabDao.getRandomVocabulariesByLevel(level, limit)
    }

    suspend fun insertVocabulary(vocabulary: Vocabulary) {
        vocabDao.insertVocabulary(vocabulary)
    }

    suspend fun insertAll(vocabularies: List<Vocabulary>) {
        vocabDao.insertAll(vocabularies)
    }

    suspend fun updateVocabulary(vocabulary: Vocabulary) {
        vocabDao.updateVocabulary(vocabulary)
    }

    suspend fun deleteVocabulary(vocabulary: Vocabulary) {
        vocabDao.deleteVocabulary(vocabulary)
    }

    suspend fun updateLearnedStatus(id: Long, isLearned: Boolean) {
        vocabDao.updateLearnedStatus(id, isLearned)
    }

    suspend fun setAllLearnedStatus(isLearned: Boolean) {
        vocabDao.setAllLearnedStatus(isLearned)
    }

    suspend fun deleteAll() {
        vocabDao.deleteAll()
    }
}