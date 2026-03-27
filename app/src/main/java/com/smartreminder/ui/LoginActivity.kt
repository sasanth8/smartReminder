package com.smartreminder.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.smartreminder.MainActivity
import com.smartreminder.data.UserPreferences
import com.smartreminder.databinding.ActivityLoginBinding
import com.smartreminder.utils.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var userPrefs: UserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        userPrefs = UserPreferences(this)

        lifecycleScope.launch {
            val isLoggedIn = userPrefs.isLoggedInFlow.firstOrNull() ?: false
            if (isLoggedIn) {
                val intent = Intent(this@LoginActivity, MainActivity::class.java)
                startActivity(intent)
                finish()
            }
        }

        binding.btnContinue.setOnClickListener {
            if (validateForm()) {
                val fName = binding.etFirstName.text.toString().trim()
                val lName = binding.etLastName.text.toString().trim()
                val email = binding.etEmail.text.toString().trim()
                val password = binding.etPassword.text.toString()
                
                showLoading(true)
                
                // Simulate network setup and generate dynamic OTP
                lifecycleScope.launch {
                    val savedEmail = userPrefs.userEmailFlow.firstOrNull()
                    val savedPassword = userPrefs.userPasswordFlow.firstOrNull()
                    
                    delay(500) // Brief loading UX
                    showLoading(false)

                    // Bypass OTP if credentials exactly match previous session
                    if (email == savedEmail && password == savedPassword) {
                        userPrefs.saveUser(fName + " " + lName, email, password)
                        val intent = Intent(this@LoginActivity, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                        return@launch
                    }
                    
                    // Otherwise, require OTP validation
                    val otpCode = (1000..9999).random().toString()
                    NotificationHelper.sendOtpNotification(this@LoginActivity, otpCode)
                    
                    val intent = Intent(this@LoginActivity, OtpVerificationActivity::class.java).apply {
                        putExtra("EXTRA_EMAIL", email)
                        putExtra("EXTRA_NAME", "$fName $lName")
                        putExtra("EXTRA_PASSWORD", password)
                        putExtra("EXTRA_OTP", otpCode)
                    }
                    startActivity(intent)
                }
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
        binding.btnContinue.isEnabled = !isLoading
        binding.etFirstName.isEnabled = !isLoading
        binding.etLastName.isEnabled = !isLoading
        binding.etEmail.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
    }

    private fun validateForm(): Boolean {
        var isValid = true

        val fName = binding.etFirstName.text.toString().trim()
        val lName = binding.etLastName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (fName.length < 2) {
            binding.tilFirstName.error = "Minimum 2 characters"
            isValid = false
        } else {
            binding.tilFirstName.error = null
        }

        if (lName.isEmpty()) {
            binding.tilLastName.error = "Last name required"
            isValid = false
        } else {
            binding.tilLastName.error = null
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Enter a valid email address"
            isValid = false
        } else {
            binding.tilEmail.error = null
        }

        if (password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"
            isValid = false
        } else {
            binding.tilPassword.error = null
        }

        return isValid
    }
}
