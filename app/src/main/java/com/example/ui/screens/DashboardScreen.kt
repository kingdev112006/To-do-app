package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.UserProfile
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.DeleteTaskDialog
import com.example.ui.components.EmptyTasksView
import com.example.ui.components.TaskCardItem
import com.example.ui.theme.DangerRed
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.PurpleSecondary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningOrange
import com.example.ui.viewmodel.TaskUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
  user: UserProfile,
  taskState: TaskUiState,
  onRefresh: () -> Unit,
  onOpenCategory: (TaskCategory) -> Unit,
  onOpenAddTask: () -> Unit,
  onOpenTaskDetail: (TaskItem) -> Unit,
  onOpenEditTask: (TaskItem) -> Unit,
  onToggleTaskStatus: (TaskItem) -> Unit,
  onDeleteTask: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var pendingDeleteId by remember { mutableStateOf<String?>(null) }

  Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text(stringResource(R.string.dashboard_title)) },
      actions = {
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("dashboard_refresh_button"),
        ) {
          Icon(Icons.Outlined.Refresh, contentDescription = "Refresh dashboard")
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(22.dp))
              .background(Brush.linearGradient(listOf(IndigoPrimary, PurpleSecondary)))
              .padding(20.dp),
        ) {
          Column {
            Text(
              text = "Welcome, ${user.fullName}",
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
              modifier = Modifier.testTag("dashboard_welcome_text"),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                if (taskState.stats.total == 0) {
                  "Your private task workspace is ready. Create your first task."
                } else {
                  "You have ${taskState.stats.pending} pending and ${taskState.stats.overdue} overdue tasks."
                },
              style = MaterialTheme.typography.bodyLarge,
              color = Color.White.copy(alpha = 0.9f),
            )
          }
        }
      }

      item {
        Row(modifier = Modifier.fillMaxWidth()) {
          DashboardMetricCard(
            title = "All Tasks",
            count = taskState.stats.total,
            icon = Icons.Outlined.ListAlt,
            accentColor = IndigoPrimary,
            testTag = "card_all_tasks",
            onClick = { onOpenCategory(TaskCategory.ALL) },
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(12.dp))
          DashboardMetricCard(
            title = "Pending",
            count = taskState.stats.pending,
            icon = Icons.Outlined.PendingActions,
            accentColor = PurpleSecondary,
            testTag = "card_pending_tasks",
            onClick = { onOpenCategory(TaskCategory.PENDING) },
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        Row(modifier = Modifier.fillMaxWidth()) {
          DashboardMetricCard(
            title = "Completed",
            count = taskState.stats.completed,
            icon = Icons.Outlined.TaskAlt,
            accentColor = SuccessGreen,
            testTag = "card_completed_tasks",
            onClick = { onOpenCategory(TaskCategory.COMPLETED) },
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(12.dp))
          DashboardMetricCard(
            title = "Overdue",
            count = taskState.stats.overdue,
            icon = Icons.Outlined.WarningAmber,
            accentColor = DangerRed,
            testTag = "card_overdue_tasks",
            onClick = { onOpenCategory(TaskCategory.OVERDUE) },
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        DashboardMetricCard(
          title = "Upcoming Tasks",
          count = taskState.stats.upcoming,
          icon = Icons.Outlined.Schedule,
          accentColor = WarningOrange,
          testTag = "card_upcoming_tasks",
          onClick = { onOpenCategory(TaskCategory.UPCOMING) },
          modifier = Modifier.fillMaxWidth(),
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Recent Tasks", style = MaterialTheme.typography.titleLarge)
          TextButton(onClick = { onOpenCategory(TaskCategory.ALL) }) {
            Text("View All")
          }
        }
      }

      if (taskState.allUserTasks.isEmpty()) {
        item {
          EmptyTasksView(
            title = stringResource(R.string.empty_tasks_title),
            subtitle = stringResource(R.string.empty_tasks_subtitle),
            actionLabel = "Create First Task",
            onAction = onOpenAddTask,
          )
        }
      } else {
        items(taskState.allUserTasks.take(5), key = { it.id }) { task ->
          TaskCardItem(
            task = task,
            onClick = { onOpenTaskDetail(task) },
            onToggleStatus = { onToggleTaskStatus(task) },
            onEdit = { onOpenEditTask(task) },
            onDelete = { pendingDeleteId = task.id },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(72.dp)) }
    }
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
