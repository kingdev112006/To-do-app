import '../models/task_model.dart';
import '../utils/constants.dart';
import 'api_service.dart';

class TaskListResponse {
  final List<TaskModel> tasks;
  final TaskStats stats;

  const TaskListResponse({
    required this.tasks,
    required this.stats,
  });
}

class TaskService {
  final ApiService _api;

  TaskService(this._api);

  Future<TaskListResponse> getTasks({
    String? search,
    String? status,
    String? priority,
    String? dueDate,
    TaskCategory category = TaskCategory.all,
    String sortBy = 'dueDate',
  }) async {
    try {
      final params = <String, dynamic>{
        'sortBy': sortBy,
        'category': category.apiValue,
      };
      if (search != null && search.trim().isNotEmpty) {
        params['search'] = search.trim();
      }
      if (status != null && status.isNotEmpty) {
        params['status'] = status;
      }
      if (priority != null && priority.isNotEmpty) {
        params['priority'] = priority;
      }
      if (dueDate != null && dueDate.isNotEmpty) {
        params['dueDate'] = dueDate;
      }

      final response = await _api.dio.get('/tasks', queryParameters: params);
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      final rawList = (data['tasks'] as List<dynamic>? ?? []);
      final tasks = rawList
          .map((item) => TaskModel.fromJson(item as Map<String, dynamic>))
          .toList();
      final stats = data['stats'] != null
          ? TaskStats.fromJson(data['stats'] as Map<String, dynamic>)
          : const TaskStats();

      return TaskListResponse(tasks: tasks, stats: stats);
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<TaskModel> getTaskById(String taskId) async {
    try {
      final response = await _api.dio.get('/tasks/$taskId');
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      return TaskModel.fromJson(data['task'] as Map<String, dynamic>);
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<TaskModel> createTask({
    required String title,
    required String description,
    required String priority,
    required String dueDate,
    required String dueTime,
    String status = 'Pending',
  }) async {
    try {
      final response = await _api.dio.post(
        '/tasks',
        data: {
          'title': title.trim(),
          'description': description.trim(),
          'priority': priority,
          'dueDate': dueDate,
          'dueTime': dueTime,
          'status': status,
        },
      );
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      return TaskModel.fromJson(data['task'] as Map<String, dynamic>);
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<TaskModel> updateTask({
    required String taskId,
    required String title,
    required String description,
    required String priority,
    required String dueDate,
    required String dueTime,
    required String status,
  }) async {
    try {
      final response = await _api.dio.put(
        '/tasks/$taskId',
        data: {
          'title': title.trim(),
          'description': description.trim(),
          'priority': priority,
          'dueDate': dueDate,
          'dueTime': dueTime,
          'status': status,
        },
      );
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      return TaskModel.fromJson(data['task'] as Map<String, dynamic>);
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<TaskModel> toggleTaskStatus(String taskId, String targetStatus) async {
    try {
      final response = await _api.dio.patch(
        '/tasks/$taskId/status',
        data: {'status': targetStatus},
      );
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      return TaskModel.fromJson(data['task'] as Map<String, dynamic>);
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<void> deleteTask(String taskId) async {
    try {
      await _api.dio.delete('/tasks/$taskId');
    } catch (e) {
      throw _api.parseError(e);
    }
  }
}
