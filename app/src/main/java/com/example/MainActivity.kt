package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.local.SessionManager
import com.example.data.model.TaskCategory
import com.example.data.remote.RetrofitClient
import com.example.data.repository.TodoRepository
import com.example.ui.screens.ChangePasswordScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TaskDetailScreen
import com.example.ui.screens.TaskFormScreen
import com.example.ui.screens.TaskListScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.SessionStatus
import com.example.ui.viewmodel.TaskViewModel

sealed interface AppRoute {
  data object Login : AppRoute
  data object Register : AppRoute
  data object Dashboard : AppRoute
  data class TaskList(val category: TaskCategory, val fromDashboard: Boolean = false) : AppRoute
  data object AddTask : AppRoute
  data class EditTask(val taskId: String) : AppRoute
  data class TaskDetail(val taskId: String) : AppRoute
  data object Profile : AppRoute
  data object ChangePassword : AppRoute
}

class MainActivity : ComponentActivity() {
  private lateinit var repository: TodoRepository

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val sessionManager = SessionManager(applicationContext)
    val db = AppDatabase.getInstance(applicationContext)
    val apiService =
      RetrofitClient.create(
        tokenProvider = { sessionManager.cachedToken },
        baseUrlProvider = { sessionManager.cachedBaseUrl },
      )
    repository = TodoRepository(apiService, db.userDao(), db.taskDao(), sessionManager)

    setContent {
      MyApplicationTheme {
        PersonalTodoAppRoot(repository = repository)
      }
    }
  }
}

