package com.example.vocabularylearningapp

data class TestQuestion(
    val vocabulary: Vocabulary,
    val options: List<String>,
    val correctIndex: Int
)