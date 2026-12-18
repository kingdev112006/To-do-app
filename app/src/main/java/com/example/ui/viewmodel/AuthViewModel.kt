package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BackendMode
import com.example.data.model.UserProfile
import com.example.data.remote.RetrofitClient
import com.example.data.repository.RepoResult
import com.example.data.repository.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SessionStatus {
  data object Checking : SessionStatus
  data class Authenticated(val user: UserProfile) : SessionStatus
  data object Unauthenticated : SessionStatus
}

data class AuthUiState(
  val sessionStatus: SessionStatus = SessionStatus.Checking,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val infoMessage: String? = null,
)

class AuthViewModel(private val repository: TodoRepository) : ViewModel() {
  private val _uiState = MutableStateFlow(AuthUiState())
  val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

  val backendMode: StateFlow<BackendMode> =
    repository.backendModeFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      BackendMode.LOCAL_SANDBOX,
    )

  val apiBaseUrl: StateFlow<String> =
    repository.apiBaseUrlFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      RetrofitClient.DEFAULT_BASE_URL,
    )

  init {
    checkSession()
  }

  fun clearMessages() {
    _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
  }

  fun checkSession() {
    viewModelScope.launch {
      _uiState.update { it.copy(sessionStatus = SessionStatus.Checking) }
      when (val res = repository.restoreSession()) {
        is RepoResult.Success ->
          _uiState.update {
            it.copy(sessionStatus = SessionStatus.Authenticated(res.data), errorMessage = null)
          }
        is RepoResult.Error ->
          _uiState.update {
            it.copy(sessionStatus = SessionStatus.Unauthenticated)
          }
      }
    }
  }

  fun login(email: String, password: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
      when (val res = repository.login(email, password)) {
        is RepoResult.Success ->
          _uiState.update {
            it.copy(
              isLoading = false,
              sessionStatus = SessionStatus.Authenticated(res.data),
              infoMessage = res.message,
            )
          }
        is RepoResult.Error ->
          _uiState.update {
            it.copy(isLoading = false, errorMessage = res.message)
          }
      }
    }
  }

  fun register(
    fullName: String,
    email: String,
    password: String,
    confirmPassword: String,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
      when (val res = repository.register(fullName, email, password, confirmPassword)) {
        is RepoResult.Success ->
          _uiState.update {
            it.copy(
              isLoading = false,
              sessionStatus = SessionStatus.Authenticated(res.data),
              infoMessage = res.message,
            )
          }
        is RepoResult.Error ->
          _uiState.update {
            it.copy(isLoading = false, errorMessage = res.message)
          }
      }
    }
  }

  fun updateProfile(fullName: String, phone: String, bio: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
      when (val res = repository.updateProfile(fullName, phone, bio)) {
        is RepoResult.Success ->
          _uiState.update {
            it.copy(
              isLoading = false,
              sessionStatus = SessionStatus.Authenticated(res.data),
              infoMessage = res.message,
            )
          }
        is RepoResult.Error ->
          _uiState.update {
            it.copy(
              isLoading = false,
              errorMessage = res.message,
              sessionStatus = if (res.isUnauthorized) SessionStatus.Unauthenticated else it.sessionStatus,
            )
          }
      }
    }
  }

  fun changePassword(
    currentPassword: String,
    newPassword: String,
    confirmPassword: String,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
      when (val res = repository.changePassword(currentPassword, newPassword, confirmPassword)) {
        is RepoResult.Success -> {
          _uiState.update { it.copy(isLoading = false, infoMessage = res.message) }
          onSuccess()
        }
        is RepoResult.Error ->
          _uiState.update {
            it.copy(
              isLoading = false,
              errorMessage = res.message,
              sessionStatus = if (res.isUnauthorized) SessionStatus.Unauthenticated else it.sessionStatus,
            )
          }
      }
    }
  }

  fun updateBackendSettings(mode: BackendMode, url: String) {
    viewModelScope.launch {
      repository.setBackendSettings(mode, url)
      _uiState.update {
        it.copy(
          sessionStatus = SessionStatus.Unauthenticated,
          infoMessage = "Switched to ${mode.label}",
          errorMessage = null,
        )
      }
    }
  }

  fun forceUnauthenticated() {
    viewModelScope.launch {
      repository.logout()
      _uiState.update {
        it.copy(sessionStatus = SessionStatus.Unauthenticated, errorMessage = "Session expired")
      }
    }
  }

  fun logout() {
    viewModelScope.launch {
      repository.logout()
      _uiState.update {
        AuthUiState(sessionStatus = SessionStatus.Unauthenticated)
      }
    }
  }

  class Factory(private val repository: TodoRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repository) as T
  }
}
