import 'package:flutter/material.dart';

import '../theme/app_theme.dart';

class PriorityBadge extends StatelessWidget {
  final String priority;

  const PriorityBadge({super.key, required this.priority});

  @override
  Widget build(BuildContext context) {
    final Color bg;
    final Color fg;

    switch (priority) {
      case 'High':
        bg = AppTheme.dangerRed.withValues(alpha: 0.12);
        fg = AppTheme.dangerRed;
        break;
      case 'Low':
        bg = AppTheme.successGreen.withValues(alpha: 0.12);
        fg = AppTheme.successGreen;
        break;
      case 'Medium':
      default:
        bg = AppTheme.warningOrange.withValues(alpha: 0.12);
        fg = AppTheme.warningOrange;
        break;
    }

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(20),
      ),
      child: Text(
        priority,
        style: TextStyle(
          color: fg,
          fontSize: 12,
          fontWeight: FontWeight.w700,
        ),
      ),
    );
  }
}
