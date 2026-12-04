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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BookmarkItemType
import com.example.data.model.Chapter
import com.example.data.model.StudyNote
import com.example.data.model.StudyVideo
import com.example.data.model.Subject
import com.example.data.repository.formatDateShort
import com.example.data.repository.formatFileSize
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.SubjectGradientCard
import com.example.ui.screens.admin.BadgePill
import com.example.ui.screens.auth.studyFieldColors
import com.example.ui.theme.BlueTileGradient
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftMint
import com.example.ui.viewmodel.StudyHubUiState

@Composable
fun StudentNotesScreen(
  uiState: StudyHubUiState,
  onOpenNote: (StudyNote) -> Unit,
  onDownloadNote: (StudyNote, String, String) -> Unit,
  onToggleBookmark: (String) -> Unit,
) {
  val snap = uiState.snapshot
  var selectedSubjectId by remember { mutableStateOf<String?>(null) }
  var searchQuery by remember { mutableStateOf("") }

  val subjectMap = remember(snap.subjects) { snap.subjects.associateBy { it.id } }
  val classMap = remember(snap.classes) { snap.classes.associateBy { it.id } }
  val chapterMap = remember(snap.chapters) { snap.chapters.associateBy { it.id } }
  val bookmarkedIds = remember(snap.bookmarks) { snap.bookmarks.filter { it.itemType == BookmarkItemType.NOTE }.map { it.itemId }.toSet() }
  val downloadedIds = remember(snap.downloadedNotes) { snap.downloadedNotes.map { it.noteId }.toSet() }

  val filtered =
    remember(snap.notes, selectedSubjectId, searchQuery) {
      snap.notes.filter { note ->
        (selectedSubjectId == null || note.subjectId == selectedSubjectId) &&
          (searchQuery.isBlank() || note.title.contains(searchQuery, ignoreCase = true) || note.description.contains(searchQuery, ignoreCase = true))
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search PDF notes...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalPurple) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().background(PureWhite, RoundedCornerShape(16.dp)),
        colors = studyFieldColors(),
      )
    }

    if (snap.classes.size == 1) {
      item {
        BadgePill(
          text = "Showing ${snap.classes.first().name} Notes Only",
          bg = SoftLavender,
          fg = RoyalPurple,
        )
      }
    }

    if (snap.subjects.isNotEmpty()) {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(selected = selectedSubjectId == null, onClick = { selectedSubjectId = null }, label = { Text("All") })
          }
          items(snap.subjects, key = { it.id }) { sub ->
            FilterChip(selected = selectedSubjectId == sub.id, onClick = { selectedSubjectId = sub.id }, label = { Text(sub.name) })
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      if (snap.notes.isEmpty() && snap.downloadedNotes.isNotEmpty()) {
        val matchingDownloads =
          snap.downloadedNotes.filter { dl ->
            searchQuery.isBlank() ||
              dl.title.contains(searchQuery, ignoreCase = true) ||
              dl.subjectName.contains(searchQuery, ignoreCase = true)
          }
        item {
          BadgePill(
            text = "Offline Mode • Showing Downloaded PDFs",
            bg = SoftMint,
            fg = EmeraldGreen,
          )
        }
        items(matchingDownloads, key = { "offline_${it.noteId}" }) { dl ->
          val note =
            StudyNote(
              id = dl.noteId,
              classId = "",
              subjectId = "",
              chapterId = "",
              title = dl.title,
              pdfUrl = dl.localFilePath,
              fileSizeBytes = dl.fileSizeBytes,
              createdAtMillis = dl.downloadedAtMillis,
            )
          Surface(
            modifier =
              Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(18.dp))
                .clickable { onOpenNote(note) }
                .testTag("offline_note_card_${dl.noteId}"),
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
          ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(SoftMint),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = EmeraldGreen)
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(dl.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  BadgePill(text = dl.subjectName.ifBlank { "Offline PDF" }, bg = SoftLavender, fg = RoyalPurple)
                  Text(
                    "${formatFileSize(dl.fileSizeBytes)} • ${formatDateShort(dl.downloadedAtMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                  )
                }
              }
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open offline PDF", tint = RoyalPurple)
            }
          }
        }
      } else {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Description,
            title = "No notes available",
            message = "PDF study notes uploaded by your Administrator will appear here.",
          )
        }
      }
    } else {
      items(filtered, key = { it.id }) { note ->
        val sub = subjectMap[note.subjectId]
        val cls = classMap[note.classId]
        val ch = chapterMap[note.chapterId]
        StudentNoteCard(
          note = note,
          subjectName = sub?.name ?: "Subject",
          chapterLabel = ch?.let { "Ch ${it.chapterNumber}: ${it.title}" } ?: "",
          isBookmarked = bookmarkedIds.contains(note.id),
          isDownloaded = downloadedIds.contains(note.id),
          isDownloading = uiState.downloadingNoteIds.contains(note.id),
          onOpen = { onOpenNote(note) },
          onDownload = { onDownloadNote(note, sub?.name ?: "General", cls?.name ?: "Class") },
          onToggleBookmark = { onToggleBookmark(note.id) },
        )
      }
    }
  }
}

