package com.smartreminder.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.smartreminder.data.Task
import com.smartreminder.databinding.ActivityAddEditTaskBinding
import com.smartreminder.utils.AlarmUtils
import com.smartreminder.utils.DateUtils
import com.smartreminder.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class AddEditTaskActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddEditTaskBinding
    private lateinit var viewModel: TaskViewModel
    
    private var taskIdToEdit: Int = -1
    private var isEditMode = false
    private var existingTask: Task? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAddEditTaskBinding.inflate(layoutInflater)
        setContentView(binding.root)

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        )[TaskViewModel::class.java]

        if (intent.hasExtra("taskId")) {
            taskIdToEdit = intent.getIntExtra("taskId", -1)
            isEditMode = taskIdToEdit != -1
        }

        if (isEditMode) {
            binding.toolbar.title = "Edit Task"
            binding.btnSave.text = "Update Task"
            loadTask()
        } else {
            binding.etDate.setText(DateUtils.getTodayDateString())
            binding.etTime.setText("10:00")
        }

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.etDate.setOnClickListener { showDatePicker() }
        binding.etTime.setOnClickListener { showTimePicker() }

        binding.btnSave.setOnClickListener { saveTask() }
    }

    private fun loadTask() {
        viewModel.getTaskById(taskIdToEdit).observe(this) { task ->
            task?.let {
                if (existingTask == null) {
                    binding.etTitle.setText(it.title)
                    binding.etDesc.setText(it.description)
                    binding.etDate.setText(it.date)
                    binding.etTime.setText(it.time)
                }
                existingTask = it
            }
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val dateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            binding.etDate.setText(dateStr)
        }, year, month, day).show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        TimePickerDialog(this, { _, selectedHour, selectedMinute ->
            val timeStr = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
            binding.etTime.setText(timeStr)
        }, hour, minute, true).show()
    }

    private fun saveTask() {
        val title = binding.etTitle.text.toString().trim()
        val desc = binding.etDesc.text.toString().trim()
        val date = binding.etDate.text.toString().trim()
        val time = binding.etTime.text.toString().trim()

        if (title.isEmpty()) {
            Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (date.isEmpty() || time.isEmpty()) {
            Toast.makeText(this, "Please select date and time", Toast.LENGTH_SHORT).show()
            return
        }

        val task = Task(
            id = if (isEditMode) taskIdToEdit else 0,
            title = title,
            description = desc,
            date = date,
            time = time,
            isCompleted = existingTask?.isCompleted ?: false
        )

        lifecycleScope.launch {
            if (isEditMode) {
                viewModel.update(task)
                val timeInMillis = DateUtils.getTimeInMillis(date, time)
                if (timeInMillis > System.currentTimeMillis() && !task.isCompleted) {
                    AlarmUtils.scheduleAlarm(this@AddEditTaskActivity, taskIdToEdit, title, desc, timeInMillis)
                } else {
                    AlarmUtils.cancelAlarm(this@AddEditTaskActivity, taskIdToEdit)
                }
            } else {
                val newId = viewModel.insertAndGetId(task)
                val timeInMillis = DateUtils.getTimeInMillis(date, time)
                if (timeInMillis > System.currentTimeMillis()) {
                    AlarmUtils.scheduleAlarm(this@AddEditTaskActivity, newId.toInt(), title, desc, timeInMillis)
                }
            }
            finish()
        }
    }
}
