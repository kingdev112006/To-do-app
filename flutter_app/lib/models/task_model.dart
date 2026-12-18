import '../utils/date_helper.dart';

class TaskModel {
  final String id;
  final String userId;
  final String title;
  final String description;
  final String priority;
  final String dueDate;
  final String dueTime;
  final String status;
  final DateTime? createdAt;
  final DateTime? updatedAt;

  const TaskModel({
    required this.id,
    required this.userId,
    required this.title,
    required this.description,
    required this.priority,
    required this.dueDate,
    required this.dueTime,
    required this.status,
    this.createdAt,
    this.updatedAt,
  });

  bool get isCompleted => status == 'Completed';
  bool get isPending => status == 'Pending';
  bool get isOverdue => DateHelper.isOverdue(dueDate, dueTime, status);
  bool get isUpcoming => DateHelper.isUpcoming(dueDate, dueTime, status);

  factory TaskModel.fromJson(Map<String, dynamic> json) {
    return TaskModel(
      id: (json['id'] ?? json['_id'] ?? '').toString(),
      userId: (json['userId'] ?? '').toString(),
      title: (json['title'] ?? '').toString(),
      description: (json['description'] ?? '').toString(),
      priority: (json['priority'] ?? 'Medium').toString(),
      dueDate: (json['dueDate'] ?? '').toString(),
      dueTime: (json['dueTime'] ?? '09:00').toString(),
      status: (json['status'] ?? 'Pending').toString(),
      createdAt: json['createdAt'] != null ? DateTime.tryParse(json['createdAt'].toString()) : null,
      updatedAt: json['updatedAt'] != null ? DateTime.tryParse(json['updatedAt'].toString()) : null,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'title': title,
      'description': description,
      'priority': priority,
      'dueDate': dueDate,
      'dueTime': dueTime,
      'status': status,
    };
  }
}

class TaskStats {
  final int total;
  final int pending;
  final int completed;
  final int overdue;
  final int upcoming;

  const TaskStats({
    this.total = 0,
    this.pending = 0,
    this.completed = 0,
    this.overdue = 0,
    this.upcoming = 0,
  });

  factory TaskStats.fromJson(Map<String, dynamic> json) {
    return TaskStats(
      total: (json['total'] as num?)?.toInt() ?? 0,
      pending: (json['pending'] as num?)?.toInt() ?? 0,
      completed: (json['completed'] as num?)?.toInt() ?? 0,
      overdue: (json['overdue'] as num?)?.toInt() ?? 0,
      upcoming: (json['upcoming'] as num?)?.toInt() ?? 0,
    );
  }
}
