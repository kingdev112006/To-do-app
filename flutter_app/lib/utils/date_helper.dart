import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

class DateHelper {
  static String formatDateForApi(DateTime date) {
    return DateFormat('yyyy-MM-dd').format(date);
  }

  static String formatTimeForApi(TimeOfDay time) {
    final hour = time.hour.toString().padLeft(2, '0');
    final minute = time.minute.toString().padLeft(2, '0');
    return '$hour:$minute';
  }

  static DateTime? parseDateTime(String dueDate, String dueTime) {
    try {
      final dateParts = dueDate.split('-').map(int.parse).toList();
      final timeParts = dueTime.split(':').map(int.parse).toList();
      if (dateParts.length != 3 || timeParts.length != 2) return null;
      return DateTime(
        dateParts[0],
        dateParts[1],
        dateParts[2],
        timeParts[0],
        timeParts[1],
      );
    } catch (_) {
      return null;
    }
  }

  static bool isOverdue(String dueDate, String dueTime, String status, [DateTime? now]) {
    if (status == 'Completed') return false;
    final dt = parseDateTime(dueDate, dueTime);
    if (dt == null) return false;
    return dt.isBefore(now ?? DateTime.now());
  }

  static bool isUpcoming(String dueDate, String dueTime, String status, [DateTime? now]) {
    if (status == 'Completed') return false;
    final dt = parseDateTime(dueDate, dueTime);
    if (dt == null) return false;
    return !dt.isBefore(now ?? DateTime.now());
  }

  static String displayDate(String dueDate) {
    try {
      final dt = DateFormat('yyyy-MM-dd').parseStrict(dueDate);
      return DateFormat('EEE, MMM d, yyyy').format(dt);
    } catch (_) {
      return dueDate;
    }
  }

  static String displayTime(String dueTime) {
    try {
      final dt = DateFormat('HH:mm').parseStrict(dueTime);
      return DateFormat('h:mm a').format(dt);
    } catch (_) {
      return dueTime;
    }
  }
}
