package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import com.example.data.model.StudyNote
import com.example.data.repository.formatDateShort
import com.example.data.repository.formatFileSize
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ConnectSupabaseDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientButton
import com.example.ui.components.SectionContainerCard
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.screens.auth.studyFieldColors
import com.example.ui.theme.BlueTileGradient
import com.example.ui.theme.CardBorderLight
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
import com.example.ui.theme.SoftMint
import com.example.ui.viewmodel.StudyHubUiState

private enum class DatabaseTableTab(val label: String) {
  CLASSES("Classes"),
  SUBJECTS("Subjects"),
  CHAPTERS("Chapters"),
  NOTES("Notes"),
  VIDEOS("Videos"),
  STUDENTS("Students"),
  NOTIFICATIONS("Alerts"),
  DOWNLOADS("Offline"),
}

private data class DatabaseRowItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val badge: String,
  val onDelete: () -> Unit,
)

@Composable
fun AdminDatabaseScreen(
  uiState: StudyHubUiState,
  isSupabaseConfigured: Boolean,
  hasRuntimeSupabaseOverride: Boolean,
  currentEndpointUrl: String,
  onBack: () -> Unit,
  onConnectSupabase: (url: String, anonKey: String, onResult: (Result<String>) -> Unit) -> Unit,
  onDisconnectSupabase: () -> Unit,
  onSyncNow: () -> Unit,
  onRunDiagnostics: () -> Unit,
  onExportBackup: (Uri) -> Unit,
  onClearViewCache: () -> Unit,
  onClearAllDownloads: () -> Unit,
  onDeleteClass: (String) -> Unit,
  onDeleteSubject: (String) -> Unit,
  onDeleteChapter: (String) -> Unit,
  onDeleteNote: (StudyNote) -> Unit,
  onDeleteVideo: (String) -> Unit,
  onDeleteStudent: (String) -> Unit,
  onDeleteNotification: (String) -> Unit,
  onDeleteDownload: (String) -> Unit,
  onShowToast: (String) -> Unit,
) {
  val snap = uiState.snapshot
  val report = uiState.diagnosticReport
  val clipboard = LocalClipboardManager.current

  var selectedTable by remember { mutableStateOf(DatabaseTableTab.CLASSES) }
  var searchQuery by remember { mutableStateOf("") }
  var pendingDeleteRow by remember { mutableStateOf<DatabaseRowItem?>(null) }
  var confirmClearDownloads by remember { mutableStateOf(false) }
  var showConnectSupabaseDialog by remember { mutableStateOf(false) }
  var confirmDisconnectSupabase by remember { mutableStateOf(false) }

  val backupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        onExportBackup(uri)
      }
    }

  LaunchedEffect(Unit) {
    if (report == null) {
      onRunDiagnostics()
    }
  }

  val classMap = remember(snap.classes) { snap.classes.associateBy { it.id } }
  val subjectMap = remember(snap.subjects) { snap.subjects.associateBy { it.id } }

  val totalRecords =
    snap.classes.size +
      snap.subjects.size +
      snap.chapters.size +
      snap.notes.size +
      snap.videos.size +
      snap.students.size +
      snap.notifications.size

  val rowsForSelectedTable: List<DatabaseRowItem> =
    remember(selectedTable, snap, classMap, subjectMap) {
      when (selectedTable) {
        DatabaseTableTab.CLASSES ->
          snap.classes.map { c ->
            DatabaseRowItem(
              id = c.id,
              title = c.name,
              subtitle = "Order #${c.sortOrder} • ${c.description.ifBlank { "Class" }}",
              badge = "Class",
              onDelete = { onDeleteClass(c.id) },
            )
          }
        DatabaseTableTab.SUBJECTS ->
          snap.subjects.map { s ->
            DatabaseRowItem(
              id = s.id,
              title = s.name,
              subtitle = classMap[s.classId]?.name ?: s.classId,
              badge = s.colorKey,
              onDelete = { onDeleteSubject(s.id) },
            )
          }
        DatabaseTableTab.CHAPTERS ->
          snap.chapters.map { ch ->
            DatabaseRowItem(
              id = ch.id,
              title = "Ch ${ch.chapterNumber}: ${ch.title}",
              subtitle = "${subjectMap[ch.subjectId]?.name ?: ""} • ${classMap[ch.classId]?.name ?: ""}",
              badge = "#${ch.chapterNumber}",
              onDelete = { onDeleteChapter(ch.id) },
            )
          }
        DatabaseTableTab.NOTES ->
          snap.notes.map { n ->
            DatabaseRowItem(
              id = n.id,
              title = n.title,
              subtitle = "${subjectMap[n.subjectId]?.name ?: ""} • ${formatFileSize(n.fileSizeBytes)}",
              badge = if (n.isPublished) "Published" else "Draft",
              onDelete = { onDeleteNote(n) },
            )
          }
        DatabaseTableTab.VIDEOS ->
          snap.videos.map { v ->
            DatabaseRowItem(
              id = v.id,
              title = v.title,
              subtitle = "${subjectMap[v.subjectId]?.name ?: ""} • ${v.youtubeVideoId}",
              badge = if (v.isPublished) "Live" else "Draft",
              onDelete = { onDeleteVideo(v.id) },
            )
          }
        DatabaseTableTab.STUDENTS ->
          snap.students.map { st ->
            DatabaseRowItem(
              id = st.id,
              title = st.fullName,
              subtitle = "${st.email} • ${st.classId?.let { classMap[it]?.name } ?: "All Classes"}",
              badge = if (st.isActive) "Active" else "Suspended",
              onDelete = { onDeleteStudent(st.id) },
            )
          }
        DatabaseTableTab.NOTIFICATIONS ->
          snap.notifications.map { n ->
            DatabaseRowItem(
              id = n.id,
              title = n.title,
              subtitle = "${n.targetRole.uppercase()} • ${formatDateShort(n.createdAtMillis)}",
              badge = n.targetRole,
              onDelete = { onDeleteNotification(n.id) },
            )
          }
        DatabaseTableTab.DOWNLOADS ->
          snap.downloadedNotes.map { d ->
            DatabaseRowItem(
              id = d.noteId,
              title = d.title,
              subtitle = "${d.subjectName} • ${formatFileSize(d.fileSizeBytes)}",
              badge = "Offline PDF",
              onDelete = { onDeleteDownload(d.noteId) },
            )
          }
      }
    }

  val filteredRows =
    remember(rowsForSelectedTable, searchQuery) {
      rowsForSelectedTable.filter { row ->
        searchQuery.isBlank() ||
          row.title.contains(searchQuery, ignoreCase = true) ||
          row.subtitle.contains(searchQuery, ignoreCase = true) ||
          row.id.contains(searchQuery, ignoreCase = true)
      }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SubScreenTopBar(
          title = "Manage Database",
          subtitle = if (isSupabaseConfigured) "Supabase PostgreSQL & Storage" else "Local Room SQLite",
          onBackClick = onBack,
          actions = {
            IconButton(onClick = onSyncNow, modifier = Modifier.testTag("db_sync_button")) {
              Icon(Icons.Rounded.Sync, contentDescription = "Sync database", tint = RoyalPurple)
            }
          },
        )
      },
    ) { padding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Database Engine Banner
        item {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(HeroBannerGradient)
                .padding(18.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(PureWhite.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = if (isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.Storage,
                  contentDescription = null,
                  tint = PureWhite,
                  modifier = Modifier.size(26.dp),
                )
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isSupabaseConfigured) "Supabase Cloud Active" else "Local SQLite Database",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = PureWhite,
                )
                Text(
                  text =
                    report?.endpointLabel
                      ?: if (isSupabaseConfigured) currentEndpointUrl else "studyhub.db",
                  style = MaterialTheme.typography.bodySmall,
                  color = PureWhite.copy(alpha = 0.85f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "$totalRecords Total Records • ${snap.downloadedNotes.size} Offline PDFs",
                  style = MaterialTheme.typography.labelMedium,
                  color = PureWhite,
                )
              }
            }
          }
        }

        // 1b. Supabase Cloud Connection Card
        item {
          SectionContainerCard(
            title = "Supabase Cloud Connection",
            icon = Icons.Rounded.Link,
            actionText = null,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              if (isSupabaseConfigured) {
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .background(SoftMint)
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(20.dp))
                  Spacer(Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Connected to Supabase", style = MaterialTheme.typography.labelLarge, color = DarkNavy, fontWeight = FontWeight.Bold)
                    Text(
                      text = currentEndpointUrl,
                      style = MaterialTheme.typography.bodySmall,
                      color = SlateText,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedButton(
                    onClick = { showConnectSupabaseDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("db_connect_supabase_button"),
                  ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update Project", maxLines = 1)
                  }
                  if (hasRuntimeSupabaseOverride) {
                    OutlinedButton(
                      onClick = { confirmDisconnectSupabase = true },
                      shape = RoundedCornerShape(14.dp),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                      modifier = Modifier.weight(1f).testTag("db_disconnect_supabase_button"),
                    ) {
                      Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Use Local DB", maxLines = 1)
                    }
                  }
                }
              } else {
                Text(
                  text = "Currently using local Room SQLite. Connect your Supabase Project URL and Publishable/Anon key to sync students, notes, and videos in the cloud.",
                  style = MaterialTheme.typography.bodySmall,
                  color = SlateText,
                )
                GradientButton(
                  text = "Connect Supabase Database",
                  onClick = { showConnectSupabaseDialog = true },
                  gradient = Brush.horizontalGradient(listOf(RoyalPurple, ElectricBlue)),
                  modifier = Modifier.fillMaxWidth().testTag("db_connect_supabase_button"),
                )
              }
            }
          }
        }

        // 2. Quick Actions: Test Connection, Sync, Backup, Cache Cleanup
        item {
          SectionContainerCard(
            title = "Database Actions",
            icon = Icons.Rounded.Storage,
            actionText = null,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton(
                  text = if (uiState.isBusy) "Checking..." else "Verify Tables",
                  onClick = onRunDiagnostics,
                  isLoading = uiState.isBusy,
                  gradient = BlueTileGradient,
                  modifier = Modifier.weight(1f).testTag("db_verify_tables_button"),
                )
                GradientButton(
                  text = "Sync Now",
                  onClick = onSyncNow,
                  gradient = Brush.horizontalGradient(listOf(RoyalPurple, ElectricBlue)),
                  modifier = Modifier.weight(1f).testTag("db_sync_now_button"),
                )
              }

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                  onClick = { backupLauncher.launch("studyhub-backup.json") },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).testTag("db_export_json_button"),
                ) {
                  Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Export JSON", maxLines = 1)
                }
                OutlinedButton(
                  onClick = onClearViewCache,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).testTag("db_clear_cache_button"),
                ) {
                  Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Clear Cache", maxLines = 1)
                }
              }

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                  onClick = {
                    val sql =
                      """
                      insert into public.profiles (id, email, full_name, role, is_active)
                      select id, email, 'Admin Name', 'admin', true
                      from auth.users
                      where email = 'YOUR_ADMIN_EMAIL'
                      on conflict (id) do update set role = 'admin', is_active = true;
                      """.trimIndent()
                    clipboard.setText(AnnotatedString(sql))
                    onShowToast("Admin SQL snippet copied to clipboard")
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Copy Admin SQL", maxLines = 1)
                }
                if (snap.downloadedNotes.isNotEmpty()) {
                  OutlinedButton(
                    onClick = { confirmClearDownloads = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Offline", maxLines = 1)
                  }
                }
              }
            }
          }
        }

        // 3. Table Health Diagnostics
        if (report != null) {
          item {
            SectionContainerCard(
              title = "Table Health & Storage",
              icon = Icons.Rounded.TableChart,
              actionText = "Refresh",
              onActionClick = onRunDiagnostics,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.checks.forEachIndexed { idx, check ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = if (check.isHealthy) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                      contentDescription = null,
                      tint = if (check.isHealthy) EmeraldGreen else DangerRed,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                      text = check.tableName,
                      style = MaterialTheme.typography.titleSmall,
                      color = DarkNavy,
                      modifier = Modifier.weight(1f),
                    )
                    BadgePill(
                      text = check.statusMessage,
                      bg = if (check.isHealthy) SoftMint else Color(0xFFFEE2E2),
                      fg = if (check.isHealthy) EmeraldGreen else DangerRed,
                    )
                  }
                  if (idx < report.checks.lastIndex) {
                    HorizontalDivider(color = CardBorderLight.copy(alpha = 0.6f))
                  }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                  text =
                    "PDF Viewer Cache: ${formatFileSize(report.viewCacheBytes)} • Offline Downloads: ${formatFileSize(report.downloadsBytes)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = SlateText,
                )
              }
            }
          }
        }

        // 4. Table Inspector & Record Explorer
        item {
          SectionContainerCard(
            title = "Database Records Explorer",
            icon = Icons.Rounded.Refresh,
            actionText = null,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                DatabaseTableTab.entries.forEach { tab ->
                  val count =
                    when (tab) {
                      DatabaseTableTab.CLASSES -> snap.classes.size
                      DatabaseTableTab.SUBJECTS -> snap.subjects.size
                      DatabaseTableTab.CHAPTERS -> snap.chapters.size
                      DatabaseTableTab.NOTES -> snap.notes.size
                      DatabaseTableTab.VIDEOS -> snap.videos.size
                      DatabaseTableTab.STUDENTS -> snap.students.size
                      DatabaseTableTab.NOTIFICATIONS -> snap.notifications.size
                      DatabaseTableTab.DOWNLOADS -> snap.downloadedNotes.size
                    }
                  FilterChip(
                    selected = selectedTable == tab,
                    onClick = { selectedTable = tab },
                    label = { Text("${tab.label} ($count)") },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalPurple,
                        selectedLabelColor = PureWhite,
                      ),
                  )
                }
              }

              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter ${selectedTable.label.lowercase()} records...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalPurple) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = studyFieldColors(),
              )
            }
          }
        }

        if (filteredRows.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Storage,
              title = "No ${selectedTable.label.lowercase()} records",
              message = "No matching entries found in ${selectedTable.label}.",
            )
          }
        } else {
          items(filteredRows, key = { "${selectedTable.name}_${it.id}" }) { row ->
            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .shadow(4.dp, RoundedCornerShape(16.dp))
                  .border(1.dp, CardBorderLight, RoundedCornerShape(16.dp)),
              shape = RoundedCornerShape(16.dp),
              color = PureWhite,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(row.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                  Text(
                    row.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    "ID: ${row.id}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(Modifier.width(8.dp))
                BadgePill(text = row.badge, bg = SoftLavender, fg = RoyalPurple)
                IconButton(onClick = { pendingDeleteRow = row }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "Delete record", tint = DangerRed)
                }
              }
            }
          }
        }

        item { Spacer(Modifier.height(16.dp)) }
      }
    }
  }

  pendingDeleteRow?.let { row ->
    ConfirmDeleteDialog(
      title = "Delete Database Record",
      message = "Permanently remove \"${row.title}\" from ${selectedTable.label}?",
      onConfirm = {
        row.onDelete()
        pendingDeleteRow = null
      },
      onDismiss = { pendingDeleteRow = null },
    )
  }

  if (confirmClearDownloads) {
    ConfirmDeleteDialog(
      title = "Clear Offline Downloads",
      message = "Delete all ${snap.downloadedNotes.size} offline PDF downloads from device storage?",
      onConfirm = {
        onClearAllDownloads()
        confirmClearDownloads = false
      },
      onDismiss = { confirmClearDownloads = false },
    )
  }

  if (showConnectSupabaseDialog) {
    ConnectSupabaseDialog(
      initialUrl = if (isSupabaseConfigured) currentEndpointUrl else "",
      onConnect = onConnectSupabase,
      onDismiss = { showConnectSupabaseDialog = false },
    )
  }

  if (confirmDisconnectSupabase) {
    ConfirmDeleteDialog(
      title = "Switch to Local SQLite",
      message = "Disconnect your runtime Supabase project and switch back to local Room SQLite storage? You will return to the login screen.",
      onConfirm = {
        confirmDisconnectSupabase = false
        onDisconnectSupabase()
      },
      onDismiss = { confirmDisconnectSupabase = false },
    )
  }
}
