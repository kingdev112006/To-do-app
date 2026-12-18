package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class TaskPriority(val label: String, val rank: Int) {
  HIGH("High", 3),
  MEDIUM("Medium", 2),
  LOW("Low", 1);

  companion object {
    fun fromString(value: String): TaskPriority =
      entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: MEDIUM
  }
}

enum class TaskStatus(val label: String) {
  PENDING("Pending"),
  COMPLETED("Completed");

  companion object {
    fun fromString(value: String): TaskStatus =
      entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: PENDING
  }
}

enum class TaskCategory(val apiValue: String, val title: String) {
  ALL("all", "All Tasks"),
  PENDING("pending", "Pending Tasks"),
  COMPLETED("completed", "Completed Tasks"),
  OVERDUE("overdue", "Overdue Tasks"),
  UPCOMING("upcoming", "Upcoming Tasks"),
}

enum class TaskSortOption(val apiValue: String, val label: String) {
  DUE_DATE("dueDate", "Due Date"),
  PRIORITY("priority", "Priority"),
  NEWEST("newest", "Newest First"),
  OLDEST("oldest", "Oldest First"),
}

enum class BackendMode(val label: String) {
  LOCAL_SANDBOX("On-Device Sandbox (Emulator Ready)"),
  REMOTE_NODE_API("Node.js + MongoDB REST API"),
}

data class UserProfile(
  val id: String,
  val fullName: String,
  val email: String,
  val phone: String = "",
  val bio: String = "",
)

data class TaskItem(
  val id: String,
  val userId: String,
  val title: String,
  val description: String,
  val priority: TaskPriority,
  val dueDate: String,
  val dueTime: String,
  val status: TaskStatus,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val isCompleted: Boolean
    get() = status == TaskStatus.COMPLETED

  val isOverdue: Boolean
    get() = DateHelper.isOverdue(dueDate, dueTime, status)

  val isUpcoming: Boolean
    get() = DateHelper.isUpcoming(dueDate, dueTime, status)
}

data class TaskStats(
  val total: Int = 0,
  val pending: Int = 0,
  val completed: Int = 0,
  val overdue: Int = 0,
  val upcoming: Int = 0,
)

object DateHelper {
  private val datePattern = Regex("""^\d{4}-\d{2}-\d{2}$""")
  private val timePattern = Regex("""^([01]\d|2[0-3]):[0-5]\d$""")

  fun currentDateString(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Calendar.getInstance().time)
  }

  fun tomorrowDateString(): String {
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(cal.time)
  }

  fun currentDateTimeKey(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
    return sdf.format(Calendar.getInstance().time)
  }

  fun isValidDate(date: String): Boolean {
    if (!datePattern.matches(date)) return false
    return runCatching {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
      sdf.parse(date) != null
    }.getOrDefault(false)
  }

  fun isValidTime(time: String): Boolean = timePattern.matches(time)

  fun isOverdue(
    dueDate: String,
    dueTime: String,
    status: TaskStatus,
    referenceDateTimeKey: String = currentDateTimeKey(),
  ): Boolean {
    if (status == TaskStatus.COMPLETED) return false
    return "${dueDate}T${dueTime}" < referenceDateTimeKey
  }

  fun isUpcoming(
    dueDate: String,
    dueTime: String,
    status: TaskStatus,
    referenceDateTimeKey: String = currentDateTimeKey(),
  ): Boolean {
    if (status == TaskStatus.COMPLETED) return false
    return "${dueDate}T${dueTime}" >= referenceDateTimeKey
  }

  fun formatDisplayDate(dueDate: String): String {
    return runCatching {
      val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      val formatter = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
      val parsed = parser.parse(dueDate) ?: return dueDate
      formatter.format(parsed)
    }.getOrDefault(dueDate)
  }

  fun formatDisplayTime(dueTime: String): String {
    return runCatching {
      val parser = SimpleDateFormat("HH:mm", Locale.US)
      val formatter = SimpleDateFormat("h:mm a", Locale.US)
      val parsed = parser.parse(dueTime) ?: return dueTime
      formatter.format(parsed)
    }.getOrDefault(dueTime)
  }
}

object InputValidators {
  private val emailRegex = Regex("""^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$""")

  fun validateName(name: String): String? {
    val trimmed = name.trim()
    return when {
      trimmed.isEmpty() -> "Full name is required"
      trimmed.length < 2 -> "Full name must be at least 2 characters"
      trimmed.length > 80 -> "Full name cannot exceed 80 characters"
      else -> null
    }
  }

  fun validateEmail(email: String): String? {
    val trimmed = email.trim()
    return when {
      trimmed.isEmpty() -> "Email address is required"
      !emailRegex.matches(trimmed) -> "Please enter a valid email address"
      else -> null
    }
  }

  fun validatePassword(password: String, label: String = "Password"): String? = when {
    password.isEmpty() -> "$label is required"
    password.length < 8 -> "$label must be at least 8 characters"
    !password.any { it.isLetter() } || !password.any { it.isDigit() } ->
      "$label must include at least one letter and one number"
    else -> null
  }

  fun validateConfirmPassword(confirm: String, password: String): String? = when {
    confirm.isEmpty() -> "Please confirm your password"
    confirm != password -> "Passwords do not match"
    else -> null
  }

  fun validateTaskTitle(title: String): String? {
    val trimmed = title.trim()
    return when {
      trimmed.isEmpty() -> "Task title is required"
      trimmed.length > 120 -> "Task title cannot exceed 120 characters"
      else -> null
    }
  }

  fun validateTaskDescription(description: String): String? =
    if (description.trim().length > 1000) "Description cannot exceed 1000 characters" else null
}
