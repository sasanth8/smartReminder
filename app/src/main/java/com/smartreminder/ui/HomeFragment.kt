package com.smartreminder.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.smartreminder.data.UserPreferences
import com.smartreminder.databinding.FragmentHomeBinding
import com.smartreminder.utils.DateUtils
import com.smartreminder.viewmodel.TaskViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var taskAdapter: TaskAdapter
    private val viewModel: TaskViewModel by lazy {
        ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().application)
        )[TaskViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        loadUserData()
        observeTasks()
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(
            onTaskClick = { task ->
                val intent = android.content.Intent(requireContext(), AddEditTaskActivity::class.java)
                intent.putExtra("taskId", task.id)
                startActivity(intent)
            },
            onTaskCheckChanged = { task, isChecked ->
                val updatedTask = task.copy(isCompleted = isChecked)
                viewModel.update(updatedTask)
                if (isChecked) {
                    com.smartreminder.utils.AlarmUtils.cancelAlarm(requireContext(), task.id)
                } else {
                    val timeInMillis = com.smartreminder.utils.DateUtils.getTimeInMillis(task.date, task.time)
                    if (timeInMillis > System.currentTimeMillis()) {
                        com.smartreminder.utils.AlarmUtils.scheduleAlarm(requireContext(), task.id, task.title, task.description, timeInMillis)
                    }
                }
            }
        )
        binding.rvTodayTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = taskAdapter
        }
    }

    private fun loadUserData() {
        val userPrefs = UserPreferences(requireContext())
        lifecycleScope.launch {
            val name = userPrefs.userNameFlow.firstOrNull() ?: "User"
            binding.tvUserName.text = name
        }
    }

    private fun observeTasks() {
        val today = DateUtils.getTodayDateString()
        viewModel.getTasksForDate(today).observe(viewLifecycleOwner) { tasks ->
            taskAdapter.submitList(tasks)
            if (tasks.isEmpty()) {
                binding.tvEmptyState.visibility = View.VISIBLE
                binding.rvTodayTasks.visibility = View.GONE
            } else {
                binding.tvEmptyState.visibility = View.GONE
                binding.rvTodayTasks.visibility = View.VISIBLE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
