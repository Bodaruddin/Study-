package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_users")
data class LocalUserEntity(
  @PrimaryKey val id: String,
  val email: String,
  val fullName: String,
  val role: String,
  val classId: String?,
  val isActive: Boolean,
  val passwordHash: String,
  val passwordSalt: String,
  val createdAtMillis: Long,
)

@Entity(tableName = "classes")
data class ClassEntity(
  @PrimaryKey val id: String,
  val name: String,
  val description: String,
  val sortOrder: Int,
  val createdAtMillis: Long,
)

@Entity(tableName = "subjects")
data class SubjectEntity(
  @PrimaryKey val id: String,
  val classId: String,
  val name: String,
  val iconKey: String,
  val colorKey: String,
  val description: String,
  val createdAtMillis: Long,
)

@Entity(tableName = "chapters")
data class ChapterEntity(
  @PrimaryKey val id: String,
  val classId: String,
  val subjectId: String,
  val title: String,
  val chapterNumber: Int,
  val description: String,
  val createdAtMillis: Long,
)

@Entity(tableName = "notes")
data class NoteEntity(
  @PrimaryKey val id: String,
  val classId: String,
  val subjectId: String,
  val chapterId: String,
  val title: String,
  val description: String,
  val pdfUrl: String,
  val storagePath: String,
  val fileSizeBytes: Long,
  val isPublished: Boolean,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Entity(tableName = "videos")
data class VideoEntity(
  @PrimaryKey val id: String,
  val classId: String,
  val subjectId: String,
  val chapterId: String,
  val title: String,
  val description: String,
  val youtubeUrl: String,
  val youtubeVideoId: String,
  val thumbnailUrl: String,
  val durationText: String,
  val isPublished: Boolean,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Entity(tableName = "questions")
data class QuestionEntity(
  @PrimaryKey val id: String,
  val classId: String,
  val subjectId: String,
  val chapterId: String,
  val category: String = "important",
  val questionText: String,
  val answerText: String,
  val optionsJson: String,
  val correctOptionIndex: Int?,
  val pdfUrl: String = "",
  val storagePath: String = "",
  val fileSizeBytes: Long = 0L,
  val isPublished: Boolean,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val itemType: String,
  val itemId: String,
  val createdAtMillis: Long,
)

@Entity(tableName = "notifications")
data class NotificationEntity(
  @PrimaryKey val id: String,
  val title: String,
  val message: String,
  val targetRole: String,
  val targetClassId: String?,
  val isRead: Boolean,
  val createdAtMillis: Long,
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val appStatus: String,
  val maintenanceMode: Boolean,
  val allowDownloads: Boolean,
  val welcomeBannerText: String,
)

@Entity(tableName = "downloaded_notes")
data class DownloadedNoteEntity(
  @PrimaryKey val noteId: String,
  val title: String,
  val subjectName: String,
  val className: String,
  val localFilePath: String,
  val fileSizeBytes: Long,
  val downloadedAtMillis: Long,
)
