import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../models/task_model.dart';
import '../providers/task_provider.dart';
import '../theme/app_theme.dart';
import '../utils/date_helper.dart';
import '../widgets/custom_button.dart';
import '../widgets/priority_badge.dart';
import 'edit_task_screen.dart';

class TaskDetailScreen extends StatelessWidget {
  final TaskModel task;

  const TaskDetailScreen({super.key, required this.task});

  Future<void> _confirmDelete(BuildContext context, TaskModel current) async {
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
    if (confirmed == true && context.mounted) {
      final ok = await context.read<TaskProvider>().deleteTask(current.id);
      if (context.mounted && ok) {
        Navigator.pop(context);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final provider = context.watch<TaskProvider>();
    final current = provider.tasks.where((t) => t.id == task.id).firstOrNull ?? task;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Task Details'),
        actions: [
          IconButton(
            icon: const Icon(Icons.edit_outlined),
            onPressed: () => Navigator.of(context).push(
              MaterialPageRoute(builder: (_) => EditTaskScreen(task: current)),
            ),
          ),
          IconButton(
            icon: const Icon(Icons.delete_outline, color: AppTheme.dangerRed),
            onPressed: () => _confirmDelete(context, current),
          ),
        ],
      ),
      body: Padding(
        padding: const EdgeInsets.all(20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Card(
              child: Padding(
                padding: const EdgeInsets.all(20),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        PriorityBadge(priority: current.priority),
                        const SizedBox(width: 10),
                        Chip(
                          label: Text(
                            current.isCompleted
                                ? 'Completed'
                                : current.isOverdue
                                    ? 'Overdue'
                                    : 'Pending',
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 16),
                    Text(
                      current.title,
                      style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w800),
                    ),
                    const SizedBox(height: 12),
                    Text(
                      current.description.isEmpty
                          ? 'No description provided.'
                          : current.description,
                      style: const TextStyle(
                        fontSize: 15,
                        height: 1.5,
                        color: AppTheme.textSecondary,
                      ),
                    ),
                    const Divider(height: 28),
                    Row(
                      children: [
                        const Icon(Icons.calendar_today_outlined, size: 18),
                        const SizedBox(width: 8),
                        Text(DateHelper.displayDate(current.dueDate)),
                      ],
                    ),
                    const SizedBox(height: 10),
                    Row(
                      children: [
                        const Icon(Icons.schedule, size: 18),
                        const SizedBox(width: 8),
                        Text(DateHelper.displayTime(current.dueTime)),
                      ],
                    ),
                  ],
                ),
              ),
            ),
            const Spacer(),
            CustomButton(
              label: current.isCompleted ? 'Reopen as Pending' : 'Mark as Completed',
              icon: current.isCompleted ? Icons.replay : Icons.check_circle_outline,
              backgroundColor:
                  current.isCompleted ? AppTheme.warningOrange : AppTheme.successGreen,
              onPressed: () => provider.toggleTaskStatus(current),
            ),
          ],
        ),
      ),
    );
  }
}
