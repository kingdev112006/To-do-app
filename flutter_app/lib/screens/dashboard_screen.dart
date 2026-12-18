import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../providers/auth_provider.dart';
import '../providers/task_provider.dart';
import '../theme/app_theme.dart';
import '../utils/constants.dart';
import '../widgets/dashboard_card.dart';
import '../widgets/empty_state.dart';
import '../widgets/task_card.dart';
import 'add_task_screen.dart';
import 'edit_task_screen.dart';
import 'login_screen.dart';
import 'profile_screen.dart';
import 'task_detail_screen.dart';
import 'task_list_screen.dart';

class DashboardScreen extends StatefulWidget {
  const DashboardScreen({super.key});

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  int _selectedNavIndex = 0;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!context.read<AuthProvider>().isAuthenticated) {
        Navigator.of(context).pushReplacement(
          MaterialPageRoute(builder: (_) => const LoginScreen()),
        );
        return;
      }
      context.read<TaskProvider>().fetchTasks(category: TaskCategory.all);
    });
  }

  void _openCategory(TaskCategory category) {
    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => TaskListScreen(category: category),
      ),
    );
  }

  Future<void> _confirmDelete(String taskId) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Delete Task'),
        content: const Text('Are you sure you want to permanently delete this task?'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancel')),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: AppTheme.dangerRed),
            onPressed: () => Navigator.pop(ctx, true),
            child: const Text('Delete'),
          ),
        ],
      ),
    );
    if (confirmed == true && mounted) {
      final ok = await context.read<TaskProvider>().deleteTask(taskId);
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text(ok ? 'Task deleted' : 'Could not delete task')),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    final taskProvider = context.watch<TaskProvider>();

    if (!auth.isAuthenticated) {
      return const LoginScreen();
    }

    if (_selectedNavIndex == 1) {
      return TaskListScreen(
        category: TaskCategory.all,
        embeddedBottomNav: _buildBottomNav(),
      );
    }

    if (_selectedNavIndex == 2) {
      return ProfileScreen(embeddedBottomNav: _buildBottomNav());
    }

    final userName = auth.user?.fullName ?? 'User';
    final stats = taskProvider.stats;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Dashboard'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh),
            tooltip: 'Refresh tasks',
            onPressed: () => taskProvider.fetchTasks(category: TaskCategory.all),
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: () => taskProvider.fetchTasks(category: TaskCategory.all),
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                gradient: const LinearGradient(
                  colors: [AppTheme.primaryIndigo, AppTheme.secondaryPurple],
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                ),
                borderRadius: BorderRadius.circular(20),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Welcome, $userName',
                    style: const TextStyle(
                      color: Colors.white,
                      fontSize: 22,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                  const SizedBox(height: 6),
                  Text(
                    stats.total == 0
                        ? 'Your personal workspace is clean and ready.'
                        : 'You have ${stats.pending} pending and ${stats.overdue} overdue tasks.',
                    style: TextStyle(
                      color: Colors.white.withValues(alpha: 0.9),
                      fontSize: 14,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 20),
            GridView.count(
              crossAxisCount: 2,
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              crossAxisSpacing: 12,
              mainAxisSpacing: 12,
              childAspectRatio: 1.35,
              children: [
                DashboardCard(
                  title: 'All Tasks',
                  count: stats.total,
                  icon: Icons.list_alt_rounded,
                  accentColor: AppTheme.primaryIndigo,
                  onTap: () => _openCategory(TaskCategory.all),
                ),
                DashboardCard(
                  title: 'Pending Tasks',
                  count: stats.pending,
                  icon: Icons.pending_actions_rounded,
                  accentColor: AppTheme.secondaryPurple,
                  onTap: () => _openCategory(TaskCategory.pending),
                ),
                DashboardCard(
                  title: 'Completed Tasks',
                  count: stats.completed,
                  icon: Icons.task_alt_rounded,
                  accentColor: AppTheme.successGreen,
                  onTap: () => _openCategory(TaskCategory.completed),
                ),
                DashboardCard(
                  title: 'Overdue Tasks',
                  count: stats.overdue,
                  icon: Icons.warning_amber_rounded,
                  accentColor: AppTheme.dangerRed,
                  onTap: () => _openCategory(TaskCategory.overdue),
                ),
              ],
            ),
            const SizedBox(height: 12),
            DashboardCard(
              title: 'Upcoming Tasks',
              count: stats.upcoming,
              icon: Icons.upcoming_rounded,
              accentColor: AppTheme.warningOrange,
              onTap: () => _openCategory(TaskCategory.upcoming),
            ),
            const SizedBox(height: 24),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text(
                  'Recent Tasks',
                  style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
                ),
                TextButton(
                  onPressed: () => _openCategory(TaskCategory.all),
                  child: const Text('View All'),
                ),
              ],
            ),
            const SizedBox(height: 8),
            if (taskProvider.isLoading && taskProvider.tasks.isEmpty)
              const Padding(
                padding: EdgeInsets.all(32),
                child: Center(child: CircularProgressIndicator()),
              )
            else if (taskProvider.tasks.isEmpty)
              EmptyState(
                icon: Icons.checklist_rounded,
                title: 'No tasks yet',
                subtitle: 'Create your first private task to start tracking your goals.',
                actionLabel: 'Add Task',
                onAction: () => Navigator.of(context).push(
                  MaterialPageRoute(builder: (_) => const AddTaskScreen()),
                ),
              )
            else
              ...taskProvider.tasks.take(5).map(
                    (task) => TaskCard(
                      task: task,
                      onTap: () => Navigator.of(context).push(
                        MaterialPageRoute(builder: (_) => TaskDetailScreen(task: task)),
                      ),
                      onToggleStatus: () => taskProvider.toggleTaskStatus(task),
                      onEdit: () => Navigator.of(context).push(
                        MaterialPageRoute(builder: (_) => EditTaskScreen(task: task)),
                      ),
                      onDelete: () => _confirmDelete(task.id),
                    ),
                  ),
          ],
        ),
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => Navigator.of(context).push(
          MaterialPageRoute(builder: (_) => const AddTaskScreen()),
        ),
        icon: const Icon(Icons.add),
        label: const Text('New Task'),
      ),
      bottomNavigationBar: _buildBottomNav(),
    );
  }

  Widget _buildBottomNav() {
    return NavigationBar(
      selectedIndex: _selectedNavIndex,
      onDestinationSelected: (idx) => setState(() => _selectedNavIndex = idx),
      destinations: const [
        NavigationDestination(
          icon: Icon(Icons.dashboard_outlined),
          selectedIcon: Icon(Icons.dashboard),
          label: 'Dashboard',
        ),
        NavigationDestination(
          icon: Icon(Icons.checklist_outlined),
          selectedIcon: Icon(Icons.checklist),
          label: 'Tasks',
        ),
        NavigationDestination(
          icon: Icon(Icons.person_outline),
          selectedIcon: Icon(Icons.person),
          label: 'Profile',
        ),
      ],
    );
  }
}
