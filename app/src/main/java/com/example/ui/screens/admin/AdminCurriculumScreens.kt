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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Chapter
import com.example.data.model.StudyClass
import com.example.data.model.Subject
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.SubjectIconForKey
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.subjectGradientForKey
import com.example.ui.viewmodel.StudyHubUiState

@Composable
fun ClassManagementScreen(
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onSaveClass: (existingId: String?, name: String, description: String, sortOrder: Int, onDone: () -> Unit) -> Unit,
  onDeleteClass: (String) -> Unit,
) {
  val classes = uiState.snapshot.classes
  var showDialog by remember { mutableStateOf(false) }
  var editingClass by remember { mutableStateOf<StudyClass?>(null) }
  var deletingClass by remember { mutableStateOf<StudyClass?>(null) }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Class Management", subtitle = "${classes.size} classes", onBackClick = onBack) },
      floatingActionButton = {
        FloatingActionButton(
          onClick = { if (!uiState.isBusy) showDialog = true },
          containerColor = RoyalPurple,
          contentColor = PureWhite,
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Add Class")
        }
      },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        if (uiState.isBusy) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = RoyalPurple)
        }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (classes.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Class,
                title = "No classes yet",
                message = "Create your first class (e.g., Class 10, Class 12) to organize subjects and students.",
                actionLabel = "Add Class",
                onAction = { if (!uiState.isBusy) showDialog = true },
              )
            }
          } else {
            items(classes, key = { it.id }) { cls ->
              Surface(
                modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(SoftLavender),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Rounded.Class, contentDescription = null, tint = RoyalPurple)
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(cls.name, style = MaterialTheme.typography.titleMedium, color = DarkNavy)
                    if (cls.description.isNotBlank()) {
                      Text(cls.description, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    }
                  }
                  IconButton(onClick = { editingClass = cls }, enabled = !uiState.isBusy) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = ElectricBlue)
                  }
                  IconButton(onClick = { deletingClass = cls }, enabled = !uiState.isBusy) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = DangerRed)
                  }
                }
              }
            }
          }
          item { Spacer(Modifier.height(72.dp)) }
        }
      }
    }
  }

  if (showDialog || editingClass != null) {
    ClassDialog(
      existing = editingClass,
      defaultOrder = classes.size + 1,
      isBusy = uiState.isBusy,
      onSave = { name, desc, order ->
        onSaveClass(editingClass?.id, name, desc, order) {
          showDialog = false
          editingClass = null
        }
      },
      onDismiss = { showDialog = false; editingClass = null },
    )
  }

  deletingClass?.let { cls ->
    ConfirmDeleteDialog(
      title = "Delete Class",
      message = "Delete \"${cls.name}\" and all its subjects/chapters?",
      isBusy = uiState.isBusy,
      onConfirm = { onDeleteClass(cls.id); deletingClass = null },
      onDismiss = { deletingClass = null },
    )
  }
}

