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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyQuestion
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientButton
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.screens.auth.studyFieldColors
import com.example.ui.theme.CardBorderLight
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
import com.example.ui.viewmodel.StudyHubUiState

@Composable
fun AdminQuestionsScreen(
  uiState: StudyHubUiState,
  openAddInitially: Boolean = false,
  initialEditQuestion: StudyQuestion? = null,
  onBack: () -> Unit,
  onSaveQuestion: (
    existingQuestion: StudyQuestion?,
    classId: String,
    subjectId: String,
    chapterId: String,
    questionText: String,
    answerText: String,
    options: List<String>,
    correctOptionIndex: Int?,
    isPublished: Boolean,
    onDone: () -> Unit,
  ) -> Unit,
  onDeleteQuestion: (String) -> Unit,
) {
  val snapshot = uiState.snapshot
  val classMap = remember(snapshot.classes) { snapshot.classes.associateBy { it.id } }
  val subjectMap = remember(snapshot.subjects) { snapshot.subjects.associateBy { it.id } }
  val chapterMap = remember(snapshot.chapters) { snapshot.chapters.associateBy { it.id } }

  var showEditor by remember(openAddInitially, initialEditQuestion) {
    mutableStateOf(openAddInitially || initialEditQuestion != null)
  }
  var editingQuestion by remember(initialEditQuestion) { mutableStateOf(initialEditQuestion) }
  var deletingQuestion by remember { mutableStateOf<StudyQuestion?>(null) }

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
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (snapshot.questions.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.AutoMirrored.Rounded.Help,
                title = "No questions added yet",
                message = "Add practice MCQs or short Q&A items for your students.",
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
          items(snapshot.questions, key = { it.id }) { q ->
            Surface(
              modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)),
              shape = RoundedCornerShape(18.dp),
              color = PureWhite,
            ) {
              Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(SoftLavender),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.AutoMirrored.Rounded.Help, contentDescription = null, tint = RoyalPurple)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(q.questionText, style = MaterialTheme.typography.titleSmall, color = DarkNavy, maxLines = 2)
                  val meta =
                    listOfNotNull(
                      classMap[q.classId]?.name,
                      subjectMap[q.subjectId]?.name,
                      chapterMap[q.chapterId]?.title,
                    ).joinToString(" • ")
                  if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = RoyalPurple)
                  }
                  Text(
                    text = if (q.options.isNotEmpty()) "MCQ (${q.options.size} options)" else "Short Q&A",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                  )
                }
                BadgePill(
                  text = if (q.isPublished) "Published" else "Draft",
                  bg = if (q.isPublished) SoftMint else Color(0xFFF1F5F9),
                  fg = if (q.isPublished) EmeraldGreen else MutedSlate,
                )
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
      onDismiss = { showEditor = false },
      onSave = { classId, subjectId, chapterId, qText, aText, opts, correctIdx, published ->
        onSaveQuestion(
          editingQuestion,
          classId,
          subjectId,
          chapterId,
          qText,
          aText,
          opts,
          correctIdx,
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
  onDismiss: () -> Unit,
  onSave: (
    classId: String,
    subjectId: String,
    chapterId: String,
    questionText: String,
    answerText: String,
    options: List<String>,
    correctOptionIndex: Int?,
    isPublished: Boolean,
  ) -> Unit,
) {
  val snapshot = uiState.snapshot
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

        OutlinedTextField(
          value = questionText,
          onValueChange = { questionText = it },
          label = { Text("Question") },
          minLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
          colors = studyFieldColors(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Multiple Choice (MCQ)", style = MaterialTheme.typography.bodyMedium, color = DarkNavy)
          Switch(checked = isMcq, onCheckedChange = { isMcq = it })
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

        OutlinedTextField(
          value = answerText,
          onValueChange = { answerText = it },
          label = { Text(if (isMcq) "Explanation (optional)" else "Answer") },
          minLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
          colors = studyFieldColors(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Publish to Students", style = MaterialTheme.typography.bodyMedium, color = DarkNavy)
          Switch(checked = isPublished, onCheckedChange = { isPublished = it })
        }
      }
    },
    confirmButton = {
      GradientButton(
        text = if (existingQuestion == null) "Save Question" else "Update",
        isLoading = uiState.isBusy,
        onClick = {
          val opts = if (isMcq) listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotBlank() } else emptyList()
          onSave(
            selectedClassId,
            selectedSubjectId,
            selectedChapterId,
            questionText,
            answerText,
            opts,
            if (opts.isNotEmpty()) correctIndex else null,
            isPublished,
          )
        },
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
