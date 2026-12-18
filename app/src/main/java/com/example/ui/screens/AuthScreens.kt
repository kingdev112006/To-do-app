package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BackendMode
import com.example.data.model.InputValidators
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.PurpleSecondary
import com.example.ui.theme.TextSecondary

@Composable
fun SplashScreen() {
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.linearGradient(listOf(IndigoPrimary, PurpleSecondary))
        )
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.size(88.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = stringResource(R.string.app_name),
            tint = Color.White,
            modifier = Modifier.size(48.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(20.dp))
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineLarge,
        color = Color.White,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Private Task Workspace",
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.85f),
      )
      Spacer(modifier = Modifier.height(28.dp))
      CircularProgressIndicator(color = Color.White)
    }
  }
}

@Composable
fun LoginScreen(
  isLoading: Boolean,
  errorMessage: String?,
  backendMode: BackendMode,
  apiBaseUrl: String,
  onLogin: (email: String, password: String) -> Unit,
  onNavigateToRegister: () -> Unit,
  onUpdateBackendSettings: (BackendMode, String) -> Unit,
  onClearError: () -> Unit,
) {
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var emailError by remember { mutableStateOf<String?>(null) }
  var passwordError by remember { mutableStateOf<String?>(null) }
  var showServerDialog by remember { mutableStateOf(false) }

  Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(IndigoPrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = IndigoPrimary,
              modifier = Modifier.size(30.dp),
            )
          }
          AssistChip(
            onClick = { showServerDialog = true },
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.CloudSync,
                contentDescription = "Server mode",
                modifier = Modifier.size(18.dp),
              )
            },
            label = {
              Text(
                if (backendMode == BackendMode.LOCAL_SANDBOX) "Sandbox Mode" else "Node.js API",
              )
            },
            modifier = Modifier.testTag("server_mode_chip"),
          )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
          text = stringResource(R.string.welcome_back),
          style = MaterialTheme.typography.headlineLarge,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.login_subtitle),
          style = MaterialTheme.typography.bodyLarge,
          color = TextSecondary,
        )

        if (!errorMessage.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(14.dp))
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("login_error_banner"),
          ) {
            Text(
              text = errorMessage,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        OutlinedTextField(
          value = email,
          onValueChange = {
            email = it
            emailError = null
            onClearError()
          },
          label = { Text("Email Address") },
          leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
          isError = emailError != null,
          supportingText = emailError?.let { { Text(it) } },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = password,
          onValueChange = {
            password = it
            passwordError = null
            onClearError()
          },
          label = { Text("Password") },
          leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
          trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
              Icon(
                imageVector =
                  if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = "Toggle password visibility",
              )
            }
          },
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          isError = passwordError != null,
          supportingText = passwordError?.let { { Text(it) } },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
        )

        Spacer(modifier = Modifier.height(22.dp))

        Button(
          onClick = {
            val eErr = InputValidators.validateEmail(email)
            val pErr = if (password.isEmpty()) "Password is required" else null
            emailError = eErr
            passwordError = pErr
            if (eErr == null && pErr == null) {
              onLogin(email, password)
            }
          },
          enabled = !isLoading,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("login_submit_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Color.White,
              strokeWidth = 2.dp,
            )
          } else {
            Text("Sign In")
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Don't have an account?", color = TextSecondary)
          TextButton(
            onClick = onNavigateToRegister,
            modifier = Modifier.testTag("go_to_register_button"),
          ) {
            Text("Create Account")
          }
        }
      }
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
fun RegisterScreen(
  isLoading: Boolean,
  errorMessage: String?,
  onRegister: (fullName: String, email: String, password: String, confirm: String) -> Unit,
  onBack: () -> Unit,
  onClearError: () -> Unit,
) {
  var fullName by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showPw by remember { mutableStateOf(false) }

  var nameErr by remember { mutableStateOf<String?>(null) }
  var emailErr by remember { mutableStateOf<String?>(null) }
  var pwErr by remember { mutableStateOf<String?>(null) }
  var confirmErr by remember { mutableStateOf<String?>(null) }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.create_account)) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("register_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(24.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
        Text(
          text = "Create your private task account",
          style = MaterialTheme.typography.bodyLarge,
          color = TextSecondary,
        )

        if (!errorMessage.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("register_error_banner"),
          ) {
            Text(
              text = errorMessage,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        OutlinedTextField(
          value = fullName,
          onValueChange = {
            fullName = it
            nameErr = null
            onClearError()
          },
          label = { Text("Full Name") },
          leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
          isError = nameErr != null,
          supportingText = nameErr?.let { { Text(it) } },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("register_name_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = email,
          onValueChange = {
            email = it
            emailErr = null
            onClearError()
          },
          label = { Text("Email Address") },
          leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          isError = emailErr != null,
          supportingText = emailErr?.let { { Text(it) } },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("register_email_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = password,
          onValueChange = {
            password = it
            pwErr = null
            onClearError()
          },
          label = { Text("Password (8+ chars, letter & number)") },
          leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
          trailingIcon = {
            IconButton(onClick = { showPw = !showPw }) {
              Icon(
                if (showPw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = "Toggle password",
              )
            }
          },
          visualTransformation =
            if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
          isError = pwErr != null,
          supportingText = pwErr?.let { { Text(it) } },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("register_password_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = confirmPassword,
          onValueChange = {
            confirmPassword = it
            confirmErr = null
            onClearError()
          },
          label = { Text("Confirm Password") },
          leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
          visualTransformation =
            if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
          isError = confirmErr != null,
          supportingText = confirmErr?.let { { Text(it) } },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("register_confirm_input"),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
          onClick = {
            val n = InputValidators.validateName(fullName)
            val e = InputValidators.validateEmail(email)
            val p = InputValidators.validatePassword(password)
            val c = InputValidators.validateConfirmPassword(confirmPassword, password)
            nameErr = n
            emailErr = e
            pwErr = p
            confirmErr = c
            if (n == null && e == null && p == null && c == null) {
              onRegister(fullName, email, password, confirmPassword)
            }
          },
          enabled = !isLoading,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("register_submit_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Color.White,
              strokeWidth = 2.dp,
            )
          } else {
            Text("Register Account")
          }
        }
      }
    }
  }
}

@Composable
fun BackendConfigDialog(
  currentMode: BackendMode,
  currentUrl: String,
  onDismiss: () -> Unit,
  onSave: (BackendMode, String) -> Unit,
) {
  var selectedMode by remember { mutableStateOf(currentMode) }
  var url by remember { mutableStateOf(currentUrl) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Backend Connection") },
    text = {
      Column {
        BackendMode.entries.forEach { mode ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          ) {
            RadioButton(
              selected = selectedMode == mode,
              onClick = { selectedMode = mode },
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(mode.label, style = MaterialTheme.typography.bodyMedium)
          }
        }
        if (selectedMode == BackendMode.REMOTE_NODE_API) {
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Node.js API Base URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      Button(onClick = { onSave(selectedMode, url) }) {
        Text("Apply")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
