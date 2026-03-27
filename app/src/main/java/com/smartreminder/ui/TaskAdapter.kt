package com.smartreminder.ui

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartreminder.data.Task
import com.smartreminder.databinding.ItemTaskBinding

class TaskAdapter(
    private val onTaskClick: (Task) -> Unit,
    private val onTaskCheckChanged: (Task, Boolean) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TaskViewHolder(private val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(task: Task) {
            binding.tvTaskTitle.text = task.title
            binding.tvTaskTime.text = "${task.date}, ${task.time}"
            binding.cbComplete.setOnCheckedChangeListener(null)
            binding.cbComplete.isChecked = task.isCompleted

            val context = binding.root.context
            if (task.isCompleted) {
                binding.tvTaskTitle.paintFlags = binding.tvTaskTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.root.setCardBackgroundColor(androidx.core.content.ContextCompat.getColor(context, com.smartreminder.R.color.task_completed_bg))
                binding.tvTaskTitle.alpha = 0.6f
                binding.tvTaskTime.alpha = 0.6f
            } else {
                binding.tvTaskTitle.paintFlags = binding.tvTaskTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.root.setCardBackgroundColor(androidx.core.content.ContextCompat.getColor(context, com.smartreminder.R.color.card_background))
                binding.tvTaskTitle.alpha = 1.0f
                binding.tvTaskTime.alpha = 1.0f
            }

            binding.cbComplete.setOnCheckedChangeListener { _, isChecked ->
                onTaskCheckChanged(task, isChecked)
            }

            binding.root.setOnClickListener {
                onTaskClick(task)
            }
        }
    }

    class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean {
            return oldItem == newItem
        }
    }
}
