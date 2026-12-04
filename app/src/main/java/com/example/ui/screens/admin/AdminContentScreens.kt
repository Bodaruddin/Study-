package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.PickedPdfFile
import com.example.data.model.Chapter
import com.example.data.model.StudyClass
import com.example.data.model.StudyNote
import com.example.data.model.StudyQuestion
import com.example.data.model.StudyVideo
import com.example.data.model.Subject
import com.example.data.model.YouTubeMetadata
import com.example.data.remote.YouTubeHelper
import com.example.data.repository.formatDateShort
import com.example.data.repository.formatFileSize
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientButton
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.screens.auth.studyFieldColors
import com.example.ui.theme.BlueTileGradient
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GreenTileGradient
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftMint
import com.example.ui.viewmodel.StudyHubUiState
import kotlinx.coroutines.launch

@Composable
fun UploadNoteScreen(
  uiState: StudyHubUiState,
  existingNote: StudyNote? = null,
  onBack: () -> Unit,
  onReadPickedPdf: suspend (Uri) -> Result<PickedPdfFile>,
  onQuickCreateClass: (name: String, onDone: () -> Unit) -> Unit,
  onQuickCreateSubject: (classId: String, name: String, onDone: () -> Unit) -> Unit,
  onQuickCreateChapter: (classId: String, subjectId: String, title: String, onDone: () -> Unit) -> Unit,
  onSaveNote: (
    existingNote: StudyNote?,
    classId: String,
    subjectId: String,
    chapterId: String,
    title: String,
    description: String,
    pickedPdf: PickedPdfFile?,
    isPublished: Boolean,
    onDone: () -> Unit,
  ) -> Unit,
) {
  val classes = uiState.snapshot.classes
  val subjects = uiState.snapshot.subjects
  val chapters = uiState.snapshot.chapters
  val scope = rememberCoroutineScope()

  var selectedClassId by remember { mutableStateOf(existingNote?.classId ?: classes.firstOrNull()?.id.orEmpty()) }
  LaunchedEffect(classes) {
    if (selectedClassId.isBlank() || classes.none { it.id == selectedClassId }) {
      selectedClassId = classes.firstOrNull()?.id.orEmpty()
    }
  }

  val classSubjects = remember(subjects, selectedClassId) { subjects.filter { it.classId == selectedClassId } }
  var selectedSubjectId by remember(selectedClassId) {
    mutableStateOf(
      existingNote?.subjectId?.takeIf { id -> classSubjects.any { it.id == id } }
        ?: classSubjects.firstOrNull()?.id.orEmpty()
    )
  }
  LaunchedEffect(classSubjects) {
    if (selectedSubjectId.isBlank() || classSubjects.none { it.id == selectedSubjectId }) {
      selectedSubjectId = classSubjects.firstOrNull()?.id.orEmpty()
    }
  }

  val subjectChapters = remember(chapters, selectedSubjectId) { chapters.filter { it.subjectId == selectedSubjectId } }
  var selectedChapterId by remember(selectedSubjectId) {
    mutableStateOf(
      existingNote?.chapterId?.takeIf { id -> subjectChapters.any { it.id == id } }
        ?: subjectChapters.firstOrNull()?.id.orEmpty()
    )
  }
  LaunchedEffect(subjectChapters) {
    if (selectedChapterId.isBlank() || subjectChapters.none { it.id == selectedChapterId }) {
      selectedChapterId = subjectChapters.firstOrNull()?.id.orEmpty()
    }
  }

  var title by remember { mutableStateOf(existingNote?.title.orEmpty()) }
  var description by remember { mutableStateOf(existingNote?.description.orEmpty()) }
  var isPublished by remember { mutableStateOf(existingNote?.isPublished ?: true) }
  var pickedPdf by remember { mutableStateOf<PickedPdfFile?>(null) }
  var pickError by remember { mutableStateOf<String?>(null) }

  val pdfPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val res = onReadPickedPdf(uri)
          res.fold(
            onSuccess = {
              pickedPdf = it
              pickError = null
              if (title.isBlank()) title = it.fileName.removeSuffix(".pdf")
            },
            onFailure = { pickError = it.localizedMessage ?: "Failed to read PDF" },
          )
        }
      }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SubScreenTopBar(
          title = if (existingNote == null) "Upload PDF Notes" else "Edit PDF Note",
          onBackClick = onBack,
        )
      },
    ) { padding ->
      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(22.dp)),
          shape = RoundedCornerShape(22.dp),
          color = PureWhite,
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CurriculumSelectorGroup(
              classes = classes,
              subjects = classSubjects,
              chapters = subjectChapters,
              selectedClassId = selectedClassId,
              selectedSubjectId = selectedSubjectId,
              selectedChapterId = selectedChapterId,
              isBusy = uiState.isBusy,
              onSelectClass = { selectedClassId = it },
              onSelectSubject = { selectedSubjectId = it },
              onSelectChapter = { selectedChapterId = it },
              onQuickCreateClass = onQuickCreateClass,
              onQuickCreateSubject = onQuickCreateSubject,
              onQuickCreateChapter = onQuickCreateChapter,
            )

            OutlinedTextField(
              value = title,
              onValueChange = { title = it },
              label = { Text("Note Title") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
              colors = studyFieldColors(),
            )

            OutlinedTextField(
              value = description,
              onValueChange = { description = it },
              label = { Text("Description") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth(),
              colors = studyFieldColors(),
            )

            // PDF File Picker Card
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(SoftLavender.copy(alpha = 0.5f))
                  .border(1.5.dp, RoyalPurple.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                  .clickable { pdfPickerLauncher.launch(arrayOf("application/pdf")) }
                  .padding(16.dp)
                  .testTag("pick_pdf_button")
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(BlueTileGradient),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = PureWhite)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      pickedPdf?.fileName
                        ?: if (existingNote != null) "Current PDF (${formatFileSize(existingNote.fileSizeBytes)})"
                        else "Tap to Select PDF File",
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkNavy,
                  )
                  Text(
                    text =
                      pickedPdf?.let { "Size: ${formatFileSize(it.fileSizeBytes)} • Ready to upload" }
                        ?: "Supports standard PDF documents",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate,
                  )
                }
              }
            }

            if (!pickError.isNullOrBlank()) {
              Text(pickError!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Publish to Students", style = MaterialTheme.typography.bodyMedium, color = DarkNavy)
              Switch(checked = isPublished, onCheckedChange = { isPublished = it })
            }

            GradientButton(
              text = if (existingNote == null) "Upload PDF Note" else "Save Changes",
              isLoading = uiState.isBusy,
              onClick = {
                onSaveNote(
                  existingNote,
                  selectedClassId,
                  selectedSubjectId,
                  selectedChapterId,
                  title,
                  description,
                  pickedPdf,
                  isPublished,
                  onBack,
                )
              },
              modifier = Modifier.fillMaxWidth().testTag("submit_note_button"),
              gradient = BlueTileGradient,
            )
          }
        }
      }
    }
  }
}