@Composable
fun PersonalTodoAppRoot(repository: TodoRepository) {
  val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(repository))
  val taskViewModel: TaskViewModel = viewModel(factory = TaskViewModel.Factory(repository))

  val authState by authViewModel.uiState.collectAsStateWithLifecycle()
  val taskState by taskViewModel.uiState.collectAsStateWithLifecycle()
  val backendMode by authViewModel.backendMode.collectAsStateWithLifecycle()
  val apiBaseUrl by authViewModel.apiBaseUrl.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  var authSubRoute by remember { mutableStateOf<AppRoute>(AppRoute.Login) }
  val backStack = remember { mutableStateListOf<AppRoute>(AppRoute.Dashboard) }

  LaunchedEffect(authState.sessionStatus) {
    when (authState.sessionStatus) {
      is SessionStatus.Authenticated -> {
        backStack.clear()
        backStack.add(AppRoute.Dashboard)
        taskViewModel.refresh(TaskCategory.ALL) { authViewModel.forceUnauthenticated() }
      }
      SessionStatus.Unauthenticated -> {
        authSubRoute = AppRoute.Login
        taskViewModel.resetOnLogout()
      }
      SessionStatus.Checking -> Unit
    }
  }

  LaunchedEffect(authState.infoMessage, taskState.feedbackMessage, taskState.errorMessage) {
    val message = taskState.feedbackMessage ?: taskState.errorMessage ?: authState.infoMessage
    if (!message.isNullOrBlank()) {
      snackbarHostState.showSnackbar(message)
      taskViewModel.clearMessages()
      authViewModel.clearMessages()
    }
  }

  when (val session = authState.sessionStatus) {
    SessionStatus.Checking -> SplashScreen()

    SessionStatus.Unauthenticated -> {
      if (authSubRoute == AppRoute.Register) {
        BackHandler {
          authViewModel.clearMessages()
          authSubRoute = AppRoute.Login
        }
        RegisterScreen(
          isLoading = authState.isLoading,
          errorMessage = authState.errorMessage,
          onRegister = { name, email, pw, confirm ->
            authViewModel.register(name, email, pw, confirm)
          },
          onBack = {
            authViewModel.clearMessages()
            authSubRoute = AppRoute.Login
          },
          onClearError = { authViewModel.clearMessages() },
        )
      } else {
        LoginScreen(
          isLoading = authState.isLoading,
          errorMessage = authState.errorMessage,
          backendMode = backendMode,
          apiBaseUrl = apiBaseUrl,
          onLogin = { email, pw -> authViewModel.login(email, pw) },
          onNavigateToRegister = {
            authViewModel.clearMessages()
            authSubRoute = AppRoute.Register
          },
          onUpdateBackendSettings = { mode, url ->
            authViewModel.updateBackendSettings(mode, url)
          },
          onClearError = { authViewModel.clearMessages() },
        )
      }
    }

    is SessionStatus.Authenticated -> {
      val currentRoute = backStack.lastOrNull() ?: AppRoute.Dashboard
      val popRoute: () -> Unit = {
        if (backStack.size > 1) {
          backStack.removeAt(backStack.lastIndex)
        }
      }
      val pushRoute: (AppRoute) -> Unit = { route -> backStack.add(route) }
      val switchTab: (AppRoute) -> Unit = { rootRoute ->
        backStack.clear()
        backStack.add(rootRoute)
        if (rootRoute is AppRoute.TaskList) {
          taskViewModel.refresh(rootRoute.category) { authViewModel.forceUnauthenticated() }
        } else if (rootRoute == AppRoute.Dashboard) {
          taskViewModel.refresh(TaskCategory.ALL) { authViewModel.forceUnauthenticated() }
        }
      }

      if (backStack.size > 1) {
        BackHandler(onBack = popRoute)
      }

      val isTopLevelTab =
        currentRoute == AppRoute.Dashboard ||
          (currentRoute is AppRoute.TaskList && !currentRoute.fromDashboard) ||
          currentRoute == AppRoute.Profile

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
          if (isTopLevelTab && useNavigationRail) {
            NavigationRail(modifier = Modifier.fillMaxHeight()) {
              NavigationRailItem(
                selected = currentRoute == AppRoute.Dashboard,
                onClick = { switchTab(AppRoute.Dashboard) },
                icon = {
                  Icon(
                    if (currentRoute == AppRoute.Dashboard) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                    contentDescription = "Dashboard",
                  )
                },
                label = { Text("Dashboard") },
              )
              NavigationRailItem(
                selected = currentRoute is AppRoute.TaskList,
                onClick = { switchTab(AppRoute.TaskList(TaskCategory.ALL, fromDashboard = false)) },
                icon = {
                  Icon(
                    if (currentRoute is AppRoute.TaskList) Icons.Filled.Checklist else Icons.Outlined.Checklist,
                    contentDescription = "Tasks",
                  )
                },
                label = { Text("Tasks") },
              )
              NavigationRailItem(
                selected = currentRoute == AppRoute.Profile,
                onClick = { switchTab(AppRoute.Profile) },
                icon = {
                  Icon(
                    if (currentRoute == AppRoute.Profile) Icons.Filled.Person else Icons.Outlined.Person,
                    contentDescription = "Profile",
                  )
                },
                label = { Text("Profile") },
              )
            }
          }

          Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
              if (currentRoute == AppRoute.Dashboard || currentRoute is AppRoute.TaskList) {
                FloatingActionButton(
                  onClick = { pushRoute(AppRoute.AddTask) },
                  modifier = Modifier.testTag("fab_add_task"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = "Add Task")
                }
              }
            },
            bottomBar = {
              if (isTopLevelTab && !useNavigationRail) {
                NavigationBar {
                  NavigationBarItem(
                    selected = currentRoute == AppRoute.Dashboard,
                    onClick = { switchTab(AppRoute.Dashboard) },
                    icon = {
                      Icon(
                        if (currentRoute == AppRoute.Dashboard) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                        contentDescription = "Dashboard",
                      )
                    },
                    label = { Text("Dashboard") },
                    modifier = Modifier.testTag("nav_dashboard"),
                  )
                  NavigationBarItem(
                    selected = currentRoute is AppRoute.TaskList,
                    onClick = { switchTab(AppRoute.TaskList(TaskCategory.ALL, fromDashboard = false)) },
                    icon = {
                      Icon(
                        if (currentRoute is AppRoute.TaskList) Icons.Filled.Checklist else Icons.Outlined.Checklist,
                        contentDescription = "Tasks",
                      )
                    },
                    label = { Text("Tasks") },
                    modifier = Modifier.testTag("nav_tasks"),
                  )
                  NavigationBarItem(
                    selected = currentRoute == AppRoute.Profile,
                    onClick = { switchTab(AppRoute.Profile) },
                    icon = {
                      Icon(
                        if (currentRoute == AppRoute.Profile) Icons.Filled.Person else Icons.Outlined.Person,
                        contentDescription = "Profile",
                      )
                    },
                    label = { Text("Profile") },
                    modifier = Modifier.testTag("nav_profile"),
                  )
                }
              }
            },
          ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              when (currentRoute) {
                AppRoute.Dashboard ->
                  DashboardScreen(
                    user = session.user,
                    taskState = taskState,
                    onRefresh = {
                      taskViewModel.refresh(TaskCategory.ALL) { authViewModel.forceUnauthenticated() }
                    },
                    onOpenCategory = { category ->
                      taskViewModel.refresh(category) { authViewModel.forceUnauthenticated() }
                      pushRoute(AppRoute.TaskList(category, fromDashboard = true))
                    },
                    onOpenAddTask = { pushRoute(AppRoute.AddTask) },
                    onOpenTaskDetail = { task -> pushRoute(AppRoute.TaskDetail(task.id)) },
                    onOpenEditTask = { task -> pushRoute(AppRoute.EditTask(task.id)) },
                    onToggleTaskStatus = { task ->
                      taskViewModel.toggleStatus(task) { authViewModel.forceUnauthenticated() }
                    },
                    onDeleteTask = { id ->
                      taskViewModel.deleteTask(id) { authViewModel.forceUnauthenticated() }
                    },
                  )

                is AppRoute.TaskList ->
                  TaskListScreen(
                    taskState = taskState,
                    showBackArrow = currentRoute.fromDashboard,
                    onBack = popRoute,
                    onSelectCategory = { cat ->
                      taskViewModel.refresh(cat) { authViewModel.forceUnauthenticated() }
                    },
                    onSearchChange = { q ->
                      taskViewModel.setSearchQuery(q) { authViewModel.forceUnauthenticated() }
                    },
                    onApplyFilters = { st, pr, dd, sort ->
                      taskViewModel.applyFilters(st, pr, dd, sort) {
                        authViewModel.forceUnauthenticated()
                      }
                    },
                    onClearFilters = {
                      taskViewModel.clearFilters { authViewModel.forceUnauthenticated() }
                    },
                    onOpenAddTask = { pushRoute(AppRoute.AddTask) },
                    onOpenTaskDetail = { task -> pushRoute(AppRoute.TaskDetail(task.id)) },
                    onOpenEditTask = { task -> pushRoute(AppRoute.EditTask(task.id)) },
                    onToggleTaskStatus = { task ->
                      taskViewModel.toggleStatus(task) { authViewModel.forceUnauthenticated() }
                    },
                    onDeleteTask = { id ->
                      taskViewModel.deleteTask(id) { authViewModel.forceUnauthenticated() }
                    },
                  )

                AppRoute.AddTask ->
                  TaskFormScreen(
                    existingTask = null,
                    isLoading = taskState.isLoading,
                    errorMessage = taskState.errorMessage,
                    onSave = { title, desc, priority, date, time, status ->
                      taskViewModel.createTask(
                        title,
                        desc,
                        priority,
                        date,
                        time,
                        status,
                        onSuccess = popRoute,
                        onUnauthorized = { authViewModel.forceUnauthenticated() },
                      )
                    },
                    onCancel = popRoute,
                  )

                is AppRoute.EditTask -> {
                  val targetTask = taskViewModel.findTaskById(currentRoute.taskId)
                  if (targetTask == null) {
                    popRoute()
                  } else {
                    TaskFormScreen(
                      existingTask = targetTask,
                      isLoading = taskState.isLoading,
                      errorMessage = taskState.errorMessage,
                      onSave = { title, desc, priority, date, time, status ->
                        taskViewModel.updateTask(
                          targetTask.id,
                          title,
                          desc,
                          priority,
                          date,
                          time,
                          status,
                          onSuccess = popRoute,
                          onUnauthorized = { authViewModel.forceUnauthenticated() },
                        )
                      },
                      onCancel = popRoute,
                    )
                  }
                }

                is AppRoute.TaskDetail -> {
                  val targetTask = taskViewModel.findTaskById(currentRoute.taskId)
                  if (targetTask == null) {
                    popRoute()
                  } else {
                    TaskDetailScreen(
                      task = targetTask,
                      onBack = popRoute,
                      onEdit = { pushRoute(AppRoute.EditTask(targetTask.id)) },
                      onToggleStatus = {
                        taskViewModel.toggleStatus(targetTask) {
                          authViewModel.forceUnauthenticated()
                        }
                      },
                      onDelete = {
                        taskViewModel.deleteTask(
                          targetTask.id,
                          onDeleted = popRoute,
                          onUnauthorized = { authViewModel.forceUnauthenticated() },
                        )
                      },
                    )
                  }
                }

                AppRoute.Profile ->
                  ProfileScreen(
                    user = session.user,
                    isLoading = authState.isLoading,
                    backendMode = backendMode,
                    apiBaseUrl = apiBaseUrl,
                    onSaveProfile = { name, phone, bio ->
                      authViewModel.updateProfile(name, phone, bio)
                    },
                    onOpenChangePassword = { pushRoute(AppRoute.ChangePassword) },
                    onUpdateBackendSettings = { mode, url ->
                      authViewModel.updateBackendSettings(mode, url)
                    },
                    onLogout = {
                      authViewModel.logout()
                      taskViewModel.resetOnLogout()
                    },
                  )

                AppRoute.ChangePassword ->
                  ChangePasswordScreen(
                    isLoading = authState.isLoading,
                    errorMessage = authState.errorMessage,
                    onSubmit = { current, newPw, confirm ->
                      authViewModel.changePassword(current, newPw, confirm, onSuccess = popRoute)
                    },
                    onBack = {
                      authViewModel.clearMessages()
                      popRoute()
                    },
                  )

                AppRoute.Login, AppRoute.Register -> Unit
              }
            }
          }
        }
      }
    }
  }
}
