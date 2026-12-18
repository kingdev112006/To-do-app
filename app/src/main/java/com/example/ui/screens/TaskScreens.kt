package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DateHelper
import com.example.data.model.InputValidators
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOption
import com.example.data.model.TaskStatus
import com.example.ui.components.DeleteTaskDialog
import com.example.ui.components.EmptyTasksView
import com.example.ui.components.PriorityBadge
import com.example.ui.components.TaskCardItem
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange
import com.example.ui.viewmodel.TaskUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
  taskState: TaskUiState,
  showBackArrow: Boolean,
  onBack: () -> Unit,
  onSelectCategory: (TaskCategory) -> Unit,
  onSearchChange: (String) -> Unit,
  onApplyFilters: (TaskStatus?, TaskPriority?, String?, TaskSortOption) -> Unit,
  onClearFilters: () -> Unit,
  onOpenAddTask: () -> Unit,
  onOpenTaskDetail: (TaskItem) -> Unit,
  onOpenEditTask: (TaskItem) -> Unit,
  onToggleTaskStatus: (TaskItem) -> Unit,
  onDeleteTask: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showFilterSheet by remember { mutableStateOf(false) }
  var pendingDeleteId by remember { mutableStateOf<String?>(null) }

  Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text(taskState.activeCategory.title) },
      navigationIcon = {
        if (showBackArrow) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("task_list_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        }
      },
      actions = {
        IconButton(
          onClick = { showFilterSheet = true },
          modifier = Modifier.testTag("task_filter_button"),
        ) {
          Icon(Icons.Outlined.Tune, contentDescription = "Filter and sort tasks")
        }
      },
    )

    OutlinedTextField(
      value = taskState.searchQuery,
      onValueChange = onSearchChange,
      placeholder = { Text("Search tasks by title or description...") },
      leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
      trailingIcon = {
        if (taskState.searchQuery.isNotEmpty()) {
          IconButton(onClick = { onSearchChange("") }) {
            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp)
          .testTag("task_search_input"),
    )

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TaskCategory.entries.forEach { category ->
        FilterChip(
          selected = taskState.activeCategory == category,
          onClick = { onSelectCategory(category) },
          label = { Text(category.title.replace(" Tasks", "")) },
          modifier = Modifier.testTag("category_chip_${category.apiValue}"),
        )
      }
      if (taskState.hasActiveFilters) {
        AssistChip(
          onClick = onClearFilters,
          leadingIcon = { Icon(Icons.Outlined.Clear, contentDescription = null) },
          label = { Text("Clear Filters") },
          modifier = Modifier.testTag("clear_filters_chip"),
        )
      }
    }

    if (taskState.isLoading && taskState.tasks.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        CircularProgressIndicator()
      }
    } else if (taskState.tasks.isEmpty()) {
      EmptyTasksView(
        title = "No matching tasks",
        subtitle =
          if (taskState.hasActiveFilters) {
            "Try clearing your search or filter criteria."
          } else {
            "No tasks in ${taskState.activeCategory.title.lowercase()} yet."
          },
        actionLabel = if (taskState.hasActiveFilters) "Clear Filters" else "Add Task",
        onAction = if (taskState.hasActiveFilters) onClearFilters else onOpenAddTask,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(taskState.tasks, key = { it.id }) { task ->
          TaskCardItem(
            task = task,
            onClick = { onOpenTaskDetail(task) },
            onToggleStatus = { onToggleTaskStatus(task) },
            onEdit = { onOpenEditTask(task) },
            onDelete = { pendingDeleteId = task.id },
          )
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
      }
    }
  }

  if (showFilterSheet) {
    FilterAndSortSheet(
      currentStatus = taskState.statusFilter,
      currentPriority = taskState.priorityFilter,
      currentDueDate = taskState.dueDateFilter,
      currentSort = taskState.sortOption,
      onDismiss = { showFilterSheet = false },
      onClear = {
        showFilterSheet = false
        onClearFilters()
      },
      onApply = { st, pr, dd, sort ->
        showFilterSheet = false
        onApplyFilters(st, pr, dd, sort)
      },
    )
  }

  pendingDeleteId?.let { idToDelete ->
    DeleteTaskDialog(
      onConfirm = {
        pendingDeleteId = null
        onDeleteTask(idToDelete)
      },
      onDismiss = { pendingDeleteId = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterAndSortSheet(
  currentStatus: TaskStatus?,
  currentPriority: TaskPriority?,
  currentDueDate: String?,
  currentSort: TaskSortOption,
  onDismiss: () -> Unit,
  onClear: () -> Unit,
  onApply: (TaskStatus?, TaskPriority?, String?, TaskSortOption) -> Unit,
) {
  var status by remember { mutableStateOf(currentStatus) }
  var priority by remember { mutableStateOf(currentPriority) }
  var dueDate by remember { mutableStateOf(currentDueDate ?: "") }
  var sort by remember { mutableStateOf(currentSort) }
  var showDatePicker by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
      Text("Filter & Sort", style = MaterialTheme.typography.titleLarge)
      Spacer(modifier = Modifier.height(14.dp))

      Text("Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = status == null,
          onClick = { status = null },
          label = { Text("All") },
        )
        TaskStatus.entries.forEach { s ->
          FilterChip(
            selected = status == s,
            onClick = { status = s },
            label = { Text(s.label) },
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Text("Priority", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = priority == null,
          onClick = { priority = null },
          label = { Text("All") },
        )
        TaskPriority.entries.forEach { p ->
          FilterChip(
            selected = priority == p,
            onClick = { priority = p },
            label = { Text(p.label) },
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (dueDate.isBlank()) "Due Date: Any" else "Due Date: $dueDate",
          style = MaterialTheme.typography.bodyLarge,
        )
        Row {
          if (dueDate.isNotBlank()) {
            TextButton(onClick = { dueDate = "" }) { Text("Clear") }
          }
          OutlinedButton(onClick = { showDatePicker = true }) {
            Text("Pick Date")
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Text("Sort By", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TaskSortOption.entries.forEach { opt ->
          FilterChip(
            selected = sort == opt,
            onClick = { sort = opt },
            label = { Text(opt.label) },
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f)) {
          Text("Reset")
        }
        Button(
          onClick = { onApply(status, priority, dueDate.ifBlank { null }, sort) },
          modifier = Modifier.weight(1f).testTag("apply_filters_button"),
        ) {
          Text("Apply")
        }
      }
      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
              }
              dueDate = fmt.format(Date(millis))
            }
            showDatePicker = false
          },
        ) { Text("OK") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormScreen(
  existingTask: TaskItem?,
  isLoading: Boolean,
  errorMessage: String?,
  onSave: (
    title: String,
    description: String,
    priority: TaskPriority,
    dueDate: String,
    dueTime: String,
    status: TaskStatus,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val isEditing = existingTask != null
  var title by remember { mutableStateOf(existingTask?.title ?: "") }
  var description by remember { mutableStateOf(existingTask?.description ?: "") }
  var priority by remember { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
  var status by remember { mutableStateOf(existingTask?.status ?: TaskStatus.PENDING) }
  var dueDate by remember {
    mutableStateOf(existingTask?.dueDate ?: DateHelper.tomorrowDateString())
  }
  var dueTime by remember { mutableStateOf(existingTask?.dueTime ?: "10:00") }

  var titleErr by remember { mutableStateOf<String?>(null) }
  var descErr by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            stringResource(if (isEditing) R.string.edit_task else R.string.add_task),
          )
        },
        navigationIcon = {
          IconButton(onClick = onCancel, modifier = Modifier.testTag("task_form_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
    ) {
      if (!errorMessage.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        ) {
          Text(
            text = errorMessage,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          titleErr = null
        },
        label = { Text("Task Title") },
        isError = titleErr != null,
        supportingText = titleErr?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = description,
        onValueChange = {
          description = it
          descErr = null
        },
        label = { Text("Description") },
        isError = descErr != null,
        supportingText = descErr?.let { { Text(it) } },
        minLines = 3,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("task_description_input"),
      )

      Spacer(modifier = Modifier.height(16.dp))
      Text("Priority", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TaskPriority.entries.forEach { p ->
          FilterChip(
            selected = priority == p,
            onClick = { priority = p },
            label = { Text(p.label) },
            modifier = Modifier.testTag("priority_chip_${p.label.lowercase()}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text("Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TaskStatus.entries.forEach { s ->
          FilterChip(
            selected = status == s,
            onClick = { status = s },
            label = { Text(s.label) },
            modifier = Modifier.testTag("status_chip_${s.label.lowercase()}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier.weight(1f).testTag("pick_date_button"),
        ) {
          Icon(Icons.Outlined.CalendarToday, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(dueDate)
        }
        OutlinedButton(
          onClick = { showTimePicker = true },
          modifier = Modifier.weight(1f).testTag("pick_time_button"),
        ) {
          Icon(Icons.Outlined.Schedule, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(dueTime)
        }
      }

      Spacer(modifier = Modifier.height(26.dp))
      Button(
        onClick = {
          val tErr = InputValidators.validateTaskTitle(title)
          val dErr = InputValidators.validateTaskDescription(description)
          titleErr = tErr
          descErr = dErr
          if (tErr == null && dErr == null) {
            onSave(title, description, priority, dueDate, dueTime, status)
          }
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_task_button"),
      ) {
        Text(if (isEditing) "Save Changes" else "Create Task")
      }

      Spacer(modifier = Modifier.height(10.dp))
      OutlinedButton(
        onClick = onCancel,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cancel_task_button"),
      ) {
        Text(stringResource(R.string.cancel))
      }
    }
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
              }
              dueDate = fmt.format(Date(millis))
            }
            showDatePicker = false
          },
        ) { Text("OK") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (showTimePicker) {
    val parts = dueTime.split(":").mapNotNull { it.toIntOrNull() }
    val timeState = rememberTimePickerState(
      initialHour = parts.getOrElse(0) { 10 },
      initialMinute = parts.getOrElse(1) { 0 },
      is24Hour = true,
    )
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { showTimePicker = false },
      title = { Text("Select Due Time") },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            dueTime =
              String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
            showTimePicker = false
          },
        ) { Text("OK") }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
  task: TaskItem,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onToggleStatus: () -> Unit,
  onDelete: () -> Unit,
) {
  var showDeleteDialog by remember { mutableStateOf(false) }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.task_details)) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = onEdit, modifier = Modifier.testTag("detail_edit_button")) {
            Icon(Icons.Outlined.Edit, contentDescription = "Edit task")
          }
          IconButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier.testTag("detail_delete_button"),
          ) {
            Icon(Icons.Outlined.Delete, contentDescription = "Delete task", tint = DangerRed)
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(20.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PriorityBadge(priority = task.priority)
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text =
                  if (task.isCompleted) "Completed" else if (task.isOverdue) "Overdue" else "Pending",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(16.dp))
          Text(task.title, style = MaterialTheme.typography.headlineMedium)
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = task.description.ifBlank { "No description provided." },
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
          )
          HorizontalDivider(modifier = Modifier.padding(vertical = 18.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TextSecondary)
            Spacer(modifier = Modifier.width(10.dp))
            Text(DateHelper.formatDisplayDate(task.dueDate))
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = TextSecondary)
            Spacer(modifier = Modifier.width(10.dp))
            Text(DateHelper.formatDisplayTime(task.dueTime))
          }
        }
      }

      Button(
        onClick = onToggleStatus,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (task.isCompleted) WarningOrange else SuccessGreen,
          ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("detail_toggle_status_button"),
      ) {
        Text(if (task.isCompleted) "Reopen as Pending" else "Mark as Completed")
      }
    }
  }

  if (showDeleteDialog) {
    DeleteTaskDialog(
      onConfirm = {
        showDeleteDialog = false
        onDelete()
      },
      onDismiss = { showDeleteDialog = false },
    )
  }
}