@Composable
fun AddVideoScreen(
  uiState: StudyHubUiState,
  existingVideo: StudyVideo? = null,
  onBack: () -> Unit,
  onFetchYouTubeMetadata: suspend (String) -> Result<YouTubeMetadata>,
  onQuickCreateClass: (name: String, onDone: () -> Unit) -> Unit,
  onQuickCreateSubject: (classId: String, name: String, onDone: () -> Unit) -> Unit,
  onQuickCreateChapter: (classId: String, subjectId: String, title: String, onDone: () -> Unit) -> Unit,
  onSaveVideo: (
    existingVideo: StudyVideo?,
    classId: String,
    subjectId: String,
    chapterId: String,
    title: String,
    description: String,
    youtubeUrl: String,
    durationText: String,
    isPublished: Boolean,
    onDone: () -> Unit,
  ) -> Unit,
) {
  val classes = uiState.snapshot.classes
  val subjects = uiState.snapshot.subjects
  val chapters = uiState.snapshot.chapters
  val scope = rememberCoroutineScope()

  var selectedClassId by remember { mutableStateOf(existingVideo?.classId ?: classes.firstOrNull()?.id.orEmpty()) }
  LaunchedEffect(classes) {
    if (selectedClassId.isBlank() || classes.none { it.id == selectedClassId }) {
      selectedClassId = classes.firstOrNull()?.id.orEmpty()
    }
  }

  val classSubjects = remember(subjects, selectedClassId) { subjects.filter { it.classId == selectedClassId } }
  var selectedSubjectId by remember(selectedClassId) {
    mutableStateOf(
      existingVideo?.subjectId?.takeIf { id -> classSubjects.any { it.id == id } }
        ?: classSubjects.firstOrNull()?.id.orEmpty()
    )
  }
  LaunchedEffect(classSubjects) {
    if (selectedSubjectId.isBlank() || classSubjects.none { it.id == selectedSubjectId }) {
      selectedSubjectId = classSubjects.firstOrNull()?.id.orEmpty()
    }
  }

  val subjectChapters = remember(chapters, selectedSubjectId) { chapters.filter { it.subjectId == selectedSubjectId } }
  var selectedChapterId by remember(selectedSubjectId) {
    mutableStateOf(
      existingVideo?.chapterId?.takeIf { id -> subjectChapters.any { it.id == id } }
        ?: subjectChapters.firstOrNull()?.id.orEmpty()
    )
  }
  LaunchedEffect(subjectChapters) {
    if (selectedChapterId.isBlank() || subjectChapters.none { it.id == selectedChapterId }) {
      selectedChapterId = subjectChapters.firstOrNull()?.id.orEmpty()
    }
  }

  var youtubeUrl by remember { mutableStateOf(existingVideo?.youtubeUrl.orEmpty()) }
  var title by remember { mutableStateOf(existingVideo?.title.orEmpty()) }
  var description by remember { mutableStateOf(existingVideo?.description.orEmpty()) }
  var durationText by remember { mutableStateOf(existingVideo?.durationText.orEmpty()) }
  var isPublished by remember { mutableStateOf(existingVideo?.isPublished ?: true) }
  var fetchedThumb by remember { mutableStateOf(existingVideo?.thumbnailUrl.orEmpty()) }
  var isFetchingMeta by remember { mutableStateOf(false) }
  var metaError by remember { mutableStateOf<String?>(null) }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SubScreenTopBar(
          title = if (existingVideo == null) "Add YouTube Video" else "Edit Video",
          onBackClick = onBack,
        )
      },
    ) { padding ->
      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(22.dp)),
          shape = RoundedCornerShape(22.dp),
          color = PureWhite,
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
              value = youtubeUrl,
              onValueChange = { raw ->
                youtubeUrl = raw
                metaError = null
                YouTubeHelper.extractVideoId(raw)?.let { id ->
                  fetchedThumb = YouTubeHelper.thumbnailUrlForId(id)
                }
              },
              label = { Text("YouTube Video URL") },
              placeholder = { Text("https://youtu.be/... or youtube.com/watch?v=...") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("youtube_url_input"),
              colors = studyFieldColors(),
            )

            OutlinedButton(
              onClick = {
                scope.launch {
                  isFetchingMeta = true
                  metaError = null
                  val res = onFetchYouTubeMetadata(youtubeUrl)
                  isFetchingMeta = false
                  res.fold(
                    onSuccess = { meta ->
                      fetchedThumb = meta.thumbnailUrl
                      if (title.isBlank() && meta.title.isNotBlank()) title = meta.title
                      if (description.isBlank() && meta.authorName.isNotBlank()) {
                        description = "Channel: ${meta.authorName}"
                      }
                    },
                    onFailure = { metaError = it.localizedMessage ?: "Invalid YouTube URL" },
                  )
                }
              },
              enabled = !isFetchingMeta && youtubeUrl.isNotBlank(),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RoyalPurple)
              Spacer(Modifier.width(8.dp))
              Text(if (isFetchingMeta) "Retrieving Video Info..." else "Fetch Video Thumbnail & Title")
            }

            if (!metaError.isNullOrBlank()) {
              Text(metaError!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
            }

            if (fetchedThumb.isNotBlank()) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0F172A))
              ) {
                AsyncImage(
                  model = fetchedThumb,
                  contentDescription = "YouTube Thumbnail",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }

            CurriculumSelectorGroup(
              classes = classes,
              subjects = classSubjects,
              chapters = subjectChapters,
              selectedClassId = selectedClassId,
              selectedSubjectId = selectedSubjectId,
              selectedChapterId = selectedChapterId,
              isBusy = uiState.isBusy,
              onSelectClass = { selectedClassId = it },
              onSelectSubject = { selectedSubjectId = it },
              onSelectChapter = { selectedChapterId = it },
              onQuickCreateClass = onQuickCreateClass,
              onQuickCreateSubject = onQuickCreateSubject,
              onQuickCreateChapter = onQuickCreateChapter,
            )

            OutlinedTextField(
              value = title,
              onValueChange = { title = it },
              label = { Text("Video Title") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("video_title_input"),
              colors = studyFieldColors(),
            )

            OutlinedTextField(
              value = durationText,
              onValueChange = { durationText = it },
              label = { Text("Duration (e.g. 15 min)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
              colors = studyFieldColors(),
            )

            OutlinedTextField(
              value = description,
              onValueChange = { description = it },
              label = { Text("Description") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth(),
              colors = studyFieldColors(),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Publish to Students", style = MaterialTheme.typography.bodyMedium, color = DarkNavy)
              Switch(checked = isPublished, onCheckedChange = { isPublished = it })
            }

            GradientButton(
              text = if (existingVideo == null) "Save YouTube Video" else "Update Video",
              isLoading = uiState.isBusy,
              onClick = {
                onSaveVideo(
                  existingVideo,
                  selectedClassId,
                  selectedSubjectId,
                  selectedChapterId,
                  title,
                  description,
                  youtubeUrl,
                  durationText,
                  isPublished,
                  onBack,
                )
              },
              modifier = Modifier.fillMaxWidth().testTag("submit_video_button"),
              gradient = GreenTileGradient,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurriculumSelectorGroup(
  classes: List<StudyClass>,
  subjects: List<Subject>,
  chapters: List<Chapter>,
  selectedClassId: String,
  selectedSubjectId: String,
  selectedChapterId: String,
  isBusy: Boolean,
  onSelectClass: (String) -> Unit,
  onSelectSubject: (String) -> Unit,
  onSelectChapter: (String) -> Unit,
  onQuickCreateClass: (name: String, onDone: () -> Unit) -> Unit,
  onQuickCreateSubject: (classId: String, name: String, onDone: () -> Unit) -> Unit,
  onQuickCreateChapter: (classId: String, subjectId: String, title: String, onDone: () -> Unit) -> Unit,
) {
  var classOpen by remember { mutableStateOf(false) }
  var subjectOpen by remember { mutableStateOf(false) }
  var chapterOpen by remember { mutableStateOf(false) }

  var showAddClassDialog by remember { mutableStateOf(false) }
  var showAddSubjectDialog by remember { mutableStateOf(false) }
  var showAddChapterDialog by remember { mutableStateOf(false) }

  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    ExposedDropdownMenuBox(
      expanded = classOpen,
      onExpandedChange = { classOpen = !classOpen },
      modifier = Modifier.weight(1f),
    ) {
      OutlinedTextField(
        value = classes.firstOrNull { it.id == selectedClassId }?.name ?: "No Class (Tap + to add)",
        onValueChange = {},
        readOnly = true,
        label = { Text("Class") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classOpen) },
        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
      )
      ExposedDropdownMenu(expanded = classOpen, onDismissRequest = { classOpen = false }) {
        classes.forEach { c ->
          DropdownMenuItem(text = { Text(c.name) }, onClick = { onSelectClass(c.id); classOpen = false })
        }
      }
    }
    IconButton(
      onClick = { showAddClassDialog = true },
      modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(SoftLavender),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Quick add class", tint = RoyalPurple)
    }
  }

  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    ExposedDropdownMenuBox(
      expanded = subjectOpen,
      onExpandedChange = { subjectOpen = !subjectOpen },
      modifier = Modifier.weight(1f),
    ) {
      OutlinedTextField(
        value = subjects.firstOrNull { it.id == selectedSubjectId }?.name ?: "No Subject (Tap + to add)",
        onValueChange = {},
        readOnly = true,
        label = { Text("Subject") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectOpen) },
        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
      )
      ExposedDropdownMenu(expanded = subjectOpen, onDismissRequest = { subjectOpen = false }) {
        subjects.forEach { s ->
          DropdownMenuItem(text = { Text(s.name) }, onClick = { onSelectSubject(s.id); subjectOpen = false })
        }
      }
    }
    IconButton(
      onClick = { if (selectedClassId.isNotBlank()) showAddSubjectDialog = true else showAddClassDialog = true },
      modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(SoftLavender),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Quick add subject", tint = RoyalPurple)
    }
  }

  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    ExposedDropdownMenuBox(
      expanded = chapterOpen,
      onExpandedChange = { chapterOpen = !chapterOpen },
      modifier = Modifier.weight(1f),
    ) {
      val ch = chapters.firstOrNull { it.id == selectedChapterId }
      OutlinedTextField(
        value = if (ch != null) "Ch ${ch.chapterNumber}: ${ch.title}" else "No Chapter (Tap + to add)",
        onValueChange = {},
        readOnly = true,
        label = { Text("Chapter") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = chapterOpen) },
        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
      )
      ExposedDropdownMenu(expanded = chapterOpen, onDismissRequest = { chapterOpen = false }) {
        chapters.forEach { c ->
          DropdownMenuItem(
            text = { Text("Ch ${c.chapterNumber}: ${c.title}") },
            onClick = { onSelectChapter(c.id); chapterOpen = false },
          )
        }
      }
    }
    IconButton(
      onClick = {
        when {
          selectedClassId.isBlank() -> showAddClassDialog = true
          selectedSubjectId.isBlank() -> showAddSubjectDialog = true
          else -> showAddChapterDialog = true
        }
      },
      modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(SoftLavender),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Quick add chapter", tint = RoyalPurple)
    }
  }

  if (showAddClassDialog) {
    QuickInputDialog(
      title = "Quick Add Class",
      label = "Class Name (e.g. Class 10)",
      isBusy = isBusy,
      onSave = { value ->
        onQuickCreateClass(value) { showAddClassDialog = false }
      },
      onDismiss = { showAddClassDialog = false },
    )
  }

  if (showAddSubjectDialog) {
    QuickInputDialog(
      title = "Quick Add Subject",
      label = "Subject Name (e.g. Mathematics)",
      isBusy = isBusy,
      onSave = { value ->
        onQuickCreateSubject(selectedClassId, value) { showAddSubjectDialog = false }
      },
      onDismiss = { showAddSubjectDialog = false },
    )
  }

  if (showAddChapterDialog) {
    QuickInputDialog(
      title = "Quick Add Chapter",
      label = "Chapter Title (e.g. Chapter 1: Basics)",
      isBusy = isBusy,
      onSave = { value ->
        onQuickCreateChapter(selectedClassId, selectedSubjectId, value) { showAddChapterDialog = false }
      },
      onDismiss = { showAddChapterDialog = false },
    )
  }
}

