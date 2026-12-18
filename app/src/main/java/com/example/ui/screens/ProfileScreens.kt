package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BackendMode
import com.example.data.model.InputValidators
import com.example.data.model.UserProfile
import com.example.ui.components.UserAvatarBadge
import com.example.ui.theme.DangerRed
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
  user: UserProfile,
  isLoading: Boolean,
  backendMode: BackendMode,
  apiBaseUrl: String,
  onSaveProfile: (fullName: String, phone: String, bio: String) -> Unit,
  onOpenChangePassword: () -> Unit,
  onUpdateBackendSettings: (BackendMode, String) -> Unit,
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var fullName by remember(user.id, user.fullName) { mutableStateOf(user.fullName) }
  var phone by remember(user.id, user.phone) { mutableStateOf(user.phone) }
  var bio by remember(user.id, user.bio) { mutableStateOf(user.bio) }
  var nameError by remember { mutableStateOf<String?>(null) }
  var showServerDialog by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(title = { Text(stringResource(R.string.my_profile)) })

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
    ) {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          UserAvatarBadge(fullName = user.fullName)
          Spacer(modifier = Modifier.width(16.dp))
          Column {
            Text(user.fullName, style = MaterialTheme.typography.titleLarge)
            Text(
              user.email,
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = backendMode.label,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      OutlinedTextField(
        value = fullName,
        onValueChange = {
          fullName = it
          nameError = null
        },
        label = { Text("Full Name") },
        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
        isError = nameError != null,
        supportingText = nameError?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
      )

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("Phone Number (Optional)") },
        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("profile_phone_input"),
      )

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
        value = bio,
        onValueChange = { bio = it },
        label = { Text("Bio / Role (Optional)") },
        leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("profile_bio_input"),
      )

      Spacer(modifier = Modifier.height(20.dp))

      Button(
        onClick = {
          val err = InputValidators.validateName(fullName)
          nameError = err
          if (err == null) {
            onSaveProfile(fullName, phone, bio)
          }
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button"),
      ) {
        Text("Save Profile")
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedButton(
        onClick = onOpenChangePassword,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_change_password_button"),
      ) {
        Icon(Icons.Outlined.LockReset, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.change_password))
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedButton(
        onClick = { showServerDialog = true },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Icon(Icons.Outlined.CloudSync, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Backend Server Settings")
      }

      Spacer(modifier = Modifier.height(12.dp))

      Button(
        onClick = onLogout,
        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button"),
      ) {
        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.logout))
      }

      Spacer(modifier = Modifier.height(32.dp))
    }
  }

  if (showServerDialog) {
    BackendConfigDialog(
      currentMode = backendMode,
      currentUrl = apiBaseUrl,
      onDismiss = { showServerDialog = false },
      onSave = { mode, url ->
        showServerDialog = false
        onUpdateBackendSettings(mode, url)
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
  isLoading: Boolean,
  errorMessage: String?,
  onSubmit: (current: String, newPw: String, confirm: String) -> Unit,
  onBack: () -> Unit,
) {
  var currentPassword by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var currErr by remember { mutableStateOf<String?>(null) }
  var newErr by remember { mutableStateOf<String?>(null) }
  var confErr by remember { mutableStateOf<String?>(null) }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.change_password)) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("change_pw_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
    ) {
      if (!errorMessage.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        ) {
          Text(
            text = errorMessage,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      OutlinedTextField(
        value = currentPassword,
        onValueChange = {
          currentPassword = it
          currErr = null
        },
        label = { Text("Current Password") },
        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
        visualTransformation = PasswordVisualTransformation(),
        isError = currErr != null,
        supportingText = currErr?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("current_password_input"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = newPassword,
        onValueChange = {
          newPassword = it
          newErr = null
        },
        label = { Text("New Password") },
        leadingIcon = { Icon(Icons.Outlined.LockReset, contentDescription = null) },
        visualTransformation = PasswordVisualTransformation(),
        isError = newErr != null,
        supportingText = newErr?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("new_password_input"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = confirmPassword,
        onValueChange = {
          confirmPassword = it
          confErr = null
        },
        label = { Text("Confirm New Password") },
        leadingIcon = { Icon(Icons.Outlined.LockReset, contentDescription = null) },
        visualTransformation = PasswordVisualTransformation(),
        isError = confErr != null,
        supportingText = confErr?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("confirm_new_password_input"),
      )

      Spacer(modifier = Modifier.height(24.dp))

      Button(
        onClick = {
          val cErr = if (currentPassword.isEmpty()) "Current password is required" else null
          val nErr = InputValidators.validatePassword(newPassword, "New password")
          val cfErr = InputValidators.validateConfirmPassword(confirmPassword, newPassword)
          currErr = cErr
          newErr = nErr
          confErr = cfErr
          if (cErr == null && nErr == null && cfErr == null) {
            onSubmit(currentPassword, newPassword, confirmPassword)
          }
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_change_password_button"),
      ) {
        Text("Update Password")
      }
    }
  }
}
