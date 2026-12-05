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
import com.example.data.local.QuestionEntity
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
import com.example.data.model.QuestionCategory
import com.example.data.model.StudyClass
import com.example.data.model.StudyHubSnapshot
import com.example.data.model.StudyNote
import com.example.data.model.StudyQuestion
import com.example.data.model.StudyVideo
import com.example.data.model.Subject
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.YouTubeMetadata
import com.example.data.remote.SupabaseAdminCreateStudentRequest
import com.example.data.remote.SupabaseAdminLogoutStudentRequest
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabasePasswordSignInRequest
import com.example.data.remote.SupabaseQuestionDto
import com.example.data.remote.SupabaseRefreshTokenRequest
import com.example.data.remote.YouTubeHelper
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

internal object StudySnapshotFilter {
  fun filterForRole(
    snapshot: StudyHubSnapshot,
    role: UserRole,
    studentClassId: String?,
  ): StudyHubSnapshot {
    if (role == UserRole.ADMIN) return snapshot
    val allowedClass = studentClassId?.trim()?.takeIf { it.isNotBlank() }
    val classes =
      if (allowedClass == null) snapshot.classes
      else snapshot.classes.filter { it.id.trim().equals(allowedClass, ignoreCase = true) }
    val allowedClassName = classes.firstOrNull()?.name?.trim()

    val subjects =
      if (allowedClass == null) snapshot.subjects
      else snapshot.subjects.filter { it.classId.trim().equals(allowedClass, ignoreCase = true) }
    val allowedSubjectIds = subjects.map { it.id }.toSet()

    val chapters =
      if (allowedClass == null) snapshot.chapters
      else snapshot.chapters.filter {
        it.classId.trim().equals(allowedClass, ignoreCase = true) &&
          (allowedSubjectIds.isEmpty() || allowedSubjectIds.contains(it.subjectId))
      }

    val notes =
      snapshot.notes.filter {
        it.isPublished &&
          (allowedClass == null || it.classId.trim().equals(allowedClass, ignoreCase = true))
      }
    val videos =
      snapshot.videos.filter {
        it.isPublished &&
          (allowedClass == null || it.classId.trim().equals(allowedClass, ignoreCase = true))
      }
    val questions =
      snapshot.questions.filter {
        it.isPublished &&
          (allowedClass == null || it.classId.trim().equals(allowedClass, ignoreCase = true))
      }

    val allowedNoteIds = notes.map { it.id }.toSet()
    val allowedVideoIds = videos.map { it.id }.toSet()
    val allowedQuestionIds = questions.map { it.id }.toSet()

    val bookmarks =
      if (allowedClass == null) {
        snapshot.bookmarks
      } else {
        snapshot.bookmarks.filter { bm ->
          when (bm.itemType) {
            BookmarkItemType.NOTE -> allowedNoteIds.contains(bm.itemId)
            BookmarkItemType.VIDEO -> allowedVideoIds.contains(bm.itemId)
          }
        }
      }

    val hasLoadedRemoteCatalog =
      snapshot.classes.isNotEmpty() || snapshot.notes.isNotEmpty() || snapshot.questions.isNotEmpty()
    val downloadedNotes =
      if (allowedClass == null || !hasLoadedRemoteCatalog) {
        snapshot.downloadedNotes
      } else {
        snapshot.downloadedNotes.filter { dl ->
          allowedNoteIds.contains(dl.noteId) ||
            allowedQuestionIds.contains(dl.noteId) ||
            (!allowedClassName.isNullOrBlank() && dl.className.trim().equals(allowedClassName, ignoreCase = true))
        }
      }

    val notifications =
      snapshot.notifications.filter {
        val targetCls = it.targetClassId?.trim()?.takeIf { c -> c.isNotBlank() }
        (it.targetRole == "all" || it.targetRole == "student") &&
          (targetCls == null || allowedClass == null || targetCls.equals(allowedClass, ignoreCase = true))
      }
    return snapshot.copy(
      classes = classes,
      subjects = subjects,
      chapters = chapters,
      notes = notes,
      videos = videos,
      questions = questions,
      bookmarks = bookmarks,
      downloadedNotes = downloadedNotes,
      notifications = notifications,
    )
  }
}

private data class RefreshBatch(
  val self: UserProfile?,
  val subjects: List<Subject>,
  val chapters: List<Chapter>,
  val notes: List<StudyNote>,
  val videos: List<StudyVideo>,
  val questions: List<StudyQuestion>,
  val bookmarks: List<BookmarkItem>,
  val notifications: List<AppNotification>,
  val students: List<UserProfile>,
  val settings: AppSettings,
)

enum class StudentAccessStatus {
  VALID,
  BLOCKED,
  LOGGED_OUT,
}

