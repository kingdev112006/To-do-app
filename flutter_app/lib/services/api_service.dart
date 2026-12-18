import 'package:dio/dio.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

import '../config/app_config.dart';
import '../utils/constants.dart';

class ApiException implements Exception {
  final String message;
  final int? statusCode;

  ApiException(this.message, {this.statusCode});

  @override
  String toString() => message;
}

class ApiService {
  final Dio dio;
  final FlutterSecureStorage secureStorage;
  final void Function()? onUnauthorized;

  ApiService({
    FlutterSecureStorage? storage,
    this.onUnauthorized,
  })  : secureStorage = storage ?? const FlutterSecureStorage(),
        dio = Dio(
          BaseOptions(
            baseUrl: AppConfig.apiBaseUrl,
            connectTimeout: AppConfig.connectTimeout,
            receiveTimeout: AppConfig.receiveTimeout,
            headers: {'Content-Type': 'application/json'},
          ),
        ) {
    dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) async {
          final token = await secureStorage.read(key: AppConstants.tokenStorageKey);
          if (token != null && token.isNotEmpty) {
            options.headers['Authorization'] = 'Bearer $token';
          }
          handler.next(options);
        },
        onError: (error, handler) async {
          if (error.response?.statusCode == 401) {
            await clearToken();
            onUnauthorized?.call();
          }
          handler.next(error);
        },
      ),
    );
  }

  Future<void> saveToken(String token) async {
    await secureStorage.write(key: AppConstants.tokenStorageKey, value: token);
  }

  Future<String?> readToken() async {
    return secureStorage.read(key: AppConstants.tokenStorageKey);
  }

  Future<void> clearToken() async {
    await secureStorage.delete(key: AppConstants.tokenStorageKey);
  }

  ApiException parseError(Object error) {
    if (error is DioException) {
      if (error.type == DioExceptionType.connectionTimeout ||
          error.type == DioExceptionType.receiveTimeout ||
          error.type == DioExceptionType.connectionError) {
        return ApiException(
          'Unable to connect to the server. Check your internet connection or API URL.',
        );
      }
      final status = error.response?.statusCode;
      final data = error.response?.data;
      if (data is Map<String, dynamic> && data['message'] != null) {
        return ApiException(data['message'].toString(), statusCode: status);
      }
      return ApiException(
        error.message ?? 'Unexpected server error',
        statusCode: status,
      );
    }
    return ApiException(error.toString());
  }
}
