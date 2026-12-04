package com.example.data.repository

import com.example.data.local.AppSettingsEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ClassEntity
import com.example.data.local.DownloadedNoteEntity
import com.example.data.local.LocalUserEntity
import com.example.data.local.NoteEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.VideoEntity
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.BookmarkItem
import com.example.data.model.BookmarkItemType
import com.example.data.model.Chapter
import com.example.data.model.DownloadedNote
import com.example.data.model.QuestionCategory
import com.example.data.model.StudyClass
import com.example.data.model.StudyNote
import com.example.data.model.StudyQuestion
import com.example.data.model.StudyVideo
import com.example.data.model.Subject
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.SupabaseAppSettingsDto
import com.example.data.remote.SupabaseBookmarkDto
import com.example.data.remote.SupabaseChapterDto
import com.example.data.remote.SupabaseClassDto
import com.example.data.remote.SupabaseNoteDto
import com.example.data.remote.SupabaseNotificationDto
import com.example.data.remote.SupabaseProfileDto
import com.example.data.remote.SupabaseQuestionDto
import com.example.data.remote.SupabaseSubjectDto
import com.example.data.remote.SupabaseVideoDto
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal fun parseIsoTimestampMillis(raw: String?): Long {
  if (raw.isNullOrBlank()) return System.currentTimeMillis()
  val formats =
    listOf(
      "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
      "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
      "yyyy-MM-dd'T'HH:mm:ssXXX",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
    )
  for (fmt in formats) {
    try {
      val sdf = SimpleDateFormat(fmt, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
      val date = sdf.parse(raw)
      if (date != null) return date.time
    } catch (_: Exception) {}
  }
  return System.currentTimeMillis()
}

fun formatDateShort(millis: Long): String {
  val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
  return sdf.format(Date(millis))
}

fun formatFileSize(bytes: Long): String {
  if (bytes <= 0L) return "0 KB"
  val kb = bytes / 1024.0
  val mb = kb / 1024.0
  return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
  else String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
}

// Room -> Domain
fun LocalUserEntity.toDomain() =
  UserProfile(id, email, fullName, UserRole.fromRaw(role), classId, isActive, createdAtMillis)

fun ClassEntity.toDomain() = StudyClass(id, name, description, sortOrder, createdAtMillis)

fun SubjectEntity.toDomain() =
  Subject(id, classId, name, iconKey, colorKey, description, createdAtMillis)

fun ChapterEntity.toDomain() =
  Chapter(id, classId, subjectId, title, chapterNumber, description, createdAtMillis)

fun NoteEntity.toDomain() =
  StudyNote(
    id, classId, subjectId, chapterId, title, description,
    pdfUrl, storagePath, fileSizeBytes, isPublished, createdAtMillis, updatedAtMillis,
  )

fun VideoEntity.toDomain() =
  StudyVideo(
    id, classId, subjectId, chapterId, title, description,
    youtubeUrl, youtubeVideoId, thumbnailUrl, durationText, isPublished, createdAtMillis, updatedAtMillis,
  )

internal fun parseOptionsJson(raw: String): List<String> =
  runCatching {
    val arr = JSONArray(raw.ifBlank { "[]" })
    List(arr.length()) { idx -> arr.optString(idx).orEmpty() }.filter { it.isNotBlank() }
  }.getOrDefault(emptyList())

internal fun encodeOptionsJson(options: List<String>): String =
  JSONArray().apply { options.forEach { put(it) } }.toString()

private const val NGQ_META_PREFIX = "[NGQ_META]"
private const val NGQ_META_SUFFIX = "[/NGQ_META]"

internal data class UnpackedQuestionMeta(
  val category: QuestionCategory,
  val answerText: String,
  val pdfUrl: String,
  val storagePath: String,
  val fileSizeBytes: Long,
)

internal fun encodeQuestionLegacyMetadata(
  category: QuestionCategory,
  pdfUrl: String,
  storagePath: String,
  fileSizeBytes: Long,
  answerText: String,
): String {
  val json =
    JSONObject()
      .put("cat", category.raw)
      .put("pdf", pdfUrl)
      .put("path", storagePath)
      .put("size", fileSizeBytes)
      .toString()
  val cleanAns = answerText.trim()
  return if (cleanAns.isBlank()) {
    "$NGQ_META_PREFIX$json$NGQ_META_SUFFIX"
  } else {
    "$NGQ_META_PREFIX$json$NGQ_META_SUFFIX\n$cleanAns"
  }
}

internal fun unpackQuestionMetadata(
  rawAnswer: String?,
  rawCategory: String?,
  rawPdfUrl: String?,
  rawStoragePath: String?,
  rawFileSize: Long?,
): UnpackedQuestionMeta {
  val rawAns = rawAnswer.orEmpty()
  var packedCat: String? = null
  var packedPdf: String? = null
  var packedPath: String? = null
  var packedSize: Long? = null
  var cleanAnswer = rawAns

  if (rawAns.startsWith(NGQ_META_PREFIX)) {
    val endIdx = rawAns.indexOf(NGQ_META_SUFFIX)
    if (endIdx > NGQ_META_PREFIX.length) {
      val jsonStr = rawAns.substring(NGQ_META_PREFIX.length, endIdx)
      runCatching {
        val obj = JSONObject(jsonStr)
        packedCat = obj.optString("cat").takeIf { it.isNotBlank() }
        packedPdf = obj.optString("pdf").takeIf { it.isNotBlank() }
        packedPath = obj.optString("path").takeIf { it.isNotBlank() }
        packedSize = obj.optLong("size", 0L)
      }
      cleanAnswer = rawAns.substring(endIdx + NGQ_META_SUFFIX.length).trimStart('\n', '\r', ' ')
    }
  }

  val resolvedCategory =
    when {
      !packedCat.isNullOrBlank() -> QuestionCategory.fromRaw(packedCat)
      !rawCategory.isNullOrBlank() -> QuestionCategory.fromRaw(rawCategory)
      else -> QuestionCategory.IMPORTANT
    }
  val resolvedPdfUrl = rawPdfUrl?.takeIf { it.isNotBlank() } ?: packedPdf.orEmpty()
  val resolvedStoragePath = rawStoragePath?.takeIf { it.isNotBlank() } ?: packedPath.orEmpty()
  val resolvedSize = (rawFileSize ?: 0L).takeIf { it > 0L } ?: (packedSize ?: 0L)

  return UnpackedQuestionMeta(
    category = resolvedCategory,
    answerText = cleanAnswer,
    pdfUrl = resolvedPdfUrl,
    storagePath = resolvedStoragePath,
    fileSizeBytes = resolvedSize,
  )
}

fun QuestionEntity.toDomain(): StudyQuestion {
  val meta = unpackQuestionMetadata(answerText, category, pdfUrl, storagePath, fileSizeBytes)
  return StudyQuestion(
    id = id,
    classId = classId,
    subjectId = subjectId,
    chapterId = chapterId,
    category = meta.category,
    questionText = questionText,
    answerText = meta.answerText,
    options = parseOptionsJson(optionsJson),
    correctOptionIndex = correctOptionIndex,
    pdfUrl = meta.pdfUrl,
    storagePath = meta.storagePath,
    fileSizeBytes = meta.fileSizeBytes,
    isPublished = isPublished,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
  )
}

fun BookmarkEntity.toDomain() =
  BookmarkItem(id, userId, BookmarkItemType.fromRaw(itemType), itemId, createdAtMillis)

fun NotificationEntity.toDomain() =
  AppNotification(id, title, message, targetRole, targetClassId, isRead, createdAtMillis)

fun AppSettingsEntity.toDomain() =
  AppSettings(appStatus, maintenanceMode, allowDownloads, welcomeBannerText)

fun DownloadedNoteEntity.toDomain() =
  DownloadedNote(noteId, title, subjectName, className, localFilePath, fileSizeBytes, downloadedAtMillis)

// Supabase DTO -> Domain
fun SupabaseProfileDto.toDomain() =
  UserProfile(id, email, fullName, UserRole.fromRaw(role), classId, isActive, parseIsoTimestampMillis(createdAt))

fun SupabaseClassDto.toDomain() =
  StudyClass(id, name, description, sortOrder, parseIsoTimestampMillis(createdAt))

fun SupabaseSubjectDto.toDomain() =
  Subject(id, classId, name, iconKey, colorKey, description, parseIsoTimestampMillis(createdAt))

fun SupabaseChapterDto.toDomain() =
  Chapter(id, classId, subjectId, title, chapterNumber, description, parseIsoTimestampMillis(createdAt))

fun SupabaseNoteDto.toDomain() =
  StudyNote(
    id, classId, subjectId, chapterId, title, description,
    pdfUrl, storagePath, fileSizeBytes, isPublished,
    parseIsoTimestampMillis(createdAt), parseIsoTimestampMillis(updatedAt),
  )

fun SupabaseVideoDto.toDomain() =
  StudyVideo(
    id, classId, subjectId, chapterId, title, description,
    youtubeUrl, youtubeVideoId, thumbnailUrl, durationText, isPublished,
    parseIsoTimestampMillis(createdAt), parseIsoTimestampMillis(updatedAt),
  )

fun SupabaseQuestionDto.toDomain(): StudyQuestion {
  val meta = unpackQuestionMetadata(answerText, category, pdfUrl, storagePath, fileSizeBytes)
  return StudyQuestion(
    id = id,
    classId = classId,
    subjectId = subjectId,
    chapterId = chapterId.orEmpty(),
    category = meta.category,
    questionText = questionText,
    answerText = meta.answerText,
    options = options.orEmpty().filter { it.isNotBlank() },
    correctOptionIndex = correctOptionIndex,
    pdfUrl = meta.pdfUrl,
    storagePath = meta.storagePath,
    fileSizeBytes = meta.fileSizeBytes,
    isPublished = isPublished,
    createdAtMillis = parseIsoTimestampMillis(createdAt),
    updatedAtMillis = parseIsoTimestampMillis(updatedAt),
  )
}

fun SupabaseBookmarkDto.toDomain() =
  BookmarkItem(id, userId, BookmarkItemType.fromRaw(itemType), itemId, parseIsoTimestampMillis(createdAt))

fun SupabaseNotificationDto.toDomain() =
  AppNotification(id, title, message, targetRole, targetClassId, false, parseIsoTimestampMillis(createdAt))

fun SupabaseAppSettingsDto.toDomain() =
  AppSettings(appStatus, maintenanceMode, allowDownloads, welcomeBannerText)
