package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.StudyHubSnapshot
import com.example.data.model.StudyNote
import com.example.data.model.StudyVideo
import com.example.data.repository.formatDateShort
import com.example.data.repository.formatFileSize
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CrownBadgeIllustration
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroBooksGraduationIllustration
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SectionContainerCard
import com.example.ui.theme.AdminStatBlueGradient
import com.example.ui.theme.AdminStatGreenGradient
import com.example.ui.theme.AdminStatOrangeGradient
import com.example.ui.theme.AdminStatPurpleGradient
import com.example.ui.theme.AppStatusMintGradient
import com.example.ui.theme.BlueTileGradient
import com.example.ui.theme.BrightGreen
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GreenTileGradient
import com.example.ui.theme.HeroBannerGradient
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrangeTileGradient
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleTileGradient
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.StudyHubUiState

private sealed interface RecentUploadEntry {
  val id: String
  val title: String
  val createdAtMillis: Long

  data class NoteEntry(val note: StudyNote, val className: String) : RecentUploadEntry {
    override val id: String = "note_${note.id}"
    override val title: String = note.title
    override val createdAtMillis: Long = note.createdAtMillis
  }

  data class VideoEntry(val video: StudyVideo, val className: String) : RecentUploadEntry {
    override val id: String = "video_${video.id}"
    override val title: String = video.title
    override val createdAtMillis: Long = video.createdAtMillis
  }
}

