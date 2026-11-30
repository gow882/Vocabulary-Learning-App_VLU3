package com.example.vocabularylearningapp

data class TopicProgress(
    val topicName: String,
    val totalCount: Int,
    val learnedCount: Int
) {
    val progressPercentage: Int
        get() = if (totalCount > 0) (learnedCount * 100) / totalCount else 0
}