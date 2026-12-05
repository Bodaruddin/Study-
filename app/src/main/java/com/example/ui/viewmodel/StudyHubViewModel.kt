package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.StudyHubApplication
import com.example.data.local.PickedPdfFile
import com.example.data.model.AppSettings
import com.example.data.model.AuthSession
import com.example.data.model.BookmarkItemType
import com.example.data.model.DatabaseDiagnosticReport
import com.example.data.model.QuestionCategory
import com.example.data.model.StudyHubSnapshot
import com.example.data.model.StudyNote
import com.example.data.model.StudyQuestion
import com.example.data.model.StudyVideo
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.YouTubeMetadata
import com.example.data.repository.StudentAccessStatus
import com.example.data.repository.StudyHubRepository
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface AuthUiState {
  data object Checking : AuthUiState
  data class Unauthenticated(
    val hasLocalAdmin: Boolean = true,
    val isSupabaseConfigured: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
  ) : AuthUiState
  data class Authenticated(val session: AuthSession) : AuthUiState
}

data class StudyHubUiState(
  val isLoading: Boolean = true,
  val isBusy: Boolean = false,
  val currentUser: UserProfile? = null,
  val snapshot: StudyHubSnapshot = StudyHubSnapshot(),
  val diagnosticReport: DatabaseDiagnosticReport? = null,
  val errorMessage: String? = null,
  val toastMessage: String? = null,
  val downloadingNoteIds: Set<String> = emptySet(),
  val customQuestionCategories: List<QuestionCategory> = emptyList(),
)

class StudyHubViewModel(private val repository: StudyHubRepository) : ViewModel() {

