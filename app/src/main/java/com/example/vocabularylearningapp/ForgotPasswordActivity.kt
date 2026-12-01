package com.example.vocabularylearningapp

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth

class ForgotPasswordActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmail)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val btnSend = findViewById<Button>(R.id.btnSend)
        val progress = findViewById<ProgressBar>(R.id.progress)

        auth.setLanguageCode("vi")

        btnSend.setOnClickListener {
            val email = etEmail.text?.toString()?.trim().orEmpty()

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tilEmail.error = "Email không hợp lệ"
                return@setOnClickListener
            }
            tilEmail.error = null

            btnSend.isEnabled = false
            progress.visibility = View.VISIBLE

            auth.sendPasswordResetEmail(email).addOnCompleteListener { task ->
                btnSend.isEnabled = true
                progress.visibility = View.GONE

                if (task.isSuccessful) {
                    Toast.makeText(
                        this,
                        "Nếu email đã đăng ký, bạn sẽ nhận được link đặt lại (kiểm tra cả Spam)",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Gửi thất bại: ${task.exception?.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}