package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PickedPdfFile
import com.example.data.model.QuestionCategory
import com.example.data.model.StudyQuestion
import com.example.data.repository.formatFileSize
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientButton
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.screens.auth.studyFieldColors
import com.example.ui.theme.BlueTileGradient
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftMint
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.StudyHubUiState
import kotlinx.coroutines.launch

@Composable
fun AdminQuestionsScreen(
  uiState: StudyHubUiState,
  openAddInitially: Boolean = false,
  initialEditQuestion: StudyQuestion? = null,
  onBack: () -> Unit,
  onReadPickedPdf: suspend (Uri) -> Result<PickedPdfFile>,
  onSaveQuestion: (
    existingQuestion: StudyQuestion?,
    classId: String,
    subjectId: String,
    chapterId: String,
    category: QuestionCategory,
    questionText: String,
    answerText: String,
    options: List<String>,
    correctOptionIndex: Int?,
    pickedPdf: PickedPdfFile?,
    isPublished: Boolean,
    onDone: () -> Unit,
  ) -> Unit,
  onDeleteQuestion: (String) -> Unit,
) {
  val snapshot = uiState.snapshot
  val classMap = remember(snapshot.classes) { snapshot.classes.associateBy { it.id } }
  val subjectMap = remember(snapshot.subjects) { snapshot.subjects.associateBy { it.id } }
  val chapterMap = remember(snapshot.chapters) { snapshot.chapters.associateBy { it.id } }

  var selectedFilter by remember { mutableStateOf<QuestionCategory?>(null) }
  var showEditor by remember(openAddInitially, initialEditQuestion) {
    mutableStateOf(openAddInitially || initialEditQuestion != null)
  }
  var editingQuestion by remember(initialEditQuestion) { mutableStateOf(initialEditQuestion) }
  var deletingQuestion by remember { mutableStateOf<StudyQuestion?>(null) }

  val filteredQuestions =
    remember(snapshot.questions, selectedFilter) {
      snapshot.questions.filter { q ->
        when (selectedFilter) {
          null -> true
          QuestionCategory.PDF -> q.category == QuestionCategory.PDF || q.hasPdf
          else -> q.category == selectedFilter
        }
      }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Manage Questions", onBackClick = onBack) },
      floatingActionButton = {
        FloatingActionButton(
          onClick = {
            if (!uiState.isBusy) {
              editingQuestion = null
              showEditor = true
            }
          },
          containerColor = RoyalPurple,
          contentColor = PureWhite,
          modifier = Modifier.testTag("add_question_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Add Question")
        }
      },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        if (uiState.isBusy) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = RoyalPurple)
        }

        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = selectedFilter == null,
              onClick = { selectedFilter = null },
              label = { Text("All (${snapshot.questions.size})") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = RoyalPurple,
                  selectedLabelColor = PureWhite,
                ),
            )
          }
          items(QuestionCategory.entries) { cat ->
            val count =
              if (cat == QuestionCategory.PDF) {
                snapshot.questions.count { it.category == QuestionCategory.PDF || it.hasPdf }
              } else {
                snapshot.questions.count { it.category == cat }
              }
            FilterChip(
              selected = selectedFilter == cat,
              onClick = { selectedFilter = cat },
              label = { Text("${cat.shortLabel} ($count)") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = RoyalPurple,
                  selectedLabelColor = PureWhite,
                ),
            )
          }
        }

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (filteredQuestions.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.AutoMirrored.Rounded.Help,
                title = "No questions yet",
                message = "Upload PDF question papers, previous year questions, or important chapter Q&A for students.",
                actionLabel = "Add Question",
                onAction = {
                  if (!uiState.isBusy) {
                    editingQuestion = null
                    showEditor = true
                  }
                },
              )
            }
          } else {
            items(filteredQuestions, key = { it.id }) { q ->
              val isPdf = q.hasPdf || q.category == QuestionCategory.PDF
              val catBg =
                when (q.category) {
                  QuestionCategory.PDF -> Color(0xFFDBEAFE)
                  QuestionCategory.PREVIOUS -> Color(0xFFFEF3C7)
                  QuestionCategory.IMPORTANT -> SoftLavender
                }
              val catFg =
                when (q.category) {
                  QuestionCategory.PDF -> ElectricBlue
                  QuestionCategory.PREVIOUS -> WarmOrange
                  QuestionCategory.IMPORTANT -> RoyalPurple
                }
              val catIcon =
                when {
                  isPdf -> Icons.Rounded.Description
                  q.category == QuestionCategory.PREVIOUS -> Icons.Rounded.History
                  else -> Icons.AutoMirrored.Rounded.Help
                }

              Surface(
                modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(catBg),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(catIcon, contentDescription = null, tint = catFg)
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = q.questionText,
                      style = MaterialTheme.typography.titleSmall,
                      color = DarkNavy,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    val meta =
                      listOfNotNull(
                        classMap[q.classId]?.name,
                        subjectMap[q.subjectId]?.name,
                        chapterMap[q.chapterId]?.title,
                      ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                      Text(meta, style = MaterialTheme.typography.bodySmall, color = RoyalPurple, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      BadgePill(text = q.category.shortLabel, bg = catBg, fg = catFg)
                      BadgePill(
                        text = if (q.isPublished) "Published" else "Draft",
                        bg = if (q.isPublished) SoftMint else Color(0xFFF1F5F9),
                        fg = if (q.isPublished) EmeraldGreen else MutedSlate,
                      )
                      Text(
                        text =
                          when {
                            q.hasPdf -> "PDF • ${formatFileSize(q.fileSizeBytes)}"
                            q.options.isNotEmpty() -> "MCQ (${q.options.size})"
                            else -> "Q&A"
                          },
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                      )
                    }
                  }
                  IconButton(
                    onClick = {
                      editingQuestion = q
                      showEditor = true
                    },
                    enabled = !uiState.isBusy,
                  ) {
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

  if (showEditor) {
    QuestionEditorDialog(
      uiState = uiState,
      existingQuestion = editingQuestion,
      onReadPickedPdf = onReadPickedPdf,
      onDismiss = { showEditor = false },
      onSave = { classId, subjectId, chapterId, category, qText, aText, opts, correctIdx, pickedPdf, published ->
        onSaveQuestion(
          editingQuestion,
          classId,
          subjectId,
          chapterId,
          category,
          qText,
          aText,
          opts,
          correctIdx,
          pickedPdf,
          published,
        ) {
          showEditor = false
        }
      },
    )
  }

  deletingQuestion?.let { q ->
    ConfirmDeleteDialog(
      title = "Delete Question",
      message = "Delete this question permanently?",
      isBusy = uiState.isBusy,
      onConfirm = {
        onDeleteQuestion(q.id)
        deletingQuestion = null
      },
      onDismiss = { deletingQuestion = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuestionEditorDialog(
  uiState: StudyHubUiState,
  existingQuestion: StudyQuestion?,
  onReadPickedPdf: suspend (Uri) -> Result<PickedPdfFile>,
  onDismiss: () -> Unit,
  onSave: (
    classId: String,
    subjectId: String,
    chapterId: String,
    category: QuestionCategory,
    questionText: String,
    answerText: String,
    options: List<String>,
    correctOptionIndex: Int?,
    pickedPdf: PickedPdfFile?,
    isPublished: Boolean,
  ) -> Unit,
) {
  val snapshot = uiState.snapshot
  val scope = rememberCoroutineScope()

  var selectedCategory by remember { mutableStateOf(existingQuestion?.category ?: QuestionCategory.IMPORTANT) }
  var selectedClassId by remember { mutableStateOf(existingQuestion?.classId ?: snapshot.classes.firstOrNull()?.id.orEmpty()) }
  val classSubjects = remember(selectedClassId, snapshot.subjects) {
    snapshot.subjects.filter { it.classId == selectedClassId }
  }
  var selectedSubjectId by remember {
    mutableStateOf(existingQuestion?.subjectId ?: classSubjects.firstOrNull()?.id.orEmpty())
  }
  LaunchedEffect(selectedClassId, classSubjects) {
    if (classSubjects.none { it.id == selectedSubjectId }) {
      selectedSubjectId = classSubjects.firstOrNull()?.id.orEmpty()
    }
  }
  val subjectChapters = remember(selectedSubjectId, snapshot.chapters) {
    snapshot.chapters.filter { it.subjectId == selectedSubjectId }
  }
  var selectedChapterId by remember {
    mutableStateOf(existingQuestion?.chapterId ?: subjectChapters.firstOrNull()?.id.orEmpty())
  }
  LaunchedEffect(selectedSubjectId, subjectChapters) {
    if (subjectChapters.none { it.id == selectedChapterId }) {
      selectedChapterId = subjectChapters.firstOrNull()?.id.orEmpty()
    }
  }

  var questionText by remember { mutableStateOf(existingQuestion?.questionText.orEmpty()) }
  var answerText by remember { mutableStateOf(existingQuestion?.answerText.orEmpty()) }
  var isMcq by remember { mutableStateOf(existingQuestion?.options?.isNotEmpty() == true) }
  var optA by remember { mutableStateOf(existingQuestion?.options?.getOrNull(0).orEmpty()) }
  var optB by remember { mutableStateOf(existingQuestion?.options?.getOrNull(1).orEmpty()) }
  var optC by remember { mutableStateOf(existingQuestion?.options?.getOrNull(2).orEmpty()) }
  var optD by remember { mutableStateOf(existingQuestion?.options?.getOrNull(3).orEmpty()) }
  var correctIndex by remember { mutableIntStateOf(existingQuestion?.correctOptionIndex ?: 0) }
  var isPublished by remember { mutableStateOf(existingQuestion?.isPublished ?: true) }
  var pickedPdf by remember { mutableStateOf<PickedPdfFile?>(null) }
  var pickError by remember { mutableStateOf<String?>(null) }

  val hasPdf = pickedPdf != null || (existingQuestion?.hasPdf == true)

  val pdfPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val res = onReadPickedPdf(uri)
          res.fold(
            onSuccess = { file ->
              pickedPdf = file
              pickError = null
              if (questionText.isBlank()) {
                questionText = file.fileName.removeSuffix(".pdf")
              }
            },
            onFailure = { err ->
              pickError = err.localizedMessage ?: "Failed to read PDF"
            },
          )
        }
      }
    }

  AlertDialog(
    onDismissRequest = { if (!uiState.isBusy) onDismiss() },
    title = {
      Text(if (existingQuestion == null) "Add Question" else "Edit Question", fontWeight = FontWeight.Bold, color = DarkNavy)
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Question Category", style = MaterialTheme.typography.labelLarge, color = DarkNavy)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          QuestionCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { if (!uiState.isBusy) selectedCategory = cat },
              label = { Text(cat.shortLabel) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = RoyalPurple,
                  selectedLabelColor = PureWhite,
                ),
              modifier = Modifier.testTag("question_category_${cat.raw}"),
            )
          }
        }

        QuestionPickerField(
          label = "Class",
          selectedText = snapshot.classes.firstOrNull { it.id == selectedClassId }?.name ?: "Select Class",
          options = snapshot.classes.map { it.id to it.name },
          onSelect = { selectedClassId = it },
        )
        QuestionPickerField(
          label = "Subject",
          selectedText = classSubjects.firstOrNull { it.id == selectedSubjectId }?.name ?: "Select Subject",
          options = classSubjects.map { it.id to it.name },
          onSelect = { selectedSubjectId = it },
        )
        QuestionPickerField(
          label = "Chapter",
          selectedText = subjectChapters.firstOrNull { it.id == selectedChapterId }?.title ?: "Select Chapter",
          options = subjectChapters.map { it.id to it.title },
          onSelect = { selectedChapterId = it },
        )

        // PDF File Picker Card (supports PDF Questions as well as PDFs for Previous/Important papers)
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(SoftLavender.copy(alpha = 0.55f))
              .border(1.5.dp, RoyalPurple.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
              .clickable(enabled = !uiState.isBusy) { pdfPickerLauncher.launch(arrayOf("application/pdf")) }
              .padding(14.dp)
              .testTag("pick_question_pdf_button"),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(BlueTileGradient),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = PureWhite)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  pickedPdf?.fileName
                    ?: if (existingQuestion?.hasPdf == true) {
                      "Current PDF (${formatFileSize(existingQuestion.fileSizeBytes)})"
                    } else if (selectedCategory == QuestionCategory.PDF) {
                      "Tap to Select Question PDF"
                    } else {
                      "Attach Question PDF (optional)"
                    },
                style = MaterialTheme.typography.titleSmall,
                color = DarkNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  pickedPdf?.let { "${formatFileSize(it.fileSizeBytes)} • Ready to upload" }
                    ?: "Upload PDF question paper or sheet",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate,
              )
            }
          }
        }

        if (!pickError.isNullOrBlank()) {
          Text(pickError!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
        }

        OutlinedTextField(
          value = questionText,
          onValueChange = { questionText = it },
          label = {
            Text(
              when {
                selectedCategory == QuestionCategory.PDF || hasPdf -> "Question Paper / PDF Title"
                selectedCategory == QuestionCategory.PREVIOUS -> "Previous Question / Exam Title"
                else -> "Question"
              }
            )
          },
          minLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("question_text_input"),
          colors = studyFieldColors(),
        )

        if (selectedCategory != QuestionCategory.PDF) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Multiple Choice (MCQ)", style = MaterialTheme.typography.bodyMedium, color = DarkNavy)
            Switch(checked = isMcq, onCheckedChange = { isMcq = it }, enabled = !uiState.isBusy)
          }

          if (isMcq) {
            listOf(
              0 to ("Option A" to optA),
              1 to ("Option B" to optB),
              2 to ("Option C" to optC),
              3 to ("Option D" to optD),
            ).forEach { (idx, pair) ->
              Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = correctIndex == idx, onClick = { correctIndex = idx })
                OutlinedTextField(
                  value = pair.second,
                  onValueChange = { v ->
                    when (idx) {
                      0 -> optA = v
                      1 -> optB = v
                      2 -> optC = v
                      else -> optD = v
                    }
                  },
                  label = { Text(pair.first) },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f),
                  colors = studyFieldColors(),
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = answerText,
          onValueChange = { answerText = it },
          label = {
            Text(
              when {
                isMcq && selectedCategory != QuestionCategory.PDF -> "Explanation (optional)"
                selectedCategory == QuestionCategory.PDF || hasPdf -> "Year / Notes / Summary (optional)"
                else -> "Answer"
              }
            )
          },
          minLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("question_answer_input"),
          colors = studyFieldColors(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Publish to Students", style = MaterialTheme.typography.bodyMedium, color = DarkNavy)
          Switch(checked = isPublished, onCheckedChange = { isPublished = it }, enabled = !uiState.isBusy)
        }
      }
    },
    confirmButton = {
      GradientButton(
        text = if (existingQuestion == null) "Save Question" else "Update",
        isLoading = uiState.isBusy,
        onClick = {
          val opts =
            if (isMcq && selectedCategory != QuestionCategory.PDF) {
              listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotBlank() }
            } else emptyList()
          onSave(
            selectedClassId,
            selectedSubjectId,
            selectedChapterId,
            selectedCategory,
            questionText,
            answerText,
            opts,
            if (opts.isNotEmpty()) correctIndex else null,
            pickedPdf,
            isPublished,
          )
        },
        modifier = Modifier.testTag("save_question_button"),
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !uiState.isBusy) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuestionPickerField(
  label: String,
  selectedText: String,
  options: List<Pair<String, String>>,
  onSelect: (String) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
    OutlinedTextField(
      value = selectedText,
      onValueChange = {},
      readOnly = true,
      label = { Text(label) },
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
      colors = studyFieldColors(),
    )
    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { (id, name) ->
        DropdownMenuItem(
          text = { Text(name) },
          onClick = {
            onSelect(id)
            expanded = false
          },
        )
      }
    }
  }
}
