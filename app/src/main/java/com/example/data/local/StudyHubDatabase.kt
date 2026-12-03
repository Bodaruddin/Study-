package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyHubDao {
  // Users
  @Query("SELECT * FROM local_users ORDER BY createdAtMillis DESC")
  fun observeUsers(): Flow<List<LocalUserEntity>>

  @Query("SELECT COUNT(*) FROM local_users WHERE role = 'admin'")
  suspend fun countAdmins(): Int

  @Query("SELECT * FROM local_users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
  suspend fun findUserByEmail(email: String): LocalUserEntity?

  @Query("SELECT * FROM local_users WHERE LOWER(fullName) = LOWER(:name) ORDER BY CASE WHEN role = 'admin' THEN 0 ELSE 1 END LIMIT 1")
  suspend fun findUserByName(name: String): LocalUserEntity?

  @Query("SELECT * FROM local_users WHERE id = :id LIMIT 1")
  suspend fun findUserById(id: String): LocalUserEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUser(user: LocalUserEntity)

  @Query("DELETE FROM local_users WHERE id = :id")
  suspend fun deleteUser(id: String)

  // Classes
  @Query("SELECT * FROM classes ORDER BY sortOrder ASC, createdAtMillis ASC")
  fun observeClasses(): Flow<List<ClassEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertClass(entity: ClassEntity)

  @Query("DELETE FROM classes WHERE id = :id")
  suspend fun deleteClass(id: String)

  // Subjects
  @Query("SELECT * FROM subjects ORDER BY createdAtMillis ASC")
  fun observeSubjects(): Flow<List<SubjectEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSubject(entity: SubjectEntity)

  @Query("DELETE FROM subjects WHERE id = :id")
  suspend fun deleteSubject(id: String)

  @Query("DELETE FROM subjects WHERE classId = :classId")
  suspend fun deleteSubjectsForClass(classId: String)

  // Chapters
  @Query("SELECT * FROM chapters ORDER BY chapterNumber ASC, createdAtMillis ASC")
  fun observeChapters(): Flow<List<ChapterEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChapter(entity: ChapterEntity)

  @Query("DELETE FROM chapters WHERE id = :id")
  suspend fun deleteChapter(id: String)

  @Query("DELETE FROM chapters WHERE subjectId = :subjectId")
  suspend fun deleteChaptersForSubject(subjectId: String)

  // Notes
  @Query("SELECT * FROM notes ORDER BY createdAtMillis DESC")
  fun observeNotes(): Flow<List<NoteEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNote(entity: NoteEntity)

  @Query("DELETE FROM notes WHERE id = :id")
  suspend fun deleteNote(id: String)

  @Query("DELETE FROM notes WHERE chapterId = :chapterId")
  suspend fun deleteNotesForChapter(chapterId: String)

  // Videos
  @Query("SELECT * FROM videos ORDER BY createdAtMillis DESC")
  fun observeVideos(): Flow<List<VideoEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertVideo(entity: VideoEntity)

  @Query("DELETE FROM videos WHERE id = :id")
  suspend fun deleteVideo(id: String)

  @Query("DELETE FROM videos WHERE chapterId = :chapterId")
  suspend fun deleteVideosForChapter(chapterId: String)

  // Questions
  @Query("SELECT * FROM questions ORDER BY createdAtMillis DESC")
  fun observeQuestions(): Flow<List<QuestionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQuestion(entity: QuestionEntity)

  @Query("DELETE FROM questions WHERE id = :id")
  suspend fun deleteQuestion(id: String)

  @Query("DELETE FROM questions WHERE chapterId = :chapterId")
  suspend fun deleteQuestionsForChapter(chapterId: String)

  // Bookmarks
  @Query("SELECT * FROM bookmarks WHERE userId = :userId ORDER BY createdAtMillis DESC")
  fun observeBookmarks(userId: String): Flow<List<BookmarkEntity>>

  @Query("SELECT * FROM bookmarks WHERE userId = :userId AND itemType = :itemType AND itemId = :itemId LIMIT 1")
  suspend fun findBookmark(userId: String, itemType: String, itemId: String): BookmarkEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmark(entity: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE userId = :userId AND itemType = :itemType AND itemId = :itemId")
  suspend fun deleteBookmark(userId: String, itemType: String, itemId: String)

  // Notifications
  @Query("SELECT * FROM notifications ORDER BY createdAtMillis DESC")
  fun observeNotifications(): Flow<List<NotificationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNotification(entity: NotificationEntity)

  @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
  suspend fun markNotificationRead(id: String)

  @Query("DELETE FROM notifications WHERE id = :id")
  suspend fun deleteNotification(id: String)

  // App Settings
  @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
  fun observeSettings(): Flow<AppSettingsEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSettings(entity: AppSettingsEntity)

  // Downloaded Notes
  @Query("SELECT * FROM downloaded_notes ORDER BY downloadedAtMillis DESC")
  fun observeDownloadedNotes(): Flow<List<DownloadedNoteEntity>>

  @Query("SELECT * FROM downloaded_notes WHERE noteId = :noteId LIMIT 1")
  suspend fun findDownloadedNote(noteId: String): DownloadedNoteEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDownloadedNote(entity: DownloadedNoteEntity)

  @Query("DELETE FROM downloaded_notes WHERE noteId = :noteId")
  suspend fun deleteDownloadedNote(noteId: String)
}

@Database(
  entities = [
    LocalUserEntity::class,
    ClassEntity::class,
    SubjectEntity::class,
    ChapterEntity::class,
    NoteEntity::class,
    VideoEntity::class,
    QuestionEntity::class,
    BookmarkEntity::class,
    NotificationEntity::class,
    AppSettingsEntity::class,
    DownloadedNoteEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class StudyHubDatabase : RoomDatabase() {
  abstract fun dao(): StudyHubDao
}
