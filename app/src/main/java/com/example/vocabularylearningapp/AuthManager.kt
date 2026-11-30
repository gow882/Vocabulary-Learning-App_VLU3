package com.example.vocabularylearningapp

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest

/**
 * AuthManager – thin wrapper around Firebase Authentication (Email/Password).
 *
 * All operations are async; callers supply an onResult callback:
 *   onResult(success, errorMessage)
 *
 * UI code remains unchanged – just swap the AuthManager calls.
 */
object AuthManager {

    private val auth: FirebaseAuth get() = Firebase.auth

    // ── Current user helpers ─────────────────────────────────────────────────

    fun isLoggedIn(): Boolean = auth.currentUser != null

    fun getCurrentUser(): FirebaseUser? = auth.currentUser

    fun getCurrentUserEmail(): String = auth.currentUser?.email ?: ""

    fun getCurrentUserFullName(): String = auth.currentUser?.displayName ?: "Người học"

    // ── Register ─────────────────────────────────────────────────────────────

    fun registerUser(
        email: String,
        password: String,
        fullName: String,
        onResult: (success: Boolean, error: String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // Save display name in Firebase profile
                    val profileUpdate = userProfileChangeRequest {
                        displayName = fullName.trim()
                    }
                    auth.currentUser?.updateProfile(profileUpdate)
                        ?.addOnCompleteListener { onResult(true, null) }
                        ?: onResult(true, null)
                } else {
                    onResult(false, task.exception?.localizedMessage)
                }
            }
    }

    // ── Login ────────────────────────────────────────────────────────────────

    fun loginUser(
        email: String,
        password: String,
        onResult: (success: Boolean, error: String?) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.localizedMessage)
                }
            }
    }

    // ── Logout ───────────────────────────────────────────────────────────────

    fun logout() {
        auth.signOut()
    }
}