@Composable
fun StudentVideosScreen(
  uiState: StudyHubUiState,
  onOpenVideo: (StudyVideo) -> Unit,
  onToggleBookmark: (String) -> Unit,
) {
  val snap = uiState.snapshot
  var selectedSubjectId by remember { mutableStateOf<String?>(null) }
  var searchQuery by remember { mutableStateOf("") }

  val subjectMap = remember(snap.subjects) { snap.subjects.associateBy { it.id } }
  val chapterMap = remember(snap.chapters) { snap.chapters.associateBy { it.id } }
  val bookmarkedIds = remember(snap.bookmarks) { snap.bookmarks.filter { it.itemType == BookmarkItemType.VIDEO }.map { it.itemId }.toSet() }

  val filtered =
    remember(snap.videos, selectedSubjectId, searchQuery) {
      snap.videos.filter { video ->
        (selectedSubjectId == null || video.subjectId == selectedSubjectId) &&
          (searchQuery.isBlank() || video.title.contains(searchQuery, ignoreCase = true) || video.description.contains(searchQuery, ignoreCase = true))
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search video lessons...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalPurple) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().background(PureWhite, RoundedCornerShape(16.dp)),
        colors = studyFieldColors(),
      )
    }

    if (snap.classes.size == 1) {
      item {
        BadgePill(
          text = "Showing ${snap.classes.first().name} Videos Only",
          bg = SoftLavender,
          fg = RoyalPurple,
        )
      }
    }

    if (snap.subjects.isNotEmpty()) {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(selected = selectedSubjectId == null, onClick = { selectedSubjectId = null }, label = { Text("All") })
          }
          items(snap.subjects, key = { it.id }) { sub ->
            FilterChip(selected = selectedSubjectId == sub.id, onClick = { selectedSubjectId = sub.id }, label = { Text(sub.name) })
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Rounded.PlayCircle,
          title = "No video lessons yet",
          message = "YouTube lessons added by your Administrator will appear here for in-app playback.",
        )
      }
    } else {
      items(filtered, key = { it.id }) { video ->
        val sub = subjectMap[video.subjectId]
        val ch = chapterMap[video.chapterId]
        StudentVideoCard(
          video = video,
          subjectName = sub?.name ?: "Subject",
          chapterLabel = ch?.let { "Ch ${it.chapterNumber}: ${it.title}" } ?: "",
          isBookmarked = bookmarkedIds.contains(video.id),
          onOpen = { onOpenVideo(video) },
          onToggleBookmark = { onToggleBookmark(video.id) },
        )
      }
    }
  }
}

