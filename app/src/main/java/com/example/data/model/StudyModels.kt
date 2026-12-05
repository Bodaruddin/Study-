package com.example.data.model

enum class UserRole(val raw: String) {
  ADMIN("admin"),
  STUDENT("student");

  companion object {
    fun fromRaw(raw: String?): UserRole =
      entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: STUDENT
  }
}

data class UserProfile(
  val id: String,
  val email: String,
  val fullName: String,
  val role: UserRole,
  val classId: String? = null,
  val isActive: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class StudyClass(
  val id: String,
  val name: String,
  val description: String = "",
  val sortOrder: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class Subject(
  val id: String,
  val classId: String,
  val name: String,
  val iconKey: String = "book",
  val colorKey: String = "blue",
  val description: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class Chapter(
  val id: String,
  val classId: String,
  val subjectId: String,
  val title: String,
  val chapterNumber: Int = 1,
  val description: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class StudyNote(
  val id: String,
  val classId: String,
  val subjectId: String,
  val chapterId: String,
  val title: String,
  val description: String = "",
  val pdfUrl: String,
  val storagePath: String = "",
  val fileSizeBytes: Long = 0L,
  val isPublished: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class StudyVideo(
  val id: String,
  val classId: String,
  val subjectId: String,
  val chapterId: String,
  val title: String,
  val description: String = "",
  val youtubeUrl: String,
  val youtubeVideoId: String,
  val thumbnailUrl: String,
  val durationText: String = "",
  val isPublished: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class QuestionCategory(
  val raw: String,
  val label: String,
  val shortLabel: String = label,
) {
  val isBuiltIn: Boolean
    get() =
      raw.equals(IMPORTANT.raw, ignoreCase = true) ||
        raw.equals(PREVIOUS.raw, ignoreCase = true) ||
        raw.equals(PDF.raw, ignoreCase = true)

  companion object {
    val IMPORTANT = QuestionCategory("important", "Important Questions", "Important")
    val PREVIOUS = QuestionCategory("previous", "Previous Questions", "Previous")
    val PDF = QuestionCategory("pdf", "PDF Questions", "PDF")
    val defaults: List<QuestionCategory> = listOf(IMPORTANT, PREVIOUS, PDF)

    fun fromRaw(raw: String?): QuestionCategory {
      val clean = raw?.trim().orEmpty()
      if (clean.isBlank()) return IMPORTANT
      defaults.firstOrNull {
        it.raw.equals(clean, ignoreCase = true) ||
          it.shortLabel.equals(clean, ignoreCase = true) ||
          it.label.equals(clean, ignoreCase = true)
      }?.let { return it }
      return QuestionCategory(raw = clean, label = clean, shortLabel = clean)
    }

    fun custom(name: String): QuestionCategory = fromRaw(name)

    fun allFromQuestions(
      questions: List<StudyQuestion>,
      extraCategories: List<QuestionCategory> = emptyList(),
    ): List<QuestionCategory> {
      val ordered = LinkedHashMap<String, QuestionCategory>()
      (defaults + extraCategories + questions.map { it.category }).forEach { cat ->
        val key = cat.raw.trim().lowercase()
        if (key.isNotBlank() && !ordered.containsKey(key)) {
          ordered[key] = cat
        }
      }
      return ordered.values.toList()
    }

    fun mergeConfigured(
      configured: List<QuestionCategory>,
      questions: List<StudyQuestion>,
    ): List<QuestionCategory> {
      if (configured.isEmpty()) return allFromQuestions(questions)
      val ordered = LinkedHashMap<String, QuestionCategory>()
      (configured + questions.map { it.category }).forEach { cat ->
        val key = cat.raw.trim().lowercase()
        if (key.isNotBlank() && !ordered.containsKey(key)) {
          ordered[key] = cat
        }
      }
      return ordered.values.toList()
    }

    fun forStudent(
      questions: List<StudyQuestion>,
      configured: List<QuestionCategory> = emptyList(),
    ): List<QuestionCategory> {
      if (questions.isEmpty()) {
        return configured.ifEmpty { defaults }
      }
      val ordered = LinkedHashMap<String, QuestionCategory>()
      val questionCats = questions.map { it.category }
      val seed =
        if (configured.isNotEmpty()) {
          configured.filter { cfg ->
            questionCats.any { it.raw.equals(cfg.raw, ignoreCase = true) }
          } + questionCats
        } else {
          defaults.filter { def ->
            questionCats.any { it.raw.equals(def.raw, ignoreCase = true) } ||
              (def == PDF && questions.any { it.hasPdf })
          } + questionCats
        }
      seed.forEach { cat ->
        val key = cat.raw.trim().lowercase()
        if (key.isNotBlank() && !ordered.containsKey(key)) {
          ordered[key] = cat
        }
      }
      return ordered.values.toList()
    }
  }
}

object QuestionCategoryCodec {
  fun decode(
    jsonRaw: String?,
    legacyCustomNames: Set<String> = emptySet(),
  ): List<QuestionCategory> {
    if (!jsonRaw.isNullOrBlank()) {
      val parsed = parseJsonArray(jsonRaw)
      if (parsed.isNotEmpty()) return parsed
    }
    val legacyCustom = legacyCustomNames.sortedBy { it.lowercase() }.map { QuestionCategory.custom(it) }
    val ordered = LinkedHashMap<String, QuestionCategory>()
    (QuestionCategory.defaults + legacyCustom).forEach { cat ->
      val key = cat.raw.trim().lowercase()
      if (key.isNotBlank() && !ordered.containsKey(key)) {
        ordered[key] = cat
      }
    }
    return ordered.values.toList()
  }

  fun encode(categories: List<QuestionCategory>): String =
    buildString {
      append('[')
      categories.forEachIndexed { index, cat ->
        if (index > 0) append(',')
        append("{\"raw\":\"")
        append(escapeJson(cat.raw))
        append("\",\"label\":\"")
        append(escapeJson(cat.label))
        append("\",\"shortLabel\":\"")
        append(escapeJson(cat.shortLabel))
        append("\"}")
      }
      append(']')
    }

  fun removeCategory(
    current: List<QuestionCategory>,
    rawOrLabel: String,
  ): List<QuestionCategory> {
    val clean = rawOrLabel.trim()
    if (clean.isBlank()) return current
    val byRaw = current.filterNot { it.raw.trim().equals(clean, ignoreCase = true) }
    if (byRaw.size < current.size) return byRaw
    return current.filterNot {
      it.label.trim().equals(clean, ignoreCase = true) ||
        it.shortLabel.trim().equals(clean, ignoreCase = true)
    }
  }

  fun renameCategory(
    current: List<QuestionCategory>,
    oldRaw: String,
    newCategory: QuestionCategory,
  ): List<QuestionCategory> {
    val cleanOld = oldRaw.trim()
    if (cleanOld.isBlank() || newCategory.raw.isBlank()) return current
    val updated = mutableListOf<QuestionCategory>()
    var inserted = false
    current.forEach { cat ->
      if (cat.raw.trim().equals(cleanOld, ignoreCase = true)) {
        if (!inserted && updated.none { it.raw.trim().equals(newCategory.raw.trim(), ignoreCase = true) }) {
          updated.add(newCategory)
          inserted = true
        }
      } else if (!cat.raw.trim().equals(newCategory.raw.trim(), ignoreCase = true)) {
        updated.add(cat)
      }
    }
    if (!inserted) {
      updated.add(newCategory)
    }
    return updated
  }

  private fun escapeJson(value: String): String =
    buildString(value.length) {
      for (ch in value) {
        when (ch) {
          '\\' -> append("\\\\")
          '"' -> append("\\\"")
          '\n' -> append("\\n")
          '\r' -> append("\\r")
          '\t' -> append("\\t")
          else -> append(ch)
        }
      }
    }

  private fun parseJsonArray(jsonRaw: String): List<QuestionCategory> {
    val objects = extractObjectStrings(jsonRaw)
    if (objects.isEmpty()) return emptyList()
    val ordered = LinkedHashMap<String, QuestionCategory>()
    for (objStr in objects) {
      val fields = parseObjectFields(objStr)
      val raw = fields["raw"]?.trim().orEmpty()
      if (raw.isBlank()) continue
      val label = fields["label"]?.trim()?.ifBlank { raw } ?: raw
      val shortLabel = fields["shortLabel"]?.trim()?.ifBlank { label } ?: label
      val key = raw.lowercase()
      if (!ordered.containsKey(key)) {
        ordered[key] = QuestionCategory(raw = raw, label = label, shortLabel = shortLabel)
      }
    }
    return ordered.values.toList()
  }

  private fun extractObjectStrings(json: String): List<String> {
    val result = mutableListOf<String>()
    var inString = false
    var escaped = false
    var depth = 0
    var startIdx = -1
    for (i in json.indices) {
      val ch = json[i]
      if (escaped) {
        escaped = false
        continue
      }
      if (ch == '\\' && inString) {
        escaped = true
        continue
      }
      if (ch == '"') {
        inString = !inString
        continue
      }
      if (!inString) {
        if (ch == '{') {
          if (depth == 0) startIdx = i
          depth++
        } else if (ch == '}' && depth > 0) {
          depth--
          if (depth == 0 && startIdx >= 0) {
            result.add(json.substring(startIdx, i + 1))
            startIdx = -1
          }
        }
      }
    }
    return result
  }

  private fun parseObjectFields(objStr: String): Map<String, String> {
    val fields = LinkedHashMap<String, String>()
    var i = 0
    val n = objStr.length
    fun skipWhitespace() {
      while (i < n && (objStr[i].isWhitespace() || objStr[i] == '{' || objStr[i] == ',' || objStr[i] == '}')) {
        i++
      }
    }
    fun readJsonString(): String? {
      while (i < n && objStr[i] != '"') {
        if (objStr[i] == '}') return null
        i++
      }
      if (i >= n) return null
      i++ // skip opening quote
      val sb = StringBuilder()
      while (i < n) {
        val ch = objStr[i++]
        when {
          ch == '\\' && i < n -> {
            val esc = objStr[i++]
            when (esc) {
              '\\' -> sb.append('\\')
              '"' -> sb.append('"')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              else -> sb.append(esc)
            }
          }
          ch == '"' -> return sb.toString()
          else -> sb.append(ch)
        }
      }
      return null
    }

    while (i < n) {
      skipWhitespace()
      if (i >= n) break
      val key = readJsonString() ?: break
      while (i < n && objStr[i] != ':') i++
      if (i >= n) break
      i++ // skip ':'
      while (i < n && objStr[i].isWhitespace()) i++
      if (i < n && objStr[i] == '"') {
        val value = readJsonString() ?: break
        fields[key] = value
      } else {
        while (i < n && objStr[i] != ',' && objStr[i] != '}') i++
      }
    }
    return fields
  }
}

data class StudyQuestion(
  val id: String,
  val classId: String,
  val subjectId: String,
  val chapterId: String = "",
  val category: QuestionCategory = QuestionCategory.IMPORTANT,
  val questionText: String,
  val answerText: String = "",
  val options: List<String> = emptyList(),
  val correctOptionIndex: Int? = null,
  val pdfUrl: String = "",
  val storagePath: String = "",
  val fileSizeBytes: Long = 0L,
  val isPublished: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val hasPdf: Boolean get() = pdfUrl.isNotBlank() || storagePath.isNotBlank()

  fun toViewerNote(): StudyNote =
    StudyNote(
      id = id,
      classId = classId,
      subjectId = subjectId,
      chapterId = chapterId,
      title = questionText,
      description = answerText,
      pdfUrl = pdfUrl,
      storagePath = storagePath,
      fileSizeBytes = fileSizeBytes,
      isPublished = isPublished,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis,
    )
}

enum class BookmarkItemType(val raw: String) {
  NOTE("note"),
  VIDEO("video");

  companion object {
    fun fromRaw(raw: String?): BookmarkItemType =
      entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: NOTE
  }
}

data class BookmarkItem(
  val id: String,
  val userId: String,
  val itemType: BookmarkItemType,
  val itemId: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class AppNotification(
  val id: String,
  val title: String,
  val message: String,
  val targetRole: String = "student",
  val targetClassId: String? = null,
  val isRead: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class AppSettings(
  val appStatus: String = "All Systems Working",
  val maintenanceMode: Boolean = false,
  val allowDownloads: Boolean = true,
  val welcomeBannerText: String = "Keep Learning and Achieve More...",
)

data class DownloadedNote(
  val noteId: String,
  val title: String,
  val subjectName: String,
  val className: String,
  val localFilePath: String,
  val fileSizeBytes: Long,
  val downloadedAtMillis: Long,
)

data class AuthSession(
  val user: UserProfile,
  val accessToken: String = "",
  val refreshToken: String = "",
)

data class YouTubeMetadata(
  val videoId: String,
  val title: String,
  val authorName: String,
  val thumbnailUrl: String,
)

data class StudyHubSnapshot(
  val classes: List<StudyClass> = emptyList(),
  val subjects: List<Subject> = emptyList(),
  val chapters: List<Chapter> = emptyList(),
  val notes: List<StudyNote> = emptyList(),
  val videos: List<StudyVideo> = emptyList(),
  val questions: List<StudyQuestion> = emptyList(),
  val students: List<UserProfile> = emptyList(),
  val bookmarks: List<BookmarkItem> = emptyList(),
  val notifications: List<AppNotification> = emptyList(),
  val downloadedNotes: List<DownloadedNote> = emptyList(),
  val settings: AppSettings = AppSettings(),
)

data class DatabaseTableCheck(
  val tableName: String,
  val isHealthy: Boolean,
  val rowCount: Int,
  val statusMessage: String,
)

data class DatabaseDiagnosticReport(
  val isCloudMode: Boolean,
  val endpointLabel: String,
  val checks: List<DatabaseTableCheck>,
  val viewCacheBytes: Long,
  val downloadsBytes: Long,
  val checkedAtMillis: Long = System.currentTimeMillis(),
)
