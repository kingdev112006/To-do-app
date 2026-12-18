package com.example.data.repository

import com.example.data.local.PasswordHasher
import com.example.data.local.SessionManager
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import com.example.data.model.BackendMode
import com.example.data.model.DateHelper
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOption
import com.example.data.model.TaskStats
import com.example.data.model.TaskStatus
import com.example.data.model.UserProfile
import com.example.data.remote.ApiErrorResponse
import com.example.data.remote.ChangePasswordRequest
import com.example.data.remote.LoginRequest
import com.example.data.remote.RegisterRequest
import com.example.data.remote.TaskDto
import com.example.data.remote.TaskPayloadRequest
import com.example.data.remote.TaskStatusRequest
import com.example.data.remote.TodoApiService
import com.example.data.remote.UpdateProfileRequest
import com.example.data.remote.UserDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException
import java.util.UUID

sealed interface RepoResult<out T> {
  data class Success<T>(val data: T, val message: String = "") : RepoResult<T>
  data class Error(val message: String, val isUnauthorized: Boolean = false) : RepoResult<Nothing>
}

data class TasksSnapshot(
  val tasks: List<TaskItem>,
  val stats: TaskStats,
)

class TodoRepository(
  private val api: TodoApiService,
  private val userDao: UserDao,
  private val taskDao: TaskDao,
  private val sessionManager: SessionManager,
) {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val errorAdapter = moshi.adapter(ApiErrorResponse::class.java)

  val backendModeFlow: Flow<BackendMode> = sessionManager.backendModeFlow
  val apiBaseUrlFlow: Flow<String> = sessionManager.apiBaseUrlFlow

  suspend fun warmUp() {
    sessionManager.warmCache()
  }

  suspend fun getBackendMode(): BackendMode = sessionManager.getBackendMode()

  suspend fun setBackendSettings(mode: BackendMode, apiBaseUrl: String) {
    sessionManager.setBackendMode(mode)
    sessionManager.setApiBaseUrl(apiBaseUrl)
    sessionManager.clearSession()
  }

  suspend fun restoreSession(): RepoResult<UserProfile> {
    sessionManager.warmCache()
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> {
        val token = sessionManager.getJwtToken()
        if (token.isNullOrBlank()) {
          return RepoResult.Error("No active session", isUnauthorized = true)
        }
        safeApiCall {
          val resp = api.getMe()
          if (resp.isSuccessful) {
            val user = resp.body()?.data?.user?.toDomain()
              ?: return@safeApiCall RepoResult.Error("Invalid user response", isUnauthorized = true)
            RepoResult.Success(user)
          } else {
            if (resp.code() == 401) sessionManager.clearSession()
            RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
          }
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val userId = sessionManager.getLocalUserId()
        if (userId.isNullOrBlank()) {
          RepoResult.Error("No active session", isUnauthorized = true)
        } else {
          val user = userDao.findById(userId)?.toDomain()
          if (user != null) {
            RepoResult.Success(user)
          } else {
            sessionManager.clearSession()
            RepoResult.Error("Session expired", isUnauthorized = true)
          }
        }
      }
    }
  }

  suspend fun register(
    fullName: String,
    email: String,
    password: String,
    confirmPassword: String,
  ): RepoResult<UserProfile> {
    val cleanEmail = email.trim().lowercase()
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.register(
          RegisterRequest(fullName.trim(), cleanEmail, password, confirmPassword)
        )
        if (resp.isSuccessful) {
          val auth = resp.body()?.data
            ?: return@safeApiCall RepoResult.Error("Invalid server response")
          sessionManager.saveJwtToken(auth.token)
          RepoResult.Success(auth.user.toDomain(), resp.body()?.message ?: "Registered successfully")
        } else {
          RepoResult.Error(parseError(resp.errorBody()))
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val existing = userDao.findByEmail(cleanEmail)
        if (existing != null) {
          return RepoResult.Error("An account with this email address already exists")
        }
        val entity = UserEntity(
          id = UUID.randomUUID().toString(),
          fullName = fullName.trim(),
          email = cleanEmail,
          passwordHash = PasswordHasher.hashPassword(password),
        )
        userDao.insert(entity)
        sessionManager.saveLocalUserId(entity.id)
        RepoResult.Success(entity.toDomain(), "Account registered successfully")
      }
    }
  }

  suspend fun login(email: String, password: String): RepoResult<UserProfile> {
    val cleanEmail = email.trim().lowercase()
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.login(LoginRequest(cleanEmail, password))
        if (resp.isSuccessful) {
          val auth = resp.body()?.data
            ?: return@safeApiCall RepoResult.Error("Invalid server response")
          sessionManager.saveJwtToken(auth.token)
          RepoResult.Success(auth.user.toDomain(), resp.body()?.message ?: "Logged in successfully")
        } else {
          RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val entity = userDao.findByEmail(cleanEmail)
          ?: return RepoResult.Error("Invalid email address or password", isUnauthorized = true)
        if (!PasswordHasher.verifyPassword(password, entity.passwordHash)) {
          return RepoResult.Error("Invalid email address or password", isUnauthorized = true)
        }
        sessionManager.saveLocalUserId(entity.id)
        RepoResult.Success(entity.toDomain(), "Logged in successfully")
      }
    }
  }

  suspend fun logout() {
    sessionManager.clearSession()
  }

  suspend fun fetchTasks(
    search: String = "",
    statusFilter: TaskStatus? = null,
    priorityFilter: TaskPriority? = null,
    dueDateFilter: String? = null,
    category: TaskCategory = TaskCategory.ALL,
    sortBy: TaskSortOption = TaskSortOption.DUE_DATE,
  ): RepoResult<TasksSnapshot> {
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.getTasks(
          search = search.trim().ifEmpty { null },
          status = statusFilter?.label,
          priority = priorityFilter?.label,
          dueDate = dueDateFilter?.ifBlank { null },
          category = category.apiValue,
          sortBy = sortBy.apiValue,
        )
        handleTaskListResponse(resp)
      }
      BackendMode.LOCAL_SANDBOX -> {
        val ownerId = sessionManager.getLocalUserId()
          ?: return RepoResult.Error("Authentication required", isUnauthorized = true)
        val allOwned = taskDao.getTasksByOwner(ownerId).map { it.toDomain() }
        val stats = computeStats(allOwned)
        val nowKey = DateHelper.currentDateTimeKey()
        val queryLower = search.trim().lowercase()

        val filtered = allOwned
          .filter { task ->
            val matchesSearch =
              queryLower.isEmpty() ||
                task.title.lowercase().contains(queryLower) ||
                task.description.lowercase().contains(queryLower)
            val matchesStatus = statusFilter == null || task.status == statusFilter
            val matchesPriority = priorityFilter == null || task.priority == priorityFilter
            val matchesDate = dueDateFilter.isNullOrBlank() || task.dueDate == dueDateFilter
            val matchesCategory = when (category) {
              TaskCategory.ALL -> true
              TaskCategory.PENDING -> task.status == TaskStatus.PENDING
              TaskCategory.COMPLETED -> task.status == TaskStatus.COMPLETED
              TaskCategory.OVERDUE ->
                DateHelper.isOverdue(task.dueDate, task.dueTime, task.status, nowKey)
              TaskCategory.UPCOMING ->
                DateHelper.isUpcoming(task.dueDate, task.dueTime, task.status, nowKey)
            }
            matchesSearch && matchesStatus && matchesPriority && matchesDate && matchesCategory
          }
          .let { list ->
            when (sortBy) {
              TaskSortOption.DUE_DATE -> list.sortedBy { "${it.dueDate}T${it.dueTime}" }
              TaskSortOption.PRIORITY -> list.sortedWith(
                compareByDescending<TaskItem> { it.priority.rank }
                  .thenBy { "${it.dueDate}T${it.dueTime}" }
              )
              TaskSortOption.NEWEST -> list.sortedByDescending { it.createdAtMillis }
              TaskSortOption.OLDEST -> list.sortedBy { it.createdAtMillis }
            }
          }

        RepoResult.Success(TasksSnapshot(filtered, stats))
      }
    }
  }

  suspend fun createTask(
    title: String,
    description: String,
    priority: TaskPriority,
    dueDate: String,
    dueTime: String,
    status: TaskStatus,
  ): RepoResult<TaskItem> {
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.createTask(
          TaskPayloadRequest(
            title = title.trim(),
            description = description.trim(),
            priority = priority.label,
            dueDate = dueDate,
            dueTime = dueTime,
            status = status.label,
          )
        )
        if (resp.isSuccessful) {
          val task = resp.body()?.data?.task?.toDomain()
            ?: return@safeApiCall RepoResult.Error("Invalid task response")
          RepoResult.Success(task, resp.body()?.message ?: "Task created successfully")
        } else {
          RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val ownerId = sessionManager.getLocalUserId()
          ?: return RepoResult.Error("Authentication required", isUnauthorized = true)
        val entity = TaskEntity(
          id = UUID.randomUUID().toString(),
          userId = ownerId,
          title = title.trim(),
          description = description.trim(),
          priority = priority.label,
          dueDate = dueDate,
          dueTime = dueTime,
          status = status.label,
        )
        taskDao.insert(entity)
        RepoResult.Success(entity.toDomain(), "Task created successfully")
      }
    }
  }

  suspend fun updateTask(
    taskId: String,
    title: String,
    description: String,
    priority: TaskPriority,
    dueDate: String,
    dueTime: String,
    status: TaskStatus,
  ): RepoResult<TaskItem> {
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.updateTask(
          taskId,
          TaskPayloadRequest(
            title = title.trim(),
            description = description.trim(),
            priority = priority.label,
            dueDate = dueDate,
            dueTime = dueTime,
            status = status.label,
          ),
        )
        if (resp.isSuccessful) {
          val task = resp.body()?.data?.task?.toDomain()
            ?: return@safeApiCall RepoResult.Error("Invalid task response")
          RepoResult.Success(task, resp.body()?.message ?: "Task updated successfully")
        } else {
          RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val ownerId = sessionManager.getLocalUserId()
          ?: return RepoResult.Error("Authentication required", isUnauthorized = true)
        val existing = taskDao.getOwnedTask(taskId, ownerId)
          ?: return RepoResult.Error("Access denied or task not found")
        val updated = existing.copy(
          title = title.trim(),
          description = description.trim(),
          priority = priority.label,
          dueDate = dueDate,
          dueTime = dueTime,
          status = status.label,
        )
        taskDao.update(updated)
        RepoResult.Success(updated.toDomain(), "Task updated successfully")
      }
    }
  }

  suspend fun toggleTaskStatus(task: TaskItem): RepoResult<TaskItem> {
    val nextStatus = if (task.isCompleted) TaskStatus.PENDING else TaskStatus.COMPLETED
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.updateTaskStatus(task.id, TaskStatusRequest(nextStatus.label))
        if (resp.isSuccessful) {
          val updated = resp.body()?.data?.task?.toDomain()
            ?: return@safeApiCall RepoResult.Error("Invalid task response")
          RepoResult.Success(updated, resp.body()?.message ?: "Task status updated")
        } else {
          RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val ownerId = sessionManager.getLocalUserId()
          ?: return RepoResult.Error("Authentication required", isUnauthorized = true)
        val existing = taskDao.getOwnedTask(task.id, ownerId)
          ?: return RepoResult.Error("Access denied or task not found")
        val updated = existing.copy(status = nextStatus.label)
        taskDao.update(updated)
        RepoResult.Success(
          updated.toDomain(),
          if (nextStatus == TaskStatus.COMPLETED) "Task marked as completed" else "Task reopened",
        )
      }
    }
  }

  suspend fun deleteTask(taskId: String): RepoResult<Unit> {
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.deleteTask(taskId)
        if (resp.isSuccessful) {
          RepoResult.Success(Unit, resp.body()?.message ?: "Task deleted permanently")
        } else {
          RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val ownerId = sessionManager.getLocalUserId()
          ?: return RepoResult.Error("Authentication required", isUnauthorized = true)
        val deleted = taskDao.deleteOwnedTask(taskId, ownerId)
        if (deleted > 0) {
          RepoResult.Success(Unit, "Task deleted permanently")
        } else {
          RepoResult.Error("Access denied or task not found")
        }
      }
    }
  }

  suspend fun updateProfile(fullName: String, phone: String, bio: String): RepoResult<UserProfile> {
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.updateProfile(
          UpdateProfileRequest(fullName.trim(), phone.trim(), bio.trim())
        )
        if (resp.isSuccessful) {
          val user = resp.body()?.data?.user?.toDomain()
            ?: return@safeApiCall RepoResult.Error("Invalid user response")
          RepoResult.Success(user, resp.body()?.message ?: "Profile updated successfully")
        } else {
          RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val ownerId = sessionManager.getLocalUserId()
          ?: return RepoResult.Error("Authentication required", isUnauthorized = true)
        val existing = userDao.findById(ownerId)
          ?: return RepoResult.Error("User not found", isUnauthorized = true)
        val updated = existing.copy(
          fullName = fullName.trim(),
          phone = phone.trim(),
          bio = bio.trim(),
        )
        userDao.update(updated)
        RepoResult.Success(updated.toDomain(), "Profile updated successfully")
      }
    }
  }

  suspend fun changePassword(
    currentPassword: String,
    newPassword: String,
    confirmPassword: String,
  ): RepoResult<Unit> {
    return when (sessionManager.getBackendMode()) {
      BackendMode.REMOTE_NODE_API -> safeApiCall {
        val resp = api.changePassword(
          ChangePasswordRequest(currentPassword, newPassword, confirmPassword)
        )
        if (resp.isSuccessful) {
          RepoResult.Success(Unit, resp.body()?.message ?: "Password changed successfully")
        } else {
          RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
        }
      }
      BackendMode.LOCAL_SANDBOX -> {
        val ownerId = sessionManager.getLocalUserId()
          ?: return RepoResult.Error("Authentication required", isUnauthorized = true)
        val existing = userDao.findById(ownerId)
          ?: return RepoResult.Error("User not found", isUnauthorized = true)
        if (!PasswordHasher.verifyPassword(currentPassword, existing.passwordHash)) {
          return RepoResult.Error("Current password is incorrect")
        }
        val updated = existing.copy(passwordHash = PasswordHasher.hashPassword(newPassword))
        userDao.update(updated)
        RepoResult.Success(Unit, "Password changed successfully")
      }
    }
  }

  private fun computeStats(tasks: List<TaskItem>): TaskStats {
    val nowKey = DateHelper.currentDateTimeKey()
    var pending = 0
    var completed = 0
    var overdue = 0
    var upcoming = 0
    for (task in tasks) {
      if (task.status == TaskStatus.COMPLETED) {
        completed++
      } else {
        pending++
        if (DateHelper.isOverdue(task.dueDate, task.dueTime, task.status, nowKey)) {
          overdue++
        } else {
          upcoming++
        }
      }
    }
    return TaskStats(tasks.size, pending, completed, overdue, upcoming)
  }

  private fun handleTaskListResponse(
    resp: Response<com.example.data.remote.ApiResponse<com.example.data.remote.TaskListDataDto>>
  ): RepoResult<TasksSnapshot> {
    return if (resp.isSuccessful) {
      val data = resp.body()?.data
      val tasks = data?.tasks?.map { it.toDomain() } ?: emptyList()
      val stats = data?.stats?.let {
        TaskStats(it.total, it.pending, it.completed, it.overdue, it.upcoming)
      } ?: TaskStats()
      RepoResult.Success(TasksSnapshot(tasks, stats))
    } else {
      RepoResult.Error(parseError(resp.errorBody()), isUnauthorized = resp.code() == 401)
    }
  }

  private suspend fun <T> safeApiCall(block: suspend () -> RepoResult<T>): RepoResult<T> {
    return try {
      block()
    } catch (_: IOException) {
      RepoResult.Error(
        "Could not connect to Node.js server at ${sessionManager.cachedBaseUrl}. Start the backend or switch to On-Device Sandbox."
      )
    } catch (e: Exception) {
      RepoResult.Error(e.message ?: "Unexpected network error")
    }
  }

  private fun parseError(errorBody: ResponseBody?): String {
    val raw = errorBody?.string() ?: return "Request failed"
    return runCatching { errorAdapter.fromJson(raw)?.message }.getOrNull() ?: "Request failed"
  }

  private fun UserDto.toDomain() = UserProfile(id, fullName, email, phone, bio)
  private fun UserEntity.toDomain() = UserProfile(id, fullName, email, phone, bio)

  private fun TaskDto.toDomain() = TaskItem(
    id = id,
    userId = userId,
    title = title,
    description = description,
    priority = TaskPriority.fromString(priority),
    dueDate = dueDate,
    dueTime = dueTime,
    status = TaskStatus.fromString(status),
  )

  private fun TaskEntity.toDomain() = TaskItem(
    id = id,
    userId = userId,
    title = title,
    description = description,
    priority = TaskPriority.fromString(priority),
    dueDate = dueDate,
    dueTime = dueTime,
    status = TaskStatus.fromString(status),
    createdAtMillis = createdAtMillis,
  )
}
