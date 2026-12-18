import 'package:flutter_test/flutter_test.dart';
import 'package:personal_todo_app/utils/date_helper.dart';
import 'package:personal_todo_app/utils/validators.dart';

void main() {
  group('AppValidators', () {
    test('rejects invalid email and weak password', () {
      expect(AppValidators.validateEmail('not-an-email'), isNotNull);
      expect(AppValidators.validateEmail('alice@getfly.dev'), isNull);
      expect(AppValidators.validatePassword('short'), isNotNull);
      expect(AppValidators.validatePassword('Password123'), isNull);
    });

    test('validates task title and confirm password', () {
      expect(AppValidators.validateTaskTitle(''), isNotNull);
      expect(AppValidators.validateTaskTitle('Prepare Demo'), isNull);
      expect(AppValidators.validateConfirmPassword('abc', 'def'), isNotNull);
      expect(AppValidators.validateConfirmPassword('Password1', 'Password1'), isNull);
    });
  });

  group('DateHelper', () {
    test('detects overdue and upcoming tasks consistently', () {
      final ref = DateTime(2026, 6, 15, 12, 0);
      expect(DateHelper.isOverdue('2026-06-15', '11:30', 'Pending', ref), isTrue);
      expect(DateHelper.isOverdue('2026-06-15', '11:30', 'Completed', ref), isFalse);
      expect(DateHelper.isUpcoming('2026-06-15', '14:00', 'Pending', ref), isTrue);
    });
  });
}