@Composable
fun StudentMoreScreen(
  uiState: StudyHubUiState,
  onOpenClassesSubjects: () -> Unit,
  onOpenBookmarks: () -> Unit,
  onOpenDownloadedNotes: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenProfile: () -> Unit,
  onSignOut: () -> Unit,
) {
  val snap = uiState.snapshot
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("Explore & Tools", style = MaterialTheme.typography.titleLarge, color = DarkNavy)
    }
    item {
      val curriculumSubtitle =
        if (snap.classes.size == 1) "${snap.classes.first().name} • ${snap.subjects.size} Subjects"
        else "${snap.classes.size} Classes • ${snap.subjects.size} Subjects"
      MoreMenuCard("Browse Classes & Subjects", curriculumSubtitle, Icons.Rounded.Layers, onOpenClassesSubjects)
    }
    item {
      MoreMenuCard("My Bookmarks", "${snap.bookmarks.size} saved notes & videos", Icons.Rounded.Bookmark, onOpenBookmarks)
    }
    item {
      MoreMenuCard("Downloaded Notes", "${snap.downloadedNotes.size} offline PDFs", Icons.Rounded.DownloadDone, onOpenDownloadedNotes)
    }
    item {
      MoreMenuCard("Notifications", "${snap.notifications.count { !it.isRead }} unread announcements", Icons.Rounded.Notifications, onOpenNotifications)
    }
    item {
      MoreMenuCard("My Profile", "View account & progress", Icons.Rounded.Person, onOpenProfile)
    }
    item {
      Spacer(Modifier.height(8.dp))
      OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("student_more_sign_out"),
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

@Composable
private fun MoreMenuCard(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
  Surface(
    modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    color = PureWhite,
  ) {
    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(SoftLavender),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = RoyalPurple)
      }
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
      }
      Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MutedSlate)
    }
  }
}

@Composable
fun BrowseCurriculumScreen(
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onSubjectClick: (Subject) -> Unit,
) {
  val classes = uiState.snapshot.classes
  val subjects = uiState.snapshot.subjects
  var selectedClassId by remember(classes) {
    mutableStateOf(if (classes.size == 1) classes.first().id else null)
  }
  val filteredSubjects =
    remember(subjects, selectedClassId) {
      subjects.filter { selectedClassId == null || it.classId == selectedClassId }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Classes & Subjects", onBackClick = onBack) },
    ) { padding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (classes.size == 1) {
          item {
            BadgePill(
              text = "Enrolled Class: ${classes.first().name}",
              bg = SoftLavender,
              fg = RoyalPurple,
            )
          }
        } else if (classes.size > 1) {
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                FilterChip(selected = selectedClassId == null, onClick = { selectedClassId = null }, label = { Text("All Classes") })
              }
              items(classes, key = { it.id }) { cls ->
                FilterChip(selected = selectedClassId == cls.id, onClick = { selectedClassId = cls.id }, label = { Text(cls.name) })
              }
            }
          }
        }

        if (filteredSubjects.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Class,
              title = "No subjects available",
              message = "Subjects will appear once your Administrator adds them.",
            )
          }
        } else {
          items(filteredSubjects.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              pair.forEach { sub ->
                SubjectGradientCard(
                  name = sub.name,
                  iconKey = sub.iconKey,
                  colorKey = sub.colorKey,
                  subtitle = "${uiState.snapshot.chapters.count { it.subjectId == sub.id }} chapters",
                  onClick = { onSubjectClick(sub) },
                  modifier = Modifier.weight(1f),
                )
              }
              if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
          }
        }
      }
    }
  }
}