@Composable
fun AdminDashboardScreen(
  uiState: StudyHubUiState,
  isSupabaseConfigured: Boolean,
  onUploadNotesClick: () -> Unit,
  onAddVideoClick: () -> Unit,
  onUploadQuestionsClick: () -> Unit,
  onManageContentClick: (initialTab: Int) -> Unit,
  onNavigateStudents: () -> Unit,
  onNavigateSubjects: () -> Unit,
  onNavigateSettings: () -> Unit,
  onOpenDatabase: () -> Unit,
  onEditNote: (StudyNote) -> Unit,
  onDeleteNote: (StudyNote) -> Unit,
  onEditVideo: (StudyVideo) -> Unit,
  onDeleteVideo: (StudyVideo) -> Unit,
) {
  val snapshot = uiState.snapshot
  var showStatusDialog by remember { mutableStateOf(false) }
  var pendingDeleteNote by remember { mutableStateOf<StudyNote?>(null) }
  var pendingDeleteVideo by remember { mutableStateOf<StudyVideo?>(null) }

  val classMap = remember(snapshot.classes) { snapshot.classes.associateBy { it.id } }

  val recentUploads =
    remember(snapshot.notes, snapshot.videos, classMap) {
      val notes =
        snapshot.notes.map { RecentUploadEntry.NoteEntry(it, classMap[it.classId]?.name ?: "") }
      val videos =
        snapshot.videos.map { RecentUploadEntry.VideoEntry(it, classMap[it.classId]?.name ?: "") }
      (notes + videos).sortedByDescending { it.createdAtMillis }.take(5)
    }

  if (uiState.isLoading) {
    LoadingStateBox("Loading Admin Dashboard...")
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Hero Welcome Banner
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(24.dp), spotColor = Color(0x451D4ED8))
            .clip(RoundedCornerShape(24.dp))
            .background(HeroBannerGradient)
            .padding(horizontal = 20.dp, vertical = 18.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Welcome Back,",
              style = MaterialTheme.typography.titleMedium,
              color = PureWhite.copy(alpha = 0.92f),
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "Admin",
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                color = PureWhite,
              )
              Spacer(Modifier.width(8.dp))
              CrownBadgeIllustration(modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = "Manage your study app easily",
              style = MaterialTheme.typography.bodyMedium,
              color = PureWhite.copy(alpha = 0.88f),
            )
          }
          Spacer(Modifier.width(8.dp))
          HeroBooksGraduationIllustration(modifier = Modifier.size(112.dp))
        }
      }
    }

    // 2. 4 Stat Cards Row (matching reference design)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AdminStatCard(
          count = snapshot.students.size.toString(),
          label = "Total Students",
          icon = Icons.Rounded.Group,
          iconTint = RoyalBlue,
          gradient = AdminStatBlueGradient,
          onClick = onNavigateStudents,
          modifier = Modifier.weight(1f).testTag("stat_students"),
        )
        AdminStatCard(
          count = snapshot.notes.size.toString(),
          label = "Total Notes",
          icon = Icons.Rounded.Description,
          iconTint = EmeraldGreen,
          gradient = AdminStatGreenGradient,
          onClick = { onManageContentClick(0) },
          modifier = Modifier.weight(1f).testTag("stat_notes"),
        )
        AdminStatCard(
          count = snapshot.videos.size.toString(),
          label = "Total Videos",
          icon = Icons.Rounded.VideoLibrary,
          iconTint = WarmOrange,
          gradient = AdminStatOrangeGradient,
          onClick = { onManageContentClick(1) },
          modifier = Modifier.weight(1f).testTag("stat_videos"),
        )
        AdminStatCard(
          count = snapshot.subjects.size.toString(),
          label = "Subjects",
          icon = Icons.Rounded.Bookmark,
          iconTint = RoyalPurple,
          gradient = AdminStatPurpleGradient,
          onClick = onNavigateSubjects,
          modifier = Modifier.weight(1f).testTag("stat_subjects"),
        )
      }
    }

    // 3. Quick Actions Card
    item {
      SectionContainerCard(
        title = "Quick Actions",
        icon = Icons.Rounded.Bolt,
        actionText = "View All",
        onActionClick = { onManageContentClick(0) },
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionGradientTile(
              title = "Upload\nNotes",
              icon = Icons.Rounded.CloudUpload,
              gradient = BlueTileGradient,
              onClick = onUploadNotesClick,
              modifier = Modifier.weight(1f).testTag("quick_upload_notes"),
            )
            QuickActionGradientTile(
              title = "Add\nVideo",
              icon = Icons.Rounded.PlayArrow,
              gradient = GreenTileGradient,
              onClick = onAddVideoClick,
              modifier = Modifier.weight(1f).testTag("quick_add_video"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionGradientTile(
              title = "Upload\nQuestions",
              icon = Icons.AutoMirrored.Rounded.Help,
              gradient = PurpleTileGradient,
              onClick = onUploadQuestionsClick,
              modifier = Modifier.weight(1f).testTag("quick_upload_questions"),
            )
            QuickActionGradientTile(
              title = "Manage\nContent",
              icon = Icons.Rounded.Settings,
              gradient = OrangeTileGradient,
              onClick = { onManageContentClick(0) },
              modifier = Modifier.weight(1f).testTag("quick_manage_content"),
            )
          }
        }
      }
    }

    // 4. Recent Uploads Card
    item {
      SectionContainerCard(
        title = "Recent Uploads",
        icon = Icons.Rounded.History,
        actionText = "View All",
        onActionClick = { onManageContentClick(0) },
      ) {
        if (recentUploads.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.CloudUpload,
            title = "No uploads yet",
            message = "Upload PDF notes or add a YouTube video lesson right from Quick Actions above.",
            actionLabel = "Add YouTube Video",
            onAction = onAddVideoClick,
          )
        } else {
          recentUploads.forEachIndexed { index, entry ->
            RecentUploadRow(
              entry = entry,
              onEdit = {
                when (entry) {
                  is RecentUploadEntry.NoteEntry -> onEditNote(entry.note)
                  is RecentUploadEntry.VideoEntry -> onEditVideo(entry.video)
                }
              },
              onDelete = {
                when (entry) {
                  is RecentUploadEntry.NoteEntry -> pendingDeleteNote = entry.note
                  is RecentUploadEntry.VideoEntry -> pendingDeleteVideo = entry.video
                }
              },
            )
            if (index < recentUploads.lastIndex) {
              HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = CardBorderLight.copy(alpha = 0.7f),
              )
            }
          }
        }
      }
    }

    // 5. App Status Card
    item {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp), spotColor = Color(0x1816A34A))
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, EmeraldGreen.copy(alpha = 0.25f), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(AppStatusMintGradient)
              .padding(horizontal = 14.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(BrightGreen.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = null,
              tint = EmeraldGreen,
              modifier = Modifier.size(24.dp),
            )
          }
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "App Status",
              style = MaterialTheme.typography.bodySmall,
              color = SlateText,
            )
            Text(
              text =
                if (snapshot.settings.maintenanceMode) "Maintenance Mode Active"
                else snapshot.settings.appStatus,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = EmeraldGreen,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .clickable { showStatusDialog = true }
                .testTag("app_status_details_button"),
            shape = RoundedCornerShape(50),
            color = PureWhite,
            shadowElevation = 2.dp,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "View Details",
                style = MaterialTheme.typography.labelLarge,
                color = DarkNavy,
              )
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = DarkNavy,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
      Spacer(Modifier.height(12.dp))
    }
  }

  if (showStatusDialog) {
    AppStatusDetailsDialog(
      snapshot = snapshot,
      isSupabaseConfigured = isSupabaseConfigured,
      onOpenDatabase = {
        showStatusDialog = false
        onOpenDatabase()
      },
      onOpenSettings = {
        showStatusDialog = false
        onNavigateSettings()
      },
      onDismiss = { showStatusDialog = false },
    )
  }

  pendingDeleteNote?.let { note ->
    ConfirmDeleteDialog(
      title = "Delete Note",
      message = "Delete \"${note.title}\"? This cannot be undone.",
      onConfirm = {
        onDeleteNote(note)
        pendingDeleteNote = null
      },
      onDismiss = { pendingDeleteNote = null },
    )
  }

  pendingDeleteVideo?.let { video ->
    ConfirmDeleteDialog(
      title = "Delete Video",
      message = "Remove \"${video.title}\" from the library?",
      onConfirm = {
        onDeleteVideo(video)
        pendingDeleteVideo = null
      },
      onDismiss = { pendingDeleteVideo = null },
    )
  }
}

