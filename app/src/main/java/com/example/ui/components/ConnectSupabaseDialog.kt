package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.screens.auth.studyFieldColors
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender

@Composable
fun ConnectSupabaseDialog(
  initialUrl: String = "",
  onConnect: (url: String, anonKey: String, onResult: (Result<String>) -> Unit) -> Unit,
  onDisconnect: (() -> Unit)? = null,
  onSetupLocalAdmin: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  var projectUrl by remember(initialUrl) {
    mutableStateOf(if (initialUrl.startsWith("https://")) initialUrl else "")
  }
  var publishableKey by remember { mutableStateOf("") }
  var keyVisible by remember { mutableStateOf(false) }
  var isSubmitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    icon = {
      Icon(
        imageVector = Icons.Rounded.CloudDone,
        contentDescription = null,
        tint = RoyalPurple,
        modifier = Modifier.size(30.dp),
      )
    },
    title = {
      Text(
        text = "Connect Supabase Database",
        style = MaterialTheme.typography.titleLarge,
        color = DarkNavy,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Enter your Supabase Project URL and Publishable / Anon key to enable cloud sync and storage.",
          style = MaterialTheme.typography.bodySmall,
          color = SlateText,
        )

        OutlinedTextField(
          value = projectUrl,
          onValueChange = { projectUrl = it; errorText = null },
          label = { Text("Supabase Project URL") },
          placeholder = { Text("https://your-project.supabase.co") },
          leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = RoyalBlue) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
          singleLine = true,
          enabled = !isSubmitting,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("supabase_url_input"),
          colors = studyFieldColors(),
        )

        OutlinedTextField(
          value = publishableKey,
          onValueChange = { publishableKey = it; errorText = null },
          label = { Text("Publishable or Anon Key") },
          placeholder = { Text("sb_publishable_... or eyJ...") },
          leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = RoyalPurple) },
          trailingIcon = {
            IconButton(onClick = { keyVisible = !keyVisible }, enabled = !isSubmitting) {
              Icon(
                imageVector = if (keyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (keyVisible) "Hide key" else "Show key",
              )
            }
          },
          visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
          singleLine = true,
          enabled = !isSubmitting,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("supabase_key_input"),
          colors = studyFieldColors(),
        )

        Text(
          text = "Never use a service_role or secret key in the app. Run supabase/schema.sql in your SQL Editor before signing in.",
          style = MaterialTheme.typography.labelSmall,
          color = MutedSlate,
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(SoftLavender.copy(alpha = 0.65f))
              .padding(horizontal = 10.dp, vertical = 8.dp),
        )

        if (!errorText.isNullOrBlank()) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFEF2F2))
                .border(1.dp, DangerRed.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text = errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = DangerRed)
          }
        }

        if (onSetupLocalAdmin != null) {
          TextButton(
            onClick = onSetupLocalAdmin,
            enabled = !isSubmitting,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Use Offline Local Database (Setup Local Admin)")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          isSubmitting = true
          errorText = null
          onConnect(projectUrl, publishableKey) { result ->
            isSubmitting = false
            result.fold(
              onSuccess = { onDismiss() },
              onFailure = { err -> errorText = err.localizedMessage ?: "Failed to connect Supabase." },
            )
          }
        },
        enabled = !isSubmitting && projectUrl.isNotBlank() && publishableKey.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("supabase_connect_confirm_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PureWhite, strokeWidth = 2.dp)
          Spacer(Modifier.width(8.dp))
          Text("Testing...", color = PureWhite)
        } else {
          Text("Test & Connect", color = PureWhite)
        }
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (onDisconnect != null) {
          TextButton(onClick = onDisconnect, enabled = !isSubmitting) {
            Text("Disconnect", color = DangerRed)
          }
        }
        TextButton(onClick = onDismiss, enabled = !isSubmitting) {
          Text("Cancel")
        }
      }
    },
  )
}
