class AppConstants {
  static const String appName = 'Personal To-Do';
  static const String tokenStorageKey = 'auth_jwt_token';

  static const List<String> priorities = ['High', 'Medium', 'Low'];
  static const List<String> statuses = ['Pending', 'Completed'];

  static const Map<String, String> sortLabels = {
    'dueDate': 'Due Date',
    'priority': 'Priority',
    'newest': 'Newest First',
    'oldest': 'Oldest First',
  };
}

enum TaskCategory {
  all,
  pending,
  completed,
  overdue,
  upcoming,
}

extension TaskCategoryMeta on TaskCategory {
  String get apiValue {
    switch (this) {
      case TaskCategory.all:
        return 'all';
      case TaskCategory.pending:
        return 'pending';
      case TaskCategory.completed:
        return 'completed';
      case TaskCategory.overdue:
        return 'overdue';
      case TaskCategory.upcoming:
        return 'upcoming';
    }
  }

  String get title {
    switch (this) {
      case TaskCategory.all:
        return 'All Tasks';
      case TaskCategory.pending:
        return 'Pending Tasks';
      case TaskCategory.completed:
        return 'Completed Tasks';
      case TaskCategory.overdue:
        return 'Overdue Tasks';
      case TaskCategory.upcoming:
        return 'Upcoming Tasks';
    }
  }
}
