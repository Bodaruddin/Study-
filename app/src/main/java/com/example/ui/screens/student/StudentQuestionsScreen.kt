package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.QuestionCategory
import com.example.data.model.StudyQuestion
import com.example.data.repository.formatDateShort
import com.example.data.repository.formatFileSize
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.screens.admin.BadgePill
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
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.StudyHubUiState

@Composable
fun StudentQuestionsScreen(
  uiState: StudyHubUiState,
  onBack: () -> Unit,
  onOpenQuestionPdf: (StudyQuestion) -> Unit,
  onDownloadQuestionPdf: (StudyQuestion, subjectName: String, className: String) -> Unit,
) {
  val snapshot = uiState.snapshot
  val classMap = remember(snapshot.classes) { snapshot.classes.associateBy { it.id } }
  val subjectMap = remember(snapshot.subjects) { snapshot.subjects.associateBy { it.id } }
  val chapterMap = remember(snapshot.chapters) { snapshot.chapters.associateBy { it.id } }
  val downloadedIds = remember(snapshot.downloadedNotes) { snapshot.downloadedNotes.map { it.noteId }.toSet() }

  val allCategories =
    remember(snapshot.questions, uiState.customQuestionCategories) {
      QuestionCategory.allFromQuestions(snapshot.questions, uiState.customQuestionCategories)
    }

  var selectedCategory by remember { mutableStateOf<QuestionCategory?>(null) }
  var selectedSubjectId by remember { mutableStateOf<String?>(null) }
  val selectedOptionByQuestion = remember { mutableStateMapOf<String, Int>() }
  val expandedAnswers = remember { mutableStateMapOf<String, Boolean>() }

  val filteredQuestions =
    remember(snapshot.questions, selectedCategory, selectedSubjectId) {
      snapshot.questions.filter { q ->
        val sel = selectedCategory
        val matchesCat =
          when {
            sel == null -> true
            sel.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) ->
              q.category.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) || q.hasPdf
            else -> q.category.raw.equals(sel.raw, ignoreCase = true)
          }
        val matchesSub = selectedSubjectId == null || q.subjectId == selectedSubjectId
        matchesCat && matchesSub
      }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Questions", onBackClick = onBack) },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        // Category filter pills: All | PDF Questions | Previous Questions | Important Questions
        LazyRow(
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = selectedCategory == null,
              onClick = { selectedCategory = null },
              label = { Text("All (${snapshot.questions.size})") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = RoyalPurple,
                  selectedLabelColor = PureWhite,
                ),
              modifier = Modifier.testTag("student_questions_filter_all"),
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
              selected = selectedCategory?.raw?.equals(cat.raw, ignoreCase = true) == true,
              onClick = { selectedCategory = cat },
              label = { Text("${cat.label} ($count)") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = RoyalPurple,
                  selectedLabelColor = PureWhite,
                ),
              modifier = Modifier.testTag("student_questions_filter_${cat.raw}"),
            )
          }
        }

        if (snapshot.subjects.isNotEmpty()) {
          LazyRow(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            item {
              FilterChip(
                selected = selectedSubjectId == null,
                onClick = { selectedSubjectId = null },
                label = { Text("All Subjects") },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricBlue,
                    selectedLabelColor = PureWhite,
                  ),
              )
            }
            items(snapshot.subjects, key = { it.id }) { subject ->
              FilterChip(
                selected = selectedSubjectId == subject.id,
                onClick = { selectedSubjectId = subject.id },
                label = { Text(subject.name) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricBlue,
                    selectedLabelColor = PureWhite,
                  ),
              )
            }
          }
        }

        if (filteredQuestions.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
              icon = Icons.AutoMirrored.Rounded.Help,
              title = "No questions yet",
              message = "PDF question papers, previous year questions, and important chapter questions added by your Admin will appear here.",
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            itemsIndexed(filteredQuestions, key = { _, q -> q.id }) { index, question ->
              val subName = subjectMap[question.subjectId]?.name ?: "General"
              val clsName = classMap[question.classId]?.name ?: "Class"
              StudentQuestionCard(
                index = index + 1,
                question = question,
                subjectName = subjectMap[question.subjectId]?.name,
                chapterTitle = chapterMap[question.chapterId]?.title,
                selectedOption = selectedOptionByQuestion[question.id],
                isAnswerExpanded = expandedAnswers[question.id] == true,
                isPdfDownloaded = downloadedIds.contains(question.id),
                isPdfDownloading = uiState.downloadingNoteIds.contains(question.id),
                onSelectOption = { optIndex -> selectedOptionByQuestion[question.id] = optIndex },
                onToggleAnswer = {
                  expandedAnswers[question.id] = !(expandedAnswers[question.id] ?: false)
                },
                onOpenPdf = { onOpenQuestionPdf(question) },
                onDownloadPdf = { onDownloadQuestionPdf(question, subName, clsName) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudentQuestionCard(
  index: Int,
  question: StudyQuestion,
  subjectName: String?,
  chapterTitle: String?,
  selectedOption: Int?,
  isAnswerExpanded: Boolean,
  isPdfDownloaded: Boolean,
  isPdfDownloading: Boolean,
  onSelectOption: (Int) -> Unit,
  onToggleAnswer: () -> Unit,
  onOpenPdf: () -> Unit,
  onDownloadPdf: () -> Unit,
) {
  val catBg =
    when {
      question.category.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) -> Color(0xFFDBEAFE)
      question.category.raw.equals(QuestionCategory.PREVIOUS.raw, ignoreCase = true) -> Color(0xFFFEF3C7)
      question.category.raw.equals(QuestionCategory.IMPORTANT.raw, ignoreCase = true) -> SoftLavender
      else -> Color(0xFFE0E7FF)
    }
  val catFg =
    when {
      question.category.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) -> ElectricBlue
      question.category.raw.equals(QuestionCategory.PREVIOUS.raw, ignoreCase = true) -> WarmOrange
      question.category.raw.equals(QuestionCategory.IMPORTANT.raw, ignoreCase = true) -> RoyalPurple
      else -> Color(0xFF4338CA)
    }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(6.dp, RoundedCornerShape(20.dp), spotColor = Color(0x181D4ED8))
        .border(1.dp, CardBorderLight, RoundedCornerShape(20.dp)),
    shape = RoundedCornerShape(20.dp),
    color = PureWhite,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier.clip(RoundedCornerShape(50)).background(SoftLavender).padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
          Text(
            text = "Q$index",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = RoyalPurple,
          )
        }
        BadgePill(text = question.category.shortLabel, bg = catBg, fg = catFg)
        val meta = listOfNotNull(subjectName, chapterTitle).joinToString(" • ")
        if (meta.isNotBlank()) {
          Text(
            text = meta,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      Text(
        text = question.questionText,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = DarkNavy,
      )

      if (question.hasPdf) {
        Spacer(Modifier.height(10.dp))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(Color(0xFFF8FAFC))
              .border(1.dp, CardBorderLight, RoundedCornerShape(14.dp))
              .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFFEE2E2)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
          }
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "PDF Question Paper",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = DarkNavy,
            )
            Text(
              text = "${formatFileSize(question.fileSizeBytes)} • ${formatDateShort(question.createdAtMillis)}",
              style = MaterialTheme.typography.labelSmall,
              color = MutedSlate,
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onOpenPdf,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("open_question_pdf_${question.id}"),
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open PDF", fontWeight = FontWeight.SemiBold)
          }

          OutlinedButton(
            onClick = onDownloadPdf,
            enabled = !isPdfDownloading,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, (if (isPdfDownloaded) EmeraldGreen else RoyalPurple).copy(alpha = 0.45f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isPdfDownloaded) EmeraldGreen else RoyalPurple),
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("download_question_pdf_${question.id}"),
          ) {
            when {
              isPdfDownloading -> {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = RoyalPurple)
                Spacer(Modifier.width(6.dp))
                Text("Saving...", fontWeight = FontWeight.SemiBold)
              }
              isPdfDownloaded -> {
                Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Downloaded", fontWeight = FontWeight.SemiBold)
              }
              else -> {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Download", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }

      if (question.options.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          question.options.forEachIndexed { idx, optText ->
            val isSelected = selectedOption == idx
            val isAnswered = selectedOption != null
            val isCorrect = question.correctOptionIndex == idx
            val bgColor =
              when {
                isAnswered && isCorrect -> SoftMint
                isAnswered && isSelected && !isCorrect -> Color(0xFFFEF2F2)
                isSelected -> SoftLavender
                else -> Color(0xFFF8FAFC)
              }
            val borderColor =
              when {
                isAnswered && isCorrect -> EmeraldGreen
                isAnswered && isSelected && !isCorrect -> DangerRed
                else -> CardBorderLight
              }
            val letter = ('A' + idx).toString()
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(bgColor)
                  .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                  .clickable { onSelectOption(idx) }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("question_${question.id}_option_$idx"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier.size(26.dp).clip(CircleShape).background(PureWhite),
                contentAlignment = Alignment.Center,
              ) {
                Text(letter, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = DarkNavy)
              }
              Spacer(Modifier.width(10.dp))
              Text(optText, style = MaterialTheme.typography.bodyMedium, color = DarkNavy, modifier = Modifier.weight(1f))
              if (isAnswered && isCorrect) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = EmeraldGreen, modifier = Modifier.size(18.dp))
              } else if (isAnswered && isSelected && !isCorrect) {
                Icon(Icons.Rounded.Cancel, contentDescription = "Incorrect", tint = DangerRed, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }

      if (question.answerText.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        if (question.hasPdf) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SoftLavender.copy(alpha = 0.55f))
                .padding(12.dp),
          ) {
            Text(question.answerText, style = MaterialTheme.typography.bodySmall, color = SlateText)
          }
        } else {
          val showExplanation = isAnswerExpanded || (question.options.isNotEmpty() && selectedOption != null)
          if (question.options.isEmpty()) {
            TextButton(onClick = onToggleAnswer) {
              Icon(
                imageVector = if (isAnswerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = RoyalPurple,
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = if (isAnswerExpanded) "Hide Answer" else "Show Answer",
                color = RoyalPurple,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
          AnimatedVisibility(visible = showExplanation) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(SoftMint.copy(alpha = 0.7f))
                  .padding(12.dp),
            ) {
              Text(
                text = if (question.options.isNotEmpty()) "Explanation" else "Answer",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = EmeraldGreen,
              )
              Spacer(Modifier.height(4.dp))
              Text(question.answerText, style = MaterialTheme.typography.bodyMedium, color = SlateText)
            }
          }
        }
      }
    }
  }
}