@Composable
private fun QuickInputDialog(
  title: String,
  label: String,
  isBusy: Boolean,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var value by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = { Text(title) },
    text = {
      OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        enabled = !isBusy,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      Button(
        onClick = { if (value.isNotBlank()) onSave(value.trim()) },
        enabled = !isBusy && value.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PureWhite)
          Spacer(Modifier.width(8.dp))
          Text("Creating...", color = PureWhite)
        } else {
          Text("Create", color = PureWhite)
        }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") } },
  )
}

@Composable
fun ManageContentScreen(
  uiState: StudyHubUiState,
  initialTab: Int = 0,
  onBack: () -> Unit,
  onAddNote: () -> Unit,
  onEditNote: (StudyNote) -> Unit,
  onDeleteNote: (StudyNote) -> Unit,
  onAddVideo: () -> Unit,
  onEditVideo: (StudyVideo) -> Unit,
  onDeleteVideo: (String) -> Unit,
  onAddQuestion: () -> Unit,
  onEditQuestion: (StudyQuestion) -> Unit,
  onDeleteQuestion: (String) -> Unit,
) {
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
  var searchQuery by remember { mutableStateOf("") }
  var deletingNote by remember { mutableStateOf<StudyNote?>(null) }
  var deletingVideo by remember { mutableStateOf<StudyVideo?>(null) }
  var deletingQuestion by remember { mutableStateOf<StudyQuestion?>(null) }

  val subjectMap = remember(uiState.snapshot.subjects) { uiState.snapshot.subjects.associateBy { it.id } }
  val classMap = remember(uiState.snapshot.classes) { uiState.snapshot.classes.associateBy { it.id } }

  val notes =
    remember(uiState.snapshot.notes, searchQuery) {
      uiState.snapshot.notes.filter {
        searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true)
      }
    }
  val videos =
    remember(uiState.snapshot.videos, searchQuery) {
      uiState.snapshot.videos.filter {
        searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true)
      }
    }
  val questions =
    remember(uiState.snapshot.questions, searchQuery) {
      uiState.snapshot.questions.filter {
        searchQuery.isBlank() || it.questionText.contains(searchQuery, ignoreCase = true)
      }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Manage Content", onBackClick = onBack) },
      floatingActionButton = {
        FloatingActionButton(
          onClick = {
            if (!uiState.isBusy) {
              when (selectedTab) {
                0 -> onAddNote()
                1 -> onAddVideo()
                else -> onAddQuestion()
              }
            }
          },
          containerColor = RoyalPurple,
          contentColor = PureWhite,
          modifier = Modifier.testTag("manage_content_add_fab"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription =
              when (selectedTab) {
                0 -> "Upload Note"
                1 -> "Add YouTube Video"
                else -> "Upload Question"
              },
          )
        }
      },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        if (uiState.isBusy) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = RoyalPurple)
        }
        TabRow(selectedTabIndex = selectedTab, containerColor = PureWhite, contentColor = RoyalPurple) {
          Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Notes (${notes.size})") })
          Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Videos (${videos.size})") })
          Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Questions (${questions.size})") })
        }

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search uploaded content...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalPurple) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().padding(16.dp).background(PureWhite, RoundedCornerShape(16.dp)),
          colors = studyFieldColors(),
        )

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (selectedTab == 0) {
            if (notes.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Rounded.Description,
                  title = "No PDF notes",
                  message = "Upload PDF study materials organized by class, subject, and chapter.",
                  actionLabel = "Upload Notes",
                  onAction = onAddNote,
                )
              }
            } else {
              items(notes, key = { it.id }) { note ->
                Surface(
                  modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)),
                  shape = RoundedCornerShape(18.dp),
                  color = PureWhite,
                ) {
                  Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(BlueTileGradient),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(Icons.Rounded.Description, contentDescription = null, tint = PureWhite)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(note.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                      Text(
                        "${subjectMap[note.subjectId]?.name ?: ""} • ${classMap[note.classId]?.name ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalPurple,
                      )
                      Text(
                        "${formatFileSize(note.fileSizeBytes)} • ${formatDateShort(note.createdAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                      )
                    }
                    BadgePill(
                      text = if (note.isPublished) "Published" else "Draft",
                      bg = if (note.isPublished) SoftMint else Color(0xFFF1F5F9),
                      fg = if (note.isPublished) EmeraldGreen else MutedSlate,
                    )
                    IconButton(onClick = { onEditNote(note) }, enabled = !uiState.isBusy) {
                      Icon(Icons.Rounded.Edit, contentDescription = "Edit note", tint = ElectricBlue)
                    }
                    IconButton(onClick = { deletingNote = note }, enabled = !uiState.isBusy) {
                      Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = DangerRed)
                    }
                  }
                }
              }
            }
          } else if (selectedTab == 1) {
            if (videos.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Rounded.PlayCircle,
                  title = "No videos yet",
                  message = "Add YouTube lesson links with automatic thumbnail preview.",
                  actionLabel = "Add Video",
                  onAction = onAddVideo,
                )
              }
            } else {
              items(videos, key = { it.id }) { video ->
                Surface(
                  modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)),
                  shape = RoundedCornerShape(18.dp),
                  color = PureWhite,
                ) {
                  Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                      model = video.thumbnailUrl,
                      contentDescription = video.title,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(width = 88.dp, height = 56.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(video.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                      Text(
                        "${subjectMap[video.subjectId]?.name ?: ""} • ${video.durationText.ifBlank { "YouTube" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalPurple,
                      )
                    }
                    IconButton(onClick = { onEditVideo(video) }, enabled = !uiState.isBusy) {
                      Icon(Icons.Rounded.Edit, contentDescription = "Edit video", tint = ElectricBlue)
                    }
                    IconButton(onClick = { deletingVideo = video }, enabled = !uiState.isBusy) {
                      Icon(Icons.Rounded.Delete, contentDescription = "Delete video", tint = DangerRed)
                    }
                  }
                }
              }
            }
          } else {
            if (questions.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.AutoMirrored.Rounded.Help,
                  title = "No questions yet",
                  message = "Upload practice MCQs and short Q&A items for students.",
                  actionLabel = "Upload Question",
                  onAction = onAddQuestion,
                )
              }
            } else {
              items(questions, key = { it.id }) { q ->
                Surface(
                  modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)),
                  shape = RoundedCornerShape(18.dp),
                  color = PureWhite,
                ) {
                  Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(SoftLavender),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(Icons.AutoMirrored.Rounded.Help, contentDescription = null, tint = RoyalPurple)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(q.questionText, style = MaterialTheme.typography.titleSmall, color = DarkNavy, maxLines = 2)
                      Text(
                        "${subjectMap[q.subjectId]?.name ?: ""} • ${classMap[q.classId]?.name ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalPurple,
                      )
                      Text(
                        text =
                          buildString {
                            append(q.category.shortLabel)
                            append(" • ")
                            append(
                              when {
                                q.hasPdf -> "PDF (${formatFileSize(q.fileSizeBytes)})"
                                q.options.isNotEmpty() -> "MCQ (${q.options.size} options)"
                                else -> "Short Q&A"
                              }
                            )
                          },
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                      )
                    }
                    BadgePill(
                      text = if (q.isPublished) "Published" else "Draft",
                      bg = if (q.isPublished) SoftMint else Color(0xFFF1F5F9),
                      fg = if (q.isPublished) EmeraldGreen else MutedSlate,
                    )
                    IconButton(onClick = { onEditQuestion(q) }, enabled = !uiState.isBusy) {
                      Icon(Icons.Rounded.Edit, contentDescription = "Edit question", tint = ElectricBlue)
                    }
                    IconButton(onClick = { deletingQuestion = q }, enabled = !uiState.isBusy) {
                      Icon(Icons.Rounded.Delete, contentDescription = "Delete question", tint = DangerRed)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  deletingNote?.let { n ->
    ConfirmDeleteDialog(
      title = "Delete Note",
      message = "Delete \"${n.title}\"?",
      isBusy = uiState.isBusy,
      onConfirm = { onDeleteNote(n); deletingNote = null },
      onDismiss = { deletingNote = null },
    )
  }
  deletingVideo?.let { v ->
    ConfirmDeleteDialog(
      title = "Delete Video",
      message = "Delete \"${v.title}\"?",
      isBusy = uiState.isBusy,
      onConfirm = { onDeleteVideo(v.id); deletingVideo = null },
      onDismiss = { deletingVideo = null },
    )
  }
  deletingQuestion?.let { q ->
    ConfirmDeleteDialog(
      title = "Delete Question",
      message = "Delete this question permanently?",
      isBusy = uiState.isBusy,
      onConfirm = { onDeleteQuestion(q.id); deletingQuestion = null },
      onDismiss = { deletingQuestion = null },
    )
  }
}
