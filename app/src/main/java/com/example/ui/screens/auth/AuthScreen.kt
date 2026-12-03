package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ConnectSupabaseDialog
import com.example.ui.components.GradientButton
import com.example.ui.components.StudyHubLogoBadge
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftMint
import com.example.ui.viewmodel.AuthUiState

@Composable
fun AuthScreen(
  authState: AuthUiState.Unauthenticated,
  hasRuntimeSupabaseOverride: Boolean = false,
  currentEndpointUrl: String = "",
  onSignIn: (email: String, password: String) -> Unit,
  onClaimInitialAdmin: (fullName: String, email: String, password: String) -> Unit,
  onClearError: () -> Unit,
  onConnectSupabase: (url: String, anonKey: String, onResult: (Result<String>) -> Unit) -> Unit,
  onDisconnectSupabase: () -> Unit,
) {
  var fullName by rememberSaveable { mutableStateOf("") }
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var showConnectSupabaseDialog by rememberSaveable { mutableStateOf(false) }
  var showDisconnectDialog by rememberSaveable { mutableStateOf(false) }
  var setupLocalAdminMode by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(authState.isSupabaseConfigured, authState.hasLocalAdmin) {
    if (authState.isSupabaseConfigured || authState.hasLocalAdmin) {
      setupLocalAdminMode = false
    }
  }

  val isInitialAdminClaim = setupLocalAdminMode && !authState.hasLocalAdmin && !authState.isSupabaseConfigured

  val submitAction = {
    if (isInitialAdminClaim) onClaimInitialAdmin(fullName, email, password)
    else onSignIn(email, password)
  }

  StudyHubPastelBackground {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 22.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Subtle top-right database connection button (clean icon only, no status clutter)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier = Modifier.size(44.dp).shadow(4.dp, CircleShape),
            shape = CircleShape,
            color = PureWhite.copy(alpha = 0.92f),
          ) {
            IconButton(
              onClick = { showConnectSupabaseDialog = true },
              modifier = Modifier.testTag("auth_connect_supabase_button"),
            ) {
              Icon(
                imageVector = if (authState.isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                contentDescription = "Database Settings",
                tint = if (authState.isSupabaseConfigured) EmeraldGreen else RoyalBlue,
                modifier = Modifier.size(21.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        // Centered NextGen Brand Identity
        StudyHubLogoBadge(size = 96.dp)

        Spacer(Modifier.height(14.dp))

        Text(
          text =
            buildAnnotatedString {
              withStyle(SpanStyle(color = DarkNavy, fontWeight = FontWeight.ExtraBold)) {
                append("Next")
              }
              withStyle(SpanStyle(color = RoyalBlue, fontWeight = FontWeight.ExtraBold)) {
                append("Gen")
              }
            },
          style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, letterSpacing = (-0.5).sp),
        )

        Spacer(Modifier.height(4.dp))

        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .background(SoftLavender)
              .border(1.dp, RoyalPurple.copy(alpha = 0.16f), RoundedCornerShape(50))
              .padding(horizontal = 14.dp, vertical = 5.dp),
        ) {
          Text(
            text = "Learning Centre • Learn Today, Lead Tomorrow.",
            style = MaterialTheme.typography.labelMedium,
            color = RoyalPurple,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
          )
        }

        Spacer(Modifier.height(26.dp))

        // Single Unified Login Card
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(14.dp, RoundedCornerShape(28.dp), spotColor = Color(0x221D4ED8))
              .border(1.dp, CardBorderLight, RoundedCornerShape(28.dp)),
          shape = RoundedCornerShape(28.dp),
          color = PureWhite,
        ) {
          Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp)) {
            Text(
              text = if (isInitialAdminClaim) "Setup Admin Account" else "Sign In",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = DarkNavy,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text =
                if (isInitialAdminClaim) "Create the primary administrator account for this device."
                else "Enter your email and password to continue.",
              style = MaterialTheme.typography.bodySmall,
              color = SlateText,
            )

            Spacer(Modifier.height(20.dp))

            AnimatedContent(targetState = isInitialAdminClaim, label = "auth_mode") { claiming ->
              Column {
                if (claiming) {
                  OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; onClearError() },
                    label = { Text("Admin Full Name") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalPurple) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_setup_name"),
                    colors = studyFieldColors(),
                  )
                  Spacer(Modifier.height(14.dp))
                }

                OutlinedTextField(
                  value = email,
                  onValueChange = { email = it; onClearError() },
                  label = { Text("Email Address") },
                  leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = RoyalBlue) },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                  singleLine = true,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
                  colors = studyFieldColors(),
                )

                Spacer(Modifier.height(14.dp))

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
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                  keyboardActions = KeyboardActions(onDone = { submitAction() }),
                  singleLine = true,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
                  colors = studyFieldColors(),
                )

                if (!authState.error.isNullOrBlank()) {
                  Spacer(Modifier.height(14.dp))
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFEF2F2))
                        .border(1.dp, DangerRed.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(authState.error, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                  }
                }

                Spacer(Modifier.height(22.dp))

                GradientButton(
                  text = if (claiming) "Create Admin Account" else "Sign In",
                  isLoading = authState.isSubmitting,
                  onClick = submitAction,
                  modifier = Modifier.fillMaxWidth().testTag("auth_submit_button"),
                  gradient = Brush.horizontalGradient(listOf(RoyalBlue, ElectricBlue, RoyalPurple)),
                )

                if (claiming) {
                  Spacer(Modifier.height(8.dp))
                  TextButton(
                    onClick = { setupLocalAdminMode = false; onClearError() },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                  ) {
                    Text("Back to Sign In", color = RoyalBlue)
                  }
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (authState.isSupabaseConfigured) SoftMint.copy(alpha = 0.65f) else Color(0xFFF8FAFC))
                  .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = if (authState.isSupabaseConfigured) EmeraldGreen else RoyalBlue,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Authorized accounts only • Automatically opens your portal",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        Spacer(Modifier.height(20.dp))
      }
    }
  }

  if (showConnectSupabaseDialog) {
    ConnectSupabaseDialog(
      initialUrl = if (authState.isSupabaseConfigured) currentEndpointUrl else "",
      onConnect = onConnectSupabase,
      onDisconnect =
        if (hasRuntimeSupabaseOverride && authState.isSupabaseConfigured) {
          {
            showConnectSupabaseDialog = false
            showDisconnectDialog = true
          }
        } else {
          null
        },
      onSetupLocalAdmin =
        if (!authState.hasLocalAdmin && !authState.isSupabaseConfigured) {
          {
            showConnectSupabaseDialog = false
            setupLocalAdminMode = true
            onClearError()
          }
        } else {
          null
        },
      onDismiss = { showConnectSupabaseDialog = false },
    )
  }

  if (showDisconnectDialog) {
    ConfirmDeleteDialog(
      title = "Disconnect Cloud Database",
      message = "Disconnect your runtime Supabase project?",
      onConfirm = {
        showDisconnectDialog = false
        onDisconnectSupabase()
      },
      onDismiss = { showDisconnectDialog = false },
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
