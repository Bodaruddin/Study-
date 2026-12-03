package com.example.ui.screens.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyClass
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.formatDateShort
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionContainerCard
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.HeroBannerGradient
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender
import com.example.ui.viewmodel.StudyHubUiState

@Composable
fun NotificationsScreen(
  uiState: StudyHubUiState,
  isAdmin: Boolean,
  onBack: () -> Unit,
  onMarkRead: (String) -> Unit,
  onSendNotification: (title: String, message: String, targetRole: String, targetClassId: String?, onDone: () -> Unit) -> Unit,
  onDeleteNotification: (String) -> Unit,
) {
  val notifications = uiState.snapshot.notifications
  var showCompose by remember { mutableStateOf(false) }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SubScreenTopBar(
          title = if (isAdmin) "Admin Notifications" else "Notifications",
          subtitle = "${notifications.size} announcements",
          onBackClick = onBack,
        )
      },
      floatingActionButton = {
        if (isAdmin) {
          FloatingActionButton(
            onClick = { showCompose = true },
            containerColor = RoyalPurple,
            contentColor = PureWhite,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Send Notification")
          }
        }
      },
    ) { padding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (notifications.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Notifications,
              title = "No notifications yet",
              message = if (isAdmin) "Broadcast study updates or announcements to students." else "Announcements from your Administrator will appear here.",
              actionLabel = if (isAdmin) "Send Announcement" else null,
              onAction = if (isAdmin) { { showCompose = true } } else null,
            )
          }
        } else {
          items(notifications, key = { it.id }) { notif ->
            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .shadow(6.dp, RoundedCornerShape(18.dp))
                  .clickable { if (!notif.isRead) onMarkRead(notif.id) },
              shape = RoundedCornerShape(18.dp),
              color = if (notif.isRead || isAdmin) PureWhite else Color(0xFFF5F3FF),
            ) {
              Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                Box(
                  modifier = Modifier.size(40.dp).clip(CircleShape).background(SoftLavender),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.Notifications, contentDescription = null, tint = RoyalPurple)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy, modifier = Modifier.weight(1f))
                    if (!notif.isRead && !isAdmin) {
                      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(RoyalPurple))
                    }
                  }
                  Spacer(Modifier.height(4.dp))
                  Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = SlateText)
                  Spacer(Modifier.height(6.dp))
                  Text(formatDateShort(notif.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                }
                if (isAdmin) {
                  IconButton(onClick = { onDeleteNotification(notif.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = DangerRed)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCompose) {
    ComposeNotificationDialog(
      classes = uiState.snapshot.classes,
      onSend = { title, message, targetClassId ->
        onSendNotification(title, message, "student", targetClassId) {
          showCompose = false
        }
      },
      onDismiss = { showCompose = false },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposeNotificationDialog(
  classes: List<StudyClass>,
  onSend: (String, String, String?) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  var selectedClassId by remember { mutableStateOf<String?>(null) }
  var open by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Send Announcement") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = !open }) {
          val label = selectedClassId?.let { id -> classes.firstOrNull { it.id == id }?.name } ?: "All Students"
          OutlinedTextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Target Audience") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
          )
          ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("All Students") }, onClick = { selectedClassId = null; open = false })
            classes.forEach { cls ->
              DropdownMenuItem(text = { Text(cls.name) }, onClick = { selectedClassId = cls.id; open = false })
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSend(title, message, selectedClassId) },
        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
      ) { Text("Send", color = PureWhite) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun ProfileScreen(
  user: UserProfile,
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onSignOut: () -> Unit,
) {
  val className =
    remember(user.classId, uiState.snapshot.classes) {
      user.classId?.let { id -> uiState.snapshot.classes.firstOrNull { it.id == id }?.name } ?: "All Assigned Classes"
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SubScreenTopBar(
          title = if (user.role == UserRole.ADMIN) "Admin Profile" else "My Profile",
          onBackClick = onBack,
        )
      },
    ) { padding ->
      Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(10.dp, RoundedCornerShape(24.dp))
              .clip(RoundedCornerShape(24.dp))
              .background(HeroBannerGradient)
              .padding(22.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(64.dp).clip(CircleShape).background(PureWhite.copy(alpha = 0.22f)),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = user.fullName.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(Modifier.width(16.dp))
            Column {
              Text(user.fullName, style = MaterialTheme.typography.titleLarge, color = PureWhite)
              Text(user.email, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.86f))
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.clip(RoundedCornerShape(50)).background(PureWhite.copy(alpha = 0.2f)).padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = if (user.role == UserRole.ADMIN) Icons.Rounded.VerifiedUser else Icons.Rounded.School,
                  contentDescription = null,
                  tint = PureWhite,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = if (user.role == UserRole.ADMIN) "Administrator" else className,
                  style = MaterialTheme.typography.labelMedium,
                  color = PureWhite,
                )
              }
            }
          }
        }

        SectionContainerCard(
          title = if (user.role == UserRole.ADMIN) "Platform Summary" else "Learning Summary",
          icon = Icons.Rounded.Bookmark,
          actionText = null,
        ) {
          if (user.role == UserRole.ADMIN) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Students Managed", style = MaterialTheme.typography.bodyMedium, color = SlateText)
              Text("${uiState.snapshot.students.size}", style = MaterialTheme.typography.titleMedium, color = RoyalPurple)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Total Resources", style = MaterialTheme.typography.bodyMedium, color = SlateText)
              Text("${uiState.snapshot.notes.size + uiState.snapshot.videos.size}", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
            }
          } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Saved Bookmarks", style = MaterialTheme.typography.bodyMedium, color = SlateText)
              }
              Text("${uiState.snapshot.bookmarks.size}", style = MaterialTheme.typography.titleMedium, color = RoyalPurple)
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Downloaded PDFs", style = MaterialTheme.typography.bodyMedium, color = SlateText)
              }
              Text("${uiState.snapshot.downloadedNotes.size}", style = MaterialTheme.typography.titleMedium, color = EmeraldGreen)
            }
          }
        }

        Spacer(Modifier.weight(1f))

        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("profile_sign_out_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Sign Out", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
