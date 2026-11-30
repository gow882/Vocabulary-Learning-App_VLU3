package com.example.vocabularylearningapp

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabDao {
    @Query("SELECT * FROM vocabulary ORDER BY id DESC")
    fun getAllVocabularies(): Flow<List<Vocabulary>>

    @Query("SELECT * FROM vocabulary WHERE topic = :topic ORDER BY id DESC")
    fun getVocabulariesByTopic(topic: String): Flow<List<Vocabulary>>

    @Query("SELECT * FROM vocabulary WHERE level = :level ORDER BY id DESC")
    fun getVocabulariesByLevel(level: String): Flow<List<Vocabulary>>

    @Query("SELECT * FROM vocabulary WHERE isLearned = :isLearned ORDER BY id DESC")
    fun getVocabulariesByLearnedStatus(isLearned: Boolean): Flow<List<Vocabulary>>

    @Query("SELECT * FROM vocabulary WHERE word LIKE '%' || :query || '%' OR meaning LIKE '%' || :query || '%' OR example LIKE '%' || :query || '%' OR topic LIKE '%' || :query || '%' OR level LIKE '%' || :query || '%' ORDER BY word ASC")
    fun searchVocabularies(query: String): Flow<List<Vocabulary>>

    @Query("SELECT DISTINCT topic FROM vocabulary ORDER BY topic ASC")
    fun getAllTopics(): Flow<List<String>>

    @Query("SELECT DISTINCT level FROM vocabulary ORDER BY level ASC")
    fun getAllLevels(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM vocabulary")
    suspend fun getVocabCount(): Int

    @Query("SELECT COUNT(*) FROM vocabulary WHERE isLearned = 1")
    suspend fun getLearnedCount(): Int

    @Query("SELECT COUNT(*) FROM vocabulary")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM vocabulary WHERE LOWER(TRIM(word)) = LOWER(TRIM(:word))")
    suspend fun checkWordExists(word: String): Int

    @Query("SELECT * FROM vocabulary ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomVocabularies(limit: Int): List<Vocabulary>

    @Query("SELECT * FROM vocabulary WHERE topic = :topic ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomVocabulariesByTopic(topic: String, limit: Int): List<Vocabulary>

    @Query("SELECT * FROM vocabulary WHERE level = :level ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomVocabulariesByLevel(level: String, limit: Int): List<Vocabulary>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVocabulary(vocabulary: Vocabulary)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vocabularies: List<Vocabulary>)

    @Update
    suspend fun updateVocabulary(vocabulary: Vocabulary)

    @Delete
    suspend fun deleteVocabulary(vocabulary: Vocabulary)

    @Query("UPDATE vocabulary SET isLearned = :isLearned WHERE id = :id")
    suspend fun updateLearnedStatus(id: Long, isLearned: Boolean)

    @Query("UPDATE vocabulary SET isLearned = :isLearned")
    suspend fun setAllLearnedStatus(isLearned: Boolean)

    @Query("DELETE FROM vocabulary")
    suspend fun deleteAll()
}