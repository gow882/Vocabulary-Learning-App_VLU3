package com.example.vocabularylearningapp

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.vocabularylearningapp.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener {
            val fullName = binding.edtRegFullName.text.toString().trim()
            val email = binding.edtRegEmail.text.toString().trim()
            val password = binding.edtRegPassword.text.toString().trim()
            val confirmPassword = binding.edtRegConfirmPassword.text.toString().trim()

            if (fullName.isBlank() || email.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
                Toast.makeText(this, getString(R.string.auth_fill_all_fields), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, getString(R.string.auth_invalid_email_format), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(this, getString(R.string.auth_password_short), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(this, getString(R.string.auth_password_mismatch), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            setLoading(true)

            AuthManager.registerUser(email, password, fullName) { success, error ->
                setLoading(false)
                if (success) {
                    Toast.makeText(this, getString(R.string.auth_register_success), Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    val message = when {
                        error?.contains("already in use", ignoreCase = true) == true ->
                            getString(R.string.auth_user_exists)
                        error != null -> error
                        else -> getString(R.string.auth_user_exists)
                    }
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        }

        binding.tvGoToLogin.setOnClickListener {
            finish()
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnRegister.isEnabled = !loading
    }
}