class StudyHubRepository(
  private val context: Context,
  private val dao: StudyHubDao,
  private val sessionPrefs: SessionPreferences,
  private val pdfManager: PdfFileManager,
  private val createSupabaseApi: (String) -> SupabaseApiService,
  private val httpClient: OkHttpClient,
) {
  private val _currentSession = MutableStateFlow<AuthSession?>(null)
  val currentSession = _currentSession.asStateFlow()

  private val _remoteSnapshot = MutableStateFlow(StudyHubSnapshot())
  @Volatile private var hasLoadedRemoteSnapshot = false
  private val _isRemoteMode = MutableStateFlow(SupabaseConfig.isConfigured)
  val isSupabaseConfigured: StateFlow<Boolean> = _isRemoteMode.asStateFlow()

  @Volatile
  private var supabaseApi: SupabaseApiService? =
    if (SupabaseConfig.isConfigured) createSupabaseApi(SupabaseConfig.url) else null

  private val remoteApi: SupabaseApiService?
    get() = if (_isRemoteMode.value) supabaseApi else null

  val hasRuntimeOverride: Boolean
    get() = SupabaseConfig.hasRuntimeOverride

  val currentEndpointLabel: String
    get() = if (_isRemoteMode.value) SupabaseConfig.url else "Local Room SQLite (studyhub.db)"

  fun hasInitialSnapshotLoaded(): Boolean = !_isRemoteMode.value || hasLoadedRemoteSnapshot

  private val _localReadNotificationIds = MutableStateFlow<Set<String>>(emptySet())

  fun observeCustomQuestionCategories(): Flow<List<QuestionCategory>> =
    sessionPrefs.observeCustomQuestionCategories()

  suspend fun getQuestionCategories(): List<QuestionCategory> =
    sessionPrefs.getQuestionCategories()

  suspend fun addCustomQuestionCategory(name: String): QuestionCategory? {
    val clean = name.trim()
    if (clean.isBlank()) return null
    sessionPrefs.addCustomQuestionCategory(clean)
    return QuestionCategory(raw = clean, label = clean, shortLabel = clean)
  }

  suspend fun renameCustomQuestionCategory(
    oldCategory: QuestionCategory,
    newName: String,
  ): Result<QuestionCategory> {
    val clean = newName.trim()
    if (clean.isBlank()) {
      return Result.failure(IllegalArgumentException("Enter a category name."))
    }
    val existingQuestions =
      if (_isRemoteMode.value) _remoteSnapshot.value.questions
      else dao.observeQuestions().first().map { it.toDomain() }
    val currentCategories = QuestionCategory.mergeConfigured(sessionPrefs.getQuestionCategories(), existingQuestions)
    if (currentCategories.any {
        !it.raw.equals(oldCategory.raw, ignoreCase = true) &&
          (it.raw.equals(clean, ignoreCase = true) || it.label.equals(clean, ignoreCase = true))
      }
    ) {
      return Result.failure(IllegalArgumentException("Category \"$clean\" already exists."))
    }
    val newCat = QuestionCategory(raw = clean, label = clean, shortLabel = clean)

    val matching =
      existingQuestions.filter { it.category.raw.equals(oldCategory.raw, ignoreCase = true) }

    for (q in matching) {
      val res =
        saveQuestion(
          existingQuestion = q,
          classId = q.classId,
          subjectId = q.subjectId,
          chapterId = q.chapterId,
          category = newCat,
          questionText = q.questionText,
          answerText = q.answerText,
          options = q.options,
          correctOptionIndex = q.correctOptionIndex,
          pickedPdf = null,
          isPublished = q.isPublished,
        )
      if (res.isFailure) {
        return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Failed to rename category."))
      }
    }

    sessionPrefs.renameCustomQuestionCategory(oldCategory.raw, newCat, currentCategories)
    return Result.success(newCat)
  }

  suspend fun deleteCustomQuestionCategory(category: QuestionCategory): Result<Unit> {
    val existingQuestions =
      if (_isRemoteMode.value) _remoteSnapshot.value.questions
      else dao.observeQuestions().first().map { it.toDomain() }
    val currentCategories = QuestionCategory.mergeConfigured(sessionPrefs.getQuestionCategories(), existingQuestions)
    val remaining = com.example.data.model.QuestionCategoryCodec.removeCategory(currentCategories, category.raw)
    if (remaining.isEmpty()) {
      return Result.failure(IllegalArgumentException("Keep at least 1 category. Add another category before deleting this one."))
    }

    val matching =
      existingQuestions.filter {
        it.category.raw.equals(category.raw, ignoreCase = true) ||
          it.category.label.equals(category.label, ignoreCase = true)
      }

    val defaultFallback = remaining.first()
    val pdfFallback = remaining.firstOrNull { it.raw.equals(QuestionCategory.PDF.raw, ignoreCase = true) }

    for (q in matching) {
      val fallbackCat = if (q.hasPdf && pdfFallback != null) pdfFallback else defaultFallback
      val res =
        saveQuestion(
          existingQuestion = q,
          classId = q.classId,
          subjectId = q.subjectId,
          chapterId = q.chapterId,
          category = fallbackCat,
          questionText = q.questionText,
          answerText = q.answerText,
          options = q.options,
          correctOptionIndex = q.correctOptionIndex,
          pickedPdf = null,
          isPublished = q.isPublished,
        )
      if (res.isFailure) {
        return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Failed to delete category."))
      }
    }

    sessionPrefs.deleteCustomQuestionCategory(category.raw, currentCategories)
    return Result.success(Unit)
  }

  suspend fun restoreSession(): AuthSession? {
    ensureDefaultAdminSeeded()
    val storedCfg = sessionPrefs.loadSupabaseConfig()
    if (storedCfg != null && SupabaseConfig.isValidPair(storedCfg.url, storedCfg.anonKey)) {
      SupabaseConfig.setRuntimeConfig(storedCfg.url, storedCfg.anonKey)
    }
    val remoteConfigured = SupabaseConfig.isConfigured
    supabaseApi = if (remoteConfigured) createSupabaseApi(SupabaseConfig.url) else null
    _isRemoteMode.value = remoteConfigured

    val saved = sessionPrefs.loadSession() ?: return null
    if (remoteConfigured && saved.accessToken.isBlank()) {
      sessionPrefs.clearSession()
      _currentSession.value = null
      return null
    }
    _currentSession.value = saved
    if (!remoteConfigured) {
      val freshLocal = dao.findUserById(saved.user.id)?.toDomain()
      if (freshLocal != null) {
        val updated = saved.copy(user = freshLocal)
        sessionPrefs.saveSession(updated)
        _currentSession.value = updated
      }
    }
    return _currentSession.value
  }

  suspend fun syncRemoteOnLaunch() {
    val saved = _currentSession.value ?: return
    if (!_isRemoteMode.value || saved.accessToken.isBlank()) return
    val result = refreshRemoteData()
    if (result.isFailure && saved.refreshToken.isNotBlank()) {
      val refreshed = tryRefreshToken()
      if (refreshed) {
        refreshRemoteData()
      }
    }
  }

  suspend fun connectSupabaseDatabase(rawUrl: String, rawAnonKey: String): Result<String> {
    val cleanUrl = SupabaseConfig.normalizeUrl(rawUrl)
    val cleanKey = rawAnonKey.trim()
    if (!cleanUrl.startsWith("https://") || cleanUrl == "MY_SUPABASE_URL" || cleanUrl.length < 12) {
      return Result.failure(
        IllegalArgumentException("Enter a valid HTTPS Supabase Project URL (e.g. https://xxxx.supabase.co).")
      )
    }
    if (cleanKey.isBlank() || cleanKey == "MY_SUPABASE_ANON_KEY") {
      return Result.failure(IllegalArgumentException("Enter your Supabase Publishable or Anon key."))
    }
    if (SupabaseConfig.isServiceRoleKey(cleanKey)) {
      return Result.failure(
        IllegalArgumentException(
          "Do not enter a service_role or secret key. Use your Publishable (sb_publishable_...) or Anon public key."
        )
      )
    }

    return withContext(Dispatchers.IO) {
      try {
        val authReq =
          Request.Builder()
            .url("$cleanUrl/auth/v1/settings")
            .header("apikey", cleanKey)
            .get()
            .build()
        httpClient.newCall(authReq).execute().use { resp ->
          if (resp.code == 401 || resp.code == 403) {
            return@withContext Result.failure(
              IllegalStateException("Invalid Supabase API key (HTTP ${resp.code}). Verify your Publishable / Anon key.")
            )
          }
          if (!resp.isSuccessful) {
            return@withContext Result.failure(
              IllegalStateException("Supabase project unreachable at $cleanUrl (HTTP ${resp.code}).")
            )
          }
        }

        val schemaMissing =
          runCatching {
            val restReq =
              Request.Builder()
                .url("$cleanUrl/rest/v1/classes?select=id&limit=1")
                .header("apikey", cleanKey)
                .header("Authorization", "Bearer $cleanKey")
                .get()
                .build()
            httpClient.newCall(restReq).execute().use { it.code == 404 }
          }.getOrDefault(false)

        val current = _currentSession.value
        val previousApi = supabaseApi
        if (previousApi != null && current != null && current.accessToken.isNotBlank()) {
          runCatching { previousApi.signOut(SupabaseConfig.anonKey, "Bearer ${current.accessToken}") }
        }

        sessionPrefs.saveSupabaseConfig(cleanUrl, cleanKey)
        SupabaseConfig.setRuntimeConfig(cleanUrl, cleanKey)
        supabaseApi = createSupabaseApi(cleanUrl)
        _remoteSnapshot.value = StudyHubSnapshot()
        hasLoadedRemoteSnapshot = false
        _isRemoteMode.value = true

        if (current != null) {
          sessionPrefs.clearSession()
          _currentSession.value = null
        }

        val message =
          if (schemaMissing) {
            "Connected to Supabase! Run supabase/schema.sql in SQL Editor, then sign in with your Supabase Admin account."
          } else {
            "Connected to Supabase Cloud! Sign in with your Supabase Admin account."
          }
        Result.success(message)
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException("Connection failed: ${e.localizedMessage ?: "Check project URL & internet."}")
        )
      }
    }
  }

  suspend fun disconnectRuntimeSupabase(): Result<Boolean> {
    val current = _currentSession.value
    val oldApi = remoteApi
    if (oldApi != null && current != null && current.accessToken.isNotBlank()) {
      runCatching { oldApi.signOut(SupabaseConfig.anonKey, "Bearer ${current.accessToken}") }
    }
    sessionPrefs.clearSupabaseConfig()
    SupabaseConfig.clearRuntimeConfig()
    val stillRemote = SupabaseConfig.isConfigured
    supabaseApi = if (stillRemote) createSupabaseApi(SupabaseConfig.url) else null
    _remoteSnapshot.value = StudyHubSnapshot()
    hasLoadedRemoteSnapshot = false
    _isRemoteMode.value = stillRemote
    sessionPrefs.clearSession()
    _currentSession.value = null
    return Result.success(stillRemote)
  }

  suspend fun hasAnyLocalAdmin(): Boolean =
    if (_isRemoteMode.value) true else dao.countAdmins() > 0

  suspend fun claimInitialLocalAdmin(
    fullName: String,
    email: String,
    password: String,
  ): Result<AuthSession> {
    if (_isRemoteMode.value) {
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

  private suspend fun ensureDefaultAdminSeeded() {
    if (sessionPrefs.isDefaultAdminSeeded() && dao.countAdmins() > 0) return
    val existing = dao.findUserByName("Momrooj") ?: dao.findUserByEmail("momrooj@nextgen.local")
    if (existing == null) {
      val salt = PasswordHasher.generateSalt()
      val hash = PasswordHasher.hash("123456", salt)
      dao.upsertUser(
        LocalUserEntity(
          id = "admin-momrooj",
          email = "momrooj@nextgen.local",
          fullName = "Momrooj",
          role = UserRole.ADMIN.raw,
          classId = null,
          isActive = true,
          passwordHash = hash,
          passwordSalt = salt,
          createdAtMillis = System.currentTimeMillis(),
        )
      )
    }
    sessionPrefs.markDefaultAdminSeeded()
  }

  suspend fun signIn(
    email: String,
    password: String,
    expectedRole: UserRole? = null,
  ): Result<AuthSession> {
    val cleanIdentifier = email.trim().lowercase()
    if (cleanIdentifier.isBlank() || password.isBlank()) {
      return Result.failure(IllegalArgumentException("Please enter your name or email and password."))
    }
    val api = remoteApi
    return if (api != null) {
      val resolvedEmail = resolveSupabaseLoginEmail(cleanIdentifier)
      signInSupabase(api, resolvedEmail, password, expectedRole)
    } else {
      signInLocal(cleanIdentifier, password, expectedRole)
    }
  }

  private suspend fun signInSupabase(
    api: SupabaseApiService,
    email: String,
    password: String,
    expectedRole: UserRole?,
  ): Result<AuthSession> =
    withContext(Dispatchers.IO) {
      try {
        val res = api.signInWithPassword(SupabaseConfig.anonKey, SupabasePasswordSignInRequest(email, password))
        if (!res.isSuccessful || res.body() == null) {
          val rawErr = res.errorBody()?.string().orEmpty()
          val parsedMsg =
            runCatching {
              val json = JSONObject(rawErr)
              json.optString("error_description")
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("message") }
            }.getOrDefault("")
          val userMessage =
            when {
              parsedMsg.contains("Email not confirmed", ignoreCase = true) ->
                "Email not confirmed in Supabase. Disable 'Confirm email' in Supabase Auth Providers or confirm the user."
              parsedMsg.isNotBlank() -> parsedMsg
              else -> "Invalid name/email or password (${res.code()})."
            }
          return@withContext Result.failure(IllegalStateException(userMessage))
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
          return@withContext Result.failure(IllegalStateException("Your account has been blocked by Admin. Contact Admin."))
        }
        if (expectedRole != null && profile.role != expectedRole) {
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
    identifier: String,
    password: String,
    expectedRole: UserRole?,
  ): Result<AuthSession> {
    ensureDefaultAdminSeeded()
    val user =
      dao.findUserByEmail(identifier)
        ?: dao.findUserByName(identifier)
        ?: return Result.failure(
          IllegalStateException(
            "Account not found. Check your credentials or tap the cloud icon to connect Supabase."
          )
        )
    if (!PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) {
      return Result.failure(IllegalStateException("Incorrect name/email or password."))
    }
    if (!user.isActive) {
      return Result.failure(IllegalStateException("Your account has been blocked by Admin. Contact Admin."))
    }
    val domain = user.toDomain()
    if (expectedRole != null && domain.role != expectedRole) {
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
    val api = remoteApi
    if (api != null && current != null && current.accessToken.isNotBlank()) {
      runCatching {
        api.signOut(SupabaseConfig.anonKey, "Bearer ${current.accessToken}")
      }
    }
    sessionPrefs.clearSession()
    _currentSession.value = null
    _remoteSnapshot.value = StudyHubSnapshot()
    hasLoadedRemoteSnapshot = false
  }

  fun observeCurrentUser(userId: String): Flow<UserProfile?> =
    if (_isRemoteMode.value) {
      _currentSession.map { session -> session?.user?.takeIf { it.id == userId } }
    } else {
      dao.observeUsers().map { list -> list.firstOrNull { it.id == userId }?.toDomain() }
    }

  fun observeSnapshot(userId: String, role: UserRole, studentClassId: String?): Flow<StudyHubSnapshot> {
    return if (_isRemoteMode.value) {
      combine(
        _remoteSnapshot,
        _currentSession,
        dao.observeDownloadedNotes(),
        _localReadNotificationIds,
      ) { remote, session, downloaded, readIds ->
        val effectiveClassId =
          if (session?.user?.id == userId) session.user.classId else studentClassId
        val effectiveRole =
          if (session?.user?.id == userId) session.user.role else role
        filterSnapshotForRole(
          remote.copy(
            downloadedNotes = downloaded.map { it.toDomain() },
            notifications = remote.notifications.map { it.copy(isRead = it.isRead || readIds.contains(it.id)) },
          ),
          effectiveRole,
          effectiveClassId,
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
          val liveCurrentUser = users.firstOrNull { it.id == userId }?.toDomain()
          Triple(
            Pair(users.filter { it.role == UserRole.STUDENT.raw }.map { it.toDomain() }, liveCurrentUser),
            bookmarks.map { it.toDomain() },
            Triple(
              notifications.map { it.toDomain() },
              downloaded.map { it.toDomain() },
              settings?.toDomain() ?: AppSettings(),
            ),
          )
        }
      combine(localContentFlow, dao.observeQuestions(), localMetaFlow) { content, questions, meta ->
        val liveUser = meta.first.second
        val effectiveClassId = if (liveUser != null) liveUser.classId else studentClassId
        val effectiveRole = liveUser?.role ?: role
        val merged =
          content.copy(
            questions = questions.map { it.toDomain() },
            students = meta.first.first,
            bookmarks = meta.second,
            notifications = meta.third.first,
            downloadedNotes = meta.third.second,
            settings = meta.third.third,
          )
        filterSnapshotForRole(merged, effectiveRole, effectiveClassId)
      }
    }
  }

  internal fun filterSnapshotForRole(
    snapshot: StudyHubSnapshot,
    role: UserRole,
    studentClassId: String?,
  ): StudyHubSnapshot = StudySnapshotFilter.filterForRole(snapshot, role, studentClassId)

  private suspend fun tryRefreshToken(): Boolean {
    val api = remoteApi ?: return false
    val current = _currentSession.value ?: return false
    if (current.refreshToken.isBlank()) return false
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
    val api = remoteApi ?: return Result.success(Unit)
    var session = _currentSession.value ?: return Result.failure(IllegalStateException("Not signed in"))
    val key = SupabaseConfig.anonKey
    return withContext(Dispatchers.IO) {
      try {
        var bearer = "Bearer ${session.accessToken}"
        var classesRes = api.getClasses(key, bearer)
        if (classesRes.code() == 401 && tryRefreshToken()) {
          session = _currentSession.value ?: session
          bearer = "Bearer ${session.accessToken}"
          classesRes = api.getClasses(key, bearer)
        }
        if (classesRes.code() == 401) {
          return@withContext Result.failure(IllegalStateException("Session expired. Please sign in again."))
        }
        val (
          latestSelfProfile,
          subjects,
          chapters,
          notes,
          videos,
          questions,
          bookmarks,
          notifications,
          students,
          settings,
        ) =
          coroutineScope {
            val selfDef = async {
              runCatching { api.getProfiles(key, bearer, idFilter = "eq.${session.user.id}").body()?.firstOrNull()?.toDomain() }.getOrNull()
            }
            val subjectsDef = async { api.getSubjects(key, bearer).body().orEmpty().map { it.toDomain() } }
            val chaptersDef = async { api.getChapters(key, bearer).body().orEmpty().map { it.toDomain() } }
            val notesDef = async { api.getNotes(key, bearer).body().orEmpty().map { it.toDomain() } }
            val videosDef = async { api.getVideos(key, bearer).body().orEmpty().map { it.toDomain() } }
            val questionsDef = async {
              runCatching { api.getQuestions(key, bearer) }
                .getOrNull()
                ?.takeIf { it.isSuccessful }
                ?.body()
                .orEmpty()
                .map { it.toDomain() }
            }
            val bookmarksDef = async {
              api.getBookmarks(key, bearer, "eq.${session.user.id}").body().orEmpty().map { it.toDomain() }
            }
            val notificationsDef = async { api.getNotifications(key, bearer).body().orEmpty().map { it.toDomain() } }
            val studentsDef = async {
              if (session.user.role == UserRole.ADMIN) {
                api.getProfiles(key, bearer, roleFilter = "eq.student").body().orEmpty().map { it.toDomain() }
              } else emptyList()
            }
            val settingsDef = async {
              api.getAppSettings(key, bearer).body()?.firstOrNull()?.toDomain() ?: AppSettings()
            }
            listOf(
              selfDef.await(),
              subjectsDef.await(),
              chaptersDef.await(),
              notesDef.await(),
              videosDef.await(),
              questionsDef.await(),
              bookmarksDef.await(),
              notificationsDef.await(),
              studentsDef.await(),
              settingsDef.await(),
            )
          }.let { results ->
            @Suppress("UNCHECKED_CAST")
            RefreshBatch(
              self = results[0] as UserProfile?,
              subjects = results[1] as List<Subject>,
              chapters = results[2] as List<Chapter>,
              notes = results[3] as List<StudyNote>,
              videos = results[4] as List<StudyVideo>,
              questions = results[5] as List<StudyQuestion>,
              bookmarks = results[6] as List<BookmarkItem>,
              notifications = results[7] as List<AppNotification>,
              students = results[8] as List<UserProfile>,
              settings = results[9] as AppSettings,
            )
          }

        if (latestSelfProfile != null) {
          val updatedSession = session.copy(user = latestSelfProfile)
          session = updatedSession
          sessionPrefs.saveSession(updatedSession)
          _currentSession.value = updatedSession
        }
        val classes = classesRes.body().orEmpty().map { it.toDomain() }

        _remoteSnapshot.value =
          StudyHubSnapshot(
            classes = classes,
            subjects = subjects,
            chapters = chapters,
            notes = notes,
            videos = videos,
            questions = questions,
            students = students,
            bookmarks = bookmarks,
            notifications = notifications,
            settings = settings,
          )
        hasLoadedRemoteSnapshot = true
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
  }

  private fun requireBearer(): String =
    "Bearer ${_currentSession.value?.accessToken.orEmpty()}"

  private suspend fun <T> withValidBearer(
    call: suspend (String) -> retrofit2.Response<T>,
  ): retrofit2.Response<T> {
    val first = call(requireBearer())
    if (first.code() == 401 && tryRefreshToken()) {
      return call(requireBearer())
    }
    return first
  }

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
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        try {
          val key = SupabaseConfig.anonKey
          val bearer = requireBearer()
          if (existingId == null) {
            val rpcRes =
              api.adminCreateStudentRpc(
                key,
                bearer,
                SupabaseAdminCreateStudentRequest(
                  email = cleanEmail,
                  password = password!!,
                  fullName = fullName.trim(),
                  classId = classId?.takeIf { it.isNotBlank() },
                  isActive = isActive,
                ),
              )
            if (rpcRes.isSuccessful) {
              val createdUid = rpcRes.body()?.string()?.trim()?.trim('"').orEmpty()
              if (createdUid.isNotBlank()) {
                val createdProfile =
                  UserProfile(
                    id = createdUid,
                    email = cleanEmail,
                    fullName = fullName.trim(),
                    role = UserRole.STUDENT,
                    classId = classId?.takeIf { it.isNotBlank() },
                    isActive = isActive,
                    createdAtMillis = System.currentTimeMillis(),
                  )
                _remoteSnapshot.update { snap ->
                  snap.copy(students = listOf(createdProfile) + snap.students.filterNot { it.id == createdUid })
                }
              } else {
                refreshRemoteData()
              }
              return@withContext Result.success(Unit)
            }

            val rpcErrRaw = rpcRes.errorBody()?.string().orEmpty()
            val rpcNotInstalled =
              rpcRes.code() == 404 || rpcErrRaw.contains("PGRST202", ignoreCase = true)

            if (!rpcNotInstalled) {
              val rpcMsg =
                runCatching {
                  val json = JSONObject(rpcErrRaw)
                  json.optString("message")
                    .ifBlank { json.optString("msg") }
                    .ifBlank { json.optString("details") }
                }.getOrDefault("").ifBlank { "Could not add student (${rpcRes.code()})." }
              return@withContext Result.failure(IllegalStateException(rpcMsg))
            }

            // Fallback to Auth signup if admin_create_student RPC has not been run in SQL Editor yet
            val signUpRes = api.signUpStudentAccount(key, SupabasePasswordSignInRequest(cleanEmail, password))
            val signUpBody = signUpRes.body()
            val newId = signUpBody?.user?.id?.takeIf { it.isNotBlank() } ?: signUpBody?.id?.takeIf { it.isNotBlank() }
            if (!signUpRes.isSuccessful || newId == null) {
              val rawErr = signUpRes.errorBody()?.string().orEmpty()
              val parsedMsg =
                runCatching {
                  val json = JSONObject(rawErr)
                  json.optString("msg")
                    .ifBlank { json.optString("message") }
                    .ifBlank { json.optString("error_description") }
                }.getOrDefault("")
              val friendlyErr =
                when {
                  signUpRes.code() == 429 || rawErr.contains("over_email_send_rate_limit", ignoreCase = true) ->
                    "Supabase email limit reached (429). Run updated supabase/schema.sql in Supabase SQL Editor to add students instantly without email limits."
                  rawErr.contains("user_already_exists", ignoreCase = true) ->
                    "A student account with this email already exists."
                  parsedMsg.isNotBlank() -> parsedMsg
                  else -> "Could not register student auth (${signUpRes.code()})."
                }
              return@withContext Result.failure(IllegalStateException(friendlyErr))
            }
            val payload =
              mapOf(
                "id" to newId,
                "email" to cleanEmail,
                "full_name" to fullName.trim(),
                "role" to "student",
                "class_id" to classId?.takeIf { it.isNotBlank() },
                "is_active" to isActive,
              )
            val profRes = api.upsertProfile(key, bearer, body = payload)
            if (!profRes.isSuccessful) {
              return@withContext Result.failure(IllegalStateException("Profile creation failed (${profRes.code()})."))
            }
            val createdProfile = profRes.body()?.firstOrNull()?.toDomain()
            if (createdProfile != null) {
              _remoteSnapshot.update { snap ->
                snap.copy(students = listOf(createdProfile) + snap.students.filterNot { it.id == createdProfile.id })
              }
            } else {
              refreshRemoteData()
            }
          } else {
            val cleanClassId = classId?.takeIf { it.isNotBlank() }
            val payload =
              mapOf(
                "full_name" to fullName.trim(),
                "class_id" to cleanClassId,
                "is_active" to isActive,
              )
            val res = withValidBearer { b -> api.updateProfile(key, b, "eq.$existingId", body = payload) }
            if (!res.isSuccessful) {
              return@withContext Result.failure(IllegalStateException("Failed to update student (${res.code()})."))
            }
            if (!isActive) {
              runCatching {
                withValidBearer { b ->
                  api.adminLogoutStudentRpc(key, b, SupabaseAdminLogoutStudentRequest(existingId))
                }
              }
            }
            val updated = res.body()?.firstOrNull()?.toDomain()
            _remoteSnapshot.update { snap ->
              snap.copy(
                students =
                  snap.students.map { st ->
                    if (st.id == existingId) {
                      updated ?: st.copy(fullName = fullName.trim(), classId = cleanClassId, isActive = isActive)
                    } else st
                  }
              )
            }
          }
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

  suspend fun setStudentBlocked(studentId: String, blocked: Boolean): Result<Unit> {
    val active = !blocked
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val key = SupabaseConfig.anonKey
          val res =
            withValidBearer { bearer ->
              api.updateProfile(
                key,
                bearer,
                "eq.$studentId",
                body = mapOf("is_active" to active),
              )
            }
          if (!res.isSuccessful) {
            error("Failed to ${if (blocked) "block" else "unblock"} student (${res.code()}).")
          }
          val updated = res.body()?.firstOrNull()?.toDomain()
          _remoteSnapshot.update { snap ->
            snap.copy(
              students =
                snap.students.map { st ->
                  if (st.id == studentId) updated ?: st.copy(isActive = active) else st
                }
            )
          }
          if (blocked) {
            runCatching {
              withValidBearer { bearer ->
                api.adminLogoutStudentRpc(key, bearer, SupabaseAdminLogoutStudentRequest(studentId))
              }
            }
          }
          Unit
        }
      }
    } else {
      runCatching {
        val existing = dao.findUserById(studentId) ?: error("Student account not found.")
        dao.upsertUser(existing.copy(isActive = active))
        Unit
      }
    }
  }

  suspend fun forceLogoutStudent(studentId: String): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        try {
          val res =
            withValidBearer { bearer ->
              api.adminLogoutStudentRpc(
                SupabaseConfig.anonKey,
                bearer,
                SupabaseAdminLogoutStudentRequest(studentId),
              )
            }
          if (res.isSuccessful) {
            return@withContext Result.success(Unit)
          }
          val rawErr = res.errorBody()?.string().orEmpty()
          val rpcNotInstalled =
            res.code() == 404 || rawErr.contains("PGRST202", ignoreCase = true)
          if (rpcNotInstalled) {
            return@withContext Result.failure(
              IllegalStateException("Run the updated supabase/schema.sql in Supabase SQL Editor to enable remote student logout.")
            )
          }
          val parsedMsg =
            runCatching {
              val json = JSONObject(rawErr)
              json.optString("message")
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("details") }
            }.getOrDefault("").ifBlank { "Failed to log out student (${res.code()})." }
          Result.failure(IllegalStateException(parsedMsg))
        } catch (e: Exception) {
          Result.failure(e)
        }
      }
    } else {
      runCatching {
        if (sessionPrefs.loadSession()?.user?.id == studentId) {
          sessionPrefs.clearSession()
          _currentSession.value = null
        }
        Unit
      }
    }
  }

  suspend fun verifyStudentAccess(): StudentAccessStatus {
    val session = _currentSession.value ?: return StudentAccessStatus.LOGGED_OUT
    if (session.user.role != UserRole.STUDENT) return StudentAccessStatus.VALID

    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        try {
          val key = SupabaseConfig.anonKey
          var authRes = api.getAuthUser(key, "Bearer ${session.accessToken}")
          if ((authRes.code() == 401 || authRes.code() == 403) && tryRefreshToken()) {
            authRes = api.getAuthUser(key, requireBearer())
          }
          if (authRes.code() == 401 || authRes.code() == 403) {
            val profRes =
              runCatching {
                withValidBearer { bearer ->
                  api.getProfiles(key, bearer, idFilter = "eq.${session.user.id}")
                }
              }.getOrNull()
            val profile = profRes?.body()?.firstOrNull()?.toDomain()
            return@withContext if (profile != null && !profile.isActive) {
              StudentAccessStatus.BLOCKED
            } else {
              StudentAccessStatus.LOGGED_OUT
            }
          }

          val profRes =
            withValidBearer { bearer ->
              api.getProfiles(key, bearer, idFilter = "eq.${session.user.id}")
            }
          if (profRes.isSuccessful) {
            val profile = profRes.body()?.firstOrNull()?.toDomain()
            if (profile == null || !profile.isActive) {
              return@withContext StudentAccessStatus.BLOCKED
            }
            val currentSess = _currentSession.value
            if (currentSess != null && currentSess.user != profile) {
              val updated = currentSess.copy(user = profile)
              sessionPrefs.saveSession(updated)
              _currentSession.value = updated
            }
          }
          StudentAccessStatus.VALID
        } catch (_: Exception) {
          StudentAccessStatus.VALID
        }
      }
    } else {
      val local = dao.findUserById(session.user.id)
      if (local == null || !local.isActive) StudentAccessStatus.BLOCKED else StudentAccessStatus.VALID
    }
  }

  suspend fun deleteStudent(studentId: String): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = withValidBearer { bearer -> api.deleteProfile(SupabaseConfig.anonKey, bearer, "eq.$studentId") }
          if (!res.isSuccessful) error("Failed to remove student (${res.code()})")
          _remoteSnapshot.update { snap ->
            snap.copy(students = snap.students.filterNot { it.id == studentId })
          }
          Unit
        }
      }
    } else {
      runCatching { dao.deleteUser(studentId) }
    }
  }

  // --- Admin: Classes ---
  suspend fun saveClass(existingId: String?, name: String, description: String, sortOrder: Int): Result<Unit> {
    if (name.isBlank()) return Result.failure(IllegalArgumentException("Class name is required."))
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val cleanName = name.trim()
          val cleanDesc = description.trim()
          val payload = mapOf("name" to cleanName, "description" to cleanDesc, "sort_order" to sortOrder)
          if (existingId == null) {
            val res = withValidBearer { bearer -> api.createClass(SupabaseConfig.anonKey, bearer, body = payload) }
            if (!res.isSuccessful) error("Class save failed (${res.code()})")
            val created = res.body()?.firstOrNull()?.toDomain()
            if (created != null) {
              _remoteSnapshot.update { snap ->
                snap.copy(classes = (snap.classes + created).sortedBy { it.sortOrder })
              }
            } else {
              refreshRemoteData()
            }
          } else {
            val res = withValidBearer { bearer -> api.updateClass(SupabaseConfig.anonKey, bearer, "eq.$existingId", body = payload) }
            if (!res.isSuccessful) error("Class save failed (${res.code()})")
            _remoteSnapshot.update { snap ->
              snap.copy(
                classes =
                  snap.classes.map { c ->
                    if (c.id == existingId) c.copy(name = cleanName, description = cleanDesc, sortOrder = sortOrder)
                    else c
                  }.sortedBy { it.sortOrder }
              )
            }
          }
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

  suspend fun deleteClass(classId: String): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = withValidBearer { bearer -> api.deleteClass(SupabaseConfig.anonKey, bearer, "eq.$classId") }
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          _remoteSnapshot.update { snap ->
            snap.copy(
              classes = snap.classes.filterNot { it.id == classId },
              subjects = snap.subjects.filterNot { it.classId == classId },
              chapters = snap.chapters.filterNot { it.classId == classId },
              notes = snap.notes.filterNot { it.classId == classId },
              videos = snap.videos.filterNot { it.classId == classId },
              questions = snap.questions.filterNot { it.classId == classId },
              students = snap.students.map { st -> if (st.classId == classId) st.copy(classId = null) else st },
            )
          }
          Unit
        }
      }
    } else {
      runCatching {
        dao.deleteSubjectsForClass(classId)
        dao.deleteClass(classId)
      }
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
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val cleanName = name.trim()
          val cleanDesc = description.trim()
          val payload =
            mapOf(
              "class_id" to classId,
              "name" to cleanName,
              "icon_key" to iconKey,
              "color_key" to colorKey,
              "description" to cleanDesc,
            )
          if (existingId == null) {
            val res = api.createSubject(SupabaseConfig.anonKey, requireBearer(), body = payload)
            if (!res.isSuccessful) error("Subject save failed (${res.code()})")
            val created = res.body()?.firstOrNull()?.toDomain()
            if (created != null) {
              _remoteSnapshot.update { snap -> snap.copy(subjects = snap.subjects + created) }
            } else {
              refreshRemoteData()
            }
          } else {
            val res = api.updateSubject(SupabaseConfig.anonKey, requireBearer(), "eq.$existingId", body = payload)
            if (!res.isSuccessful) error("Subject save failed (${res.code()})")
            _remoteSnapshot.update { snap ->
              snap.copy(
                subjects =
                  snap.subjects.map { s ->
                    if (s.id == existingId) {
                      s.copy(classId = classId, name = cleanName, iconKey = iconKey, colorKey = colorKey, description = cleanDesc)
                    } else s
                  }
              )
            }
          }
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

  suspend fun deleteSubject(subjectId: String): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = api.deleteSubject(SupabaseConfig.anonKey, requireBearer(), "eq.$subjectId")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          _remoteSnapshot.update { snap ->
            snap.copy(
              subjects = snap.subjects.filterNot { it.id == subjectId },
              chapters = snap.chapters.filterNot { it.subjectId == subjectId },
              notes = snap.notes.filterNot { it.subjectId == subjectId },
              videos = snap.videos.filterNot { it.subjectId == subjectId },
              questions = snap.questions.filterNot { it.subjectId == subjectId },
            )
          }
          Unit
        }
      }
    } else {
      runCatching {
        dao.deleteChaptersForSubject(subjectId)
        dao.deleteSubject(subjectId)
      }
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
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val cleanTitle = title.trim()
          val cleanDesc = description.trim()
          val payload =
            mapOf(
              "class_id" to classId,
              "subject_id" to subjectId,
              "title" to cleanTitle,
              "chapter_number" to chapterNumber,
              "description" to cleanDesc,
            )
          if (existingId == null) {
            val res = api.createChapter(SupabaseConfig.anonKey, requireBearer(), body = payload)
            if (!res.isSuccessful) error("Chapter save failed (${res.code()})")
            val created = res.body()?.firstOrNull()?.toDomain()
            if (created != null) {
              _remoteSnapshot.update { snap ->
                snap.copy(chapters = (snap.chapters + created).sortedBy { it.chapterNumber })
              }
            } else {
              refreshRemoteData()
            }
          } else {
            val res = api.updateChapter(SupabaseConfig.anonKey, requireBearer(), "eq.$existingId", body = payload)
            if (!res.isSuccessful) error("Chapter save failed (${res.code()})")
            _remoteSnapshot.update { snap ->
              snap.copy(
                chapters =
                  snap.chapters.map { ch ->
                    if (ch.id == existingId) {
                      ch.copy(
                        classId = classId,
                        subjectId = subjectId,
                        title = cleanTitle,
                        chapterNumber = chapterNumber,
                        description = cleanDesc,
                      )
                    } else ch
                  }.sortedBy { it.chapterNumber }
              )
            }
          }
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

  suspend fun deleteChapter(chapterId: String): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = api.deleteChapter(SupabaseConfig.anonKey, requireBearer(), "eq.$chapterId")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          _remoteSnapshot.update { snap ->
            snap.copy(
              chapters = snap.chapters.filterNot { it.id == chapterId },
              notes = snap.notes.filterNot { it.chapterId == chapterId },
              videos = snap.videos.filterNot { it.chapterId == chapterId },
              questions = snap.questions.filterNot { it.chapterId == chapterId },
            )
          }
          Unit
        }
      }
    } else {
      runCatching {
        dao.deleteNotesForChapter(chapterId)
        dao.deleteVideosForChapter(chapterId)
        dao.deleteQuestionsForChapter(chapterId)
        dao.deleteChapter(chapterId)
      }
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
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          var pdfUrl = existingNote?.pdfUrl.orEmpty()
          var storagePath = existingNote?.storagePath.orEmpty()
          var fileSize = existingNote?.fileSizeBytes ?: 0L

          if (pickedPdf != null) {
            storagePath = "notes/$noteId.pdf"
            val body = pickedPdf.bytes.toRequestBody("application/pdf".toMediaType())
            val uploadRes =
              api.uploadStorageObject(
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

          val cleanTitle = title.trim()
          val cleanDesc = description.trim()
          val payload =
            mapOf(
              "class_id" to classId,
              "subject_id" to subjectId,
              "chapter_id" to chapterId,
              "title" to cleanTitle,
              "description" to cleanDesc,
              "pdf_url" to pdfUrl,
              "storage_path" to storagePath,
              "file_size_bytes" to fileSize,
              "is_published" to isPublished,
            )
          if (existingNote == null) {
            val res = api.createNote(SupabaseConfig.anonKey, requireBearer(), body = payload)
            if (!res.isSuccessful) error("Note save failed (${res.code()})")
            val created = res.body()?.firstOrNull()?.toDomain()
            if (created != null) {
              _remoteSnapshot.update { snap -> snap.copy(notes = listOf(created) + snap.notes) }
            } else {
              refreshRemoteData()
            }
          } else {
            val res = api.updateNote(SupabaseConfig.anonKey, requireBearer(), "eq.$noteId", body = payload)
            if (!res.isSuccessful) error("Note save failed (${res.code()})")
            _remoteSnapshot.update { snap ->
              snap.copy(
                notes =
                  snap.notes.map { n ->
                    if (n.id == noteId) {
                      n.copy(
                        classId = classId,
                        subjectId = subjectId,
                        chapterId = chapterId,
                        title = cleanTitle,
                        description = cleanDesc,
                        pdfUrl = pdfUrl,
                        storagePath = storagePath,
                        fileSizeBytes = fileSize,
                        isPublished = isPublished,
                        updatedAtMillis = now,
                      )
                    } else n
                  }
              )
            }
          }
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

  suspend fun deleteNote(note: StudyNote): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = api.deleteNote(SupabaseConfig.anonKey, requireBearer(), "eq.${note.id}")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          _remoteSnapshot.update { snap ->
            snap.copy(notes = snap.notes.filterNot { it.id == note.id })
          }
          Unit
        }
      }
    } else {
      runCatching {
        pdfManager.deleteLocalFile(note.pdfUrl)
        dao.deleteNote(note.id)
      }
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
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val cleanTitle = title.trim()
          val cleanDesc = description.trim()
          val cleanDuration = durationText.trim()
          val payload =
            mapOf(
              "class_id" to classId,
              "subject_id" to subjectId,
              "chapter_id" to chapterId,
              "title" to cleanTitle,
              "description" to cleanDesc,
              "youtube_url" to canonicalUrl,
              "youtube_video_id" to videoId,
              "thumbnail_url" to thumb,
              "duration_text" to cleanDuration,
              "is_published" to isPublished,
            )
          if (existingVideo == null) {
            val res = api.createVideo(SupabaseConfig.anonKey, requireBearer(), body = payload)
            if (!res.isSuccessful) error("Video save failed (${res.code()})")
            val created = res.body()?.firstOrNull()?.toDomain()
            if (created != null) {
              _remoteSnapshot.update { snap -> snap.copy(videos = listOf(created) + snap.videos) }
            } else {
              refreshRemoteData()
            }
          } else {
            val res = api.updateVideo(SupabaseConfig.anonKey, requireBearer(), "eq.$id", body = payload)
            if (!res.isSuccessful) error("Video save failed (${res.code()})")
            _remoteSnapshot.update { snap ->
              snap.copy(
                videos =
                  snap.videos.map { v ->
                    if (v.id == id) {
                      v.copy(
                        classId = classId,
                        subjectId = subjectId,
                        chapterId = chapterId,
                        title = cleanTitle,
                        description = cleanDesc,
                        youtubeUrl = canonicalUrl,
                        youtubeVideoId = videoId,
                        thumbnailUrl = thumb,
                        durationText = cleanDuration,
                        isPublished = isPublished,
                        updatedAtMillis = now,
                      )
                    } else v
                  }
              )
            }
          }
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

  suspend fun deleteVideo(videoId: String): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = api.deleteVideo(SupabaseConfig.anonKey, requireBearer(), "eq.$videoId")
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          _remoteSnapshot.update { snap ->
            snap.copy(videos = snap.videos.filterNot { it.id == videoId })
          }
          Unit
        }
      }
    } else {
      runCatching { dao.deleteVideo(videoId) }
    }
  }

  // --- Admin: Questions ---
  suspend fun saveQuestion(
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
  ): Result<Unit> {
    val cleanQ = questionText.trim()
    val cleanA = answerText.trim()
    val cleanOptions = options.map { it.trim() }.filter { it.isNotBlank() }
    val hasPdfAfterSave = pickedPdf != null || (existingQuestion?.hasPdf == true)
    if (classId.isBlank() || subjectId.isBlank() || cleanQ.isBlank()) {
      return Result.failure(IllegalArgumentException("Select class, subject, and enter a title or question."))
    }
    if (category == QuestionCategory.PDF && !hasPdfAfterSave) {
      return Result.failure(IllegalArgumentException("Please select a PDF file for PDF Questions."))
    }
    if (!hasPdfAfterSave && cleanOptions.isEmpty() && cleanA.isBlank()) {
      return Result.failure(IllegalArgumentException("Enter an answer, MCQ options, or attach a PDF file."))
    }
    val validCorrectIdx =
      if (cleanOptions.isNotEmpty()) (correctOptionIndex ?: 0).coerceIn(0, cleanOptions.lastIndex)
      else null
    val normalizedChapterId = chapterId.trim().ifBlank { null }
    val id = existingQuestion?.id ?: UUID.randomUUID().toString()
    val now = System.currentTimeMillis()
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          var pdfUrl = existingQuestion?.pdfUrl.orEmpty()
          var storagePath = existingQuestion?.storagePath.orEmpty()
          var fileSize = existingQuestion?.fileSizeBytes ?: 0L

          if (pickedPdf != null) {
            storagePath = "questions/$id.pdf"
            val body = pickedPdf.bytes.toRequestBody("application/pdf".toMediaType())
            val uploadRes =
              withValidBearer { bearer ->
                api.uploadStorageObject(
                  objectPath = storagePath,
                  apiKey = SupabaseConfig.anonKey,
                  bearer = bearer,
                  contentType = "application/pdf",
                  fileBody = body,
                )
              }
            if (!uploadRes.isSuccessful) {
              val uploadErr = uploadRes.errorBody()?.string().orEmpty()
              error("Question PDF upload failed (${uploadRes.code()}): ${uploadErr.take(140)}")
            }
            pdfUrl = "${SupabaseConfig.url}/storage/v1/object/authenticated/study-materials/$storagePath"
            fileSize = pickedPdf.fileSizeBytes
          }

          val payload =
            mapOf<String, Any?>(
              "class_id" to classId,
              "subject_id" to subjectId,
              "chapter_id" to normalizedChapterId,
              "category" to category.raw,
              "question_text" to cleanQ,
              "answer_text" to cleanA,
              "options" to cleanOptions,
              "correct_option_index" to validCorrectIdx,
              "pdf_url" to pdfUrl,
              "storage_path" to storagePath,
              "file_size_bytes" to fileSize,
              "is_published" to isPublished,
            )

          suspend fun executeSaveWithFallback(
            attempt: suspend (Map<String, Any?>) -> retrofit2.Response<*>,
          ): retrofit2.Response<*> {
            var res = attempt(payload)
            if (!res.isSuccessful) {
              val rawErr = res.errorBody()?.string().orEmpty()
              val needsSchemaFallback =
                res.code() == 400 ||
                  rawErr.contains("PGRST204", ignoreCase = true) ||
                  rawErr.contains("42703", ignoreCase = true) ||
                  rawErr.contains("23502", ignoreCase = true) ||
                  rawErr.contains("23514", ignoreCase = true) ||
                  rawErr.contains("22P02", ignoreCase = true) ||
                  rawErr.contains("chapter_id", ignoreCase = true) ||
                  rawErr.contains("questions_category_check", ignoreCase = true)

              if (needsSchemaFallback) {
                val resolvedFallbackChapter =
                  normalizedChapterId
                    ?: _remoteSnapshot.value.chapters.firstOrNull { it.subjectId == subjectId }?.id
                    ?: _remoteSnapshot.value.chapters.firstOrNull { it.classId == classId }?.id

                if (rawErr.contains("23502") && resolvedFallbackChapter == null) {
                  error("Your Supabase questions table still requires a chapter. Run the updated supabase/schema.sql or add 1 chapter under this subject.")
                }

                val requiresMetaPacking = hasPdfAfterSave || category != QuestionCategory.IMPORTANT
                val packedAnswer =
                  if (requiresMetaPacking) {
                    encodeQuestionLegacyMetadata(
                      category = category,
                      pdfUrl = pdfUrl,
                      storagePath = storagePath,
                      fileSizeBytes = fileSize,
                      answerText = cleanA,
                    )
                  } else {
                    cleanA
                  }

                val isMissingColumn =
                  rawErr.contains("PGRST204", ignoreCase = true) ||
                    rawErr.contains("42703", ignoreCase = true) ||
                    rawErr.contains("column", ignoreCase = true)

                val fallbackPayload =
                  if (isMissingColumn) {
                    buildMap<String, Any?> {
                      put("class_id", classId)
                      put("subject_id", subjectId)
                      if (resolvedFallbackChapter != null) put("chapter_id", resolvedFallbackChapter)
                      put("question_text", cleanQ)
                      put("answer_text", packedAnswer)
                      put("options", cleanOptions)
                      put("correct_option_index", validCorrectIdx)
                      put("is_published", isPublished)
                    }
                  } else {
                    buildMap<String, Any?> {
                      put("class_id", classId)
                      put("subject_id", subjectId)
                      put("chapter_id", resolvedFallbackChapter)
                      put(
                        "category",
                        if (rawErr.contains("23514") || rawErr.contains("questions_category_check", ignoreCase = true)) {
                          "important"
                        } else {
                          category.raw
                        },
                      )
                      put("question_text", cleanQ)
                      put(
                        "answer_text",
                        if (rawErr.contains("23514") || rawErr.contains("questions_category_check", ignoreCase = true)) {
                          packedAnswer
                        } else {
                          cleanA
                        },
                      )
                      put("options", cleanOptions)
                      put("correct_option_index", validCorrectIdx)
                      put("pdf_url", pdfUrl)
                      put("storage_path", storagePath)
                      put("file_size_bytes", fileSize)
                      put("is_published", isPublished)
                    }
                  }
                res = attempt(fallbackPayload)
                if (!res.isSuccessful && !isMissingColumn) {
                  val secondErr = res.errorBody()?.string().orEmpty()
                  val legacyOnlyPayload =
                    buildMap<String, Any?> {
                      put("class_id", classId)
                      put("subject_id", subjectId)
                      if (resolvedFallbackChapter != null) put("chapter_id", resolvedFallbackChapter)
                      put("question_text", cleanQ)
                      put("answer_text", packedAnswer)
                      put("options", cleanOptions)
                      put("correct_option_index", validCorrectIdx)
                      put("is_published", isPublished)
                    }
                  res = attempt(legacyOnlyPayload)
                  if (!res.isSuccessful) {
                    error("Question save failed (${res.code()}): ${res.errorBody()?.string().orEmpty().ifBlank { secondErr }.take(160)}")
                  }
                }
              }
            }
            if (!res.isSuccessful) {
              val finalErr = res.errorBody()?.string().orEmpty()
              error("Question save failed (${res.code()}): ${finalErr.take(160)}")
            }
            return res
          }

          if (existingQuestion == null) {
            val res =
              executeSaveWithFallback { body ->
                withValidBearer { bearer -> api.createQuestion(SupabaseConfig.anonKey, bearer, body = body) }
              }
            @Suppress("UNCHECKED_CAST")
            val created = (res.body() as? List<SupabaseQuestionDto>)?.firstOrNull()?.toDomain()
            if (created != null) {
              _remoteSnapshot.update { snap -> snap.copy(questions = listOf(created) + snap.questions) }
            } else {
              refreshRemoteData()
            }
          } else {
            executeSaveWithFallback { body ->
              withValidBearer { bearer -> api.updateQuestion(SupabaseConfig.anonKey, bearer, "eq.$id", body = body) }
            }
            _remoteSnapshot.update { snap ->
              snap.copy(
                questions =
                  snap.questions.map { q ->
                    if (q.id == id) {
                      q.copy(
                        classId = classId,
                        subjectId = subjectId,
                        chapterId = normalizedChapterId.orEmpty(),
                        category = category,
                        questionText = cleanQ,
                        answerText = cleanA,
                        options = cleanOptions,
                        correctOptionIndex = validCorrectIdx,
                        pdfUrl = pdfUrl,
                        storagePath = storagePath,
                        fileSizeBytes = fileSize,
                        isPublished = isPublished,
                        updatedAtMillis = now,
                      )
                    } else q
                  }
              )
            }
          }
          Unit
        }
      }
    } else {
      runCatching {
        val file = if (pickedPdf != null) pdfManager.saveLocalUpload("question_$id", pickedPdf.bytes) else null
        val pdfPath = file?.absolutePath ?: existingQuestion?.pdfUrl.orEmpty()
        val size = pickedPdf?.fileSizeBytes ?: existingQuestion?.fileSizeBytes ?: 0L
        dao.upsertQuestion(
          QuestionEntity(
            id = id,
            classId = classId,
            subjectId = subjectId,
            chapterId = normalizedChapterId.orEmpty(),
            category = category.raw,
            questionText = cleanQ,
            answerText = cleanA,
            optionsJson = encodeOptionsJson(cleanOptions),
            correctOptionIndex = validCorrectIdx,
            pdfUrl = pdfPath,
            storagePath = pdfPath,
            fileSizeBytes = size,
            isPublished = isPublished,
            createdAtMillis = existingQuestion?.createdAtMillis ?: now,
            updatedAtMillis = now,
          )
        )
      }
    }
  }

  suspend fun deleteQuestion(questionId: String): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val res = withValidBearer { bearer -> api.deleteQuestion(SupabaseConfig.anonKey, bearer, "eq.$questionId") }
          if (!res.isSuccessful) error("Delete failed (${res.code()})")
          _remoteSnapshot.update { snap ->
            snap.copy(questions = snap.questions.filterNot { it.id == questionId })
          }
          Unit
        }
      }
    } else {
      runCatching { dao.deleteQuestion(questionId) }
    }
  }

  // --- Bookmarks ---
  suspend fun toggleBookmark(userId: String, type: BookmarkItemType, itemId: String): Result<Boolean> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val exists = _remoteSnapshot.value.bookmarks.any { it.userId == userId && it.itemType == type && it.itemId == itemId }
          if (exists) {
            api.deleteBookmark(
              SupabaseConfig.anonKey,
              requireBearer(),
              "eq.$userId",
              "eq.${type.raw}",
              "eq.$itemId",
            )
            _remoteSnapshot.update { snap ->
              snap.copy(
                bookmarks = snap.bookmarks.filterNot { it.userId == userId && it.itemType == type && it.itemId == itemId }
              )
            }
            false
          } else {
            val res =
              api.createBookmark(
                SupabaseConfig.anonKey,
                requireBearer(),
                body = mapOf("user_id" to userId, "item_type" to type.raw, "item_id" to itemId),
              )
            val created = res.body()?.firstOrNull()?.toDomain()
            if (created != null) {
              _remoteSnapshot.update { snap -> snap.copy(bookmarks = listOf(created) + snap.bookmarks) }
            } else {
              refreshRemoteData()
            }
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
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val payload =
            mapOf(
              "title" to title.trim(),
              "message" to message.trim(),
              "target_role" to targetRole,
              "target_class_id" to targetClassId,
            )
          val res = api.createNotification(SupabaseConfig.anonKey, requireBearer(), body = payload)
          if (!res.isSuccessful) error("Notification failed (${res.code()})")
          val created = res.body()?.firstOrNull()?.toDomain()
          if (created != null) {
            _remoteSnapshot.update { snap -> snap.copy(notifications = listOf(created) + snap.notifications) }
          } else {
            refreshRemoteData()
          }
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
    if (_isRemoteMode.value) {
      _localReadNotificationIds.value = _localReadNotificationIds.value + id
    } else {
      dao.markNotificationRead(id)
    }
  }

  suspend fun deleteNotification(id: String): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          api.deleteNotification(SupabaseConfig.anonKey, requireBearer(), "eq.$id")
          _remoteSnapshot.update { snap ->
            snap.copy(notifications = snap.notifications.filterNot { it.id == id })
          }
          Unit
        }
      }
    } else {
      runCatching { dao.deleteNotification(id) }
    }
  }

  // --- App Settings ---
  suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
    val api = remoteApi
    return if (api != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val payload =
            mapOf(
              "app_status" to settings.appStatus,
              "maintenance_mode" to settings.maintenanceMode,
              "allow_downloads" to settings.allowDownloads,
              "welcome_banner_text" to settings.welcomeBannerText,
            )
          val res = api.updateAppSettings(SupabaseConfig.anonKey, requireBearer(), body = payload)
          if (!res.isSuccessful) error("Settings update failed (${res.code()})")
          _remoteSnapshot.update { snap -> snap.copy(settings = settings) }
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

    val api = remoteApi
    if (api != null && note.storagePath.isNotBlank()) {
      val res =
        api.downloadStorageObject(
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

      val api = remoteApi
      if (api != null) {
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
          coroutineScope {
            listOf(
              async { checkTable("profiles") { api.getProfiles(key, bearer) } },
              async { checkTable("classes") { api.getClasses(key, bearer) } },
              async { checkTable("subjects") { api.getSubjects(key, bearer) } },
              async { checkTable("chapters") { api.getChapters(key, bearer) } },
              async { checkTable("notes") { api.getNotes(key, bearer) } },
              async { checkTable("videos") { api.getVideos(key, bearer) } },
              async { checkTable("notifications") { api.getNotifications(key, bearer) } },
              async { checkTable("app_settings") { api.getAppSettings(key, bearer) } },
            ).awaitAll()
          }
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
    root.put("backendMode", if (_isRemoteMode.value) "supabase" else "sqlite")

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

  companion object {
    fun resolveSupabaseLoginEmail(identifier: String): String {
      val clean = identifier.trim().lowercase()
      return if (clean.contains("@")) clean else "${clean.replace(Regex("\\s+"), "")}@nextgen.local"
    }
  }
}