@Composable
fun SubjectDetailScreen(
  subject: Subject,
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onChapterClick: (Chapter) -> Unit,
) {
  val chapters = remember(uiState.snapshot.chapters, subject.id) {
    uiState.snapshot.chapters.filter { it.subjectId == subject.id }.sortedBy { it.chapterNumber }
  }
  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = subject.name, subtitle = "${chapters.size} chapters", onBackClick = onBack) },
    ) { padding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (chapters.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Folder,
              title = "No chapters yet",
              message = "Chapters for ${subject.name} haven't been added yet.",
            )
          }
        } else {
          items(chapters, key = { it.id }) { ch ->
            val noteCount = uiState.snapshot.notes.count { it.chapterId == ch.id }
            val videoCount = uiState.snapshot.videos.count { it.chapterId == ch.id }
            Surface(
              modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)).clickable { onChapterClick(ch) },
              shape = RoundedCornerShape(18.dp),
              color = PureWhite,
            ) {
              Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(SoftLavender),
                  contentAlignment = Alignment.Center,
                ) {
                  Text("${ch.chapterNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RoyalPurple)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(ch.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                  Text("$noteCount Notes • $videoCount Videos", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = RoyalPurple)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ChapterDetailScreen(
  chapter: Chapter,
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onOpenNote: (StudyNote) -> Unit,
  onDownloadNote: (StudyNote, String, String) -> Unit,
  onOpenVideo: (StudyVideo) -> Unit,
  onToggleBookmark: (BookmarkItemType, String) -> Unit,
) {
  val notes = remember(uiState.snapshot.notes, chapter.id) { uiState.snapshot.notes.filter { it.chapterId == chapter.id } }
  val videos = remember(uiState.snapshot.videos, chapter.id) { uiState.snapshot.videos.filter { it.chapterId == chapter.id } }
  val subjectName = uiState.snapshot.subjects.firstOrNull { it.id == chapter.subjectId }?.name ?: "Subject"
  val className = uiState.snapshot.classes.firstOrNull { it.id == chapter.classId }?.name ?: "Class"
  val downloadedIds = remember(uiState.snapshot.downloadedNotes) { uiState.snapshot.downloadedNotes.map { it.noteId }.toSet() }
  val noteBookmarks = remember(uiState.snapshot.bookmarks) { uiState.snapshot.bookmarks.filter { it.itemType == BookmarkItemType.NOTE }.map { it.itemId }.toSet() }
  val videoBookmarks = remember(uiState.snapshot.bookmarks) { uiState.snapshot.bookmarks.filter { it.itemType == BookmarkItemType.VIDEO }.map { it.itemId }.toSet() }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Chapter ${chapter.chapterNumber}", subtitle = chapter.title, onBackClick = onBack) },
    ) { padding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (notes.isEmpty() && videos.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Folder,
              title = "No materials in this chapter",
              message = "Notes and video lectures for this chapter will appear here.",
            )
          }
        } else {
          if (notes.isNotEmpty()) {
            item { Text("PDF Notes", style = MaterialTheme.typography.titleMedium, color = DarkNavy) }
            items(notes, key = { "cn_${it.id}" }) { note ->
              StudentNoteCard(
                note = note,
                subjectName = subjectName,
                chapterLabel = chapter.title,
                isBookmarked = noteBookmarks.contains(note.id),
                isDownloaded = downloadedIds.contains(note.id),
                isDownloading = uiState.downloadingNoteIds.contains(note.id),
                onOpen = { onOpenNote(note) },
                onDownload = { onDownloadNote(note, subjectName, className) },
                onToggleBookmark = { onToggleBookmark(BookmarkItemType.NOTE, note.id) },
              )
            }
          }
          if (videos.isNotEmpty()) {
            item { Text("Video Lessons", style = MaterialTheme.typography.titleMedium, color = DarkNavy) }
            items(videos, key = { "cv_${it.id}" }) { video ->
              StudentVideoCard(
                video = video,
                subjectName = subjectName,
                chapterLabel = chapter.title,
                isBookmarked = videoBookmarks.contains(video.id),
                onOpen = { onOpenVideo(video) },
                onToggleBookmark = { onToggleBookmark(BookmarkItemType.VIDEO, video.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun BookmarksScreen(
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onOpenNote: (StudyNote) -> Unit,
  onDownloadNote: (StudyNote, String, String) -> Unit,
  onOpenVideo: (StudyVideo) -> Unit,
  onToggleBookmark: (BookmarkItemType, String) -> Unit,
) {
  var tab by remember { mutableIntStateOf(0) }
  val snap = uiState.snapshot
  val noteBookmarks = remember(snap.bookmarks, snap.notes) {
    val ids = snap.bookmarks.filter { it.itemType == BookmarkItemType.NOTE }.map { it.itemId }.toSet()
    snap.notes.filter { ids.contains(it.id) }
  }
  val videoBookmarks = remember(snap.bookmarks, snap.videos) {
    val ids = snap.bookmarks.filter { it.itemType == BookmarkItemType.VIDEO }.map { it.itemId }.toSet()
    snap.videos.filter { ids.contains(it.id) }
  }
  val subjectMap = remember(snap.subjects) { snap.subjects.associateBy { it.id } }
  val classMap = remember(snap.classes) { snap.classes.associateBy { it.id } }
  val downloadedIds = remember(snap.downloadedNotes) { snap.downloadedNotes.map { it.noteId }.toSet() }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "My Bookmarks", onBackClick = onBack) },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        TabRow(selectedTabIndex = tab, containerColor = PureWhite, contentColor = RoyalPurple) {
          Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Notes (${noteBookmarks.size})") })
          Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Videos (${videoBookmarks.size})") })
        }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (tab == 0) {
            if (noteBookmarks.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Rounded.Bookmark,
                  title = "No bookmarked notes",
                  message = "Tap the bookmark icon on any PDF note to save it here.",
                )
              }
            } else {
              items(noteBookmarks, key = { it.id }) { note ->
                val sub = subjectMap[note.subjectId]?.name ?: "Subject"
                val cls = classMap[note.classId]?.name ?: "Class"
                StudentNoteCard(
                  note = note,
                  subjectName = sub,
                  chapterLabel = "",
                  isBookmarked = true,
                  isDownloaded = downloadedIds.contains(note.id),
                  isDownloading = uiState.downloadingNoteIds.contains(note.id),
                  onOpen = { onOpenNote(note) },
                  onDownload = { onDownloadNote(note, sub, cls) },
                  onToggleBookmark = { onToggleBookmark(BookmarkItemType.NOTE, note.id) },
                )
              }
            }
          } else {
            if (videoBookmarks.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Rounded.Bookmark,
                  title = "No bookmarked videos",
                  message = "Tap the bookmark icon on any video lesson to save it here.",
                )
              }
            } else {
              items(videoBookmarks, key = { it.id }) { video ->
                StudentVideoCard(
                  video = video,
                  subjectName = subjectMap[video.subjectId]?.name ?: "Subject",
                  chapterLabel = "",
                  isBookmarked = true,
                  onOpen = { onOpenVideo(video) },
                  onToggleBookmark = { onToggleBookmark(BookmarkItemType.VIDEO, video.id) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun DownloadedNotesScreen(
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onOpenNote: (StudyNote) -> Unit,
  onRemoveDownload: (String) -> Unit,
) {
  val downloads = uiState.snapshot.downloadedNotes
  val noteMap = remember(uiState.snapshot.notes) { uiState.snapshot.notes.associateBy { it.id } }
  val questionMap = remember(uiState.snapshot.questions) { uiState.snapshot.questions.associateBy { it.id } }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Downloaded Notes", subtitle = "${downloads.size} offline PDFs", onBackClick = onBack) },
    ) { padding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (downloads.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.DownloadDone,
              title = "No downloaded notes",
              message = "Download PDF notes to read them offline anytime inside the app.",
            )
          }
        } else {
          items(downloads, key = { it.noteId }) { item ->
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .shadow(6.dp, RoundedCornerShape(18.dp))
                  .clickable {
                    val note =
                      noteMap[item.noteId]
                        ?: questionMap[item.noteId]?.toViewerNote()
                        ?: StudyNote(
                          id = item.noteId,
                          classId = "",
                          subjectId = "",
                          chapterId = "",
                          title = item.title,
                          pdfUrl = item.localFilePath,
                          fileSizeBytes = item.fileSizeBytes,
                          createdAtMillis = item.downloadedAtMillis,
                        )
                    onOpenNote(note)
                  }
                  .testTag("downloaded_note_card_${item.noteId}"),
              shape = RoundedCornerShape(18.dp),
              color = PureWhite,
            ) {
              Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(SoftMint),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = EmeraldGreen)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                  val subtitleParts =
                    listOfNotNull(
                      item.subjectName.takeIf { it.isNotBlank() },
                      item.className.takeIf { it.isNotBlank() },
                      formatFileSize(item.fileSizeBytes),
                    ).joinToString(" • ")
                  Text(
                    subtitleParts,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate,
                  )
                }
                IconButton(
                  onClick = { onRemoveDownload(item.noteId) },
                  modifier = Modifier.testTag("remove_download_${item.noteId}"),
                ) {
                  Icon(Icons.Rounded.Delete, contentDescription = "Remove download", tint = DangerRed)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun SearchScreen(
  initialQuery: String,
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onOpenNote: (StudyNote) -> Unit,
  onDownloadNote: (StudyNote, String, String) -> Unit,
  onOpenVideo: (StudyVideo) -> Unit,
  onOpenChapter: (Chapter) -> Unit,
  onToggleBookmark: (BookmarkItemType, String) -> Unit,
) {
  var query by remember { mutableStateOf(initialQuery) }
  val snap = uiState.snapshot
  val subjectMap = remember(snap.subjects) { snap.subjects.associateBy { it.id } }
  val classMap = remember(snap.classes) { snap.classes.associateBy { it.id } }
  val downloadedIds = remember(snap.downloadedNotes) { snap.downloadedNotes.map { it.noteId }.toSet() }
  val noteBookmarks = remember(snap.bookmarks) { snap.bookmarks.filter { it.itemType == BookmarkItemType.NOTE }.map { it.itemId }.toSet() }
  val videoBookmarks = remember(snap.bookmarks) { snap.bookmarks.filter { it.itemType == BookmarkItemType.VIDEO }.map { it.itemId }.toSet() }

  val matchedNotes = remember(snap.notes, query) {
    if (query.isBlank()) snap.notes else snap.notes.filter {
      it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
    }
  }
  val matchedVideos = remember(snap.videos, query) {
    if (query.isBlank()) snap.videos else snap.videos.filter {
      it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
    }
  }
  val matchedChapters = remember(snap.chapters, query) {
    if (query.isBlank()) emptyList() else snap.chapters.filter {
      it.title.contains(query, ignoreCase = true)
    }
  }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Search NextGen", onBackClick = onBack) },
    ) { padding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search notes, videos or chapters...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalPurple) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().background(PureWhite, RoundedCornerShape(16.dp)),
            colors = studyFieldColors(),
          )
        }
        if (matchedChapters.isNotEmpty()) {
          item { Text("Chapters", style = MaterialTheme.typography.titleMedium, color = DarkNavy) }
          items(matchedChapters, key = { "sc_${it.id}" }) { ch ->
            Surface(
              modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp)).clickable { onOpenChapter(ch) },
              shape = RoundedCornerShape(16.dp),
              color = PureWhite,
            ) {
              Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = RoyalPurple)
                Spacer(Modifier.width(10.dp))
                Text("Ch ${ch.chapterNumber}: ${ch.title}", style = MaterialTheme.typography.titleSmall, color = DarkNavy)
              }
            }
          }
        }
        if (matchedNotes.isNotEmpty()) {
          item { Text("Notes (${matchedNotes.size})", style = MaterialTheme.typography.titleMedium, color = DarkNavy) }
          items(matchedNotes, key = { "sn_${it.id}" }) { note ->
            val sub = subjectMap[note.subjectId]?.name ?: "Subject"
            val cls = classMap[note.classId]?.name ?: "Class"
            StudentNoteCard(
              note = note,
              subjectName = sub,
              chapterLabel = "",
              isBookmarked = noteBookmarks.contains(note.id),
              isDownloaded = downloadedIds.contains(note.id),
              isDownloading = uiState.downloadingNoteIds.contains(note.id),
              onOpen = { onOpenNote(note) },
              onDownload = { onDownloadNote(note, sub, cls) },
              onToggleBookmark = { onToggleBookmark(BookmarkItemType.NOTE, note.id) },
            )
          }
        }
        if (matchedVideos.isNotEmpty()) {
          item { Text("Videos (${matchedVideos.size})", style = MaterialTheme.typography.titleMedium, color = DarkNavy) }
          items(matchedVideos, key = { "sv_${it.id}" }) { video ->
            StudentVideoCard(
              video = video,
              subjectName = subjectMap[video.subjectId]?.name ?: "Subject",
              chapterLabel = "",
              isBookmarked = videoBookmarks.contains(video.id),
              onOpen = { onOpenVideo(video) },
              onToggleBookmark = { onToggleBookmark(BookmarkItemType.VIDEO, video.id) },
            )
          }
        }
        if (matchedChapters.isEmpty() && matchedNotes.isEmpty() && matchedVideos.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Search,
              title = "No matching content",
              message = "Try searching another keyword or browse by subject.",
            )
          }
        }
      }
    }
  }
}

