package com.example

import com.example.data.local.PasswordHasher
import com.example.data.model.AppNotification
import com.example.data.model.BookmarkItem
import com.example.data.model.BookmarkItemType
import com.example.data.model.Chapter
import com.example.data.model.DownloadedNote
import com.example.data.model.QuestionCategory
import com.example.data.model.QuestionCategoryCodec
import com.example.data.model.StudyClass
import com.example.data.model.StudyHubSnapshot
import com.example.data.model.StudyNote
import com.example.data.model.StudyQuestion
import com.example.data.model.StudyVideo
import com.example.data.model.Subject
import com.example.data.model.UserRole
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.YouTubeHelper
import com.example.data.repository.StudyHubRepository
import com.example.data.repository.StudySnapshotFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun youtubeUrlExtraction_handlesStandardShortAndEmbedLinks() {
    assertEquals("dQw4w9WgXcQ", YouTubeHelper.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    assertEquals("dQw4w9WgXcQ", YouTubeHelper.extractVideoId("https://youtu.be/dQw4w9WgXcQ?t=12"))
    assertEquals("dQw4w9WgXcQ", YouTubeHelper.extractVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
    assertEquals("dQw4w9WgXcQ", YouTubeHelper.extractVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
    assertNull(YouTubeHelper.extractVideoId("https://example.com/not-youtube"))
  }

  @Test
  fun passwordHasher_verifiesCorrectAndRejectsWrongPasswords() {
    val salt = PasswordHasher.generateSalt()
    val hash = PasswordHasher.hash("StudyHub@2026", salt)
    assertTrue(PasswordHasher.verify("StudyHub@2026", salt, hash))
    assertFalse(PasswordHasher.verify("WrongPassword", salt, hash))
  }

  @Test
  fun supabaseConfig_validatesUrlsAndRejectsServiceRoleKeys() {
    assertEquals("https://demo.supabase.co", SupabaseConfig.normalizeUrl("demo.supabase.co/"))
    assertTrue(SupabaseConfig.isServiceRoleKey("sb_secret_dummy_token"))
    // Base64URL of {"role":"service_role"} = eyJyb2xlIjoic2VydmljZV9yb2xlIn0
    assertTrue(SupabaseConfig.isServiceRoleKey("eyJhbGciOiJIUzI1NiJ9.eyJyb2xlIjoic2VydmljZV9yb2xlIn0.sig"))
    assertFalse(SupabaseConfig.isServiceRoleKey("sb_publishable_demo_token"))
    assertFalse(SupabaseConfig.isValidPair("https://demo.supabase.co", "sb_secret_dummy_token"))
    assertTrue(SupabaseConfig.isValidPair("https://demo.supabase.co", "sb_publishable_demo_token"))

    SupabaseConfig.setRuntimeConfig("demo.supabase.co/", "sb_publishable_demo_token")
    assertTrue(SupabaseConfig.hasRuntimeOverride)
    assertEquals("https://demo.supabase.co", SupabaseConfig.url)
    SupabaseConfig.clearRuntimeConfig()
    assertFalse(SupabaseConfig.hasRuntimeOverride)
    assertTrue(SupabaseConfig.isConfigured)
    assertTrue(SupabaseConfig.url.startsWith("https://"))
  }

  @Test
  fun snapshotFilter_class10StudentOnlySeesClass10Content() {
    val snapshot =
      StudyHubSnapshot(
        classes =
          listOf(
            StudyClass(id = "cls-9", name = "Class 9th", sortOrder = 1),
            StudyClass(id = "cls-10", name = "Class 10th", sortOrder = 2),
            StudyClass(id = "cls-12", name = "Class 12th", sortOrder = 3),
          ),
        subjects =
          listOf(
            Subject(id = "sub-9-math", classId = "cls-9", name = "Math 9"),
            Subject(id = "sub-10-math", classId = "cls-10", name = "Mathematics"),
            Subject(id = "sub-12-phys", classId = "cls-12", name = "Physics 12"),
          ),
        chapters =
          listOf(
            Chapter(id = "ch-9", classId = "cls-9", subjectId = "sub-9-math", title = "Number System", chapterNumber = 1),
            Chapter(id = "ch-10", classId = "cls-10", subjectId = "sub-10-math", title = "Quadratic Equations", chapterNumber = 1),
            Chapter(id = "ch-12", classId = "cls-12", subjectId = "sub-12-phys", title = "Electrostatics", chapterNumber = 1),
          ),
        notes =
          listOf(
            StudyNote(id = "note-9", classId = "cls-9", subjectId = "sub-9-math", chapterId = "ch-9", title = "Class 9 Notes", pdfUrl = "/tmp/9.pdf", isPublished = true),
            StudyNote(id = "note-10-pub", classId = "cls-10", subjectId = "sub-10-math", chapterId = "ch-10", title = "Class 10 Notes", pdfUrl = "/tmp/10.pdf", isPublished = true),
            StudyNote(id = "note-10-draft", classId = "cls-10", subjectId = "sub-10-math", chapterId = "ch-10", title = "Draft 10 Notes", pdfUrl = "/tmp/10d.pdf", isPublished = false),
            StudyNote(id = "note-12", classId = "cls-12", subjectId = "sub-12-phys", chapterId = "ch-12", title = "Class 12 Notes", pdfUrl = "/tmp/12.pdf", isPublished = true),
          ),
        videos =
          listOf(
            StudyVideo(id = "vid-9", classId = "cls-9", subjectId = "sub-9-math", chapterId = "ch-9", title = "Class 9 Video", youtubeUrl = "https://youtu.be/abc12345678", youtubeVideoId = "abc12345678", thumbnailUrl = "", isPublished = true),
            StudyVideo(id = "vid-10-pub", classId = "cls-10", subjectId = "sub-10-math", chapterId = "ch-10", title = "Class 10 Video", youtubeUrl = "https://youtu.be/xyz12345678", youtubeVideoId = "xyz12345678", thumbnailUrl = "", isPublished = true),
            StudyVideo(id = "vid-10-draft", classId = "cls-10", subjectId = "sub-10-math", chapterId = "ch-10", title = "Draft 10 Video", youtubeUrl = "https://youtu.be/drf12345678", youtubeVideoId = "drf12345678", thumbnailUrl = "", isPublished = false),
          ),
        questions =
          listOf(
            StudyQuestion(id = "q-9", classId = "cls-9", subjectId = "sub-9-math", chapterId = "ch-9", questionText = "Class 9 Q", answerText = "9"),
            StudyQuestion(
              id = "q-10-pub",
              classId = "cls-10",
              subjectId = "sub-10-math",
              chapterId = "ch-10",
              category = QuestionCategory.PDF,
              questionText = "Class 10 PDF Q",
              pdfUrl = "https://demo.supabase.co/questions/q-10-pub.pdf",
              storagePath = "questions/q-10-pub.pdf",
              fileSizeBytes = 512,
            ),
            StudyQuestion(id = "q-10-draft", classId = "cls-10", subjectId = "sub-10-math", chapterId = "ch-10", questionText = "Draft 10 Q", answerText = "10", isPublished = false),
          ),
        bookmarks =
          listOf(
            BookmarkItem(id = "bm-1", userId = "stu-1", itemType = BookmarkItemType.NOTE, itemId = "note-9"),
            BookmarkItem(id = "bm-2", userId = "stu-1", itemType = BookmarkItemType.NOTE, itemId = "note-10-pub"),
            BookmarkItem(id = "bm-3", userId = "stu-1", itemType = BookmarkItemType.VIDEO, itemId = "vid-9"),
            BookmarkItem(id = "bm-4", userId = "stu-1", itemType = BookmarkItemType.VIDEO, itemId = "vid-10-pub"),
          ),
        downloadedNotes =
          listOf(
            DownloadedNote(noteId = "note-9", title = "Class 9 Notes", subjectName = "Math 9", className = "Class 9th", localFilePath = "/tmp/9.pdf", fileSizeBytes = 100, downloadedAtMillis = 1),
            DownloadedNote(noteId = "note-10-pub", title = "Class 10 Notes", subjectName = "Mathematics", className = "Class 10th", localFilePath = "/tmp/10.pdf", fileSizeBytes = 200, downloadedAtMillis = 2),
            DownloadedNote(noteId = "q-10-pub", title = "Class 10 PDF Q", subjectName = "Mathematics", className = "Class 10th", localFilePath = "/tmp/q10.pdf", fileSizeBytes = 512, downloadedAtMillis = 3),
          ),
        notifications =
          listOf(
            AppNotification(id = "n-all", title = "Welcome", message = "All students", targetRole = "student", targetClassId = null),
            AppNotification(id = "n-9", title = "Class 9", message = "Only 9", targetRole = "student", targetClassId = "cls-9"),
            AppNotification(id = "n-10", title = "Class 10", message = "Only 10", targetRole = "student", targetClassId = "cls-10"),
            AppNotification(id = "n-admin", title = "Admin", message = "Only admin", targetRole = "admin", targetClassId = null),
          ),
      )

    val filtered = StudySnapshotFilter.filterForRole(snapshot, UserRole.STUDENT, "cls-10")

    assertEquals(listOf("cls-10"), filtered.classes.map { it.id })
    assertEquals(listOf("sub-10-math"), filtered.subjects.map { it.id })
    assertEquals(listOf("ch-10"), filtered.chapters.map { it.id })
    assertEquals(listOf("note-10-pub"), filtered.notes.map { it.id })
    assertEquals(listOf("vid-10-pub"), filtered.videos.map { it.id })
    assertEquals(listOf("q-10-pub"), filtered.questions.map { it.id })
    assertEquals(listOf("bm-2", "bm-4"), filtered.bookmarks.map { it.id })
    assertEquals(listOf("note-10-pub", "q-10-pub"), filtered.downloadedNotes.map { it.noteId })
    assertEquals(listOf("n-all", "n-10"), filtered.notifications.map { it.id })

    val adminFiltered = StudySnapshotFilter.filterForRole(snapshot, UserRole.ADMIN, null)
    assertEquals(3, adminFiltered.classes.size)
    assertEquals(4, adminFiltered.notes.size)
  }

  @Test
  fun userRole_autoDetectsAdminAndStudentRoles() {
    assertEquals(UserRole.ADMIN, UserRole.fromRaw("admin"))
    assertEquals(UserRole.ADMIN, UserRole.fromRaw("ADMIN"))
    assertEquals(UserRole.STUDENT, UserRole.fromRaw("student"))
    assertEquals(UserRole.STUDENT, UserRole.fromRaw(null))
  }

  @Test
  fun loginIdentifier_resolvesNameAndEmail() {
    assertEquals("momrooj@nextgen.local", StudyHubRepository.resolveSupabaseLoginEmail("Momrooj"))
    assertEquals("momroojali35@gmail.com", StudyHubRepository.resolveSupabaseLoginEmail("  MomroojAli35@gmail.com "))
  }

  @Test
  fun questionCategory_parsesRawAndConvertsPdfQuestionToViewerNote() {
    assertEquals(QuestionCategory.PDF, QuestionCategory.fromRaw("pdf"))
    assertEquals(QuestionCategory.PREVIOUS, QuestionCategory.fromRaw("PREVIOUS"))
    assertEquals(QuestionCategory.IMPORTANT, QuestionCategory.fromRaw("important"))
    assertEquals(QuestionCategory.IMPORTANT, QuestionCategory.fromRaw(null))

    val pdfQuestion =
      StudyQuestion(
        id = "q-pdf-1",
        classId = "cls-10",
        subjectId = "sub-10",
        chapterId = "ch-10",
        category = QuestionCategory.PREVIOUS,
        questionText = "2024 Board Paper Set A",
        answerText = "All sections solved",
        pdfUrl = "https://example.com/paper.pdf",
        storagePath = "questions/q-pdf-1.pdf",
        fileSizeBytes = 2048L,
      )
    assertTrue(pdfQuestion.hasPdf)
    val viewerNote = pdfQuestion.toViewerNote()
    assertEquals("q-pdf-1", viewerNote.id)
    assertEquals("2024 Board Paper Set A", viewerNote.title)
    assertEquals("All sections solved", viewerNote.description)
    assertEquals("questions/q-pdf-1.pdf", viewerNote.storagePath)
    assertEquals(2048L, viewerNote.fileSizeBytes)
  }

  @Test
  fun snapshotFilter_preservesOfflineDownloadsWhenRemoteCatalogIsEmpty() {
    val offlineSnapshot =
      StudyHubSnapshot(
        downloadedNotes =
          listOf(
            DownloadedNote(
              noteId = "note-10-offline",
              title = "Offline Chapter 1",
              subjectName = "Mathematics",
              className = "Class 10th",
              localFilePath = "/tmp/offline1.pdf",
              fileSizeBytes = 1024L,
              downloadedAtMillis = 100L,
            ),
          ),
      )

    val filtered = StudySnapshotFilter.filterForRole(offlineSnapshot, UserRole.STUDENT, "cls-10")
    assertEquals(listOf("note-10-offline"), filtered.downloadedNotes.map { it.noteId })
  }

  @Test
  fun questionCategory_supportsCustomCategoriesAndOptionalChapter() {
    val custom = QuestionCategory.custom("  Model Paper  ")
    assertEquals("Model Paper", custom.raw)
    assertEquals("Model Paper", custom.label)
    assertFalse(custom.isBuiltIn)

    val q =
      StudyQuestion(
        id = "q-custom-1",
        classId = "cls-10",
        subjectId = "sub-10",
        category = QuestionCategory.fromRaw("Model Paper"),
        questionText = "2026 Model Paper Set 1",
        pdfUrl = "https://example.com/model.pdf",
      )
    assertEquals("", q.chapterId)
    assertTrue(q.hasPdf)

    val all =
      QuestionCategory.allFromQuestions(
        questions = listOf(q),
        extraCategories = listOf(QuestionCategory.custom("model paper"), QuestionCategory.custom("Guess Paper")),
      )
    assertEquals(
      listOf("important", "previous", "pdf", "model paper", "guess paper"),
      all.map { it.raw.lowercase() },
    )
  }

  @Test
  fun questionCategory_mergeConfiguredAndForStudentRespectEditedAndDeletedDefaults() {
    val configured =
      listOf(
        QuestionCategory.PREVIOUS,
        QuestionCategory(raw = "Half Yearly", label = "Half Yearly", shortLabel = "Half Yearly"),
      )
    val questions =
      listOf(
        StudyQuestion(
          id = "q-1",
          classId = "cls-10",
          subjectId = "sub-10",
          category = QuestionCategory.custom("Half Yearly"),
          questionText = "2026 Half Yearly Paper",
          answerText = "All chapters",
        ),
      )

    val adminList = QuestionCategory.mergeConfigured(configured, questions)
    assertEquals(listOf("previous", "half yearly"), adminList.map { it.raw.lowercase() })

    val studentList = QuestionCategory.forStudent(questions, configured)
    assertEquals(listOf("half yearly"), studentList.map { it.raw.lowercase() })
  }

  @Test
  fun questionCategoryCodec_encodesDecodesRenamesAndDeletesDefaultsAndCustom() {
    val initial = QuestionCategoryCodec.decode(null, setOf("Half Yearly"))
    assertEquals(listOf("important", "previous", "pdf", "half yearly"), initial.map { it.raw.lowercase() })

    val afterDeleteImportant = QuestionCategoryCodec.removeCategory(initial, "important")
    assertEquals(listOf("previous", "pdf", "half yearly"), afterDeleteImportant.map { it.raw.lowercase() })

    val afterDeletePdfByLabel = QuestionCategoryCodec.removeCategory(afterDeleteImportant, "PDF Questions")
    assertEquals(listOf("previous", "half yearly"), afterDeletePdfByLabel.map { it.raw.lowercase() })

    val renamed =
      QuestionCategoryCodec.renameCategory(
        afterDeletePdfByLabel,
        "previous",
        QuestionCategory(raw = "Past \"Exam\" Papers", label = "Past \"Exam\" Papers", shortLabel = "Past \"Exam\" Papers"),
      )
    val encoded = QuestionCategoryCodec.encode(renamed)
    val decoded = QuestionCategoryCodec.decode(encoded)
    assertEquals(listOf("Past \"Exam\" Papers", "Half Yearly"), decoded.map { it.label })
  }
}
