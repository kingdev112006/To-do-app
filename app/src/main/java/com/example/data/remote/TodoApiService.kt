package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RegisterRequest(
  val fullName: String,
  val email: String,
  val password: String,
  val confirmPassword: String,
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
  val email: String,
  val password: String,
)

@JsonClass(generateAdapter = true)
data class TaskPayloadRequest(
  val title: String,
  val description: String,
  val priority: String,
  val dueDate: String,
  val dueTime: String,
  val status: String = "Pending",
)

@JsonClass(generateAdapter = true)
data class TaskStatusRequest(val status: String)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequest(
  val fullName: String,
  val phone: String,
  val bio: String,
)

@JsonClass(generateAdapter = true)
data class ChangePasswordRequest(
  val currentPassword: String,
  val newPassword: String,
  val confirmPassword: String,
)

@JsonClass(generateAdapter = true)
data class UserDto(
  val id: String,
  val fullName: String,
  val email: String,
  val phone: String = "",
  val bio: String = "",
)

@JsonClass(generateAdapter = true)
data class TaskDto(
  val id: String,
  val userId: String,
  val title: String,
  val description: String = "",
  val priority: String,
  val dueDate: String,
  val dueTime: String,
  val status: String,
  val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class TaskStatsDto(
  val total: Int = 0,
  val pending: Int = 0,
  val completed: Int = 0,
  val overdue: Int = 0,
  val upcoming: Int = 0,
)

@JsonClass(generateAdapter = true)
data class AuthDataDto(
  val token: String,
  val user: UserDto,
)

@JsonClass(generateAdapter = true)
data class UserDataDto(
  val user: UserDto,
)

@JsonClass(generateAdapter = true)
data class TaskSingleDataDto(
  val task: TaskDto,
)

@JsonClass(generateAdapter = true)
data class TaskListDataDto(
  val tasks: List<TaskDto> = emptyList(),
  val count: Int = 0,
  val stats: TaskStatsDto = TaskStatsDto(),
)

@JsonClass(generateAdapter = true)
data class ApiResponse<T>(
  val success: Boolean,
  val message: String? = null,
  val data: T? = null,
)

@JsonClass(generateAdapter = true)
data class ApiErrorResponse(
  val success: Boolean = false,
  val message: String? = null,
)

interface TodoApiService {
  @POST("auth/register")
  suspend fun register(@Body body: RegisterRequest): Response<ApiResponse<AuthDataDto>>

  @POST("auth/login")
  suspend fun login(@Body body: LoginRequest): Response<ApiResponse<AuthDataDto>>

  @GET("auth/me")
  suspend fun getMe(): Response<ApiResponse<UserDataDto>>

  @GET("tasks")
  suspend fun getTasks(
    @Query("search") search: String? = null,
    @Query("status") status: String? = null,
    @Query("priority") priority: String? = null,
    @Query("dueDate") dueDate: String? = null,
    @Query("category") category: String? = null,
    @Query("sortBy") sortBy: String = "dueDate",
  ): Response<ApiResponse<TaskListDataDto>>

  @GET("tasks/{id}")
  suspend fun getTaskById(@Path("id") id: String): Response<ApiResponse<TaskSingleDataDto>>

  @POST("tasks")
  suspend fun createTask(@Body body: TaskPayloadRequest): Response<ApiResponse<TaskSingleDataDto>>

  @PUT("tasks/{id}")
  suspend fun updateTask(
    @Path("id") id: String,
    @Body body: TaskPayloadRequest,
  ): Response<ApiResponse<TaskSingleDataDto>>

  @PATCH("tasks/{id}/status")
  suspend fun updateTaskStatus(
    @Path("id") id: String,
    @Body body: TaskStatusRequest,
  ): Response<ApiResponse<TaskSingleDataDto>>

  @DELETE("tasks/{id}")
  suspend fun deleteTask(@Path("id") id: String): Response<ApiResponse<Any>>

  @GET("users/profile")
  suspend fun getProfile(): Response<ApiResponse<UserDataDto>>

  @PUT("users/profile")
  suspend fun updateProfile(@Body body: UpdateProfileRequest): Response<ApiResponse<UserDataDto>>

  @PUT("users/change-password")
  suspend fun changePassword(@Body body: ChangePasswordRequest): Response<ApiResponse<Any>>
}

object RetrofitClient {
  const val DEFAULT_BASE_URL = "http://10.0.2.2:5000/api/"

  fun create(
    tokenProvider: () -> String?,
    baseUrlProvider: () -> String,
  ): TodoApiService {
    val dynamicBaseUrlInterceptor = Interceptor { chain ->
      val original = chain.request()
      val configured = baseUrlProvider().trim().let { if (it.endsWith("/")) it else "$it/" }
      val targetBase = configured.toHttpUrlOrNull()
      val newRequest =
        if (targetBase != null && original.url.host == "placeholder.local") {
          val updatedUrl =
            original.url
              .newBuilder()
              .scheme(targetBase.scheme)
              .host(targetBase.host)
              .port(targetBase.port)
              .encodedPath(
                targetBase.encodedPath.trimEnd('/') +
                  "/" +
                  original.url.encodedPath.trimStart('/')
              )
              .build()
          original.newBuilder().url(updatedUrl).build()
        } else {
          original
        }
      chain.proceed(newRequest)
    }

    val authInterceptor = Interceptor { chain ->
      val token = tokenProvider()
      val requestBuilder = chain.request().newBuilder()
      if (!token.isNullOrBlank()) {
        requestBuilder.addHeader("Authorization", "Bearer $token")
      }
      chain.proceed(requestBuilder.build())
    }

    val logging = HttpLoggingInterceptor().apply {
      level = HttpLoggingInterceptor.Level.BASIC
    }

    val client =
      OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(dynamicBaseUrlInterceptor)
        .addInterceptor(authInterceptor)
        .addInterceptor(logging)
        .build()

    val retrofit =
      Retrofit.Builder()
        .baseUrl("http://placeholder.local/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    return retrofit.create(TodoApiService::class.java)
  }
}
