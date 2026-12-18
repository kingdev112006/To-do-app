class AppValidators {
  static final RegExp _emailRegex =
      RegExp(r'^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$');

  static String? validateFullName(String? value) {
    final trimmed = value?.trim() ?? '';
    if (trimmed.isEmpty) return 'Full name is required';
    if (trimmed.length < 2) return 'Full name must be at least 2 characters';
    if (trimmed.length > 80) return 'Full name cannot exceed 80 characters';
    return null;
  }

  static String? validateEmail(String? value) {
    final trimmed = value?.trim() ?? '';
    if (trimmed.isEmpty) return 'Email address is required';
    if (!_emailRegex.hasMatch(trimmed)) return 'Please enter a valid email address';
    return null;
  }

  static String? validatePassword(String? value, {String label = 'Password'}) {
    final text = value ?? '';
    if (text.isEmpty) return '$label is required';
    if (text.length < 8) return '$label must be at least 8 characters';
    if (!RegExp(r'[A-Za-z]').hasMatch(text) || !RegExp(r'\d').hasMatch(text)) {
      return '$label must include at least one letter and one number';
    }
    return null;
  }

  static String? validateConfirmPassword(String? value, String original) {
    if (value == null || value.isEmpty) return 'Please confirm your password';
    if (value != original) return 'Passwords do not match';
    return null;
  }

  static String? validateTaskTitle(String? value) {
    final trimmed = value?.trim() ?? '';
    if (trimmed.isEmpty) return 'Task title is required';
    if (trimmed.length > 120) return 'Task title cannot exceed 120 characters';
    return null;
  }

  static String? validateTaskDescription(String? value) {
    final trimmed = value?.trim() ?? '';
    if (trimmed.length > 1000) return 'Description cannot exceed 1000 characters';
    return null;
  }
}
