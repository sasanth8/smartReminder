package com.smartreminder.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.smartreminder.data.AppDatabase
import com.smartreminder.databinding.FragmentReportsBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ReportsFragment : Fragment() {

    private var _binding: FragmentReportsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val taskDao = AppDatabase.getDatabase(requireContext()).taskDao()

        lifecycleScope.launch {
            // Collect tasks as a stream. Whenever a task is added/completed/deleted globally, this block fires.
            taskDao.getAllTasks().collectLatest { tasks ->
                val totalTasks = tasks.size
                val completedTasks = tasks.count { it.isCompleted }
                val pendingTasks = totalTasks - completedTasks

                val percentage = if (totalTasks > 0) {
                    ((completedTasks.toFloat() / totalTasks.toFloat()) * 100).toInt()
                } else {
                    0
                }

                // Update UI bounds
                binding.tvCompletedCount.text = completedTasks.toString()
                binding.tvPendingCount.text = pendingTasks.toString()
                binding.tvPercentage.text = "$percentage%"
                
                binding.tvDynamicMotivation.text = "You've finished $completedTasks out of $totalTasks tasks."
                
                if (percentage == 100 && totalTasks > 0) {
                    binding.tvMotivationTitle.text = "Incredible!"
                } else if (percentage >= 50) {
                    binding.tvMotivationTitle.text = "Great Job!"
                } else {
                    binding.tvMotivationTitle.text = "Keep Going!"
                }
                
                // Animate or directly set the progress ring
                binding.progressCircular.progress = percentage
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
