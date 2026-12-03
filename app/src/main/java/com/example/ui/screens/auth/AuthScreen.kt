package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserRole
import com.example.ui.components.GradientButton
import com.example.ui.components.HeroBooksGraduationIllustration
import com.example.ui.components.StudyHubLogoBadge
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.HeroBannerGradient
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftMint
import com.example.ui.viewmodel.AuthUiState

import androidx.compose.material3.TextButton
import com.example.ui.components.ConnectSupabaseDialog
import com.example.ui.components.ConfirmDeleteDialog

@Composable
fun AuthScreen(
  authState: AuthUiState.Unauthenticated,
  hasRuntimeSupabaseOverride: Boolean = false,
  currentEndpointUrl: String = "",
  onSignIn: (email: String, password: String, role: UserRole) -> Unit,
  onClaimInitialAdmin: (fullName: String, email: String, password: String) -> Unit,
  onClearError: () -> Unit,
  onConnectSupabase: (url: String, anonKey: String, onResult: (Result<String>) -> Unit) -> Unit,
  onDisconnectSupabase: () -> Unit,
) {
  var selectedRole by rememberSaveable { mutableStateOf(UserRole.STUDENT) }
  var fullName by rememberSaveable { mutableStateOf("") }
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var showConnectSupabaseDialog by rememberSaveable { mutableStateOf(false) }
  var showDisconnectDialog by rememberSaveable { mutableStateOf(false) }

  val isInitialAdminClaim =
    selectedRole == UserRole.ADMIN && !authState.hasLocalAdmin && !authState.isSupabaseConfigured

  StudyHubPastelBackground {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
        // Brand Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          StudyHubLogoBadge(size = 52.dp)
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text =
                buildAnnotatedString {
                  withStyle(SpanStyle(color = DarkNavy, fontWeight = FontWeight.Bold)) {
                    append("Study ")
                  }
                  withStyle(SpanStyle(color = RoyalPurple, fontWeight = FontWeight.Bold)) {
                    append("Hub")
                  }
                },
              style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
            )
            Text(
              text = "Learn • Practice • Grow",
              style = MaterialTheme.typography.bodySmall,
              color = SlateText,
            )
          }
        }

        Spacer(Modifier.height(18.dp))

        // Hero Banner Card
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(10.dp, RoundedCornerShape(24.dp), spotColor = Color(0x401D4ED8))
              .clip(RoundedCornerShape(24.dp))
              .background(HeroBannerGradient)
              .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (selectedRole == UserRole.ADMIN) "Admin Portal" else "Student Portal",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFE0E7FF),
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text =
                  if (isInitialAdminClaim) "Setup Admin Account"
                  else if (selectedRole == UserRole.ADMIN) "Welcome Back, Admin"
                  else "Welcome Back!",
                style = MaterialTheme.typography.headlineSmall,
                color = PureWhite,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text =
                  if (selectedRole == UserRole.ADMIN) "Manage students, PDF notes & video lessons"
                  else "Access assigned notes, videos & bookmarks",
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite.copy(alpha = 0.88f),
              )
            }
            Spacer(Modifier.width(10.dp))
            HeroBooksGraduationIllustration(modifier = Modifier.size(92.dp))
          }
        }

        Spacer(Modifier.height(16.dp))

        // Backend Mode Card with Quick Connect Supabase Action
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(if (authState.isSupabaseConfigured) SoftMint else SoftLavender)
              .border(
                width = 1.dp,
                color = if (authState.isSupabaseConfigured) EmeraldGreen.copy(alpha = 0.25f) else RoyalPurple.copy(alpha = 0.22f),
                shape = RoundedCornerShape(16.dp),
              )
              .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (authState.isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.Storage,
              contentDescription = null,
              tint = if (authState.isSupabaseConfigured) EmeraldGreen else RoyalPurple,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (authState.isSupabaseConfigured) "Supabase Cloud Connected"
                  else "Local SQLite Mode",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = DarkNavy,
              )
              Text(
                text =
                  if (authState.isSupabaseConfigured) currentEndpointUrl.ifBlank { "Cloud & Storage Active" }
                  else "Connect Supabase URL & Publishable key for cloud sync",
                style = MaterialTheme.typography.bodySmall,
                color = SlateText,
              )
            }
          }
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (authState.isSupabaseConfigured && hasRuntimeSupabaseOverride) {
              TextButton(
                onClick = { showDisconnectDialog = true },
                modifier = Modifier.testTag("auth_disconnect_supabase_button"),
              ) {
                Text("Use Local SQLite", color = DangerRed, fontWeight = FontWeight.SemiBold)
              }
            }
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .background(if (authState.isSupabaseConfigured) EmeraldGreen else RoyalPurple)
                  .clickable { showConnectSupabaseDialog = true }
                  .padding(horizontal = 14.dp, vertical = 8.dp)
                  .testTag("auth_connect_supabase_button"),
            ) {
              Text(
                text = if (authState.isSupabaseConfigured) "Change Supabase" else "Connect Supabase",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
              )
            }
          }
        }

        Spacer(Modifier.height(16.dp))

        // Main Auth Card
        Surface(
          modifier = Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(24.dp), spotColor = Color(0x181D4ED8)),
          shape = RoundedCornerShape(24.dp),
          color = PureWhite,
        ) {
          Column(modifier = Modifier.padding(20.dp)) {
            // Role Switcher
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(Color(0xFFF1F5F9))
                  .padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              RoleTabButton(
                label = "Student Login",
                icon = Icons.Rounded.School,
                selected = selectedRole == UserRole.STUDENT,
                onClick = {
                  selectedRole = UserRole.STUDENT
                  onClearError()
                },
                modifier = Modifier.weight(1f).testTag("tab_student_login"),
              )
              RoleTabButton(
                label = "Admin Login",
                icon = Icons.Rounded.AdminPanelSettings,
                selected = selectedRole == UserRole.ADMIN,
                onClick = {
                  selectedRole = UserRole.ADMIN
                  onClearError()
                },
                modifier = Modifier.weight(1f).testTag("tab_admin_login"),
              )
            }

            Spacer(Modifier.height(18.dp))

            AnimatedContent(targetState = isInitialAdminClaim, label = "auth_mode") { claiming ->
              Column {
                if (claiming) {
                  Text(
                    text = "Create the primary Administrator account for this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText,
                  )
                  Spacer(Modifier.height(12.dp))
                  OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; onClearError() },
                    label = { Text("Admin Full Name") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalPurple) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_setup_name"),
                    colors = studyFieldColors(),
                  )
                  Spacer(Modifier.height(12.dp))
                }

                OutlinedTextField(
                  value = email,
                  onValueChange = { email = it; onClearError() },
                  label = { Text("Email Address") },
                  leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = RoyalBlue) },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                  singleLine = true,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
                  colors = studyFieldColors(),
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                  value = password,
                  onValueChange = { password = it; onClearError() },
                  label = { Text("Password") },
                  leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = RoyalPurple) },
                  trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                      Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                      )
                    }
                  },
                  visualTransformation =
                    if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                  singleLine = true,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
                  colors = studyFieldColors(),
                )

                if (!authState.error.isNullOrBlank()) {
                  Spacer(Modifier.height(12.dp))
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFEF2F2))
                        .border(1.dp, DangerRed.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(authState.error, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                  }
                }

                Spacer(Modifier.height(18.dp))

                GradientButton(
                  text =
                    if (claiming) "Create Admin Account"
                    else if (selectedRole == UserRole.ADMIN) "Sign In to Admin Panel"
                    else "Sign In to Student Hub",
                  isLoading = authState.isSubmitting,
                  onClick = {
                    if (claiming) onClaimInitialAdmin(fullName, email, password)
                    else onSignIn(email, password, selectedRole)
                  },
                  modifier = Modifier.fillMaxWidth().testTag("auth_submit_button"),
                  gradient =
                    if (selectedRole == UserRole.ADMIN) {
                      Brush.horizontalGradient(listOf(RoyalBlue, RoyalPurple))
                    } else {
                      Brush.horizontalGradient(listOf(ElectricBlue, Color(0xFF06B6D4)))
                    },
                )
              }
            }

            if (selectedRole == UserRole.STUDENT) {
              Spacer(Modifier.height(14.dp))
              Text(
                text = "Student accounts are created and authorized by your Administrator. Public registration is disabled.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
    }
  }

  if (showConnectSupabaseDialog) {
    ConnectSupabaseDialog(
      initialUrl = if (authState.isSupabaseConfigured) currentEndpointUrl else "",
      onConnect = onConnectSupabase,
      onDismiss = { showConnectSupabaseDialog = false },
    )
  }

  if (showDisconnectDialog) {
    ConfirmDeleteDialog(
      title = "Switch to Local SQLite",
      message = "Disconnect your runtime Supabase project and return to device-local SQLite storage?",
      onConfirm = {
        showDisconnectDialog = false
        onDisconnectSupabase()
      },
      onDismiss = { showDisconnectDialog = false },
    )
  }
}

@Composable
private fun RoleTabButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .then(
          if (selected) {
            Modifier.shadow(4.dp, RoundedCornerShape(12.dp))
              .background(Brush.horizontalGradient(listOf(ElectricBlue, RoyalPurple)))
          } else Modifier
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (selected) PureWhite else SlateText,
      modifier = Modifier.size(18.dp),
    )
    Spacer(Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) PureWhite else SlateText,
      maxLines = 1,
    )
  }
}

@Composable
fun studyFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RoyalPurple,
    unfocusedBorderColor = CardBorderLight,
    focusedLabelColor = RoyalPurple,
    cursorColor = RoyalPurple,
  )
