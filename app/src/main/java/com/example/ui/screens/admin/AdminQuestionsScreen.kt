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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
  onAddCategory: (String, (QuestionCategory) -> Unit) -> Unit = { name, cb ->
    cb(QuestionCategory.custom(name))
  },
  onRenameCategory: (
    oldCategory: QuestionCategory,
    newName: String,
    onRenamed: (QuestionCategory) -> Unit,
    onError: (String) -> Unit,
  ) -> Unit = { _, _, _, _ -> },
  onDeleteCategory: (
    category: QuestionCategory,
    onDeleted: () -> Unit,
    onError: (String) -> Unit,
  ) -> Unit = { _, _, _ -> },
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
    onError: (String) -> Unit,
  ) -> Unit,
  onDeleteQuestion: (String) -> Unit,
) {
  val snapshot = uiState.snapshot
  val classMap = remember(snapshot.classes) { snapshot.classes.associateBy { it.id } }
  val subjectMap = remember(snapshot.subjects) { snapshot.subjects.associateBy { it.id } }
  val chapterMap = remember(snapshot.chapters) { snapshot.chapters.associateBy { it.id } }

  val allCategories =
    remember(snapshot.questions, uiState.customQuestionCategories) {
      QuestionCategory.mergeConfigured(uiState.customQuestionCategories, snapshot.questions)
    }

  var selectedFilter by remember { mutableStateOf<QuestionCategory?>(null) }
  LaunchedEffect(allCategories) {
    val filter = selectedFilter
    if (filter != null && allCategories.none { it.raw.equals(filter.raw, ignoreCase = true) }) {
      selectedFilter = null
    }
  }
  var showEditor by remember(openAddInitially, initialEditQuestion) {
    mutableStateOf(openAddInitially || initialEditQuestion != null)
  }
  var editingQuestion by remember(initialEditQuestion) { mutableStateOf(initialEditQuestion) }
  var deletingQuestion by remember { mutableStateOf<StudyQuestion?>(null) }
  var showTopAddCategoryDialog by remember { mutableStateOf(false) }
  var showManageCategoriesDialog by remember { mutableStateOf(false) }

  val filteredQuestions =
    remember(snapshot.questions, selectedFilter) {
      snapshot.questions.filter { q ->
        val filter = selectedFilter
        when {
          filter == null -> true
          filter.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) ->
            q.category.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) || q.hasPdf
          else -> q.category.raw.equals(filter.raw, ignoreCase = true)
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
          items(allCategories, key = { it.raw.lowercase() }) { cat ->
            val count =
              if (cat.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true)) {
                snapshot.questions.count {
                  it.category.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) || it.hasPdf
                }
              } else {
                snapshot.questions.count { it.category.raw.equals(cat.raw, ignoreCase = true) }
              }
            FilterChip(
              selected = selectedFilter?.raw?.equals(cat.raw, ignoreCase = true) == true,
              onClick = { selectedFilter = cat },
              label = { Text("${cat.shortLabel} ($count)") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = RoyalPurple,
                  selectedLabelColor = PureWhite,
                ),
            )
          }
          item {
            FilterChip(
              selected = false,
              onClick = { showTopAddCategoryDialog = true },
              leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text("Add Category") },
              modifier = Modifier.testTag("top_add_question_category_button"),
            )
          }
          item {
            FilterChip(
              selected = false,
              onClick = { showManageCategoriesDialog = true },
              leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text("Edit / Delete") },
              modifier = Modifier.testTag("manage_question_categories_button"),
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
                message = "Upload PDF question papers, previous year questions, or custom categories for students.",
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
              val isPdf = q.hasPdf || q.category.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true)
              val catBg =
                when {
                  q.category.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) -> Color(0xFFDBEAFE)
                  q.category.raw.equals(QuestionCategory.PREVIOUS.raw, ignoreCase = true) -> Color(0xFFFEF3C7)
                  q.category.raw.equals(QuestionCategory.IMPORTANT.raw, ignoreCase = true) -> SoftLavender
                  else -> Color(0xFFE0E7FF)
                }
              val catFg =
                when {
                  q.category.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) -> ElectricBlue
                  q.category.raw.equals(QuestionCategory.PREVIOUS.raw, ignoreCase = true) -> WarmOrange
                  q.category.raw.equals(QuestionCategory.IMPORTANT.raw, ignoreCase = true) -> RoyalPurple
                  else -> Color(0xFF4338CA)
                }
              val catIcon =
                when {
                  isPdf -> Icons.Rounded.Description
                  q.category.raw.equals(QuestionCategory.PREVIOUS.raw, ignoreCase = true) -> Icons.Rounded.History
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

  if (showTopAddCategoryDialog) {
    AddQuestionCategoryDialog(
      onDismiss = { showTopAddCategoryDialog = false },
      onConfirm = { name ->
        onAddCategory(name) { created ->
          selectedFilter = created
          showTopAddCategoryDialog = false
        }
      },
    )
  }

  if (showManageCategoriesDialog) {
    ManageQuestionCategoriesDialog(
      categories = allCategories,
      questions = snapshot.questions,
      isBusy = uiState.isBusy,
      onAddCategory = { name, onAdded ->
        onAddCategory(name) { created ->
          selectedFilter = created
          onAdded(created)
        }
      },
      onRenameCategory = { oldCat, newName, onDone, onErr ->
        onRenameCategory(
          oldCat,
          newName,
          { renamed ->
            if (selectedFilter?.raw?.equals(oldCat.raw, ignoreCase = true) == true) {
              selectedFilter = renamed
            }
            onDone(renamed)
          },
          onErr,
        )
      },
      onDeleteCategory = { cat, onDone, onErr ->
        onDeleteCategory(
          cat,
          {
            if (selectedFilter?.raw?.equals(cat.raw, ignoreCase = true) == true) {
              selectedFilter = null
            }
            onDone()
          },
          onErr,
        )
      },
      onDismiss = { showManageCategoriesDialog = false },
    )
  }

  if (showEditor) {
    QuestionEditorDialog(
      uiState = uiState,
      availableCategories = allCategories,
      existingQuestion = editingQuestion,
      onReadPickedPdf = onReadPickedPdf,
      onAddCategory = onAddCategory,
      onRenameCategory = onRenameCategory,
      onDeleteCategory = onDeleteCategory,
      onDismiss = { showEditor = false },
      onSave = { classId, subjectId, chapterId, category, qText, aText, opts, correctIdx, pickedPdf, published, onSaveError ->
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
          { showEditor = false },
          onSaveError,
        )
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

@Composable
private fun AddQuestionCategoryDialog(
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var categoryName by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Question Category", fontWeight = FontWeight.Bold, color = DarkNavy) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Create a custom category such as Model Paper, Guess Paper, or Chapter Test.",
          style = MaterialTheme.typography.bodySmall,
          color = MutedSlate,
        )
        OutlinedTextField(
          value = categoryName,
          onValueChange = {
            categoryName = it
            errorText = null
          },
          label = { Text("Category Name") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("new_category_dialog_input"),
          colors = studyFieldColors(),
        )
        if (!errorText.isNullOrBlank()) {
          Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
        }
      }
    },
    confirmButton = {
      GradientButton(
        text = "Add Category",
        onClick = {
          val clean = categoryName.trim()
          if (clean.isBlank()) {
            errorText = "Enter a category name."
          } else {
            onConfirm(clean)
          }
        },
        modifier = Modifier.testTag("confirm_new_category_dialog_button"),
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun ManageQuestionCategoriesDialog(
  categories: List<QuestionCategory>,
  questions: List<StudyQuestion>,
  isBusy: Boolean,
  onAddCategory: (String, (QuestionCategory) -> Unit) -> Unit,
  onRenameCategory: (
    oldCategory: QuestionCategory,
    newName: String,
    onRenamed: (QuestionCategory) -> Unit,
    onError: (String) -> Unit,
  ) -> Unit,
  onDeleteCategory: (
    category: QuestionCategory,
    onDeleted: () -> Unit,
    onError: (String) -> Unit,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var newCategoryName by remember { mutableStateOf("") }
  var editingCategory by remember { mutableStateOf<QuestionCategory?>(null) }
  var editCategoryInput by remember { mutableStateOf("") }
  var deletingCategory by remember { mutableStateOf<QuestionCategory?>(null) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = { Text("Manage Categories", fontWeight = FontWeight.Bold, color = DarkNavy) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isBusy) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = RoyalPurple)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = newCategoryName,
            onValueChange = {
              newCategoryName = it
              errorText = null
            },
            label = { Text("New Category") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("manage_new_category_input"),
            colors = studyFieldColors(),
          )
          TextButton(
            onClick = {
              val clean = newCategoryName.trim()
              if (clean.isBlank()) {
                errorText = "Enter a category name."
              } else {
                onAddCategory(clean) {
                  newCategoryName = ""
                  errorText = null
                }
              }
            },
            enabled = !isBusy,
            modifier = Modifier.testTag("manage_add_category_button"),
          ) {
            Text("Add", fontWeight = FontWeight.Bold, color = RoyalPurple)
          }
        }

        if (!errorText.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFFEF2F2),
          ) {
            Text(
              text = errorText!!,
              style = MaterialTheme.typography.bodySmall,
              color = DangerRed,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        categories.forEach { cat ->
          val count = questions.count { it.category.raw.equals(cat.raw, ignoreCase = true) }
          val isEditingThis = editingCategory?.raw?.equals(cat.raw, ignoreCase = true) == true
          val isDeletingThis = deletingCategory?.raw?.equals(cat.raw, ignoreCase = true) == true
          val fallbackLabel =
            categories.firstOrNull { !it.raw.equals(cat.raw, ignoreCase = true) }?.shortLabel ?: "another category"
          Surface(
            modifier =
              Modifier.fillMaxWidth().border(
                1.dp,
                if (isDeletingThis) DangerRed.copy(alpha = 0.5f) else Color(0xFFCBD5E1),
                RoundedCornerShape(14.dp),
              ),
            shape = RoundedCornerShape(14.dp),
            color = if (isDeletingThis) Color(0xFFFEF2F2) else PureWhite,
          ) {
            if (isEditingThis) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = editCategoryInput,
                  onValueChange = {
                    editCategoryInput = it
                    errorText = null
                  },
                  label = { Text("Rename Category") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth().testTag("rename_category_input_${cat.raw}"),
                  colors = studyFieldColors(),
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TextButton(
                    onClick = {
                      editingCategory = null
                      editCategoryInput = ""
                    },
                    enabled = !isBusy,
                  ) {
                    Text("Cancel")
                  }
                  TextButton(
                    onClick = {
                      onRenameCategory(
                        cat,
                        editCategoryInput,
                        {
                          editingCategory = null
                          editCategoryInput = ""
                          errorText = null
                        },
                        { err -> errorText = err },
                      )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("save_rename_category_button_${cat.raw}"),
                  ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = RoyalPurple)
                  }
                }
              }
            } else if (isDeletingThis) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Delete \"${cat.label}\"?",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = DangerRed,
                )
                Text(
                  text =
                    if (count > 0) "$count existing question(s) in this category will move to $fallbackLabel."
                    else "This category will be removed.",
                  style = MaterialTheme.typography.bodySmall,
                  color = DarkNavy,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TextButton(
                    onClick = { deletingCategory = null },
                    enabled = !isBusy,
                  ) {
                    Text("Cancel")
                  }
                  Spacer(Modifier.width(6.dp))
                  Button(
                    onClick = {
                      onDeleteCategory(
                        cat,
                        {
                          deletingCategory = null
                          errorText = null
                        },
                        { err ->
                          deletingCategory = null
                          errorText = err
                        },
                      )
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier.testTag("confirm_delete_category_button_${cat.raw}"),
                  ) {
                    Text("Delete", color = PureWhite)
                  }
                }
              }
            } else {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(cat.label, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                  val qLabel = if (count == 1) "1 question" else "$count questions"
                  Text(
                    text = if (cat.isBuiltIn) "Default • $qLabel" else "Custom • $qLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                  )
                }
                IconButton(
                  onClick = {
                    editingCategory = cat
                    editCategoryInput = cat.label
                    deletingCategory = null
                    errorText = null
                  },
                  enabled = !isBusy,
                  modifier = Modifier.testTag("edit_category_button_${cat.raw}"),
                ) {
                  Icon(Icons.Rounded.Edit, contentDescription = "Edit category ${cat.label}", tint = ElectricBlue)
                }
                if (categories.size > 1) {
                  IconButton(
                    onClick = {
                      deletingCategory = cat
                      editingCategory = null
                      errorText = null
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("delete_category_button_${cat.raw}"),
                  ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete category ${cat.label}", tint = DangerRed)
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("Done", fontWeight = FontWeight.Bold, color = RoyalPurple)
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuestionEditorDialog(
  uiState: StudyHubUiState,
  availableCategories: List<QuestionCategory>,
  existingQuestion: StudyQuestion?,
  onReadPickedPdf: suspend (Uri) -> Result<PickedPdfFile>,
  onAddCategory: (String, (QuestionCategory) -> Unit) -> Unit,
  onRenameCategory: (
    oldCategory: QuestionCategory,
    newName: String,
    onRenamed: (QuestionCategory) -> Unit,
    onError: (String) -> Unit,
  ) -> Unit,
  onDeleteCategory: (
    category: QuestionCategory,
    onDeleted: () -> Unit,
    onError: (String) -> Unit,
  ) -> Unit,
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
    onError: (String) -> Unit,
  ) -> Unit,
) {
  val snapshot = uiState.snapshot
  val scope = rememberCoroutineScope()

  var selectedCategory by remember {
    mutableStateOf(
      existingQuestion?.category ?: availableCategories.firstOrNull() ?: QuestionCategory.IMPORTANT
    )
  }
  var showInlineAddCategory by remember { mutableStateOf(false) }
  var newCategoryInput by remember { mutableStateOf("") }
  var showInlineRenameCategory by remember { mutableStateOf(false) }
  var renameCategoryInput by remember { mutableStateOf("") }
  var showManageCategoriesInDialog by remember { mutableStateOf(false) }
  var pendingDeleteSelectedCategory by remember { mutableStateOf<QuestionCategory?>(null) }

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
  var saveError by remember { mutableStateOf<String?>(null) }

  val categoriesInDialog = availableCategories
  LaunchedEffect(categoriesInDialog) {
    if (categoriesInDialog.isNotEmpty() &&
      categoriesInDialog.none { it.raw.equals(selectedCategory.raw, ignoreCase = true) }
    ) {
      selectedCategory = categoriesInDialog.first()
    }
  }

  val isPdfCategory = selectedCategory.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true)
  val isPreviousCategory = selectedCategory.raw.equals(QuestionCategory.PREVIOUS.raw, ignoreCase = true)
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
              saveError = null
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
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Question Category", style = MaterialTheme.typography.labelLarge, color = DarkNavy)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable(enabled = !uiState.isBusy) {
                    showInlineAddCategory = !showInlineAddCategory
                    showInlineRenameCategory = false
                  }
                  .testTag("add_question_category_button"),
              shape = RoundedCornerShape(10.dp),
              color = SoftLavender,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalPurple)
                Spacer(Modifier.width(4.dp))
                Text(
                  text = if (showInlineAddCategory) "Close" else "Add Category",
                  style = MaterialTheme.typography.labelMedium,
                  color = RoyalPurple,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            Surface(
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable(enabled = !uiState.isBusy) {
                    showManageCategoriesInDialog = true
                  }
                  .testTag("editor_manage_categories_button"),
              shape = RoundedCornerShape(10.dp),
              color = Color(0xFFDBEAFE),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = ElectricBlue)
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "Edit / Delete",
                  style = MaterialTheme.typography.labelMedium,
                  color = ElectricBlue,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        if (showInlineAddCategory) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = newCategoryInput,
              onValueChange = {
                newCategoryInput = it
                saveError = null
              },
              label = { Text("New Category") },
              placeholder = { Text("e.g. Model Paper") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).testTag("new_category_input"),
              colors = studyFieldColors(),
            )
            TextButton(
              onClick = {
                val clean = newCategoryInput.trim()
                if (clean.isBlank()) {
                  saveError = "Enter a category name."
                } else {
                  onAddCategory(clean) { created ->
                    selectedCategory = created
                    newCategoryInput = ""
                    showInlineAddCategory = false
                    saveError = null
                  }
                }
              },
              modifier = Modifier.testTag("confirm_add_category_button"),
            ) {
              Text("Add", fontWeight = FontWeight.Bold, color = RoyalPurple)
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          categoriesInDialog.forEach { cat ->
            FilterChip(
              selected = selectedCategory.raw.equals(cat.raw, ignoreCase = true),
              onClick = {
                if (!uiState.isBusy) {
                  selectedCategory = cat
                  showInlineRenameCategory = false
                  saveError = null
                }
              },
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

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color =
            if (pendingDeleteSelectedCategory != null) Color(0xFFFEF2F2)
            else SoftLavender.copy(alpha = 0.55f),
        ) {
          val pendingDelete = pendingDeleteSelectedCategory
          if (pendingDelete != null) {
            val affectedCount =
              snapshot.questions.count { it.category.raw.equals(pendingDelete.raw, ignoreCase = true) }
            val fallbackCat =
              categoriesInDialog.firstOrNull { !it.raw.equals(pendingDelete.raw, ignoreCase = true) }
                ?: QuestionCategory.IMPORTANT
            Column(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "Delete \"${pendingDelete.label}\"?",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DangerRed,
              )
              Text(
                text =
                  if (affectedCount > 0) {
                    "$affectedCount question(s) using it will move to ${fallbackCat.shortLabel}."
                  } else {
                    "This category will be removed."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = DarkNavy,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = { pendingDeleteSelectedCategory = null },
                  enabled = !uiState.isBusy,
                ) {
                  Text("Cancel")
                }
                Spacer(Modifier.width(6.dp))
                Button(
                  onClick = {
                    onDeleteCategory(
                      pendingDelete,
                      {
                        selectedCategory = fallbackCat
                        pendingDeleteSelectedCategory = null
                        showInlineRenameCategory = false
                        saveError = null
                      },
                      { err ->
                        pendingDeleteSelectedCategory = null
                        saveError = err
                      },
                    )
                  },
                  enabled = !uiState.isBusy,
                  colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                  modifier = Modifier.testTag("inline_confirm_delete_category_button"),
                ) {
                  Text("Delete", color = PureWhite)
                }
              }
            }
          } else if (showInlineRenameCategory) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              OutlinedTextField(
                value = renameCategoryInput,
                onValueChange = {
                  renameCategoryInput = it
                  saveError = null
                },
                label = { Text("Rename Category") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("inline_rename_category_input"),
                colors = studyFieldColors(),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = {
                    showInlineRenameCategory = false
                    renameCategoryInput = ""
                  },
                  enabled = !uiState.isBusy,
                ) {
                  Text("Cancel")
                }
                TextButton(
                  onClick = {
                    onRenameCategory(
                      selectedCategory,
                      renameCategoryInput,
                      { updated ->
                        selectedCategory = updated
                        showInlineRenameCategory = false
                        renameCategoryInput = ""
                        saveError = null
                      },
                      { err -> saveError = err },
                    )
                  },
                  enabled = !uiState.isBusy,
                  modifier = Modifier.testTag("inline_save_rename_category_button"),
                ) {
                  Text("Save", fontWeight = FontWeight.Bold, color = RoyalPurple)
                }
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Selected: ${selectedCategory.label}",
                style = MaterialTheme.typography.labelMedium,
                color = DarkNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = {
                  renameCategoryInput = selectedCategory.label
                  showInlineRenameCategory = true
                  showInlineAddCategory = false
                  pendingDeleteSelectedCategory = null
                },
                enabled = !uiState.isBusy,
                modifier = Modifier.testTag("inline_edit_selected_category_button"),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit category", tint = ElectricBlue, modifier = Modifier.size(18.dp))
              }
              if (categoriesInDialog.size > 1) {
                IconButton(
                  onClick = {
                    pendingDeleteSelectedCategory = selectedCategory
                    showInlineRenameCategory = false
                  },
                  enabled = !uiState.isBusy,
                  modifier = Modifier.testTag("inline_delete_selected_category_button"),
                ) {
                  Icon(Icons.Rounded.Delete, contentDescription = "Delete category", tint = DangerRed, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }

        QuestionPickerField(
          label = "Class",
          selectedText = snapshot.classes.firstOrNull { it.id == selectedClassId }?.name ?: "Select Class",
          options = snapshot.classes.map { it.id to it.name },
          onSelect = {
            selectedClassId = it
            saveError = null
          },
        )
        QuestionPickerField(
          label = "Subject",
          selectedText = classSubjects.firstOrNull { it.id == selectedSubjectId }?.name ?: "Select Subject",
          options = classSubjects.map { it.id to it.name },
          onSelect = {
            selectedSubjectId = it
            saveError = null
          },
        )

        // PDF File Picker Card (supports PDF Questions as well as PDFs for Previous/Important/Custom papers)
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
                    } else if (isPdfCategory) {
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
          onValueChange = {
            questionText = it
            saveError = null
          },
          label = {
            Text(
              when {
                isPdfCategory || hasPdf -> "Question Paper / PDF Title"
                isPreviousCategory -> "Previous Question / Exam Title"
                else -> "Question"
              }
            )
          },
          minLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("question_text_input"),
          colors = studyFieldColors(),
        )

        if (!isPdfCategory) {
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
                    saveError = null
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
          onValueChange = {
            answerText = it
            saveError = null
          },
          label = {
            Text(
              when {
                isMcq && !isPdfCategory -> "Explanation (optional)"
                isPdfCategory || hasPdf -> "Year / Notes / Summary (optional)"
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

        if (!saveError.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFFEF2F2),
          ) {
            Text(
              text = saveError!!,
              style = MaterialTheme.typography.bodySmall,
              color = DangerRed,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    },
    confirmButton = {
      GradientButton(
        text = if (existingQuestion == null) "Save Question" else "Update",
        isLoading = uiState.isBusy,
        onClick = {
          saveError = null
          val opts =
            if (isMcq && !isPdfCategory) {
              listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotBlank() }
            } else emptyList()
          onSave(
            selectedClassId,
            selectedSubjectId,
            existingQuestion?.chapterId.orEmpty(),
            selectedCategory,
            questionText,
            answerText,
            opts,
            if (opts.isNotEmpty()) correctIndex else null,
            pickedPdf,
            isPublished,
          ) { err ->
            saveError = err
          }
        },
        modifier = Modifier.testTag("save_question_button"),
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !uiState.isBusy) { Text("Cancel") }
    },
  )

  if (showManageCategoriesInDialog) {
    ManageQuestionCategoriesDialog(
      categories = categoriesInDialog,
      questions = snapshot.questions,
      isBusy = uiState.isBusy,
      onAddCategory = { name, onAdded ->
        onAddCategory(name) { created ->
          selectedCategory = created
          onAdded(created)
        }
      },
      onRenameCategory = { oldCat, newName, onDone, onErr ->
        onRenameCategory(
          oldCat,
          newName,
          { renamed ->
            if (selectedCategory.raw.equals(oldCat.raw, ignoreCase = true)) {
              selectedCategory = renamed
            }
            onDone(renamed)
          },
          onErr,
        )
      },
      onDeleteCategory = { cat, onDone, onErr ->
        onDeleteCategory(
          cat,
          {
            if (selectedCategory.raw.equals(cat.raw, ignoreCase = true)) {
              selectedCategory =
                categoriesInDialog.firstOrNull { !it.raw.equals(cat.raw, ignoreCase = true) }
                  ?: QuestionCategory.IMPORTANT
            }
            onDone()
          },
          onErr,
        )
      },
      onDismiss = { showManageCategoriesInDialog = false },
    )
  }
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
