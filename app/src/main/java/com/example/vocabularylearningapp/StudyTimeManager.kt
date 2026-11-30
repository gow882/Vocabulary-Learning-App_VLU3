package com.example.vocabularylearningapp

import android.content.Context
import android.content.SharedPreferences

object StudyTimeManager {
    private const val PREF_NAME = "vocab_study_time_pref"
    private const val KEY_STUDY_SECONDS = "key_total_study_seconds"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun addStudyTimeSeconds(context: Context, secondsToAdd: Long) {
        if (secondsToAdd <= 0) return
        val current = getTotalStudyTimeSeconds(context)
        getPrefs(context).edit().putLong(KEY_STUDY_SECONDS, current + secondsToAdd).apply()
    }

    fun getTotalStudyTimeSeconds(context: Context): Long {
        return getPrefs(context).getLong(KEY_STUDY_SECONDS, 0L)
    }

    fun getFormattedStudyTime(context: Context): String {
        val totalSeconds = getTotalStudyTimeSeconds(context)
        if (totalSeconds < 60) {
            return "0 phút"
        }
        val totalMinutes = totalSeconds / 60
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60

        return if (hours > 0) {
            if (minutes > 0) "$hours giờ $minutes phút" else "$hours giờ"
        } else {
            "$minutes phút"
        }
    }

    fun resetStudyTime(context: Context) {
        getPrefs(context).edit().putLong(KEY_STUDY_SECONDS, 0L).apply()
    }
}