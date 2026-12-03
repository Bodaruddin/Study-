package com.example.ui.screens.student

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyQuestion
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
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
fun StudentQuestionsScreen(
  uiState: StudyHubUiState,
  onBack: () -> Unit,
) {
  val snapshot = uiState.snapshot
  val subjectMap = remember(snapshot.subjects) { snapshot.subjects.associateBy { it.id } }
  val chapterMap = remember(snapshot.chapters) { snapshot.chapters.associateBy { it.id } }

  var selectedSubjectId by remember { mutableStateOf<String?>(null) }
  val selectedOptionByQuestion = remember { mutableStateMapOf<String, Int>() }
  val expandedAnswers = remember { mutableStateMapOf<String, Boolean>() }

  val filteredQuestions =
    remember(snapshot.questions, selectedSubjectId) {
      snapshot.questions.filter { q ->
        selectedSubjectId == null || q.subjectId == selectedSubjectId
      }
    }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = { SubScreenTopBar(title = "Questions", onBackClick = onBack) },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        if (snapshot.subjects.isNotEmpty()) {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            item {
              FilterChip(
                selected = selectedSubjectId == null,
                onClick = { selectedSubjectId = null },
                label = { Text("All (${snapshot.questions.size})") },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RoyalPurple,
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
                    selectedContainerColor = RoyalPurple,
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
              message = "Practice and important chapter questions added by your Admin will appear here.",
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            itemsIndexed(filteredQuestions, key = { _, q -> q.id }) { index, question ->
              StudentQuestionCard(
                index = index + 1,
                question = question,
                subjectName = subjectMap[question.subjectId]?.name,
                chapterTitle = chapterMap[question.chapterId]?.title,
                selectedOption = selectedOptionByQuestion[question.id],
                isAnswerExpanded = expandedAnswers[question.id] == true,
                onSelectOption = { optIndex -> selectedOptionByQuestion[question.id] = optIndex },
                onToggleAnswer = {
                  expandedAnswers[question.id] = !(expandedAnswers[question.id] ?: false)
                },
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
  onSelectOption: (Int) -> Unit,
  onToggleAnswer: () -> Unit,
) {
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
        val meta = listOfNotNull(subjectName, chapterTitle).joinToString(" • ")
        if (meta.isNotBlank()) {
          Text(meta, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        }
      }

      Spacer(Modifier.height(10.dp))

      Text(
        text = question.questionText,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = DarkNavy,
      )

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
