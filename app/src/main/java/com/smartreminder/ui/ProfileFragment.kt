package com.smartreminder.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.smartreminder.data.UserPreferences
import com.smartreminder.databinding.FragmentProfileBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.smartreminder.R
import com.smartreminder.data.AppDatabase
import com.smartreminder.utils.AlarmUtils

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import coil.load
import coil.transform.CircleCropTransformation
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCustomCamera()
        } else {
            Toast.makeText(requireContext(), "Camera permission is required", Toast.LENGTH_SHORT).show()
        }
    }

    private val customCameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uriStr = result.data?.getStringExtra("SAVED_URI")
            if (uriStr != null) {
                launchImageCropper(Uri.parse(uriStr))
            }
        }
    }

    private val pickMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            launchImageCropper(uri)
        }
    }

    private val customCropLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val croppedUriStr = result.data?.getStringExtra("CROPPED_URI")
            if (croppedUriStr != null) {
                lifecycleScope.launch(Dispatchers.IO) {
                    val userPrefs = UserPreferences(requireContext())
                    userPrefs.saveProfileImageUri(croppedUriStr)
                }
            }
        }
    }

    private fun launchImageCropper(uri: Uri) {
        val intent = Intent(requireContext(), CustomCropActivity::class.java).apply {
            putExtra("EXTRA_URI", uri.toString())
        }
        customCropLauncher.launch(intent)
    }

    private fun launchCustomCamera() {
        val intent = Intent(requireContext(), CustomCameraActivity::class.java)
        customCameraLauncher.launch(intent)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val userPrefs = UserPreferences(requireContext())

        lifecycleScope.launch {
            val name = userPrefs.userNameFlow.firstOrNull() ?: "User"
            val email = userPrefs.userEmailFlow.firstOrNull() ?: ""
            binding.tvProfileName.text = name
            binding.tvProfileEmail.text = email
        }

        lifecycleScope.launch {
            userPrefs.profileImageUriFlow.collect { uriStr ->
                if (uriStr != null) {
                    binding.ivAvatar.load(Uri.parse(uriStr)) {
                        crossfade(true)
                        transformations(CircleCropTransformation())
                    }
                } else {
                    binding.ivAvatar.load(R.drawable.ic_default_avatar) {
                        transformations(CircleCropTransformation())
                    }
                }
            }
        }

        binding.avatarContainer.setOnClickListener {
            val options = arrayOf("Take Photo", "Choose from Gallery")
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Update Profile Picture")
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> {
                            if (ContextCompat.checkSelfPermission(
                                    requireContext(),
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                launchCustomCamera()
                            } else {
                                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                        1 -> {
                            pickMediaLauncher.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        }
                    }
                }
                .show()
        }

        binding.btnLogout.setOnClickListener {
            lifecycleScope.launch(Dispatchers.IO) {
                // Cancel all active alarms
                val dao = AppDatabase.getDatabase(requireContext()).taskDao()
                val tasks = dao.getAllTasksList()
                tasks.forEach { task ->
                    AlarmUtils.cancelAlarm(requireContext(), task.id)
                }
                // Clear the database
                dao.deleteAllTasks()
                userPrefs.clearUser()
                
                withContext(Dispatchers.Main) {
                    val intent = Intent(requireActivity(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    requireActivity().finish()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
