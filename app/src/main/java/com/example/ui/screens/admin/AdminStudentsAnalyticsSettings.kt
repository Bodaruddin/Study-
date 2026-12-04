package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.StudyClass
import com.example.data.model.UserProfile
import com.example.data.repository.formatFileSize
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientButton
import com.example.ui.components.SectionContainerCard
import com.example.ui.screens.auth.studyFieldColors
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftMint
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.StudyHubUiState

@Composable
fun StudentManagementScreen(
  uiState: StudyHubUiState,
  onSaveStudent: (
    existingId: String?,
    fullName: String,
    email: String,
    password: String?,
    classId: String?,
    isActive: Boolean,
    onDone: () -> Unit,
  ) -> Unit,
  onDeleteStudent: (String) -> Unit,
  onToggleBlockStudent: (studentId: String, block: Boolean) -> Unit,
  onForceLogoutStudent: (studentId: String) -> Unit,
) {
  val snapshot = uiState.snapshot
  var searchQuery by remember { mutableStateOf("") }
  var editingStudent by remember { mutableStateOf<UserProfile?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }
  var pendingDelete by remember { mutableStateOf<UserProfile?>(null) }
  var pendingBlock by remember { mutableStateOf<UserProfile?>(null) }
  var pendingLogout by remember { mutableStateOf<UserProfile?>(null) }

  val classMap = remember(snapshot.classes) { snapshot.classes.associateBy { it.id } }
  val filtered =
    remember(snapshot.students, searchQuery) {
      snapshot.students.filter {
        searchQuery.isBlank() ||
          it.fullName.contains(searchQuery, ignoreCase = true) ||
          it.email.contains(searchQuery, ignoreCase = true)
      }
    }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { if (!uiState.isBusy) showCreateDialog = true },
        containerColor = RoyalPurple,
        contentColor = PureWhite,
        modifier = Modifier.testTag("add_student_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Add Student")
      }
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      if (uiState.isBusy) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = RoyalPurple)
      }
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search students by name or email...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalPurple) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().background(PureWhite, RoundedCornerShape(16.dp)),
            colors = studyFieldColors(),
          )
        }

        if (filtered.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Group,
              title = if (snapshot.students.isEmpty()) "No authorized students yet" else "No matching students",
              message = "Create student credentials here. Students can only sign in using Admin-created accounts.",
              actionLabel = "Add Student",
              onAction = { if (!uiState.isBusy) showCreateDialog = true },
            )
          }
        } else {
        items(filtered, key = { it.id }) { student ->
          Surface(
            modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
          ) {
            Column {
              Row(
                modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .clip(CircleShape)
                      .background(if (student.isActive) SoftLavender else Color(0xFFFEE2E2)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = student.fullName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (student.isActive) RoyalPurple else DangerRed,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(student.fullName, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                  Text(student.email, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                  Spacer(Modifier.height(4.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val className = student.classId?.let { classMap[it]?.name } ?: "All Classes"
                    BadgePill(text = className, bg = SoftLavender, fg = RoyalPurple)
                    BadgePill(
                      text = if (student.isActive) "Active" else "Blocked",
                      bg = if (student.isActive) SoftMint else Color(0xFFFEE2E2),
                      fg = if (student.isActive) EmeraldGreen else DangerRed,
                    )
                  }
                }
                IconButton(onClick = { editingStudent = student }, enabled = !uiState.isBusy) {
                  Icon(Icons.Rounded.Edit, contentDescription = "Edit student", tint = ElectricBlue)
                }
                IconButton(onClick = { pendingDelete = student }, enabled = !uiState.isBusy) {
                  Icon(Icons.Rounded.Delete, contentDescription = "Delete student", tint = DangerRed)
                }
              }

              HorizontalDivider(color = CardBorderLight.copy(alpha = 0.7f))

              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val blockTint = if (student.isActive) DangerRed else EmeraldGreen
                OutlinedButton(
                  onClick = { pendingBlock = student },
                  enabled = !uiState.isBusy,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, blockTint.copy(alpha = 0.45f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = blockTint),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minHeight = 48.dp)
                      .testTag(if (student.isActive) "block_student_${student.id}" else "unblock_student_${student.id}"),
                ) {
                  Icon(
                    imageVector = if (student.isActive) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                    contentDescription = if (student.isActive) "Block student" else "Unblock student",
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (student.isActive) "Block" else "Unblock",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }

                OutlinedButton(
                  onClick = { pendingLogout = student },
                  enabled = !uiState.isBusy,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, WarmOrange.copy(alpha = 0.50f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmOrange),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minHeight = 48.dp)
                      .testTag("logout_student_${student.id}"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Log out student",
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = "Logout",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }
      item { Spacer(Modifier.height(72.dp)) }
      }
    }
  }

  if (showCreateDialog || editingStudent != null) {
    StudentFormDialog(
      existing = editingStudent,
      classes = snapshot.classes,
      isBusy = uiState.isBusy,
      onSave = { name, email, pass, classId, active ->
        onSaveStudent(editingStudent?.id, name, email, pass, classId, active) {
          showCreateDialog = false
          editingStudent = null
        }
      },
      onDismiss = {
        showCreateDialog = false
        editingStudent = null
      },
    )
  }

  pendingBlock?.let { student ->
    val willBlock = student.isActive
    AlertDialog(
      onDismissRequest = { if (!uiState.isBusy) pendingBlock = null },
      title = {
        Text(
          text = if (willBlock) "Block Student" else "Unblock Student",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Text(
          text =
            if (willBlock) {
              "Block ${student.fullName}? They will be signed out immediately and unable to log in until unblocked."
            } else {
              "Unblock ${student.fullName}? They will be allowed to sign in again."
            },
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onToggleBlockStudent(student.id, willBlock)
            pendingBlock = null
          },
          enabled = !uiState.isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = if (willBlock) DangerRed else EmeraldGreen),
          modifier = Modifier.testTag("confirm_block_student_button"),
        ) {
          Text(if (willBlock) "Block" else "Unblock", color = PureWhite)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingBlock = null }, enabled = !uiState.isBusy) {
          Text("Cancel")
        }
      },
    )
  }

  pendingLogout?.let { student ->
    AlertDialog(
      onDismissRequest = { if (!uiState.isBusy) pendingLogout = null },
      title = { Text("Log Out Student", style = MaterialTheme.typography.titleLarge) },
      text = {
        Text(
          text = "Force log out ${student.fullName} from all active sessions? They will need to sign in again.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onForceLogoutStudent(student.id)
            pendingLogout = null
          },
          enabled = !uiState.isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = WarmOrange),
          modifier = Modifier.testTag("confirm_logout_student_button"),
        ) {
          Text("Log Out", color = PureWhite)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingLogout = null }, enabled = !uiState.isBusy) {
          Text("Cancel")
        }
      },
    )
  }

  pendingDelete?.let { student ->
    ConfirmDeleteDialog(
      title = "Remove Student",
      message = "Revoke NextGen access for ${student.fullName}?",
      isBusy = uiState.isBusy,
      onConfirm = {
        onDeleteStudent(student.id)
        pendingDelete = null
      },
      onDismiss = { pendingDelete = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentFormDialog(
  existing: UserProfile?,
  classes: List<StudyClass>,
  isBusy: Boolean,
  onSave: (String, String, String?, String?, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(existing?.fullName.orEmpty()) }
  var email by remember { mutableStateOf(existing?.email.orEmpty()) }
  var password by remember { mutableStateOf("") }
  var selectedClassId by remember(existing, classes) {
    mutableStateOf(if (existing == null) classes.firstOrNull()?.id else existing.classId)
  }
  var isActive by remember { mutableStateOf(existing?.isActive ?: true) }
  var classMenuOpen by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = { Text(if (existing == null) "Authorize New Student" else "Edit Student") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          enabled = !isBusy,
          label = { Text("Full Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("student_name_input"),
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Student Email") },
          enabled = existing == null && !isBusy,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("student_email_input"),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          enabled = !isBusy,
          label = { Text(if (existing == null) "Initial Password (min 6 chars)" else "New Password (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("student_password_input"),
        )
        val selectedClass = classes.firstOrNull { it.id == selectedClassId }
        ExposedDropdownMenuBox(
          expanded = classMenuOpen && !isBusy,
          onExpandedChange = { if (!isBusy) classMenuOpen = !classMenuOpen },
        ) {
          val selectedName = selectedClass?.name ?: "All Classes (Unrestricted)"
          OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            enabled = !isBusy,
            label = { Text("Assign Class") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classMenuOpen) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
          )
          ExposedDropdownMenu(expanded = classMenuOpen, onDismissRequest = { classMenuOpen = false }) {
            classes.forEach { cls ->
              DropdownMenuItem(
                text = { Text(cls.name) },
                onClick = { selectedClassId = cls.id; classMenuOpen = false },
              )
            }
            DropdownMenuItem(
              text = { Text("All Classes (Unrestricted)") },
              onClick = { selectedClassId = null; classMenuOpen = false },
            )
          }
        }
        Text(
          text =
            when {
              classes.isEmpty() -> "No classes created yet. Add classes in Settings -> Class Management."
              selectedClass != null -> "Student will only see ${selectedClass.name} notes, videos, and subjects."
              else -> "Unrestricted: Student can view content from all classes."
            },
          style = MaterialTheme.typography.labelSmall,
          color = if (selectedClass != null) EmeraldGreen else MutedSlate,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Account Active", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isActive, onCheckedChange = { isActive = it }, enabled = !isBusy)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, email, password.takeIf { it.isNotBlank() }, selectedClassId, isActive) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
        modifier = Modifier.testTag("save_student_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PureWhite)
          Spacer(Modifier.width(8.dp))
          Text("Saving...", color = PureWhite)
        } else {
          Text("Save", color = PureWhite)
        }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") } },
  )
}

@Composable
fun AdminAnalyticsScreen(uiState: StudyHubUiState) {
  val snap = uiState.snapshot
  val totalNotesBytes = remember(snap.notes) { snap.notes.sumOf { it.fileSizeBytes } }
  val activeStudents = remember(snap.students) { snap.students.count { it.isActive } }
  val subjectCounts =
    remember(snap.subjects, snap.notes, snap.videos) {
      snap.subjects.map { sub ->
        val count = snap.notes.count { it.subjectId == sub.id } + snap.videos.count { it.subjectId == sub.id }
        sub.name to count
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionContainerCard(
        title = "Platform Overview",
        icon = Icons.Rounded.Analytics,
        actionText = null,
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          AnalyticsMiniBox("Active Students", "$activeStudents / ${snap.students.size}", ElectricBlue, Modifier.weight(1f))
          AnalyticsMiniBox("Published Notes", snap.notes.count { it.isPublished }.toString(), EmeraldGreen, Modifier.weight(1f))
          AnalyticsMiniBox("Storage Size", formatFileSize(totalNotesBytes), WarmOrange, Modifier.weight(1f))
        }
      }
    }

    item {
      SectionContainerCard(
        title = "Content by Subject",
        icon = Icons.Rounded.Book,
        actionText = null,
      ) {
        if (subjectCounts.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.Analytics,
            title = "No analytics data yet",
            message = "Add subjects, PDF notes, and YouTube lessons to visualize distribution.",
          )
        } else {
          val maxVal = (subjectCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
          val palette = listOf(ElectricBlue, EmeraldGreen, RoyalPurple, WarmOrange, CyanAccent)
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            subjectCounts.forEachIndexed { idx, (name, count) ->
              val color = palette[idx % palette.size]
              Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(name, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                  Text("$count items", style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
                Spacer(Modifier.height(6.dp))
                Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                  drawRoundRect(
                    color = Color(0xFFE2E8F0),
                    size = size,
                    cornerRadius = CornerRadius(20f, 20f),
                  )
                  val fillWidth = (count.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f) * size.width
                  drawRoundRect(
                    color = color,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, size.height),
                    cornerRadius = CornerRadius(20f, 20f),
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      SectionContainerCard(
        title = "Curriculum Coverage",
        icon = Icons.Rounded.Class,
        actionText = null,
      ) {
        Text(
          text = "${snap.classes.size} Classes • ${snap.subjects.size} Subjects • ${snap.chapters.size} Chapters • ${snap.videos.size} YouTube Videos",
          style = MaterialTheme.typography.bodyMedium,
          color = SlateText,
        )
      }
    }
  }
}

@Composable
private fun AnalyticsMiniBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .background(accent.copy(alpha = 0.10f))
        .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
        .padding(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
    Spacer(Modifier.height(2.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = DarkNavy)
  }
}

@Composable
fun AdminSettingsScreen(
  uiState: StudyHubUiState,
  isSupabaseConfigured: Boolean,
  onSaveSettings: (AppSettings) -> Unit,
  onOpenClasses: () -> Unit,
  onOpenSubjects: () -> Unit,
  onOpenChapters: () -> Unit,
  onOpenUploadNotes: () -> Unit,
  onOpenAddVideo: () -> Unit,
  onOpenManageContent: () -> Unit,
  onOpenQuestions: () -> Unit,
  onOpenDatabase: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenProfile: () -> Unit,
  onSignOut: () -> Unit,
) {
  val current = uiState.snapshot.settings
  var statusText by remember(current.appStatus) { mutableStateOf(current.appStatus) }
  var bannerText by remember(current.welcomeBannerText) { mutableStateOf(current.welcomeBannerText) }
  var maintenance by remember(current.maintenanceMode) { mutableStateOf(current.maintenanceMode) }
  var allowDownloads by remember(current.allowDownloads) { mutableStateOf(current.allowDownloads) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionContainerCard(title = "Curriculum & Tools", icon = Icons.Rounded.Folder, actionText = null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SettingsLinkRow("Class Management", Icons.Rounded.Class, onOpenClasses)
          SettingsLinkRow("Subject Management", Icons.Rounded.Book, onOpenSubjects)
          SettingsLinkRow("Chapter Management", Icons.Rounded.Folder, onOpenChapters)
          SettingsLinkRow("Upload PDF Notes", Icons.Rounded.CloudUpload, onOpenUploadNotes)
          SettingsLinkRow("Add YouTube Video", Icons.Rounded.PlayCircle, onOpenAddVideo)
          SettingsLinkRow("Manage Content", Icons.Rounded.VideoLibrary, onOpenManageContent)
          SettingsLinkRow("Manage Questions", Icons.AutoMirrored.Rounded.Help, onOpenQuestions)
          SettingsLinkRow("Manage Database", Icons.Rounded.Storage, onOpenDatabase)
          SettingsLinkRow("Send Notifications", Icons.Rounded.Notifications, onOpenNotifications)
          SettingsLinkRow("Admin Profile", Icons.Rounded.Person, onOpenProfile)
        }
      }
    }

    item {
      SectionContainerCard(title = "App Settings", icon = Icons.Rounded.Settings, actionText = null) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "Backend: ${if (isSupabaseConfigured) "Supabase Cloud & Storage Active" else "Local Database Active"}",
            style = MaterialTheme.typography.bodySmall,
            color = RoyalPurple,
          )
          OutlinedTextField(
            value = statusText,
            onValueChange = { statusText = it },
            label = { Text("App Status Label") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = bannerText,
            onValueChange = { bannerText = it },
            label = { Text("Student Hero Welcome Subtitle") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Maintenance Mode", style = MaterialTheme.typography.bodyMedium, color = DarkNavy)
            Switch(checked = maintenance, onCheckedChange = { maintenance = it })
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Allow PDF Downloads", style = MaterialTheme.typography.bodyMedium, color = DarkNavy)
            Switch(checked = allowDownloads, onCheckedChange = { allowDownloads = it })
          }
          GradientButton(
            text = "Save App Settings",
            onClick = {
              onSaveSettings(
                AppSettings(
                  appStatus = statusText.ifBlank { "All Systems Working" },
                  maintenanceMode = maintenance,
                  allowDownloads = allowDownloads,
                  welcomeBannerText = bannerText.ifBlank { "Keep Learning and Achieve More..." },
                )
              )
            },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    item {
      OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_sign_out_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Sign Out", fontWeight = FontWeight.Bold)
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun SettingsLinkRow(title: String, icon: ImageVector, onClick: () -> Unit) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(Color(0xFFF8FAFC))
        .border(1.dp, CardBorderLight, RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(icon, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(20.dp))
    Spacer(Modifier.width(12.dp))
    Text(title, style = MaterialTheme.typography.titleSmall, color = DarkNavy, modifier = Modifier.weight(1f))
  }
}

@Composable
fun BadgePill(text: String, bg: Color, fg: Color) {
  Box(
    modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp)
  ) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.SemiBold)
  }
}
