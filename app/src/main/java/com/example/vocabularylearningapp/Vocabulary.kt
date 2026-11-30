package com.example.vocabularylearningapp

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vocabulary")
data class Vocabulary(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val word: String,
    val meaning: String,
    val phonetic: String? = null,
    val example: String? = null,
    val topic: String = "Chung",
    val level: String = "A1",
    val isLearned: Boolean = false
)