package com.smartreminder.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.smartreminder.databinding.ActivityCustomCropBinding
import java.io.File
import java.io.FileOutputStream

class CustomCropActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomCropBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCustomCropBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom + 24)
            insets
        }

        val sourceUriStr = intent.getStringExtra("EXTRA_URI")
        if (sourceUriStr == null) {
            Toast.makeText(this, "No image provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.cropImageView.setImageUriAsync(Uri.parse(sourceUriStr))
        binding.cropImageView.setAspectRatio(1, 1)
        binding.cropImageView.setFixedAspectRatio(true)

        binding.btnCancel.setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }

        binding.btnSave.setOnClickListener {
            val croppedBitmap = binding.cropImageView.croppedImage
            if (croppedBitmap != null) {
                val outputFile = File(cacheDir, "cropped_profile_${System.currentTimeMillis()}.jpg")
                val outStream = FileOutputStream(outputFile)
                croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 90, outStream)
                outStream.flush()
                outStream.close()
                
                val resultIntent = Intent().apply {
                    putExtra("CROPPED_URI", Uri.fromFile(outputFile).toString())
                }
                setResult(Activity.RESULT_OK, resultIntent)
                finish()
            } else {
                Toast.makeText(this, "Failed to crop image", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
