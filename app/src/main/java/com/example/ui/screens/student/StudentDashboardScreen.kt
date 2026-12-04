package com.example.ui.screens.student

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.StudyNote
import com.example.data.model.StudyVideo
import com.example.data.model.Subject
import com.example.data.model.UserProfile
import com.example.data.repository.formatFileSize
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GrowthChartIllustration
import com.example.ui.components.HeroBooksGraduationIllustration
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SectionContainerCard
import com.example.ui.components.SubjectGradientCard
import com.example.ui.components.TrophyIllustration
import com.example.ui.theme.AppStatusMintGradient
import com.example.ui.theme.BlueTileGradient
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
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.subjectAccentColorForKey
import com.example.ui.viewmodel.StudyHubUiState

private sealed interface StudentRecentEntry {
  val id: String
  val createdAtMillis: Long

  data class VideoEntry(val video: StudyVideo) : StudentRecentEntry {
    override val id: String = "sv_${video.id}"
    override val createdAtMillis: Long = video.createdAtMillis
  }

  data class NoteEntry(val note: StudyNote) : StudentRecentEntry {
    override val id: String = "sn_${note.id}"
    override val createdAtMillis: Long = note.createdAtMillis
  }
}

@Composable
fun StudentDashboardScreen(
  user: UserProfile,
  uiState: StudyHubUiState,
  onSearchSubmit: (String) -> Unit,
  onMyNotesClick: () -> Unit,
  onMyVideosClick: () -> Unit,
  onMyBookmarksClick: () -> Unit,
  onQuestionsClick: () -> Unit,
  onViewAllSubjectsClick: () -> Unit,
  onSubjectClick: (Subject) -> Unit,
  onOpenNote: (StudyNote) -> Unit,
  onDownloadNote: (StudyNote, String, String) -> Unit,
  onOpenVideo: (StudyVideo) -> Unit,
  onMyDownloadsClick: () -> Unit = {},
) {
  val snapshot = uiState.snapshot
  var searchText by remember { mutableStateOf("") }

  val subjectMap = remember(snapshot.subjects) { snapshot.subjects.associateBy { it.id } }
  val classMap = remember(snapshot.classes) { snapshot.classes.associateBy { it.id } }
  val downloadedIds = remember(snapshot.downloadedNotes) { snapshot.downloadedNotes.map { it.noteId }.toSet() }

  val recentContent =
    remember(snapshot.videos, snapshot.notes) {
      val list =
        snapshot.videos.map { StudentRecentEntry.VideoEntry(it) } +
          snapshot.notes.map { StudentRecentEntry.NoteEntry(it) }
      list.sortedByDescending { it.createdAtMillis }.take(4)
    }

  if (uiState.isLoading) {
    LoadingStateBox("Loading NextGen...")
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
            val firstName = user.fullName.split(" ").firstOrNull().orEmpty().ifBlank { "Student" }
            val assignedClassName =
              user.classId?.let { classMap[it]?.name } ?: snapshot.classes.singleOrNull()?.name
            Text(
              text = "Hello, $firstName! \uD83D\uDC4B",
              style = MaterialTheme.typography.titleMedium,
              color = PureWhite.copy(alpha = 0.94f),
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = "Welcome Back!",
              style = MaterialTheme.typography.headlineMedium.copy(fontSize = 25.sp),
              color = PureWhite,
            )
            if (!assignedClassName.isNullOrBlank()) {
              Spacer(Modifier.height(6.dp))
              Row(
                modifier =
                  Modifier.clip(RoundedCornerShape(50))
                    .background(PureWhite.copy(alpha = 0.20f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.School,
                  contentDescription = null,
                  tint = PureWhite,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = assignedClassName,
                  style = MaterialTheme.typography.labelSmall,
                  color = PureWhite,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = snapshot.settings.welcomeBannerText,
              style = MaterialTheme.typography.bodySmall,
              color = PureWhite.copy(alpha = 0.88f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.width(8.dp))
          HeroBooksGraduationIllustration(modifier = Modifier.size(104.dp))
        }
      }
    }

    // 2. Pill Search Bar + Circular Gradient Button
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .shadow(4.dp, RoundedCornerShape(50), spotColor = Color(0x181D4ED8)),
          shape = RoundedCornerShape(50),
          color = PureWhite,
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateText, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
              if (searchText.isEmpty()) {
                Text(
                  text = "Search notes, videos or chapters...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MutedSlate,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              BasicTextField(
                value = searchText,
                onValueChange = { searchText = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = DarkNavy),
                cursorBrush = SolidColor(RoyalPurple),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(searchText) }),
                modifier = Modifier.fillMaxWidth().testTag("student_home_search_input"),
              )
            }
          }
        }

        Box(
          modifier =
            Modifier.size(48.dp)
              .shadow(6.dp, CircleShape, spotColor = Color(0x456D28D9))
              .clip(CircleShape)
              .background(Brush.linearGradient(listOf(ElectricBlue, RoyalPurple)))
              .clickable { onSearchSubmit(searchText) }
              .testTag("student_home_search_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Search, contentDescription = "Search", tint = PureWhite)
        }
      }
    }

    // 3. 4 Quick Shortcut Tiles Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StudentShortcutTile(
          title = "My Notes",
          icon = Icons.Rounded.Description,
          gradient = BlueTileGradient,
          onClick = onMyNotesClick,
          modifier = Modifier.weight(1f).testTag("shortcut_my_notes"),
        )
        StudentShortcutTile(
          title = "My Videos",
          icon = Icons.Rounded.PlayArrow,
          gradient = GreenTileGradient,
          onClick = onMyVideosClick,
          modifier = Modifier.weight(1f).testTag("shortcut_my_videos"),
        )
        StudentShortcutTile(
          title = "Bookmarks",
          icon = Icons.Rounded.Star,
          gradient = OrangeTileGradient,
          onClick = onMyBookmarksClick,
          modifier = Modifier.weight(1f).testTag("shortcut_my_bookmarks"),
        )
        StudentShortcutTile(
          title = "Questions",
          icon = Icons.AutoMirrored.Rounded.Help,
          gradient = PurpleTileGradient,
          onClick = onQuestionsClick,
          modifier = Modifier.weight(1f).testTag("shortcut_questions"),
        )
      }
    }

    // 4. Subjects Section Card (3x2 grid)
    item {
      SectionContainerCard(
        title = "Subjects",
        icon = Icons.Rounded.Layers,
        actionText = "View All",
        onActionClick = onViewAllSubjectsClick,
      ) {
        if (snapshot.subjects.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.Layers,
            title = "No subjects assigned yet",
            message = "Your administrator hasn't published subjects for your class yet.",
          )
        } else {
          val displayedSubjects = snapshot.subjects.take(6)
          val rows = displayedSubjects.chunked(3)
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowItems.forEach { subject ->
                  SubjectGradientCard(
                    name = subject.name,
                    iconKey = subject.iconKey,
                    colorKey = subject.colorKey,
                    onClick = { onSubjectClick(subject) },
                    modifier = Modifier.weight(1f),
                  )
                }
                repeat(3 - rowItems.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
    }

    // 5. Recent Content Section Card
    item {
      SectionContainerCard(
        title = "Recent Content",
        icon = Icons.Rounded.History,
        actionText = "View All",
        onActionClick = onMyNotesClick,
      ) {
        if (recentContent.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.History,
            title = "No recent content yet",
            message = "Uploaded PDF notes and video lessons will appear here.",
          )
        } else {
          recentContent.forEachIndexed { idx, entry ->
            when (entry) {
              is StudentRecentEntry.VideoEntry -> {
                val sub = subjectMap[entry.video.subjectId]
                RecentStudentVideoRow(
                  video = entry.video,
                  subject = sub,
                  onClick = { onOpenVideo(entry.video) },
                )
              }
              is StudentRecentEntry.NoteEntry -> {
                val sub = subjectMap[entry.note.subjectId]
                val cls = classMap[entry.note.classId]
                RecentStudentNoteRow(
                  note = entry.note,
                  subject = sub,
                  isDownloaded = downloadedIds.contains(entry.note.id),
                  isDownloading = uiState.downloadingNoteIds.contains(entry.note.id),
                  onOpen = { onOpenNote(entry.note) },
                  onDownload = {
                    onDownloadNote(entry.note, sub?.name ?: "General", cls?.name ?: "Class")
                  },
                )
              }
            }
            if (idx < recentContent.lastIndex) {
              HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = CardBorderLight.copy(alpha = 0.7f),
              )
            }
          }
        }
      }
    }

    if (snapshot.downloadedNotes.isNotEmpty()) {
      item {
        SectionContainerCard(
          title = "Offline Downloads (${snapshot.downloadedNotes.size})",
          icon = Icons.Rounded.DownloadDone,
          actionText = "View All",
          onActionClick = onMyDownloadsClick,
        ) {
          val previewDownloads = snapshot.downloadedNotes.take(3)
          previewDownloads.forEachIndexed { idx, dl ->
            val resolvedNote =
              snapshot.notes.firstOrNull { it.id == dl.noteId }
                ?: snapshot.questions.firstOrNull { it.id == dl.noteId }?.toViewerNote()
                ?: StudyNote(
                  id = dl.noteId,
                  classId = "",
                  subjectId = "",
                  chapterId = "",
                  title = dl.title,
                  pdfUrl = dl.localFilePath,
                  fileSizeBytes = dl.fileSizeBytes,
                  createdAtMillis = dl.downloadedAtMillis,
                )
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable { onOpenNote(resolvedNote) }
                  .padding(vertical = 4.dp)
                  .testTag("dashboard_offline_download_${dl.noteId}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFDCFCE7)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(22.dp))
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(dl.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                  "${dl.subjectName.ifBlank { "Offline PDF" }} • ${formatFileSize(dl.fileSizeBytes)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = SlateText,
                )
              }
            }
            if (idx < previewDownloads.lastIndex) {
              HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = CardBorderLight.copy(alpha = 0.7f),
              )
            }
          }
        }
      }
    }

    // 6. Motivational Learning Banner
    item {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp), spotColor = Color(0x1816A34A))
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, EmeraldGreen.copy(alpha = 0.22f), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(AppStatusMintGradient)
              .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TrophyIllustration(modifier = Modifier.size(44.dp))
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "You are doing great!",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = DarkNavy,
            )
            Text(
              text = "Keep going towards your goals...",
              style = MaterialTheme.typography.bodySmall,
              color = SlateText,
            )
          }
          Spacer(Modifier.width(10.dp))
          GrowthChartIllustration(modifier = Modifier.size(46.dp))
        }
      }
      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun StudentShortcutTile(
  title: String,
  icon: ImageVector,
  gradient: Brush,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = Color(0x281D4ED8))
        .clip(RoundedCornerShape(18.dp))
        .background(gradient)
        .clickable(onClick = onClick)
        .padding(horizontal = 6.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(PureWhite.copy(alpha = 0.22f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = title, tint = PureWhite, modifier = Modifier.size(21.dp))
    }
    Spacer(Modifier.height(8.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
      fontWeight = FontWeight.Bold,
      color = PureWhite,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun RecentStudentVideoRow(
  video: StudyVideo,
  subject: Subject?,
  onClick: () -> Unit,
) {
  val accent = subjectAccentColorForKey(subject?.colorKey ?: "blue")
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.width(96.dp)
          .height(60.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(DarkNavy),
      contentAlignment = Alignment.Center,
    ) {
      AsyncImage(
        model = video.thumbnailUrl,
        contentDescription = video.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xBB0F172A)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = "Watch", tint = PureWhite, modifier = Modifier.size(18.dp))
      }
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(video.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Spacer(Modifier.height(3.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
          text = if (video.durationText.isNotBlank()) "Video • ${video.durationText}" else "Video Lesson",
          style = MaterialTheme.typography.bodySmall,
          color = SlateText,
        )
      }
      if (subject != null) {
        Spacer(Modifier.height(4.dp))
        Box(
          modifier = Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
          Text(subject.name, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
        }
      }
    }
    Box(
      modifier = Modifier.size(38.dp).clip(CircleShape).background(SoftLavender).clickable(onClick = onClick),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Rounded.PlayArrow, contentDescription = "Play video", tint = RoyalPurple, modifier = Modifier.size(20.dp))
    }
  }
}

@Composable
private fun RecentStudentNoteRow(
  note: StudyNote,
  subject: Subject?,
  isDownloaded: Boolean,
  isDownloading: Boolean,
  onOpen: () -> Unit,
  onDownload: () -> Unit,
) {
  val accent = subjectAccentColorForKey(subject?.colorKey ?: "green")
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.width(96.dp)
          .height(60.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(BlueTileGradient),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Rounded.Description, contentDescription = note.title, tint = PureWhite, modifier = Modifier.size(28.dp))
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(note.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Spacer(Modifier.height(3.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Description, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text("PDF • ${formatFileSize(note.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall, color = SlateText)
      }
      if (subject != null) {
        Spacer(Modifier.height(4.dp))
        Box(
          modifier = Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
          Text(subject.name, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
        }
      }
    }
    Box(
      modifier = Modifier.size(38.dp).clip(CircleShape).background(SoftLavender).clickable(enabled = !isDownloading, onClick = onDownload),
      contentAlignment = Alignment.Center,
    ) {
      when {
        isDownloading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = RoyalPurple)
        isDownloaded -> Icon(Icons.Rounded.DownloadDone, contentDescription = "Downloaded", tint = EmeraldGreen, modifier = Modifier.size(20.dp))
        else -> Icon(Icons.Rounded.Download, contentDescription = "Download PDF", tint = RoyalPurple, modifier = Modifier.size(20.dp))
      }
    }
  }
}
