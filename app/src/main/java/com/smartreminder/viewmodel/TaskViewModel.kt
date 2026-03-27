package com.smartreminder.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.smartreminder.data.AppDatabase
import com.smartreminder.data.Task
import com.smartreminder.repository.TaskRepository
import kotlinx.coroutines.launch

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskRepository
    val allTasks: LiveData<List<Task>>

    init {
        val taskDao = AppDatabase.getDatabase(application).taskDao()
        repository = TaskRepository(taskDao)
        allTasks = repository.allTasks.asLiveData()
    }

    fun getTasksForDate(date: String): LiveData<List<Task>> {
        return repository.getTasksForDate(date).asLiveData()
    }

    fun getTaskById(taskId: Int): LiveData<Task> {
        return repository.getTaskById(taskId).asLiveData()
    }

    suspend fun insertAndGetId(task: Task): Long {
        return repository.insert(task)
    }

    fun insert(task: Task) = viewModelScope.launch {
        repository.insert(task)
    }

    fun update(task: Task) = viewModelScope.launch {
        repository.update(task)
    }

    fun delete(task: Task) = viewModelScope.launch {
        repository.delete(task)
    }
}
