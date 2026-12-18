import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'providers/auth_provider.dart';
import 'providers/task_provider.dart';
import 'screens/splash_screen.dart';
import 'services/api_service.dart';
import 'services/auth_service.dart';
import 'services/task_service.dart';
import 'theme/app_theme.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();

  late AuthProvider authProvider;
  final apiService = ApiService(
    onUnauthorized: () {
      authProvider.handleUnauthorizedSession();
    },
  );
  final authService = AuthService(apiService);
  final taskService = TaskService(apiService);
  authProvider = AuthProvider(authService);
  final taskProvider = TaskProvider(taskService);

  runApp(
    MultiProvider(
      providers: [
        ChangeNotifierProvider.value(value: authProvider),
        ChangeNotifierProvider.value(value: taskProvider),
      ],
      child: const PersonalTodoApp(),
    ),
  );
}

class PersonalTodoApp extends StatelessWidget {
  const PersonalTodoApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Personal To-Do',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.lightTheme,
      home: const SplashScreen(),
    );
  }
}