@Composable
private fun ClassDialog(
  existing: StudyClass?,
  defaultOrder: Int,
  isBusy: Boolean,
  onSave: (String, String, Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var description by remember { mutableStateOf(existing?.description.orEmpty()) }
  var sortOrder by remember { mutableStateOf((existing?.sortOrder ?: defaultOrder).toString()) }

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = { Text(if (existing == null) "Add Class" else "Edit Class") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, enabled = !isBusy, label = { Text("Class Name (e.g. Class 10)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, enabled = !isBusy, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = sortOrder,
          onValueChange = { sortOrder = it.filter { ch -> ch.isDigit() } },
          enabled = !isBusy,
          label = { Text("Display Order") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, description, sortOrder.toIntOrNull() ?: defaultOrder) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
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
fun SubjectManagementScreen(
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onSaveSubject: (
    existingId: String?,
    classId: String,
    name: String,
    iconKey: String,
    colorKey: String,
    description: String,
    onDone: () -> Unit,
  ) -> Unit,
  onDeleteSubject: (String) -> Unit,
) {
  val classes = uiState.snapshot.classes
  val subjects = uiState.snapshot.subjects
  var selectedClassFilter by remember { mutableStateOf<String?>(null) }
  var showDialog by remember { mutableStateOf(false) }
  var editingSubject by remember { mutableStateOf<Subject?>(null) }
  var deletingSubject by remember { mutableStateOf<Subject?>(null) }

  val classMap = remember(classes) { classes.associateBy { it.id } }
  val filtered =
    remember(subjects, selectedClassFilter) {
      subjects.filter { selectedClassFilter == null || it.classId == selectedClassFilter }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Subject Management", subtitle = "${subjects.size} subjects", onBackClick = onBack) },
      floatingActionButton = {
        FloatingActionButton(
          onClick = { if (!uiState.isBusy) showDialog = true },
          containerColor = RoyalPurple,
          contentColor = PureWhite,
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Add Subject")
        }
      },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        if (uiState.isBusy) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = RoyalPurple)
        }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (classes.isNotEmpty()) {
            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(
                    selected = selectedClassFilter == null,
                    onClick = { selectedClassFilter = null },
                    label = { Text("All Classes") },
                  )
                }
                items(classes, key = { it.id }) { cls ->
                  FilterChip(
                    selected = selectedClassFilter == cls.id,
                    onClick = { selectedClassFilter = cls.id },
                    label = { Text(cls.name) },
                  )
                }
              }
            }
          }

          if (classes.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Class,
                title = "Create a Class first",
                message = "Subjects belong to a Class. Add at least one Class in Class Management first.",
              )
            }
          } else if (filtered.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Book,
                title = "No subjects yet",
                message = "Add subjects like Mathematics, Science, or English with vibrant colors.",
                actionLabel = "Add Subject",
                onAction = { if (!uiState.isBusy) showDialog = true },
              )
            }
          } else {
            items(filtered, key = { it.id }) { sub ->
              Surface(
                modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(subjectGradientForKey(sub.colorKey)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(SubjectIconForKey(sub.iconKey), contentDescription = null, tint = PureWhite)
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(sub.name, style = MaterialTheme.typography.titleMedium, color = DarkNavy)
                    Text(classMap[sub.classId]?.name ?: "", style = MaterialTheme.typography.bodySmall, color = RoyalPurple)
                  }
                  IconButton(onClick = { editingSubject = sub }, enabled = !uiState.isBusy) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = ElectricBlue)
                  }
                  IconButton(onClick = { deletingSubject = sub }, enabled = !uiState.isBusy) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = DangerRed)
                  }
                }
              }
            }
          }
          item { Spacer(Modifier.height(72.dp)) }
        }
      }
    }
  }

  if (showDialog || editingSubject != null) {
    SubjectDialog(
      existing = editingSubject,
      classes = classes,
      isBusy = uiState.isBusy,
      onSave = { classId, name, iconKey, colorKey, desc ->
        onSaveSubject(editingSubject?.id, classId, name, iconKey, colorKey, desc) {
          showDialog = false
          editingSubject = null
        }
      },
      onDismiss = { showDialog = false; editingSubject = null },
    )
  }

  deletingSubject?.let { sub ->
    ConfirmDeleteDialog(
      title = "Delete Subject",
      message = "Delete \"${sub.name}\" and all its chapters?",
      isBusy = uiState.isBusy,
      onConfirm = { onDeleteSubject(sub.id); deletingSubject = null },
      onDismiss = { deletingSubject = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectDialog(
  existing: Subject?,
  classes: List<StudyClass>,
  isBusy: Boolean,
  onSave: (String, String, String, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedClassId by remember { mutableStateOf(existing?.classId ?: classes.firstOrNull()?.id.orEmpty()) }
  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var iconKey by remember { mutableStateOf(existing?.iconKey ?: "math") }
  var colorKey by remember { mutableStateOf(existing?.colorKey ?: "blue") }
  var description by remember { mutableStateOf(existing?.description.orEmpty()) }
  var classExpanded by remember { mutableStateOf(false) }

  val iconKeys = listOf("math", "science", "english", "globe", "language", "code")
  val colorKeys = listOf("blue", "green", "purple", "orange", "cyan", "pink")

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = { Text(if (existing == null) "Add Subject" else "Edit Subject") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExposedDropdownMenuBox(expanded = classExpanded && !isBusy, onExpandedChange = { if (!isBusy) classExpanded = !classExpanded }) {
          val clsName = classes.firstOrNull { it.id == selectedClassId }?.name ?: "Select Class"
          OutlinedTextField(
            value = clsName,
            onValueChange = {},
            readOnly = true,
            enabled = !isBusy,
            label = { Text("Class") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
          )
          ExposedDropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
            classes.forEach { cls ->
              DropdownMenuItem(text = { Text(cls.name) }, onClick = { selectedClassId = cls.id; classExpanded = false })
            }
          }
        }
        OutlinedTextField(value = name, onValueChange = { name = it }, enabled = !isBusy, label = { Text("Subject Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, enabled = !isBusy, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
        Text("Icon", style = MaterialTheme.typography.labelLarge, color = DarkNavy)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(iconKeys) { key ->
            val selected = key == iconKey
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (selected) RoyalPurple else SoftLavender)
                  .clickable(enabled = !isBusy) { iconKey = key },
              contentAlignment = Alignment.Center,
            ) {
              Icon(SubjectIconForKey(key), contentDescription = key, tint = if (selected) PureWhite else RoyalPurple)
            }
          }
        }
        Text("Card Color", style = MaterialTheme.typography.labelLarge, color = DarkNavy)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(colorKeys) { key ->
            val selected = key == colorKey
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(subjectGradientForKey(key))
                  .then(if (selected) Modifier.border(3.dp, DarkNavy, CircleShape) else Modifier)
                  .clickable(enabled = !isBusy) { colorKey = key }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(selectedClassId, name, iconKey, colorKey, description) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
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
fun ChapterManagementScreen(
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onSaveChapter: (
    existingId: String?,
    classId: String,
    subjectId: String,
    title: String,
    chapterNumber: Int,
    description: String,
    onDone: () -> Unit,
  ) -> Unit,
  onDeleteChapter: (String) -> Unit,
) {
  val classes = uiState.snapshot.classes
  val subjects = uiState.snapshot.subjects
  val chapters = uiState.snapshot.chapters
  var selectedSubjectFilter by remember { mutableStateOf<String?>(null) }
  var showDialog by remember { mutableStateOf(false) }
  var editingChapter by remember { mutableStateOf<Chapter?>(null) }
  var deletingChapter by remember { mutableStateOf<Chapter?>(null) }

  val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
  val classMap = remember(classes) { classes.associateBy { it.id } }
  val filtered =
    remember(chapters, selectedSubjectFilter) {
      chapters.filter { selectedSubjectFilter == null || it.subjectId == selectedSubjectFilter }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Chapter Management", subtitle = "${chapters.size} chapters", onBackClick = onBack) },
      floatingActionButton = {
        FloatingActionButton(
          onClick = { if (!uiState.isBusy) showDialog = true },
          containerColor = RoyalPurple,
          contentColor = PureWhite,
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Add Chapter")
        }
      },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        if (uiState.isBusy) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = RoyalPurple)
        }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (subjects.isNotEmpty()) {
            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(selected = selectedSubjectFilter == null, onClick = { selectedSubjectFilter = null }, label = { Text("All Subjects") })
                }
                items(subjects, key = { it.id }) { sub ->
                  FilterChip(selected = selectedSubjectFilter == sub.id, onClick = { selectedSubjectFilter = sub.id }, label = { Text(sub.name) })
                }
              }
            }
          }

          if (subjects.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Book,
                title = "Add a Subject first",
                message = "Chapters belong to a Subject. Create at least one Subject before adding chapters.",
              )
            }
          } else if (filtered.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Folder,
                title = "No chapters yet",
                message = "Organize notes and videos into numbered chapters.",
                actionLabel = "Add Chapter",
                onAction = { if (!uiState.isBusy) showDialog = true },
              )
            }
          } else {
            items(filtered, key = { it.id }) { ch ->
              val sub = subjectMap[ch.subjectId]
              val cls = classMap[ch.classId]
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
                    Text("${ch.chapterNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RoyalPurple)
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(ch.title, style = MaterialTheme.typography.titleSmall, color = DarkNavy)
                    Text("${sub?.name ?: ""} • ${cls?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                  }
                  IconButton(onClick = { editingChapter = ch }, enabled = !uiState.isBusy) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = ElectricBlue)
                  }
                  IconButton(onClick = { deletingChapter = ch }, enabled = !uiState.isBusy) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = DangerRed)
                  }
                }
              }
            }
          }
          item { Spacer(Modifier.height(72.dp)) }
        }
      }
    }
  }

  if (showDialog || editingChapter != null) {
    ChapterDialog(
      existing = editingChapter,
      subjects = subjects,
      classes = classes,
      defaultNumber = chapters.size + 1,
      isBusy = uiState.isBusy,
      onSave = { classId, subjectId, title, number, desc ->
        onSaveChapter(editingChapter?.id, classId, subjectId, title, number, desc) {
          showDialog = false
          editingChapter = null
        }
      },
      onDismiss = { showDialog = false; editingChapter = null },
    )
  }

  deletingChapter?.let { ch ->
    ConfirmDeleteDialog(
      title = "Delete Chapter",
      message = "Delete \"${ch.title}\" and all notes/videos inside it?",
      isBusy = uiState.isBusy,
      onConfirm = { onDeleteChapter(ch.id); deletingChapter = null },
      onDismiss = { deletingChapter = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterDialog(
  existing: Chapter?,
  subjects: List<Subject>,
  classes: List<StudyClass>,
  defaultNumber: Int,
  isBusy: Boolean,
  onSave: (String, String, String, Int, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedSubjectId by remember { mutableStateOf(existing?.subjectId ?: subjects.firstOrNull()?.id.orEmpty()) }
  var title by remember { mutableStateOf(existing?.title.orEmpty()) }
  var numberText by remember { mutableStateOf((existing?.chapterNumber ?: defaultNumber).toString()) }
  var description by remember { mutableStateOf(existing?.description.orEmpty()) }
  var subjectMenuOpen by remember { mutableStateOf(false) }
  val classMap = remember(classes) { classes.associateBy { it.id } }

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = { Text(if (existing == null) "Add Chapter" else "Edit Chapter") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExposedDropdownMenuBox(expanded = subjectMenuOpen && !isBusy, onExpandedChange = { if (!isBusy) subjectMenuOpen = !subjectMenuOpen }) {
          val sub = subjects.firstOrNull { it.id == selectedSubjectId }
          val label = if (sub != null) "${sub.name} (${classMap[sub.classId]?.name ?: ""})" else "Select Subject"
          OutlinedTextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            enabled = !isBusy,
            label = { Text("Subject") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectMenuOpen) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
          )
          ExposedDropdownMenu(expanded = subjectMenuOpen, onDismissRequest = { subjectMenuOpen = false }) {
            subjects.forEach { s ->
              DropdownMenuItem(
                text = { Text("${s.name} (${classMap[s.classId]?.name ?: ""})") },
                onClick = { selectedSubjectId = s.id; subjectMenuOpen = false },
              )
            }
          }
        }
        OutlinedTextField(
          value = numberText,
          onValueChange = { numberText = it.filter { ch -> ch.isDigit() } },
          enabled = !isBusy,
          label = { Text("Chapter Number") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(value = title, onValueChange = { title = it }, enabled = !isBusy, label = { Text("Chapter Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, enabled = !isBusy, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val sub = subjects.firstOrNull { it.id == selectedSubjectId }
          onSave(sub?.classId.orEmpty(), selectedSubjectId, title, numberText.toIntOrNull() ?: 1, description)
        },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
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
