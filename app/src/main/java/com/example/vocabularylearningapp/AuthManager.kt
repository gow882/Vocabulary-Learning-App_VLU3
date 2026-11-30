package com.example.vocabularylearningapp

import android.content.Context
import android.content.SharedPreferences

object AuthManager {
    private const val PREF_AUTH = "vocab_auth_pref"
    private const val KEY_IS_LOGGED_IN = "key_is_logged_in"
    private const val KEY_LOGGED_IN_EMAIL = "key_logged_in_email"
    private const val KEY_LOGGED_IN_NAME = "key_logged_in_name"

    private const val PREF_USERS = "vocab_registered_users_pref"

    private fun getAuthPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE)
    }

    private fun getUsersPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_USERS, Context.MODE_PRIVATE)
    }

    fun registerUser(context: Context, email: String, password: String, fullName: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        val usersPrefs = getUsersPrefs(context)

        // Check if user email already exists
        if (usersPrefs.contains(cleanEmail)) {
            return false // User already registered
        }

        // Store user password and full name (Format: "password|fullName")
        val userData = "$password|$fullName"
        usersPrefs.edit().putString(cleanEmail, userData).apply()
        return true
    }

    fun loginUser(context: Context, email: String, password: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        val usersPrefs = getUsersPrefs(context)

        if (!usersPrefs.contains(cleanEmail)) {
            return false
        }

        val storedData = usersPrefs.getString(cleanEmail, "") ?: ""
        val parts = storedData.split("|")
        if (parts.size >= 2) {
            val storedPassword = parts[0]
            val storedFullName = parts[1]

            if (storedPassword == password) {
                // Save session
                getAuthPrefs(context).edit().apply {
                    putBoolean(KEY_IS_LOGGED_IN, true)
                    putString(KEY_LOGGED_IN_EMAIL, cleanEmail)
                    putString(KEY_LOGGED_IN_NAME, storedFullName)
                    apply()
                }
                return true
            }
        }
        return false
    }

    fun logout(context: Context) {
        getAuthPrefs(context).edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, false)
            putString(KEY_LOGGED_IN_EMAIL, "")
            putString(KEY_LOGGED_IN_NAME, "")
            apply()
        }
    }

    fun isLoggedIn(context: Context): Boolean {
        return getAuthPrefs(context).getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun getCurrentUserFullName(context: Context): String {
        return getAuthPrefs(context).getString(KEY_LOGGED_IN_NAME, "Người học") ?: "Người học"
    }

    fun getCurrentUserEmail(context: Context): String {
        return getAuthPrefs(context).getString(KEY_LOGGED_IN_EMAIL, "") ?: ""
    }
}