@Composable
fun StudentNoteCard(
  note: StudyNote,
  subjectName: String,
  chapterLabel: String,
  isBookmarked: Boolean,
  isDownloaded: Boolean,
  isDownloading: Boolean,
  onOpen: () -> Unit,
  onDownload: () -> Unit,
  onToggleBookmark: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)).clickable(onClick = onOpen),
    shape = RoundedCornerShape(18.dp),
    color = PureWhite,
  ) {
    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(BlueTileGradient),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Description, contentDescription = null, tint = PureWhite, modifier = Modifier.size(26.dp))
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(note.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (chapterLabel.isNotBlank()) {
          Text(chapterLabel, style = MaterialTheme.typography.bodySmall, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          BadgePill(text = subjectName, bg = SoftLavender, fg = RoyalPurple)
          Text("${formatFileSize(note.fileSizeBytes)} • ${formatDateShort(note.createdAtMillis)}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        }
      }
      IconButton(onClick = onToggleBookmark) {
        Icon(
          imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
          contentDescription = "Bookmark",
          tint = if (isBookmarked) RoyalPurple else MutedSlate,
        )
      }
      IconButton(onClick = onDownload, enabled = !isDownloading) {
        when {
          isDownloading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = RoyalPurple)
          isDownloaded -> Icon(Icons.Rounded.DownloadDone, contentDescription = "Downloaded", tint = EmeraldGreen)
          else -> Icon(Icons.Rounded.Download, contentDescription = "Download PDF", tint = RoyalPurple)
        }
      }
    }
  }
}

@Composable
fun StudentVideoCard(
  video: StudyVideo,
  subjectName: String,
  chapterLabel: String,
  isBookmarked: Boolean,
  onOpen: () -> Unit,
  onToggleBookmark: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)).clickable(onClick = onOpen),
    shape = RoundedCornerShape(18.dp),
    color = PureWhite,
  ) {
    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier.size(width = 98.dp, height = 62.dp).clip(RoundedCornerShape(12.dp)).background(DarkNavy),
        contentAlignment = Alignment.Center,
      ) {
        AsyncImage(
          model = video.thumbnailUrl,
          contentDescription = video.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xCC0F172A)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(video.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (chapterLabel.isNotBlank()) {
          Text(chapterLabel, style = MaterialTheme.typography.bodySmall, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          BadgePill(text = subjectName, bg = SoftMint, fg = EmeraldGreen)
          if (video.durationText.isNotBlank()) {
            Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = SlateText)
          }
        }
      }
      IconButton(onClick = onToggleBookmark) {
        Icon(
          imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
          contentDescription = "Bookmark",
          tint = if (isBookmarked) RoyalPurple else MutedSlate,
        )
      }
    }
  }
}
