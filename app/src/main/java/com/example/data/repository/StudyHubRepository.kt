package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AppSettingsEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ClassEntity
import com.example.data.local.DownloadedNoteEntity
import com.example.data.local.LocalUserEntity
import com.example.data.local.NoteEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PasswordHasher
import com.example.data.local.PdfFileManager
import com.example.data.local.PickedPdfFile
import com.example.data.local.SessionPreferences
import com.example.data.local.StudyHubDao
import com.example.data.local.SubjectEntity
import com.example.data.local.VideoEntity
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.AuthSession
import com.example.data.model.BookmarkItem
import com.example.data.model.BookmarkItemType
import com.example.data.model.Chapter
import com.example.data.model.DatabaseDiagnosticReport
import com.example.data.model.DatabaseTableCheck
import com.example.data.model.DownloadedNote
import com.example.data.model.StudyClass
import com.example.data.model.StudyHubSnapshot
import com.example.data.model.StudyNote
import com.example.data.model.StudyVideo
import com.example.data.model.Subject
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.YouTubeMetadata
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabasePasswordSignInRequest
import com.example.data.remote.SupabaseRefreshTokenRequest
import com.example.data.remote.YouTubeHelper
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class StudyHubRepository(
  private val context: Context,
  private val dao: StudyHubDao,
  private val sessionPrefs: SessionPreferences,
  private val pdfManager: PdfFileManager,
  private val supabaseApi: SupabaseApiService?,
  private val httpClient: OkHttpClient,
) {
  private val _currentSession = MutableStateFlow<AuthSession?>(null)
  val currentSession = _currentSession.asStateFlow()

  private val _remoteSnapshot = MutableStateFlow(StudyHubSnapshot())
  private val _isRemoteMode = SupabaseConfig.isConfigured
  val isSupabaseConfigured: Boolean get() = _isRemoteMode

  private val _localReadNotificationIds = MutableStateFlow<Set<String>>(emptySet())

  suspend fun restoreSession(): AuthSession? {
    val saved = sessionPrefs.loadSession() ?: return null
    _currentSession.value = saved
    if (_isRemoteMode && saved.accessToken.isNotBlank()) {
      val result = refreshRemoteData()
      if (result.isFailure && saved.refreshToken.isNotBlank()) {
        val refreshed = tryRefreshToken()
        if (refreshed) {
          refreshRemoteData()
        }
      }
    }
    return _currentSession.value
  }

  suspend fun hasAnyLocalAdmin(): Boolean =
    if (_isRemoteMode) true else dao.countAdmins() > 0

  suspend fun claimInitialLocalAdmin(
    fullName: String,
    email: String,
    password: String,
  ): Result<AuthSession> {
    if (_isRemoteMode) {
      return Result.failure(IllegalStateException("Use your Supabase Admin credentials when Supabase is configured."))
    }
    if (dao.countAdmins() > 0) {
      return Result.failure(IllegalStateException("An Admin account already exists."))
    }
    val cleanEmail = email.trim().lowercase()
    if (fullName.isBlank() || !cleanEmail.contains("@") || password.length < 6) {
      return Result.failure(IllegalArgumentException("Enter a valid name, email, and password (min 6 chars)."))
    }
    val salt = PasswordHasher.generateSalt()
    val hash = PasswordHasher.hash(password, salt)
    val entity =
      LocalUserEntity(
        id = UUID.randomUUID().toString(),
        email = cleanEmail,
        fullName = fullName.trim(),
        role = UserRole.ADMIN.raw,
        classId = null,
        isActive = true,
        passwordHash = hash,
        passwordSalt = salt,
        createdAtMillis = System.currentTimeMillis(),
      )
    dao.upsertUser(entity)
    val session = AuthSession(user = entity.toDomain())
    sessionPrefs.saveSession(session)
    _currentSession.value = session
    return Result.success(session)
  }

  suspend fun signIn(
    email: String,
    password: String,
    expectedRole: UserRole,
  ): Result<AuthSession> {
    val cleanEmail = email.trim().lowercase()
    if (!cleanEmail.contains("@") || password.isBlank()) {
      return Result.failure(IllegalArgumentException("Please enter a valid email and password."))
    }
    return if (_isRemoteMode && supabaseApi != null) {
      signInSupabase(cleanEmail, password, expectedRole)
    } else {
      signInLocal(cleanEmail, password, expectedRole)
    }
  }

  private suspend fun signInSupabase(
    email: String,
    password: String,
    expectedRole: UserRole,
  ): Result<AuthSession> =
    withContext(Dispatchers.IO) {
      try {
        val api = supabaseApi!!
        val res = api.signInWithPassword(SupabaseConfig.anonKey, SupabasePasswordSignInRequest(email, password))
        if (!res.isSuccessful || res.body() == null) {
          return@withContext Result.failure(IllegalStateException("Invalid email or password (${res.code()})."))
        }
        val authBody = res.body()!!
        val uid = authBody.user?.id ?: return@withContext Result.failure(IllegalStateException("User ID missing."))
        val bearer = "Bearer ${authBody.accessToken}"
        val profileRes = api.getProfiles(SupabaseConfig.anonKey, bearer, idFilter = "eq.$uid")
        val profileDto = profileRes.body()?.firstOrNull()
          ?: return@withContext Result.failure(
            IllegalStateException("Account not authorized in profiles table. Ask your Admin.")
          )
        val profile = profileDto.toDomain()
        if (!profile.isActive) {
          return@withContext Result.failure(IllegalStateException("Your account is suspended. Contact Admin."))
        }
        if (profile.role != expectedRole) {
          return@withContext Result.failure(
            IllegalStateException("Please sign in from the ${profile.role.raw.replaceFirstChar { it.uppercase() }} tab.")
          )
        }
        val session = AuthSession(profile, authBody.accessToken, authBody.refreshToken)
        sessionPrefs.saveSession(session)
        _currentSession.value = session
        refreshRemoteData()
        Result.success(session)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private suspend fun signInLocal(
    email: String,
    password: String,
    expectedRole: UserRole,
  ): Result<AuthSession> {
    val user = dao.findUserByEmail(email)
      ?: return Result.failure(IllegalStateException("Account not found. Students must be created by Admin."))
    if (!PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) {
      return Result.failure(IllegalStateException("Incorrect email or password."))
    }
    if (!user.isActive) {
      return Result.failure(IllegalStateException("Account is suspended. Contact Admin."))
    }
    val domain = user.toDomain()
    if (domain.role != expectedRole) {
      return Result.failure(
        IllegalStateException("Please log in using the ${domain.role.raw.replaceFirstChar { it.uppercase() }} panel tab.")
      )
    }
    val session = AuthSession(user = domain)
    sessionPrefs.saveSession(session)
    _currentSession.value = session
    return Result.success(session)
  }

  suspend fun signOut() {
    val current = _currentSession.value
    val api = supabaseApi
    if (_isRemoteMode && api != null && current != null && current.accessToken.isNotBlank()) {
      runCatching {
        api.signOut(SupabaseConfig.anonKey, "Bearer ${current.accessToken}")
      }
    }
    sessionPrefs.clearSession()
    _currentSession.value = null
  }

  fun observeSnapshot(userId: String, role: UserRole, studentClassId: String?): Flow<StudyHubSnapshot> {
    return if (_isRemoteMode) {
      combine(_remoteSnapshot, dao.observeDownloadedNotes(), _localReadNotificationIds) { remote, downloaded, readIds ->
        filterSnapshotForRole(
          remote.copy(
            downloadedNotes = downloaded.map { it.toDomain() },
            notifications = remote.notifications.map { it.copy(isRead = it.isRead || readIds.contains(it.id)) },
          ),
          role,
          studentClassId,
        )
      }
    } else {
      val localContentFlow =
        combine(
          dao.observeClasses(),
          dao.observeSubjects(),
          dao.observeChapters(),
          dao.observeNotes(),
          dao.observeVideos(),
        ) { classes, subjects, chapters, notes, videos ->
          StudyHubSnapshot(
            classes = classes.map { it.toDomain() },
            subjects = subjects.map { it.toDomain() },
            chapters = chapters.map { it.toDomain() },
            notes = notes.map { it.toDomain() },
            videos = videos.map { it.toDomain() },
          )
        }
      val localMetaFlow =
        combine(
          dao.observeUsers(),
          dao.observeBookmarks(userId),
          dao.observeNotifications(),
          dao.observeDownloadedNotes(),
          dao.observeSettings(),
        ) { users, bookmarks, notifications, downloaded, settings ->
          Triple(
            users.filter { it.role == UserRole.STUDENT.raw }.map { it.toDomain() },
            bookmarks.map { it.toDomain() },
            Triple(
              notifications.map { it.toDomain() },
              downloaded.map { it.toDomain() },
              settings?.toDomain() ?: AppSettings(),
            ),
          )
        }
      combine(localContentFlow, localMetaFlow) { content, meta ->
        val merged =
          content.copy(
            students = meta.first,
            bookmarks = meta.second,
            notifications = meta.third.first,
            downloadedNotes = meta.third.second,
            settings = meta.third.third,
          )
        filterSnapshotForRole(merged, role, studentClassId)
      }
    }
  }

  private fun filterSnapshotForRole(
    snapshot: StudyHubSnapshot,
    role: UserRole,
    studentClassId: String?,
  ): StudyHubSnapshot {
    if (role == UserRole.ADMIN) return snapshot
    val allowedClass = studentClassId?.takeIf { it.isNotBlank() }
    val classes =
      if (allowedClass == null) snapshot.classes else snapshot.classes.filter { it.id == allowedClass }
    val subjects =
      if (allowedClass == null) snapshot.subjects else snapshot.subjects.filter { it.classId == allowedClass }
    val chapters =
      if (allowedClass == null) snapshot.chapters else snapshot.chapters.filter { it.classId == allowedClass }
    val notes =
      snapshot.notes.filter { it.isPublished && (allowedClass == null || it.classId == allowedClass) }
    val videos =
      snapshot.videos.filter { it.isPublished && (allowedClass == null || it.classId == allowedClass) }
    val notifications =
      snapshot.notifications.filter {
        (it.targetRole == "all" || it.targetRole == "student") &&
          (it.targetClassId == null || allowedClass == null || it.targetClassId == allowedClass)
      }
    return snapshot.copy(
      classes = classes,
      subjects = subjects,
      chapters = chapters,
      notes = notes,
      videos = videos,
      notifications = notifications,
    )
  }

  private suspend fun tryRefreshToken(): Boolean {
    val api = supabaseApi ?: return false
    val current = _currentSession.value ?: return false
    if (!_isRemoteMode || current.refreshToken.isBlank()) return false
    return withContext(Dispatchers.IO) {
      try {
        val res =
          api.refreshSession(
            SupabaseConfig.anonKey,
            SupabaseRefreshTokenRequest(current.refreshToken),
          )
        val body = res.body()
        if (res.isSuccessful && body != null && body.accessToken.isNotBlank()) {
          val updated =
            current.copy(
              accessToken = body.accessToken,
              refreshToken = body.refreshToken.ifBlank { current.refreshToken },
            )
          sessionPrefs.saveSession(updated)
          _currentSession.value = updated
          true
        } else {
          false
        }
      } catch (_: Exception) {
        false
      }
    }
  }

  suspend fun refreshRemoteData(): Result<Unit> {
    if (!_isRemoteMode || supabaseApi == null) return Result.success(Unit)
    var session = _currentSession.value ?: return Result.failure(IllegalStateException("Not signed in"))
    val key = SupabaseConfig.anonKey
    return withContext(Dispatchers.IO) {
      try {
        var bearer = "Bearer ${session.accessToken}"
        var classesRes = supabaseApi.getClasses(key, bearer)
        if (classesRes.code() == 401 && tryRefreshToken()) {
          session = _currentSession.value ?: session
          bearer = "Bearer ${session.accessToken}"
          classesRes = supabaseApi.getClasses(key, bearer)
        }
        if (classesRes.code() == 401) {
          return@withContext Result.failure(IllegalStateException("Session expired. Please sign in again."))
        }
        val classes = classesRes.body().orEmpty().map { it.toDomain() }
        val subjects = supabaseApi.getSubjects(key, bearer).body().orEmpty().map { it.toDomain() }
        val chapters = supabaseApi.getChapters(key, bearer).body().orEmpty().map { it.toDomain() }
        val notes = supabaseApi.getNotes(key, bearer).body().orEmpty().map { it.toDomain() }
        val videos = supabaseApi.getVideos(key, bearer).body().orEmpty().map { it.toDomain() }
        val bookmarks =
          supabaseApi.getBookmarks(key, bearer, "eq.${session.user.id}").body().orEmpty().map { it.toDomain() }
        val notifications =
          supabaseApi.getNotifications(key, bearer).body().orEmpty().map { it.toDomain() }
        val students =
          if (session.user.role == UserRole.ADMIN) {
            supabaseApi.getProfiles(key, bearer, roleFilter = "eq.student").body().orEmpty().map { it.toDomain() }
          } else emptyList()
        val settings =
          supabaseApi.getAppSettings(key, bearer).body()?.firstOrNull()?.toDomain() ?: AppSettings()

        _remoteSnapshot.value =
          StudyHubSnapshot(
            classes = classes,
            subjects = subjects,
            chapters = chapters,
            notes = notes,
            videos = videos,
            students = students,
            bookmarks = bookmarks,
            notifications = notifications,
            settings = settings,
          )
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
  }

  private fun requireBearer(): String =
    "Bearer ${_currentSession.value?.accessToken.orEmpty()}"

  // --- Admin: Student Management ---
  suspend fun saveStudent(
    existingId: String?,
    fullName: String,
    email: String,
    password: String?,
    classId: String?,
    isActive: Boolean,
  ): Result<Unit> {
    val cleanEmail = email.trim().lowercase()
    if (fullName.isBlank() || !cleanEmail.contains("@")) {
      return Result.failure(IllegalArgumentException("Enter student's full name and valid email."))
    }
    if (existingId == null && (password.isNullOrBlank() || password.length < 6)) {
      return Result.failure(IllegalArgumentException("Initial password must be at least 6 characters."))
    }
    return if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        try {
          val key = SupabaseConfig.anonKey
          val bearer = requireBearer()
          if (existingId == null) {
            val signUpRes = supabaseApi.signUpStudentAccount(key, SupabasePasswordSignInRequest(cleanEmail, password!!))
            val signUpBody = signUpRes.body()
            val newId = signUpBody?.user?.id?.takeIf { it.isNotBlank() } ?: signUpBody?.id?.takeIf { it.isNotBlank() }
            if (!signUpRes.isSuccessful || newId == null) {
              val errDetail = signUpRes.errorBody()?.string()?.take(140).orEmpty()
              return@withContext Result.failure(
                IllegalStateException("Could not register student auth (${signUpRes.code()}). $errDetail".trim())
              )
            }
            val payload =
              mapOf(
                "id" to newId,
                "email" to cleanEmail,
                "full_name" to fullName.trim(),
                "role" to "student",
                "class_id" to classId,
                "is_active" to isActive,
              )
            val profRes = supabaseApi.upsertProfile(key, bearer, body = payload)
            if (!profRes.isSuccessful) {
              return@withContext Result.failure(IllegalStateException("Profile creation failed (${profRes.code()})."))
            }
          } else {
            val payload =
              mapOf(
                "full_name" to fullName.trim(),
                "class_id" to classId,
                "is_active" to isActive,
              )
            val res = supabaseApi.updateProfile(key, bearer, "eq.$existingId", body = payload)
            if (!res.isSuccessful) {
              return@withContext Result.failure(IllegalStateException("Failed to update student (${res.code()})."))
            }
          }
          refreshRemoteData()
          Result.success(Unit)
        } catch (e: Exception) {
          Result.failure(e)
        }
      }
    } else {
      val existing = existingId?.let { dao.findUserById(it) }
      if (existing == null && dao.findUserByEmail(cleanEmail) != null) {
        return Result.failure(IllegalStateException("A user with this email already exists."))
      }
      val salt = if (!password.isNullOrBlank()) PasswordHasher.generateSalt() else existing?.passwordSalt ?: PasswordHasher.generateSalt()
      val hash = if (!password.isNullOrBlank()) PasswordHasher.hash(password, salt) else existing?.passwordHash.orEmpty()
      dao.upsertUser(
        LocalUserEntity(
          id = existingId ?: UUID.randomUUID().toString(),
          email = cleanEmail,
          fullName = fullName.trim(),
          role = UserRole.STUDENT.raw,
          classId = classId,
          isActive = isActive,
          passwordHash = hash,
          passwordSalt = salt,
          createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
        )
      )
      Result.success(Unit)
    }
  }

  suspend fun deleteStudent(studentId: String): Result<Unit> =
    if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = supabaseApi.deleteProfile(SupabaseConfig.anonKey, requireBearer(), "eq.$studentId")
          if (!res.isSuccessful) error("Failed to remove student (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching { dao.deleteUser(studentId) }
    }

  // --- Admin: Classes ---
  suspend fun saveClass(existingId: String?, name: String, description: String, sortOrder: Int): Result<Unit> {
    if (name.isBlank()) return Result.failure(IllegalArgumentException("Class name is required."))
    return if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val payload = mapOf("name" to name.trim(), "description" to description.trim(), "sort_order" to sortOrder)
          val res =
            if (existingId == null) supabaseApi.createClass(SupabaseConfig.anonKey, requireBearer(), body = payload)
            else supabaseApi.updateClass(SupabaseConfig.anonKey, requireBearer(), "eq.$existingId", body = payload)
          if (!res.isSuccessful) error("Class save failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.upsertClass(
          ClassEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            name = name.trim(),
            description = description.trim(),
            sortOrder = sortOrder,
            createdAtMillis = System.currentTimeMillis(),
          )
        )
      }
    }
  }

  suspend fun deleteClass(classId: String): Result<Unit> =
    if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = supabaseApi.deleteClass(SupabaseConfig.anonKey, requireBearer(), "eq.$classId")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.deleteSubjectsForClass(classId)
        dao.deleteClass(classId)
      }
    }

  // --- Admin: Subjects ---
  suspend fun saveSubject(
    existingId: String?,
    classId: String,
    name: String,
    iconKey: String,
    colorKey: String,
    description: String,
  ): Result<Unit> {
    if (classId.isBlank() || name.isBlank()) {
      return Result.failure(IllegalArgumentException("Select a class and enter a subject name."))
    }
    return if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val payload =
            mapOf(
              "class_id" to classId,
              "name" to name.trim(),
              "icon_key" to iconKey,
              "color_key" to colorKey,
              "description" to description.trim(),
            )
          val res =
            if (existingId == null) supabaseApi.createSubject(SupabaseConfig.anonKey, requireBearer(), body = payload)
            else supabaseApi.updateSubject(SupabaseConfig.anonKey, requireBearer(), "eq.$existingId", body = payload)
          if (!res.isSuccessful) error("Subject save failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.upsertSubject(
          SubjectEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            classId = classId,
            name = name.trim(),
            iconKey = iconKey,
            colorKey = colorKey,
            description = description.trim(),
            createdAtMillis = System.currentTimeMillis(),
          )
        )
      }
    }
  }

  suspend fun deleteSubject(subjectId: String): Result<Unit> =
    if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = supabaseApi.deleteSubject(SupabaseConfig.anonKey, requireBearer(), "eq.$subjectId")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.deleteChaptersForSubject(subjectId)
        dao.deleteSubject(subjectId)
      }
    }

  // --- Admin: Chapters ---
  suspend fun saveChapter(
    existingId: String?,
    classId: String,
    subjectId: String,
    title: String,
    chapterNumber: Int,
    description: String,
  ): Result<Unit> {
    if (classId.isBlank() || subjectId.isBlank() || title.isBlank()) {
      return Result.failure(IllegalArgumentException("Class, Subject, and Chapter title are required."))
    }
    return if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val payload =
            mapOf(
              "class_id" to classId,
              "subject_id" to subjectId,
              "title" to title.trim(),
              "chapter_number" to chapterNumber,
              "description" to description.trim(),
            )
          val res =
            if (existingId == null) supabaseApi.createChapter(SupabaseConfig.anonKey, requireBearer(), body = payload)
            else supabaseApi.updateChapter(SupabaseConfig.anonKey, requireBearer(), "eq.$existingId", body = payload)
          if (!res.isSuccessful) error("Chapter save failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.upsertChapter(
          ChapterEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            classId = classId,
            subjectId = subjectId,
            title = title.trim(),
            chapterNumber = chapterNumber,
            description = description.trim(),
            createdAtMillis = System.currentTimeMillis(),
          )
        )
      }
    }
  }

  suspend fun deleteChapter(chapterId: String): Result<Unit> =
    if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = supabaseApi.deleteChapter(SupabaseConfig.anonKey, requireBearer(), "eq.$chapterId")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.deleteNotesForChapter(chapterId)
        dao.deleteVideosForChapter(chapterId)
        dao.deleteChapter(chapterId)
      }
    }

  // --- Admin: Notes (PDF Upload & CRUD) ---
  suspend fun readPickedPdf(uri: Uri): Result<PickedPdfFile> = pdfManager.readPickedPdf(uri)

  suspend fun saveNote(
    existingNote: StudyNote?,
    classId: String,
    subjectId: String,
    chapterId: String,
    title: String,
    description: String,
    pickedPdf: PickedPdfFile?,
    isPublished: Boolean,
  ): Result<Unit> {
    if (classId.isBlank() || subjectId.isBlank() || chapterId.isBlank() || title.isBlank()) {
      return Result.failure(IllegalArgumentException("Select class, subject, chapter and enter a note title."))
    }
    if (existingNote == null && pickedPdf == null) {
      return Result.failure(IllegalArgumentException("Please choose a PDF file to upload."))
    }
    val noteId = existingNote?.id ?: UUID.randomUUID().toString()
    val now = System.currentTimeMillis()
    return if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          var pdfUrl = existingNote?.pdfUrl.orEmpty()
          var storagePath = existingNote?.storagePath.orEmpty()
          var fileSize = existingNote?.fileSizeBytes ?: 0L

          if (pickedPdf != null) {
            storagePath = "notes/$noteId.pdf"
            val body = pickedPdf.bytes.toRequestBody("application/pdf".toMediaType())
            val uploadRes =
              supabaseApi.uploadStorageObject(
                objectPath = storagePath,
                apiKey = SupabaseConfig.anonKey,
                bearer = requireBearer(),
                contentType = "application/pdf",
                fileBody = body,
              )
            if (!uploadRes.isSuccessful) error("PDF upload failed (${uploadRes.code()})")
            pdfUrl = "${SupabaseConfig.url}/storage/v1/object/authenticated/study-materials/$storagePath"
            fileSize = pickedPdf.fileSizeBytes
          }

          val payload =
            mapOf(
              "class_id" to classId,
              "subject_id" to subjectId,
              "chapter_id" to chapterId,
              "title" to title.trim(),
              "description" to description.trim(),
              "pdf_url" to pdfUrl,
              "storage_path" to storagePath,
              "file_size_bytes" to fileSize,
              "is_published" to isPublished,
            )
          val res =
            if (existingNote == null) supabaseApi.createNote(SupabaseConfig.anonKey, requireBearer(), body = payload)
            else supabaseApi.updateNote(SupabaseConfig.anonKey, requireBearer(), "eq.$noteId", body = payload)
          if (!res.isSuccessful) error("Note save failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        val file = if (pickedPdf != null) pdfManager.saveLocalUpload(noteId, pickedPdf.bytes) else null
        val pdfPath = file?.absolutePath ?: existingNote?.pdfUrl.orEmpty()
        val size = pickedPdf?.fileSizeBytes ?: existingNote?.fileSizeBytes ?: 0L
        dao.upsertNote(
          NoteEntity(
            id = noteId,
            classId = classId,
            subjectId = subjectId,
            chapterId = chapterId,
            title = title.trim(),
            description = description.trim(),
            pdfUrl = pdfPath,
            storagePath = pdfPath,
            fileSizeBytes = size,
            isPublished = isPublished,
            createdAtMillis = existingNote?.createdAtMillis ?: now,
            updatedAtMillis = now,
          )
        )
      }
    }
  }

  suspend fun deleteNote(note: StudyNote): Result<Unit> =
    if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = supabaseApi.deleteNote(SupabaseConfig.anonKey, requireBearer(), "eq.${note.id}")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        pdfManager.deleteLocalFile(note.pdfUrl)
        dao.deleteNote(note.id)
      }
    }

  // --- Admin: YouTube Videos ---
  suspend fun fetchYouTubeMetadata(rawUrl: String): Result<YouTubeMetadata> =
    YouTubeHelper.fetchMetadata(rawUrl)

  suspend fun saveVideo(
    existingVideo: StudyVideo?,
    classId: String,
    subjectId: String,
    chapterId: String,
    title: String,
    description: String,
    youtubeUrl: String,
    durationText: String,
    isPublished: Boolean,
  ): Result<Unit> {
    val videoId =
      YouTubeHelper.extractVideoId(youtubeUrl)
        ?: return Result.failure(IllegalArgumentException("Enter a valid YouTube video URL."))
    if (classId.isBlank() || subjectId.isBlank() || chapterId.isBlank() || title.isBlank()) {
      return Result.failure(IllegalArgumentException("Select class, subject, chapter and enter a video title."))
    }
    val thumb = YouTubeHelper.thumbnailUrlForId(videoId)
    val canonicalUrl = YouTubeHelper.watchUrlForId(videoId)
    val id = existingVideo?.id ?: UUID.randomUUID().toString()
    val now = System.currentTimeMillis()
    return if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val payload =
            mapOf(
              "class_id" to classId,
              "subject_id" to subjectId,
              "chapter_id" to chapterId,
              "title" to title.trim(),
              "description" to description.trim(),
              "youtube_url" to canonicalUrl,
              "youtube_video_id" to videoId,
              "thumbnail_url" to thumb,
              "duration_text" to durationText.trim(),
              "is_published" to isPublished,
            )
          val res =
            if (existingVideo == null) supabaseApi.createVideo(SupabaseConfig.anonKey, requireBearer(), body = payload)
            else supabaseApi.updateVideo(SupabaseConfig.anonKey, requireBearer(), "eq.$id", body = payload)
          if (!res.isSuccessful) error("Video save failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.upsertVideo(
          VideoEntity(
            id = id,
            classId = classId,
            subjectId = subjectId,
            chapterId = chapterId,
            title = title.trim(),
            description = description.trim(),
            youtubeUrl = canonicalUrl,
            youtubeVideoId = videoId,
            thumbnailUrl = thumb,
            durationText = durationText.trim(),
            isPublished = isPublished,
            createdAtMillis = existingVideo?.createdAtMillis ?: now,
            updatedAtMillis = now,
          )
        )
      }
    }
  }

  suspend fun deleteVideo(videoId: String): Result<Unit> =
    if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = supabaseApi.deleteVideo(SupabaseConfig.anonKey, requireBearer(), "eq.$videoId")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching { dao.deleteVideo(videoId) }
    }

  // --- Bookmarks ---
  suspend fun toggleBookmark(userId: String, type: BookmarkItemType, itemId: String): Result<Boolean> {
    return if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val exists = _remoteSnapshot.value.bookmarks.any { it.userId == userId && it.itemType == type && it.itemId == itemId }
          if (exists) {
            supabaseApi.deleteBookmark(
              SupabaseConfig.anonKey,
              requireBearer(),
              "eq.$userId",
              "eq.${type.raw}",
              "eq.$itemId",
            )
            refreshRemoteData()
            false
          } else {
            supabaseApi.createBookmark(
              SupabaseConfig.anonKey,
              requireBearer(),
              body = mapOf("user_id" to userId, "item_type" to type.raw, "item_id" to itemId),
            )
            refreshRemoteData()
            true
          }
        }
      }
    } else {
      runCatching {
        val existing = dao.findBookmark(userId, type.raw, itemId)
        if (existing != null) {
          dao.deleteBookmark(userId, type.raw, itemId)
          false
        } else {
          dao.insertBookmark(
            BookmarkEntity(
              id = UUID.randomUUID().toString(),
              userId = userId,
              itemType = type.raw,
              itemId = itemId,
              createdAtMillis = System.currentTimeMillis(),
            )
          )
          true
        }
      }
    }
  }

  // --- Notifications ---
  suspend fun sendNotification(
    title: String,
    message: String,
    targetRole: String,
    targetClassId: String?,
  ): Result<Unit> {
    if (title.isBlank() || message.isBlank()) {
      return Result.failure(IllegalArgumentException("Title and message are required."))
    }
    return if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val payload =
            mapOf(
              "title" to title.trim(),
              "message" to message.trim(),
              "target_role" to targetRole,
              "target_class_id" to targetClassId,
            )
          val res = supabaseApi.createNotification(SupabaseConfig.anonKey, requireBearer(), body = payload)
          if (!res.isSuccessful) error("Notification failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.upsertNotification(
          NotificationEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            message = message.trim(),
            targetRole = targetRole,
            targetClassId = targetClassId,
            isRead = false,
            createdAtMillis = System.currentTimeMillis(),
          )
        )
      }
    }
  }

  suspend fun markNotificationRead(id: String) {
    if (_isRemoteMode) {
      _localReadNotificationIds.value = _localReadNotificationIds.value + id
    } else {
      dao.markNotificationRead(id)
    }
  }

  suspend fun deleteNotification(id: String): Result<Unit> =
    if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          supabaseApi.deleteNotification(SupabaseConfig.anonKey, requireBearer(), "eq.$id")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching { dao.deleteNotification(id) }
    }

  // --- App Settings ---
  suspend fun saveAppSettings(settings: AppSettings): Result<Unit> =
    if (_isRemoteMode && supabaseApi != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val payload =
            mapOf(
              "app_status" to settings.appStatus,
              "maintenance_mode" to settings.maintenanceMode,
              "allow_downloads" to settings.allowDownloads,
              "welcome_banner_text" to settings.welcomeBannerText,
            )
          val res = supabaseApi.updateAppSettings(SupabaseConfig.anonKey, requireBearer(), body = payload)
          if (!res.isSuccessful) error("Settings update failed (${res.code()})")
          refreshRemoteData()
          Unit
        }
      }
    } else {
      runCatching {
        dao.upsertSettings(
          AppSettingsEntity(
            id = 1,
            appStatus = settings.appStatus,
            maintenanceMode = settings.maintenanceMode,
            allowDownloads = settings.allowDownloads,
            welcomeBannerText = settings.welcomeBannerText,
          )
        )
      }
    }

  // --- PDF Download & Viewer File Resolution ---
  suspend fun downloadNotePdf(
    note: StudyNote,
    subjectName: String,
    className: String,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      try {
        val existing = dao.findDownloadedNote(note.id)
        val existingFile = existing?.let { pdfManager.resolveReadableFile(it.localFilePath) }
        if (existingFile != null) return@withContext Result.success(existingFile)

        val bytes = fetchPdfBytes(note)
        val saved = pdfManager.saveDownloadedPdf(note.id, bytes)
        dao.upsertDownloadedNote(
          DownloadedNoteEntity(
            noteId = note.id,
            title = note.title,
            subjectName = subjectName,
            className = className,
            localFilePath = saved.absolutePath,
            fileSizeBytes = saved.length(),
            downloadedAtMillis = System.currentTimeMillis(),
          )
        )
        Result.success(saved)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun resolveNotePdfForViewing(note: StudyNote): Result<File> =
    withContext(Dispatchers.IO) {
      try {
        val downloaded = dao.findDownloadedNote(note.id)?.let { pdfManager.resolveReadableFile(it.localFilePath) }
        if (downloaded != null) return@withContext Result.success(downloaded)

        val localUploaded = pdfManager.resolveReadableFile(note.pdfUrl)
        if (localUploaded != null) return@withContext Result.success(localUploaded)

        val cacheFile = File(context.cacheDir, "view_${note.id}.pdf")
        if (cacheFile.exists() && cacheFile.length() > 0L) return@withContext Result.success(cacheFile)

        val bytes = fetchPdfBytes(note)
        cacheFile.writeBytes(bytes)
        Result.success(cacheFile)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private suspend fun fetchPdfBytes(note: StudyNote): ByteArray {
    val localFile = pdfManager.resolveReadableFile(note.pdfUrl)
    if (localFile != null) return localFile.readBytes()

    if (_isRemoteMode && supabaseApi != null && note.storagePath.isNotBlank()) {
      val res =
        supabaseApi.downloadStorageObject(
          objectPath = note.storagePath,
          apiKey = SupabaseConfig.anonKey,
          bearer = requireBearer(),
        )
      if (res.isSuccessful && res.body() != null) {
        return res.body()!!.bytes()
      }
    }
    if (note.pdfUrl.startsWith("https://")) {
      val req = Request.Builder().url(note.pdfUrl).build()
      httpClient.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) {
          return resp.body?.bytes() ?: error("Empty PDF response")
        }
      }
    }
    error("PDF file is unavailable.")
  }

  suspend fun removeDownloadedNote(noteId: String) {
    val existing = dao.findDownloadedNote(noteId)
    if (existing != null) {
      pdfManager.deleteLocalFile(existing.localFilePath)
      dao.deleteDownloadedNote(noteId)
    }
  }

  suspend fun clearPdfViewCache(): Long =
    withContext(Dispatchers.IO) {
      var freed = 0L
      context.cacheDir
        .listFiles()
        ?.filter { it.isFile && it.name.startsWith("view_") && it.name.endsWith(".pdf") }
        ?.forEach { file ->
          freed += file.length()
          file.delete()
        }
      freed
    }

  suspend fun clearAllDownloadedNotes(downloaded: List<DownloadedNote>): Int =
    withContext(Dispatchers.IO) {
      var count = 0
      downloaded.forEach { item ->
        pdfManager.deleteLocalFile(item.localFilePath)
        dao.deleteDownloadedNote(item.noteId)
        count++
      }
      count
    }

  suspend fun runDatabaseDiagnostics(snapshot: StudyHubSnapshot): DatabaseDiagnosticReport =
    withContext(Dispatchers.IO) {
      val viewCacheBytes =
        context.cacheDir
          .listFiles()
          ?.filter { it.isFile && it.name.startsWith("view_") && it.name.endsWith(".pdf") }
          ?.sumOf { it.length() } ?: 0L
      val downloadsBytes = snapshot.downloadedNotes.sumOf { it.fileSizeBytes }

      if (_isRemoteMode && supabaseApi != null) {
        val key = SupabaseConfig.anonKey
        val bearer = requireBearer()
        suspend fun checkTable(
          name: String,
          call: suspend () -> retrofit2.Response<out List<Any>>,
        ): DatabaseTableCheck =
          try {
            val res = call()
            if (res.isSuccessful) {
              val rows = res.body()?.size ?: 0
              DatabaseTableCheck(name, true, rows, "Connected ($rows rows)")
            } else {
              DatabaseTableCheck(name, false, 0, "HTTP ${res.code()} (${res.message()})")
            }
          } catch (e: Exception) {
            DatabaseTableCheck(name, false, 0, e.localizedMessage ?: "Connection failed")
          }

        val checks =
          listOf(
            checkTable("profiles") { supabaseApi.getProfiles(key, bearer) },
            checkTable("classes") { supabaseApi.getClasses(key, bearer) },
            checkTable("subjects") { supabaseApi.getSubjects(key, bearer) },
            checkTable("chapters") { supabaseApi.getChapters(key, bearer) },
            checkTable("notes") { supabaseApi.getNotes(key, bearer) },
            checkTable("videos") { supabaseApi.getVideos(key, bearer) },
            checkTable("notifications") { supabaseApi.getNotifications(key, bearer) },
            checkTable("app_settings") { supabaseApi.getAppSettings(key, bearer) },
          )
        DatabaseDiagnosticReport(
          isCloudMode = true,
          endpointLabel = SupabaseConfig.url,
          checks = checks,
          viewCacheBytes = viewCacheBytes,
          downloadsBytes = downloadsBytes,
        )
      } else {
        val checks =
          listOf(
            DatabaseTableCheck("local_users (students)", true, snapshot.students.size, "SQLite Ready"),
            DatabaseTableCheck("classes", true, snapshot.classes.size, "SQLite Ready"),
            DatabaseTableCheck("subjects", true, snapshot.subjects.size, "SQLite Ready"),
            DatabaseTableCheck("chapters", true, snapshot.chapters.size, "SQLite Ready"),
            DatabaseTableCheck("notes", true, snapshot.notes.size, "SQLite Ready"),
            DatabaseTableCheck("videos", true, snapshot.videos.size, "SQLite Ready"),
            DatabaseTableCheck("notifications", true, snapshot.notifications.size, "SQLite Ready"),
            DatabaseTableCheck("downloaded_notes", true, snapshot.downloadedNotes.size, "SQLite Ready"),
          )
        DatabaseDiagnosticReport(
          isCloudMode = false,
          endpointLabel = "Local Room SQLite (studyhub.db)",
          checks = checks,
          viewCacheBytes = viewCacheBytes,
          downloadsBytes = downloadsBytes,
        )
      }
    }

  fun buildDatabaseBackupJson(snapshot: StudyHubSnapshot): String {
    val root = JSONObject()
    root.put("exportedAtMillis", System.currentTimeMillis())
    root.put("backendMode", if (_isRemoteMode) "supabase" else "sqlite")

    root.put(
      "classes",
      JSONArray().apply {
        snapshot.classes.forEach { c ->
          put(
            JSONObject()
              .put("id", c.id)
              .put("name", c.name)
              .put("description", c.description)
              .put("sortOrder", c.sortOrder)
          )
        }
      },
    )
    root.put(
      "subjects",
      JSONArray().apply {
        snapshot.subjects.forEach { s ->
          put(
            JSONObject()
              .put("id", s.id)
              .put("classId", s.classId)
              .put("name", s.name)
              .put("iconKey", s.iconKey)
              .put("colorKey", s.colorKey)
              .put("description", s.description)
          )
        }
      },
    )
    root.put(
      "chapters",
      JSONArray().apply {
        snapshot.chapters.forEach { ch ->
          put(
            JSONObject()
              .put("id", ch.id)
              .put("classId", ch.classId)
              .put("subjectId", ch.subjectId)
              .put("title", ch.title)
              .put("chapterNumber", ch.chapterNumber)
              .put("description", ch.description)
          )
        }
      },
    )
    root.put(
      "notes",
      JSONArray().apply {
        snapshot.notes.forEach { n ->
          put(
            JSONObject()
              .put("id", n.id)
              .put("classId", n.classId)
              .put("subjectId", n.subjectId)
              .put("chapterId", n.chapterId)
              .put("title", n.title)
              .put("description", n.description)
              .put("fileSizeBytes", n.fileSizeBytes)
              .put("isPublished", n.isPublished)
          )
        }
      },
    )
    root.put(
      "videos",
      JSONArray().apply {
        snapshot.videos.forEach { v ->
          put(
            JSONObject()
              .put("id", v.id)
              .put("classId", v.classId)
              .put("subjectId", v.subjectId)
              .put("chapterId", v.chapterId)
              .put("title", v.title)
              .put("youtubeUrl", v.youtubeUrl)
              .put("youtubeVideoId", v.youtubeVideoId)
              .put("durationText", v.durationText)
              .put("isPublished", v.isPublished)
          )
        }
      },
    )
    root.put(
      "students",
      JSONArray().apply {
        snapshot.students.forEach { st ->
          put(
            JSONObject()
              .put("id", st.id)
              .put("fullName", st.fullName)
              .put("email", st.email)
              .put("classId", st.classId)
              .put("isActive", st.isActive)
          )
        }
      },
    )
    root.put(
      "notifications",
      JSONArray().apply {
        snapshot.notifications.forEach { n ->
          put(
            JSONObject()
              .put("id", n.id)
              .put("title", n.title)
              .put("message", n.message)
              .put("targetRole", n.targetRole)
              .put("targetClassId", n.targetClassId)
          )
        }
      },
    )
    return root.toString(2)
  }

  suspend fun writeBackupToUri(uri: Uri, jsonText: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
          stream.write(jsonText.toByteArray(Charsets.UTF_8))
          stream.flush()
        } ?: error("Could not open destination file.")
        Unit
      }
    }
}
