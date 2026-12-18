import 'package:flutter/foundation.dart';

import '../models/task_model.dart';
import '../services/task_service.dart';
import '../utils/constants.dart';

class TaskProvider extends ChangeNotifier {
  final TaskService _taskService;

  TaskProvider(this._taskService);

  List<TaskModel> _tasks = [];
  TaskStats _stats = const TaskStats();
  bool _isLoading = false;
  String? _errorMessage;

  TaskCategory _activeCategory = TaskCategory.all;
  String _searchQuery = '';
  String? _statusFilter;
  String? _priorityFilter;
  String? _dueDateFilter;
  String _sortBy = 'dueDate';

  List<TaskModel> get tasks => _tasks;
  TaskStats get stats => _stats;
  bool get isLoading => _isLoading;
  String? get errorMessage => _errorMessage;
  TaskCategory get activeCategory => _activeCategory;
  String get searchQuery => _searchQuery;
  String? get statusFilter => _statusFilter;
  String? get priorityFilter => _priorityFilter;
  String? get dueDateFilter => _dueDateFilter;
  String get sortBy => _sortBy;

  bool get hasActiveFilters =>
      _searchQuery.isNotEmpty ||
      _statusFilter != null ||
      _priorityFilter != null ||
      _dueDateFilter != null ||
      _sortBy != 'dueDate';

  void resetOnLogout() {
    _tasks = [];
    _stats = const TaskStats();
    _errorMessage = null;
    _activeCategory = TaskCategory.all;
    _searchQuery = '';
    _statusFilter = null;
    _priorityFilter = null;
    _dueDateFilter = null;
    _sortBy = 'dueDate';
    notifyListeners();
  }

  Future<void> fetchTasks({TaskCategory? category}) async {
    if (category != null) {
      _activeCategory = category;
    }
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final result = await _taskService.getTasks(
        search: _searchQuery,
        status: _statusFilter,
        priority: _priorityFilter,
        dueDate: _dueDateFilter,
        category: _activeCategory,
        sortBy: _sortBy,
      );
      _tasks = result.tasks;
      _stats = result.stats;
    } catch (e) {
      _errorMessage = e.toString();
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> setSearchQuery(String query) async {
    _searchQuery = query;
    await fetchTasks();
  }

  Future<void> setFilters({
    String? status,
    String? priority,
    String? dueDate,
    String? sortBy,
  }) async {
    _statusFilter = status;
    _priorityFilter = priority;
    _dueDateFilter = dueDate;
    if (sortBy != null) _sortBy = sortBy;
    await fetchTasks();
  }

  Future<void> clearFilters() async {
    _searchQuery = '';
    _statusFilter = null;
    _priorityFilter = null;
    _dueDateFilter = null;
    _sortBy = 'dueDate';
    await fetchTasks();
  }

  Future<bool> createTask({
    required String title,
    required String description,
    required String priority,
    required String dueDate,
    required String dueTime,
    String status = 'Pending',
  }) async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      await _taskService.createTask(
        title: title,
        description: description,
        priority: priority,
        dueDate: dueDate,
        dueTime: dueTime,
        status: status,
      );
      await fetchTasks();
      return true;
    } catch (e) {
      _errorMessage = e.toString();
      _isLoading = false;
      notifyListeners();
      return false;
    }
  }

  Future<bool> updateTask({
    required String taskId,
    required String title,
    required String description,
    required String priority,
    required String dueDate,
    required String dueTime,
    required String status,
  }) async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      await _taskService.updateTask(
        taskId: taskId,
        title: title,
        description: description,
        priority: priority,
        dueDate: dueDate,
        dueTime: dueTime,
        status: status,
      );
      await fetchTasks();
      return true;
    } catch (e) {
      _errorMessage = e.toString();
      _isLoading = false;
      notifyListeners();
      return false;
    }
  }

  Future<bool> toggleTaskStatus(TaskModel task) async {
    final target = task.isCompleted ? 'Pending' : 'Completed';
    try {
      await _taskService.toggleTaskStatus(task.id, target);
      await fetchTasks();
      return true;
    } catch (e) {
      _errorMessage = e.toString();
      notifyListeners();
      return false;
    }
  }

  Future<bool> deleteTask(String taskId) async {
    try {
      await _taskService.deleteTask(taskId);
      await fetchTasks();
      return true;
    } catch (e) {
      _errorMessage = e.toString();
      notifyListeners();
      return false;
    }
  }
}
