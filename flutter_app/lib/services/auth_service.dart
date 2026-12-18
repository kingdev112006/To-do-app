import '../models/user_model.dart';
import 'api_service.dart';

class AuthResult {
  final String token;
  final UserModel user;
  final String message;

  const AuthResult({
    required this.token,
    required this.user,
    required this.message,
  });
}

class AuthService {
  final ApiService _api;

  AuthService(this._api);

  Future<AuthResult> register({
    required String fullName,
    required String email,
    required String password,
    required String confirmPassword,
  }) async {
    try {
      final response = await _api.dio.post(
        '/auth/register',
        data: {
          'fullName': fullName.trim(),
          'email': email.trim(),
          'password': password,
          'confirmPassword': confirmPassword,
        },
      );
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      final token = data['token'].toString();
      final user = UserModel.fromJson(data['user'] as Map<String, dynamic>);
      await _api.saveToken(token);
      return AuthResult(
        token: token,
        user: user,
        message: (body['message'] ?? 'Account registered successfully').toString(),
      );
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<AuthResult> login({
    required String email,
    required String password,
  }) async {
    try {
      final response = await _api.dio.post(
        '/auth/login',
        data: {
          'email': email.trim(),
          'password': password,
        },
      );
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      final token = data['token'].toString();
      final user = UserModel.fromJson(data['user'] as Map<String, dynamic>);
      await _api.saveToken(token);
      return AuthResult(
        token: token,
        user: user,
        message: (body['message'] ?? 'Logged in successfully').toString(),
      );
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<UserModel> getCurrentUser() async {
    try {
      final response = await _api.dio.get('/auth/me');
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      return UserModel.fromJson(data['user'] as Map<String, dynamic>);
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<UserModel> updateProfile({
    required String fullName,
    String phone = '',
    String bio = '',
  }) async {
    try {
      final response = await _api.dio.put(
        '/users/profile',
        data: {
          'fullName': fullName.trim(),
          'phone': phone.trim(),
          'bio': bio.trim(),
        },
      );
      final body = response.data as Map<String, dynamic>;
      final data = body['data'] as Map<String, dynamic>;
      return UserModel.fromJson(data['user'] as Map<String, dynamic>);
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<String> changePassword({
    required String currentPassword,
    required String newPassword,
    required String confirmPassword,
  }) async {
    try {
      final response = await _api.dio.put(
        '/users/change-password',
        data: {
          'currentPassword': currentPassword,
          'newPassword': newPassword,
          'confirmPassword': confirmPassword,
        },
      );
      final body = response.data as Map<String, dynamic>;
      return (body['message'] ?? 'Password changed successfully').toString();
    } catch (e) {
      throw _api.parseError(e);
    }
  }

  Future<void> logout() async {
    await _api.clearToken();
  }

  Future<bool> hasStoredToken() async {
    final token = await _api.readToken();
    return token != null && token.isNotEmpty;
  }
}
