package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BackendMode
import com.example.data.remote.RetrofitClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "personal_todo_session")

class SessionManager(private val context: Context) {
  companion object {
    private val KEY_JWT_TOKEN = stringPreferencesKey("jwt_token")
    private val KEY_LOCAL_USER_ID = stringPreferencesKey("local_user_id")
    private val KEY_BACKEND_MODE = stringPreferencesKey("backend_mode")
    private val KEY_API_BASE_URL = stringPreferencesKey("api_base_url")
  }

  @Volatile
  var cachedToken: String? = null
    private set

  @Volatile
  var cachedBaseUrl: String = RetrofitClient.DEFAULT_BASE_URL
    private set

  val backendModeFlow: Flow<BackendMode> = context.dataStore.data.map { prefs ->
    val raw = prefs[KEY_BACKEND_MODE]
    BackendMode.entries.firstOrNull { it.name == raw } ?: BackendMode.LOCAL_SANDBOX
  }

  val apiBaseUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
    prefs[KEY_API_BASE_URL] ?: RetrofitClient.DEFAULT_BASE_URL
  }

  suspend fun warmCache() {
    val prefs = context.dataStore.data.first()
    cachedToken = prefs[KEY_JWT_TOKEN]
    cachedBaseUrl = prefs[KEY_API_BASE_URL] ?: RetrofitClient.DEFAULT_BASE_URL
  }

  suspend fun getJwtToken(): String? {
    val token = context.dataStore.data.first()[KEY_JWT_TOKEN]
    cachedToken = token
    return token
  }

  suspend fun saveJwtToken(token: String) {
    cachedToken = token
    context.dataStore.edit { it[KEY_JWT_TOKEN] = token }
  }

  suspend fun getLocalUserId(): String? = context.dataStore.data.first()[KEY_LOCAL_USER_ID]

  suspend fun saveLocalUserId(userId: String) {
    context.dataStore.edit { it[KEY_LOCAL_USER_ID] = userId }
  }

  suspend fun getBackendMode(): BackendMode = backendModeFlow.first()

  suspend fun setBackendMode(mode: BackendMode) {
    context.dataStore.edit { it[KEY_BACKEND_MODE] = mode.name }
  }

  suspend fun getApiBaseUrl(): String {
    val url = apiBaseUrlFlow.first()
    cachedBaseUrl = url
    return url
  }

  suspend fun setApiBaseUrl(url: String) {
    val normalized = url.trim().ifEmpty { RetrofitClient.DEFAULT_BASE_URL }
    cachedBaseUrl = normalized
    context.dataStore.edit { it[KEY_API_BASE_URL] = normalized }
  }

  suspend fun clearSession() {
    cachedToken = null
    context.dataStore.edit {
      it.remove(KEY_JWT_TOKEN)
      it.remove(KEY_LOCAL_USER_ID)
    }
  }
}
