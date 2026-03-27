package com.smartreminder.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.smartreminder.databinding.FragmentTasksBinding
import com.smartreminder.viewmodel.TaskViewModel

class TasksFragment : Fragment() {
    private var _binding: FragmentTasksBinding? = null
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
        _binding = FragmentTasksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        observeTasks()

        binding.fabAddTask.setOnClickListener {
            val intent = android.content.Intent(requireContext(), AddEditTaskActivity::class.java)
            startActivity(intent)
        }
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
        binding.rvAllTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = taskAdapter
        }

        val swipeHandler = object : androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(0, androidx.recyclerview.widget.ItemTouchHelper.LEFT or androidx.recyclerview.widget.ItemTouchHelper.RIGHT) {
            override fun onMove(
                recyclerView: androidx.recyclerview.widget.RecyclerView,
                viewHolder: androidx.recyclerview.widget.RecyclerView.ViewHolder,
                target: androidx.recyclerview.widget.RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: androidx.recyclerview.widget.RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val task = taskAdapter.currentList[position]
                
                if (direction == androidx.recyclerview.widget.ItemTouchHelper.LEFT) {
                    showDeleteConfirmationDialog(task, position)
                } else {
                    // Reschedule (Right Swipe)
                    val intent = android.content.Intent(requireContext(), AddEditTaskActivity::class.java)
                    intent.putExtra("taskId", task.id)
                    startActivity(intent)
                    taskAdapter.notifyItemChanged(position) // Reset the swipe state
                }
            }
        }
        androidx.recyclerview.widget.ItemTouchHelper(swipeHandler).attachToRecyclerView(binding.rvAllTasks)
    }

    private fun showDeleteConfirmationDialog(task: com.smartreminder.data.Task, position: Int) {
        val bottomSheetDialog = com.google.android.material.bottomsheet.BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(com.smartreminder.R.layout.bottom_sheet_delete, null)
        bottomSheetDialog.setContentView(view)

        val tvDeleteTitle = view.findViewById<android.widget.TextView>(com.smartreminder.R.id.tvDeleteTitle)
        tvDeleteTitle.text = task.title

        val btnConfirmDelete = view.findViewById<android.view.View>(com.smartreminder.R.id.btnConfirmDelete)
        val btnCancelDelete = view.findViewById<android.view.View>(com.smartreminder.R.id.btnCancelDelete)

        btnConfirmDelete.setOnClickListener {
            viewModel.delete(task)
            com.smartreminder.utils.AlarmUtils.cancelAlarm(requireContext(), task.id)
            bottomSheetDialog.dismiss()
        }

        btnCancelDelete.setOnClickListener {
            taskAdapter.notifyItemChanged(position)
            bottomSheetDialog.dismiss()
        }

        bottomSheetDialog.setOnCancelListener {
            taskAdapter.notifyItemChanged(position)
        }

        bottomSheetDialog.show()
    }

    private fun observeTasks() {
        viewModel.allTasks.observe(viewLifecycleOwner) { tasks ->
            taskAdapter.submitList(tasks)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
