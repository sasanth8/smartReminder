package com.smartreminder.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.smartreminder.MainActivity
import com.smartreminder.data.UserPreferences
import com.smartreminder.databinding.ActivityOtpVerificationBinding
import android.widget.Toast
import kotlinx.coroutines.launch
import android.os.CountDownTimer
import androidx.core.content.ContextCompat
import com.smartreminder.utils.NotificationHelper

class OtpVerificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpVerificationBinding
    private lateinit var expectedOtp: String
    private lateinit var fullName: String
    private lateinit var email: String
    private lateinit var password: String
    
    private var resendTimer: CountDownTimer? = null
    private val TIMER_DURATION: Long = 30000 // 30 seconds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOtpVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        expectedOtp = intent.getStringExtra("EXTRA_OTP") ?: ""
        fullName = intent.getStringExtra("EXTRA_NAME") ?: "User"
        email = intent.getStringExtra("EXTRA_EMAIL") ?: ""
        password = intent.getStringExtra("EXTRA_PASSWORD") ?: ""

        setupOtpInputs()

        binding.ivBack.setOnClickListener { finish() }

        binding.btnVerify.setOnClickListener {
            val entered = "${binding.otp1.text}${binding.otp2.text}${binding.otp3.text}${binding.otp4.text}"
            if (entered == expectedOtp) {
                resendTimer?.cancel()
                saveUserAndProceed()
            } else {
                binding.tvError.visibility = View.VISIBLE
                binding.tvError.text = "Incorrect OTP."
                binding.otp1.requestFocus()
            }
        }
        
        binding.tvResendTimer.setOnClickListener {
            if (binding.tvResendTimer.isEnabled) {
                resendOtp()
            }
        }
        
        startResendTimer()
    }
    
    private fun resendOtp() {
        // Generate new OTP
        expectedOtp = (1000..9999).random().toString()
        NotificationHelper.sendOtpNotification(this, expectedOtp)
        Toast.makeText(this, "A new OTP has been sent.", Toast.LENGTH_SHORT).show()
        
        // Reset and start timer
        startResendTimer()
    }

    private fun startResendTimer() {
        binding.tvResendTimer.isEnabled = false
        binding.tvResendTimer.setTextColor(ContextCompat.getColor(this, android.R.color.darker_gray))
        
        resendTimer?.cancel()
        resendTimer = object : CountDownTimer(TIMER_DURATION, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                binding.tvResendTimer.text = "Resend OTP in ${seconds}s"
            }

            override fun onFinish() {
                binding.tvResendTimer.isEnabled = true
                binding.tvResendTimer.text = "Resend OTP"
                // Change back to primary color
                binding.tvResendTimer.setTextColor(
                    ContextCompat.getColor(this@OtpVerificationActivity, com.smartreminder.R.color.md_theme_light_primary)
                )
            }
        }.start()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        resendTimer?.cancel()
    }

    private fun saveUserAndProceed() {
        val userPrefs = UserPreferences(this)
        lifecycleScope.launch {
            userPrefs.saveUser(fullName, email, password)
            val intent = Intent(this@OtpVerificationActivity, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun setupOtpInputs() {
        val editTexts = arrayOf(binding.otp1, binding.otp2, binding.otp3, binding.otp4)
        for (i in editTexts.indices) {
            editTexts[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    binding.tvError.visibility = View.GONE
                    if (s?.length == 1 && i < editTexts.size - 1) {
                        editTexts[i + 1].requestFocus()
                    } else if (s?.length == 0 && i > 0) {
                        editTexts[i - 1].requestFocus()
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
    }
}