@Composable
private fun AdminStatCard(
  count: String,
  label: String,
  icon: ImageVector,
  iconTint: Color,
  gradient: Brush,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = iconTint.copy(alpha = 0.25f))
        .clip(RoundedCornerShape(18.dp))
        .background(gradient)
        .clickable(onClick = onClick)
        .padding(horizontal = 6.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(PureWhite.copy(alpha = 0.55f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(20.dp))
    }
    Spacer(Modifier.height(8.dp))
    Text(
      text = count,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
      color = DarkNavy,
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = DarkNavy.copy(alpha = 0.85f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun QuickActionGradientTile(
  title: String,
  icon: ImageVector,
  gradient: Brush,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .height(112.dp)
        .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = Color(0x281D4ED8))
        .clip(RoundedCornerShape(18.dp))
        .background(gradient)
        .clickable(onClick = onClick)
        .padding(12.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(
        modifier = Modifier.size(38.dp).clip(CircleShape).background(PureWhite.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = PureWhite, modifier = Modifier.size(22.dp))
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = PureWhite,
          lineHeight = 16.sp,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier.size(22.dp).clip(CircleShape).background(PureWhite),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = DarkNavy,
            modifier = Modifier.size(15.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun RecentUploadRow(
  entry: RecentUploadEntry,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Thumbnail
    Box(
      modifier =
        Modifier.width(92.dp)
          .height(58.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            when (entry) {
              is RecentUploadEntry.NoteEntry -> BlueTileGradient
              is RecentUploadEntry.VideoEntry -> Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF334155)))
            }
          ),
      contentAlignment = Alignment.Center,
    ) {
      when (entry) {
        is RecentUploadEntry.NoteEntry -> {
          Icon(Icons.Rounded.Description, contentDescription = null, tint = PureWhite, modifier = Modifier.size(28.dp))
        }
        is RecentUploadEntry.VideoEntry -> {
          AsyncImage(
            model = entry.video.thumbnailUrl,
            contentDescription = entry.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(Color(0xCCDC2626)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
          }
        }
      }
    }

    Spacer(Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      val subtitleSuffix = if (entry is RecentUploadEntry.NoteEntry) entry.className else (entry as RecentUploadEntry.VideoEntry).className
      Text(
        text = if (subtitleSuffix.isNotBlank()) "${entry.title} ($subtitleSuffix)" else entry.title,
        style = MaterialTheme.typography.titleSmall,
        color = DarkNavy,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(4.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(
          text = formatDateShort(entry.createdAtMillis),
          style = MaterialTheme.typography.bodySmall,
          color = MutedSlate,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
        Text(" | ", style = MaterialTheme.typography.bodySmall, color = CardBorderLight)
        when (entry) {
          is RecentUploadEntry.NoteEntry -> {
            Icon(Icons.Rounded.Download, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(3.dp))
            Text(
              text = formatFileSize(entry.note.fileSizeBytes),
              style = MaterialTheme.typography.bodySmall,
              color = SlateText,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
          is RecentUploadEntry.VideoEntry -> {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(2.dp))
            Text(
              text = entry.video.durationText.ifBlank { "Video" },
              style = MaterialTheme.typography.bodySmall,
              color = SlateText,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Spacer(Modifier.width(6.dp))

    Box(
      modifier = Modifier.clip(RoundedCornerShape(50)).background(BrightGreen).padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
      Text("New", style = MaterialTheme.typography.labelSmall, color = PureWhite, fontWeight = FontWeight.Bold)
    }

    Box {
      IconButton(onClick = { menuExpanded = true }) {
        Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = SlateText)
      }
      DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
        DropdownMenuItem(
          text = { Text("Edit") },
          onClick = { menuExpanded = false; onEdit() },
        )
        DropdownMenuItem(
          text = { Text("Delete", color = Color(0xFFDC2626)) },
          onClick = { menuExpanded = false; onDelete() },
        )
      }
    }
  }
}

@Composable
private fun AppStatusDetailsDialog(
  snapshot: StudyHubSnapshot,
  isSupabaseConfigured: Boolean,
  onOpenDatabase: () -> Unit,
  onOpenSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("NextGen System Status", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Backend: ${if (isSupabaseConfigured) "Supabase Cloud + Storage" else "Local SQLite Persistence"}",
          style = MaterialTheme.typography.bodyMedium,
        )
        Text("Classes: ${snapshot.classes.size} • Chapters: ${snapshot.chapters.size}", style = MaterialTheme.typography.bodyMedium)
        Text("Downloads Allowed: ${if (snapshot.settings.allowDownloads) "Enabled" else "Disabled"}", style = MaterialTheme.typography.bodyMedium)
        Text("Maintenance Mode: ${if (snapshot.settings.maintenanceMode) "ON" else "OFF"}", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onOpenDatabase) { Text("Open Manage Database") }
      }
    },
    confirmButton = {
      TextButton(onClick = onOpenSettings) { Text("App Settings") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