  private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Checking)
  val authState = _authState.asStateFlow()

  private val _uiState = MutableStateFlow(StudyHubUiState())
  val uiState = _uiState.asStateFlow()

  private var observerJob: Job? = null

  val isSupabaseConfigured: kotlinx.coroutines.flow.StateFlow<Boolean> = repository.isSupabaseConfigured

  val hasRuntimeSupabaseOverride: Boolean
    get() = repository.hasRuntimeOverride

  val currentEndpointUrl: String
    get() = repository.currentEndpointLabel

  init {
    viewModelScope.launch {
      repository
        .observeCustomQuestionCategories()
        .catch { }
        .collect { cats ->
          _uiState.update { it.copy(customQuestionCategories = cats) }
        }
    }
    viewModelScope.launch {
      val existing = repository.restoreSession()
      if (existing != null) {
        _authState.value = AuthUiState.Authenticated(existing)
        startObserving(existing)
      } else {
        val hasAdmin = repository.hasAnyLocalAdmin()
        _authState.value =
          AuthUiState.Unauthenticated(
            hasLocalAdmin = hasAdmin,
            isSupabaseConfigured = repository.isSupabaseConfigured.value,
          )
      }
    }
  }

  private fun startObserving(session: AuthSession) {
    observerJob?.cancel()
    val showLoading = !repository.hasInitialSnapshotLoaded()
    _uiState.update { it.copy(isLoading = showLoading, currentUser = session.user, errorMessage = null) }
    observerJob =
      viewModelScope.launch {
        launch {
          val cats = runCatching { repository.getQuestionCategories() }.getOrNull()
          if (cats != null) {
            _uiState.update { it.copy(customQuestionCategories = cats) }
          }
        }
        if (!repository.hasInitialSnapshotLoaded()) {
          launch { repository.syncRemoteOnLaunch() }
        }
        launch {
          repository
            .observeCurrentUser(session.user.id)
            .catch { }
            .collect { latestUser ->
              if (latestUser != null) {
                if (!latestUser.isActive) {
                  signOut("Your account has been blocked by Admin.")
                } else {
                  _uiState.update { it.copy(currentUser = latestUser) }
                }
              }
            }
        }
        if (session.user.role == UserRole.STUDENT) {
          launch {
            while (isActive) {
              delay(20_000L)
              when (repository.verifyStudentAccess()) {
                StudentAccessStatus.BLOCKED -> {
                  signOut("Your account has been blocked by Admin.")
                  break
                }
                StudentAccessStatus.LOGGED_OUT -> {
                  signOut("You have been logged out by Admin.")
                  break
                }
                StudentAccessStatus.VALID -> Unit
              }
            }
          }
        }
        repository
          .observeSnapshot(session.user.id, session.user.role, session.user.classId)
          .catch { err ->
            _uiState.update {
              it.copy(isLoading = false, errorMessage = err.localizedMessage ?: "Failed to load data.")
            }
          }
          .collect { snap ->
            _uiState.update { it.copy(isLoading = false, snapshot = snap, errorMessage = null) }
          }
      }
  }

  fun signIn(email: String, password: String, role: UserRole? = null) {
    val current = _authState.value as? AuthUiState.Unauthenticated ?: return
    _authState.value = current.copy(isSubmitting = true, error = null)
    viewModelScope.launch {
      val result = repository.signIn(email, password, role)
      result.fold(
        onSuccess = { session ->
          _authState.value = AuthUiState.Authenticated(session)
          startObserving(session)
        },
        onFailure = { err ->
          _authState.value =
            current.copy(isSubmitting = false, error = err.localizedMessage ?: "Sign in failed.")
        },
      )
    }
  }

  fun claimInitialAdmin(fullName: String, email: String, password: String) {
    val current = _authState.value as? AuthUiState.Unauthenticated ?: return
    _authState.value = current.copy(isSubmitting = true, error = null)
    viewModelScope.launch {
      val result = repository.claimInitialLocalAdmin(fullName, email, password)
      result.fold(
        onSuccess = { session ->
          _authState.value = AuthUiState.Authenticated(session)
          startObserving(session)
        },
        onFailure = { err ->
          _authState.value =
            current.copy(isSubmitting = false, error = err.localizedMessage ?: "Setup failed.")
        },
      )
    }
  }

  fun clearAuthError() {
    val current = _authState.value as? AuthUiState.Unauthenticated ?: return
    _authState.value = current.copy(error = null)
  }

  fun signOut(message: String? = null) {
    observerJob?.cancel()
    observerJob = null
    viewModelScope.launch {
      repository.signOut()
      val hasAdmin = repository.hasAnyLocalAdmin()
      val preservedCategories = _uiState.value.customQuestionCategories
      _uiState.value = StudyHubUiState(toastMessage = message, customQuestionCategories = preservedCategories)
      _authState.value =
        AuthUiState.Unauthenticated(
          hasLocalAdmin = hasAdmin,
          isSupabaseConfigured = repository.isSupabaseConfigured.value,
        )
    }
  }

  fun connectSupabaseDatabase(
    url: String,
    anonKey: String,
    onResult: (Result<String>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val wasAuthenticated = _authState.value is AuthUiState.Authenticated
      val res = repository.connectSupabaseDatabase(url, anonKey)
      res.fold(
        onSuccess = { message ->
          if (wasAuthenticated) {
            observerJob?.cancel()
            observerJob = null
          }
          val preservedCategories = _uiState.value.customQuestionCategories
          _uiState.value = StudyHubUiState(toastMessage = message, customQuestionCategories = preservedCategories)
          _authState.value =
            AuthUiState.Unauthenticated(
              hasLocalAdmin = true,
              isSupabaseConfigured = repository.isSupabaseConfigured.value,
              isSubmitting = false,
              error = null,
            )
          onResult(res)
        },
        onFailure = {
          onResult(res)
        },
      )
    }
  }

  fun disconnectSupabaseDatabase() {
    observerJob?.cancel()
    observerJob = null
    viewModelScope.launch {
      val res = repository.disconnectRuntimeSupabase()
      val stillRemote = res.getOrDefault(false)
      val hasAdmin = repository.hasAnyLocalAdmin()
      val preservedCategories = _uiState.value.customQuestionCategories
      _uiState.value =
        StudyHubUiState(
          toastMessage =
            if (stillRemote) "Reverted to build-time Supabase config. Please sign in."
            else "Switched to Local SQLite Database. Please sign in.",
          customQuestionCategories = preservedCategories,
        )
      _authState.value =
        AuthUiState.Unauthenticated(
          hasLocalAdmin = hasAdmin,
          isSupabaseConfigured = stillRemote,
        )
    }
  }

  fun refreshData() {
    if (_uiState.value.isBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true) }
      try {
        val res = repository.refreshRemoteData()
        _uiState.update {
          it.copy(
            isBusy = false,
            toastMessage = if (res.isSuccess) "Synced latest content" else res.exceptionOrNull()?.message,
          )
        }
      } finally {
        _uiState.update { it.copy(isBusy = false) }
      }
    }
  }

  fun consumeToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }

  // --- Admin Mutations ---
  fun saveClass(existingId: String?, name: String, description: String, sortOrder: Int, onDone: () -> Unit = {}) {
    runMutation("Class saved", onDone) {
      repository.saveClass(existingId, name, description, sortOrder)
    }
  }

  fun deleteClass(classId: String) {
    runMutation("Class deleted") { repository.deleteClass(classId) }
  }

  fun saveSubject(
    existingId: String?,
    classId: String,
    name: String,
    iconKey: String,
    colorKey: String,
    description: String,
    onDone: () -> Unit = {},
  ) {
    runMutation("Subject saved", onDone) {
      repository.saveSubject(existingId, classId, name, iconKey, colorKey, description)
    }
  }

  fun deleteSubject(subjectId: String) {
    runMutation("Subject deleted") { repository.deleteSubject(subjectId) }
  }

  fun saveChapter(
    existingId: String?,
    classId: String,
    subjectId: String,
    title: String,
    chapterNumber: Int,
    description: String,
    onDone: () -> Unit = {},
  ) {
    runMutation("Chapter saved", onDone) {
      repository.saveChapter(existingId, classId, subjectId, title, chapterNumber, description)
    }
  }

  fun deleteChapter(chapterId: String) {
    runMutation("Chapter deleted") { repository.deleteChapter(chapterId) }
  }

  suspend fun readPickedPdf(uri: Uri): Result<PickedPdfFile> = repository.readPickedPdf(uri)

  fun saveNote(
    existingNote: StudyNote?,
    classId: String,
    subjectId: String,
    chapterId: String,
    title: String,
    description: String,
    pickedPdf: PickedPdfFile?,
    isPublished: Boolean,
    onDone: () -> Unit = {},
  ) {
    runMutation(if (existingNote == null) "PDF Note uploaded" else "Note updated", onDone) {
      repository.saveNote(existingNote, classId, subjectId, chapterId, title, description, pickedPdf, isPublished)
    }
  }

  fun deleteNote(note: StudyNote) {
    runMutation("Note deleted") { repository.deleteNote(note) }
  }

  suspend fun fetchYouTubeMetadata(url: String): Result<YouTubeMetadata> =
    repository.fetchYouTubeMetadata(url)

  fun saveVideo(
    existingVideo: StudyVideo?,
    classId: String,
    subjectId: String,
    chapterId: String,
    title: String,
    description: String,
    youtubeUrl: String,
    durationText: String,
    isPublished: Boolean,
    onDone: () -> Unit = {},
  ) {
    runMutation(if (existingVideo == null) "YouTube video added" else "Video updated", onDone) {
      repository.saveVideo(
        existingVideo, classId, subjectId, chapterId, title, description, youtubeUrl, durationText, isPublished
      )
    }
  }

  fun deleteVideo(videoId: String) {
    runMutation("Video deleted") { repository.deleteVideo(videoId) }
  }

  fun addCustomQuestionCategory(name: String, onAdded: (QuestionCategory) -> Unit = {}) {
    val clean = name.trim()
    if (clean.isBlank()) return
    viewModelScope.launch {
      val cat = repository.addCustomQuestionCategory(clean)
      if (cat != null) {
        val refreshed = runCatching { repository.getQuestionCategories() }.getOrNull()
        if (refreshed != null) {
          _uiState.update { it.copy(customQuestionCategories = refreshed) }
        }
        onAdded(cat)
      }
    }
  }

  fun renameCustomQuestionCategory(
    oldCategory: QuestionCategory,
    newName: String,
    onRenamed: (QuestionCategory) -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    val clean = newName.trim()
    if (clean.isBlank()) {
      onError("Enter a category name.")
      return
    }
    if (_uiState.value.isBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true) }
      try {
        val res = repository.renameCustomQuestionCategory(oldCategory, clean)
        res.fold(
          onSuccess = { updated ->
            val refreshed = runCatching { repository.getQuestionCategories() }.getOrNull()
            _uiState.update { state ->
              state.copy(
                isBusy = false,
                customQuestionCategories = refreshed ?: state.customQuestionCategories,
                toastMessage = "Category renamed to ${updated.shortLabel}",
              )
            }
            onRenamed(updated)
          },
          onFailure = { err ->
            val msg = err.localizedMessage ?: "Failed to rename category"
            _uiState.update { it.copy(isBusy = false, toastMessage = msg) }
            onError(msg)
          },
        )
      } finally {
        _uiState.update { it.copy(isBusy = false) }
      }
    }
  }

  fun deleteCustomQuestionCategory(
    category: QuestionCategory,
    onDeleted: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    if (_uiState.value.isBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true) }
      try {
        val res = repository.deleteCustomQuestionCategory(category)
        res.fold(
          onSuccess = {
            val refreshed = runCatching { repository.getQuestionCategories() }.getOrNull()
            _uiState.update { state ->
              state.copy(
                isBusy = false,
                customQuestionCategories = refreshed ?: state.customQuestionCategories,
                toastMessage = "Category deleted",
              )
            }
            onDeleted()
          },
          onFailure = { err ->
            val msg = err.localizedMessage ?: "Failed to delete category"
            _uiState.update { it.copy(isBusy = false, toastMessage = msg) }
            onError(msg)
          },
        )
      } finally {
        _uiState.update { it.copy(isBusy = false) }
      }
    }
  }

  fun saveQuestion(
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
    onDone: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    val label =
      when {
        existingQuestion != null -> "Question updated"
        pickedPdf != null || category == QuestionCategory.PDF -> "PDF Question uploaded"
        else -> "Question added"
      }
    runMutation(label, onDone, onError) {
      repository.saveQuestion(
        existingQuestion,
        classId,
        subjectId,
        chapterId,
        category,
        questionText,
        answerText,
        options,
        correctOptionIndex,
        pickedPdf,
        isPublished,
      )
    }
  }

  fun deleteQuestion(questionId: String) {
    runMutation("Question deleted") { repository.deleteQuestion(questionId) }
  }

  fun saveStudent(
    existingId: String?,
    fullName: String,
    email: String,
    password: String?,
    classId: String?,
    isActive: Boolean,
    onDone: () -> Unit = {},
  ) {
    runMutation(if (existingId == null) "Student account created" else "Student updated", onDone) {
      repository.saveStudent(existingId, fullName, email, password, classId, isActive)
    }
  }

  fun setStudentBlocked(studentId: String, blocked: Boolean) {
    runMutation(if (blocked) "Student blocked and signed out" else "Student unblocked") {
      repository.setStudentBlocked(studentId, blocked)
    }
  }

  fun forceLogoutStudent(studentId: String) {
    runMutation("Student logged out from active sessions") {
      repository.forceLogoutStudent(studentId)
    }
  }

  fun deleteStudent(studentId: String) {
    runMutation("Student removed") { repository.deleteStudent(studentId) }
  }

  fun sendNotification(
    title: String,
    message: String,
    targetRole: String,
    targetClassId: String?,
    onDone: () -> Unit = {},
  ) {
    runMutation("Notification sent", onDone) {
      repository.sendNotification(title, message, targetRole, targetClassId)
    }
  }

  fun markNotificationRead(id: String) {
    viewModelScope.launch { repository.markNotificationRead(id) }
  }

  fun deleteNotification(id: String) {
    runMutation("Notification deleted") { repository.deleteNotification(id) }
  }

  fun saveAppSettings(settings: AppSettings) {
    runMutation("Settings saved") { repository.saveAppSettings(settings) }
  }

  // --- Student Actions ---
  fun toggleBookmark(type: BookmarkItemType, itemId: String) {
    val uid = (_authState.value as? AuthUiState.Authenticated)?.session?.user?.id ?: return
    viewModelScope.launch {
      val res = repository.toggleBookmark(uid, type, itemId)
      res.fold(
        onSuccess = { added ->
          _uiState.update {
            it.copy(toastMessage = if (added) "Added to Bookmarks" else "Removed from Bookmarks")
          }
        },
        onFailure = { err ->
          _uiState.update { it.copy(toastMessage = err.localizedMessage ?: "Bookmark failed") }
        },
      )
    }
  }

  fun downloadNote(note: StudyNote, subjectName: String, className: String) {
    if (!_uiState.value.snapshot.settings.allowDownloads) {
      _uiState.update { it.copy(toastMessage = "Downloads are currently disabled by Admin.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(downloadingNoteIds = it.downloadingNoteIds + note.id) }
      val res = repository.downloadNotePdf(note, subjectName, className)
      _uiState.update { state ->
        state.copy(
          downloadingNoteIds = state.downloadingNoteIds - note.id,
          toastMessage =
            res.fold(
              onSuccess = { "Downloaded \"${note.title}\"" },
              onFailure = { it.localizedMessage ?: "Download failed" },
            ),
        )
      }
    }
  }

  suspend fun resolveNotePdfForViewing(note: StudyNote): Result<File> =
    repository.resolveNotePdfForViewing(note)

  fun removeDownloadedNote(noteId: String) {
    viewModelScope.launch {
      repository.removeDownloadedNote(noteId)
      _uiState.update { it.copy(toastMessage = "Removed offline download") }
    }
  }

  fun runDatabaseDiagnostics() {
    if (_uiState.value.isBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true) }
      try {
        val report = repository.runDatabaseDiagnostics(_uiState.value.snapshot)
        _uiState.update {
          it.copy(
            isBusy = false,
            diagnosticReport = report,
            toastMessage =
              if (report.checks.all { c -> c.isHealthy }) "All ${report.checks.size} database tables verified"
              else "Some database checks reported issues",
          )
        }
      } finally {
        _uiState.update { it.copy(isBusy = false) }
      }
    }
  }

  fun exportDatabaseBackup(uri: Uri) {
    if (_uiState.value.isBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true) }
      try {
        val json = repository.buildDatabaseBackupJson(_uiState.value.snapshot)
        val res = repository.writeBackupToUri(uri, json)
        _uiState.update {
          it.copy(
            isBusy = false,
            toastMessage = res.fold(
              onSuccess = { "Database JSON backup exported" },
              onFailure = { err -> err.localizedMessage ?: "Export failed" },
            ),
          )
        }
      } finally {
        _uiState.update { it.copy(isBusy = false) }
      }
    }
  }

  fun clearPdfViewCache() {
    viewModelScope.launch {
      val freed = repository.clearPdfViewCache()
      val report = repository.runDatabaseDiagnostics(_uiState.value.snapshot)
      _uiState.update {
        it.copy(
          diagnosticReport = report,
          toastMessage = "Cleared cached PDF views (${com.example.data.repository.formatFileSize(freed)} freed)",
        )
      }
    }
  }

  fun clearAllDownloadedNotes() {
    viewModelScope.launch {
      val count = repository.clearAllDownloadedNotes(_uiState.value.snapshot.downloadedNotes)
      val report = repository.runDatabaseDiagnostics(_uiState.value.snapshot)
      _uiState.update {
        it.copy(
          diagnosticReport = report,
          toastMessage = "Cleared $count offline PDF download(s)",
        )
      }
    }
  }

  fun showToast(message: String) {
    _uiState.update { it.copy(toastMessage = message) }
  }

  private fun runMutation(
    successMessage: String,
    onDone: () -> Unit = {},
    onError: (String) -> Unit = {},
    block: suspend () -> Result<Unit>,
  ) {
    if (_uiState.value.isBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true, errorMessage = null) }
      try {
        val res = block()
        res.fold(
          onSuccess = {
            _uiState.update { it.copy(isBusy = false, toastMessage = successMessage) }
            onDone()
          },
          onFailure = { err ->
            val msg = err.localizedMessage ?: "Operation failed."
            _uiState.update {
              it.copy(
                isBusy = false,
                toastMessage = msg,
              )
            }
            onError(msg)
          },
        )
      } finally {
        _uiState.update { it.copy(isBusy = false) }
      }
    }
  }

  companion object {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as StudyHubApplication
        StudyHubViewModel(app.repository)
      }
    }
  }
}
