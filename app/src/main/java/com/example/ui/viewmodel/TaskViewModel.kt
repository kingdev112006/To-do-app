package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOption
import com.example.data.model.TaskStats
import com.example.data.model.TaskStatus
import com.example.data.repository.RepoResult
import com.example.data.repository.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskUiState(
  val tasks: List<TaskItem> = emptyList(),
  val allUserTasks: List<TaskItem> = emptyList(),
  val stats: TaskStats = TaskStats(),
  val activeCategory: TaskCategory = TaskCategory.ALL,
  val searchQuery: String = "",
  val statusFilter: TaskStatus? = null,
  val priorityFilter: TaskPriority? = null,
  val dueDateFilter: String? = null,
  val sortOption: TaskSortOption = TaskSortOption.DUE_DATE,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val feedbackMessage: String? = null,
) {
  val hasActiveFilters: Boolean
    get() = searchQuery.isNotBlank() ||
      statusFilter != null ||
      priorityFilter != null ||
      !dueDateFilter.isNullOrBlank() ||
      sortOption != TaskSortOption.DUE_DATE
}

class TaskViewModel(private val repository: TodoRepository) : ViewModel() {
  private val _uiState = MutableStateFlow(TaskUiState())
  val uiState: StateFlow<TaskUiState> = _uiState.asStateFlow()

  fun clearMessages() {
    _uiState.update { it.copy(errorMessage = null, feedbackMessage = null) }
  }

  fun resetOnLogout() {
    _uiState.value = TaskUiState()
  }

  fun refresh(
    category: TaskCategory = _uiState.value.activeCategory,
    onUnauthorized: () -> Unit = {},
  ) {
    _uiState.update { it.copy(activeCategory = category, isLoading = true, errorMessage = null) }
    viewModelScope.launch {
      val s = _uiState.value
      when (
        val res = repository.fetchTasks(
          search = s.searchQuery,
          statusFilter = s.statusFilter,
          priorityFilter = s.priorityFilter,
          dueDateFilter = s.dueDateFilter,
          category = category,
          sortBy = s.sortOption,
        )
      ) {
        is RepoResult.Success -> {
          val dashboardRes =
            if (category == TaskCategory.ALL && !s.hasActiveFilters) {
              res.data.tasks
            } else {
              (repository.fetchTasks(category = TaskCategory.ALL) as? RepoResult.Success)
                ?.data?.tasks ?: res.data.tasks
            }
          _uiState.update {
            it.copy(
              tasks = res.data.tasks,
              allUserTasks = dashboardRes,
              stats = res.data.stats,
              isLoading = false,
            )
          }
        }
        is RepoResult.Error -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
          if (res.isUnauthorized) onUnauthorized()
        }
      }
    }
  }

  fun setSearchQuery(query: String, onUnauthorized: () -> Unit = {}) {
    _uiState.update { it.copy(searchQuery = query) }
    refresh(onUnauthorized = onUnauthorized)
  }

  fun applyFilters(
    status: TaskStatus?,
    priority: TaskPriority?,
    dueDate: String?,
    sortOption: TaskSortOption,
    onUnauthorized: () -> Unit = {},
  ) {
    _uiState.update {
      it.copy(
        statusFilter = status,
        priorityFilter = priority,
        dueDateFilter = dueDate?.ifBlank { null },
        sortOption = sortOption,
      )
    }
    refresh(onUnauthorized = onUnauthorized)
  }

  fun clearFilters(onUnauthorized: () -> Unit = {}) {
    _uiState.update {
      it.copy(
        searchQuery = "",
        statusFilter = null,
        priorityFilter = null,
        dueDateFilter = null,
        sortOption = TaskSortOption.DUE_DATE,
      )
    }
    refresh(onUnauthorized = onUnauthorized)
  }

  fun createTask(
    title: String,
    description: String,
    priority: TaskPriority,
    dueDate: String,
    dueTime: String,
    status: TaskStatus,
    onSuccess: () -> Unit,
    onUnauthorized: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      when (val res = repository.createTask(title, description, priority, dueDate, dueTime, status)) {
        is RepoResult.Success -> {
          _uiState.update { it.copy(feedbackMessage = res.message) }
          refresh(onUnauthorized = onUnauthorized)
          onSuccess()
        }
        is RepoResult.Error -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
          if (res.isUnauthorized) onUnauthorized()
        }
      }
    }
  }

  fun updateTask(
    taskId: String,
    title: String,
    description: String,
    priority: TaskPriority,
    dueDate: String,
    dueTime: String,
    status: TaskStatus,
    onSuccess: () -> Unit,
    onUnauthorized: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      when (
        val res = repository.updateTask(
          taskId,
          title,
          description,
          priority,
          dueDate,
          dueTime,
          status,
        )
      ) {
        is RepoResult.Success -> {
          _uiState.update { it.copy(feedbackMessage = res.message) }
          refresh(onUnauthorized = onUnauthorized)
          onSuccess()
        }
        is RepoResult.Error -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
          if (res.isUnauthorized) onUnauthorized()
        }
      }
    }
  }

  fun toggleStatus(task: TaskItem, onUnauthorized: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = repository.toggleTaskStatus(task)) {
        is RepoResult.Success -> {
          _uiState.update { it.copy(feedbackMessage = res.message) }
          refresh(onUnauthorized = onUnauthorized)
        }
        is RepoResult.Error -> {
          _uiState.update { it.copy(errorMessage = res.message) }
          if (res.isUnauthorized) onUnauthorized()
        }
      }
    }
  }

  fun deleteTask(
    taskId: String,
    onDeleted: () -> Unit = {},
    onUnauthorized: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (val res = repository.deleteTask(taskId)) {
        is RepoResult.Success -> {
          _uiState.update { it.copy(feedbackMessage = res.message) }
          refresh(onUnauthorized = onUnauthorized)
          onDeleted()
        }
        is RepoResult.Error -> {
          _uiState.update { it.copy(errorMessage = res.message) }
          if (res.isUnauthorized) onUnauthorized()
        }
      }
    }
  }

  fun findTaskById(taskId: String): TaskItem? =
    _uiState.value.tasks.firstOrNull { it.id == taskId }
      ?: _uiState.value.allUserTasks.firstOrNull { it.id == taskId }

  class Factory(private val repository: TodoRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = TaskViewModel(repository) as T
  }
}
