package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.BookmarkItemType
import com.example.data.model.Chapter
import com.example.data.model.StudyNote
import com.example.data.model.StudyQuestion
import com.example.data.model.StudyVideo
import com.example.data.model.Subject
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.AdminBottomNavBar
import com.example.ui.components.AdminNavTab
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StudentBottomNavBar
import com.example.ui.components.StudentNavTab
import com.example.ui.components.StudyHubBrandTopBar
import com.example.ui.components.StudyHubLogoBadge
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.screens.admin.AddVideoScreen
import com.example.ui.screens.admin.AdminAnalyticsScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.admin.AdminDatabaseScreen
import com.example.ui.screens.admin.AdminQuestionsScreen
import com.example.ui.screens.admin.AdminSettingsScreen
import com.example.ui.screens.admin.ChapterManagementScreen
import com.example.ui.screens.admin.ClassManagementScreen
import com.example.ui.screens.admin.ManageContentScreen
import com.example.ui.screens.admin.StudentManagementScreen
import com.example.ui.screens.admin.SubjectManagementScreen
import com.example.ui.screens.admin.UploadNoteScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.common.NotificationsScreen
import com.example.ui.screens.common.ProfileScreen
import com.example.ui.screens.student.BookmarksScreen
import com.example.ui.screens.student.BrowseCurriculumScreen
import com.example.ui.screens.student.ChapterDetailScreen
import com.example.ui.screens.student.DownloadedNotesScreen
import com.example.ui.screens.student.PdfViewerScreen
import com.example.ui.screens.student.SearchScreen
import com.example.ui.screens.student.StudentDashboardScreen
import com.example.ui.screens.student.StudentMoreScreen
import com.example.ui.screens.student.StudentNotesScreen
import com.example.ui.screens.student.StudentQuestionsScreen
import com.example.ui.screens.student.StudentVideosScreen
import com.example.ui.screens.student.SubjectDetailScreen
import com.example.ui.screens.student.VideoPlayerScreen
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.HeroBannerGradient
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.StudyHubUiState
import com.example.ui.viewmodel.StudyHubViewModel
import kotlinx.coroutines.launch

private sealed interface AdminSubRoute {
  data object None : AdminSubRoute
  data object Classes : AdminSubRoute
  data object Subjects : AdminSubRoute
  data object Chapters : AdminSubRoute
  data class UploadNote(val editNote: StudyNote? = null) : AdminSubRoute
  data class AddVideo(val editVideo: StudyVideo? = null) : AdminSubRoute
  data class ManageContent(val initialTab: Int = 0) : AdminSubRoute
  data class Questions(
    val openAddInitially: Boolean = false,
    val initialEditQuestion: StudyQuestion? = null,
  ) : AdminSubRoute
  data object Database : AdminSubRoute
  data object Notifications : AdminSubRoute
  data object Profile : AdminSubRoute
}

private sealed interface StudentSubRoute {
  data object None : StudentSubRoute
  data object BrowseCurriculum : StudentSubRoute
  data class SubjectDetail(val subject: Subject) : StudentSubRoute
  data class ChapterDetail(val chapter: Chapter, val parentSubject: Subject? = null) : StudentSubRoute
  data class PdfViewer(
    val note: StudyNote,
    val returnToQuestions: Boolean = false,
    val returnToDownloads: Boolean = false,
    val showBookmark: Boolean = true,
  ) : StudentSubRoute
  data class VideoPlayer(val video: StudyVideo) : StudentSubRoute
  data object Bookmarks : StudentSubRoute
  data object DownloadedNotes : StudentSubRoute
  data object Questions : StudentSubRoute
  data class Search(val initialQuery: String = "") : StudentSubRoute
  data object Notifications : StudentSubRoute
  data object Profile : StudentSubRoute
}

@Composable
fun StudyHubApp(viewModel: StudyHubViewModel = viewModel(factory = StudyHubViewModel.Factory)) {
  val authState by viewModel.authState.collectAsStateWithLifecycle()
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val isSupabaseConfigured by viewModel.isSupabaseConfigured.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.toastMessage) {
    val msg = uiState.toastMessage
    if (!msg.isNullOrBlank()) {
      viewModel.consumeToast()
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(msg)
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Crossfade(targetState = authState, label = "root_auth_crossfade") { currentAuth ->
      when (currentAuth) {
        is AuthUiState.Checking -> {
          StudyHubPastelBackground {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              LoadingStateBox("Starting NextGen...")
            }
          }
        }

        is AuthUiState.Unauthenticated -> {
          AuthScreen(
            authState = currentAuth,
            onSignIn = { email, password -> viewModel.signIn(email, password, null) },
            onClearError = { viewModel.clearAuthError() },
          )
        }

        is AuthUiState.Authenticated -> {
          val sessionUser = currentAuth.session.user
          val liveUser =
            uiState.currentUser?.takeIf { it.id == sessionUser.id } ?: sessionUser
          key(sessionUser.id) {
            if (liveUser.role == UserRole.ADMIN) {
              AdminPanelHost(
                user = liveUser,
                uiState = uiState,
                isSupabaseConfigured = isSupabaseConfigured,
                viewModel = viewModel,
              )
            } else {
              StudentPanelHost(
                user = liveUser,
                uiState = uiState,
                viewModel = viewModel,
              )
            }
          }
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
    )
  }
}

@Composable
private fun AdminPanelHost(
  user: UserProfile,
  uiState: StudyHubUiState,
  isSupabaseConfigured: Boolean,
  viewModel: StudyHubViewModel,
) {
  var selectedTab by remember { mutableStateOf(AdminNavTab.DASHBOARD) }
  var subRoute by remember { mutableStateOf<AdminSubRoute>(AdminSubRoute.None) }
  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  if (subRoute != AdminSubRoute.None) {
    BackHandler { subRoute = AdminSubRoute.None }
  }

  when (val route = subRoute) {
    is AdminSubRoute.Classes -> {
      ClassManagementScreen(
        uiState = uiState,
        onBack = { subRoute = AdminSubRoute.None },
        onSaveClass = { id, name, desc, order, done -> viewModel.saveClass(id, name, desc, order, done) },
        onDeleteClass = { viewModel.deleteClass(it) },
      )
    }
    is AdminSubRoute.Subjects -> {
      SubjectManagementScreen(
        uiState = uiState,
        onBack = { subRoute = AdminSubRoute.None },
        onSaveSubject = { id, clsId, name, icon, color, desc, done ->
          viewModel.saveSubject(id, clsId, name, icon, color, desc, done)
        },
        onDeleteSubject = { viewModel.deleteSubject(it) },
      )
    }
    is AdminSubRoute.Chapters -> {
      ChapterManagementScreen(
        uiState = uiState,
        onBack = { subRoute = AdminSubRoute.None },
        onSaveChapter = { id, clsId, subId, title, num, desc, done ->
          viewModel.saveChapter(id, clsId, subId, title, num, desc, done)
        },
        onDeleteChapter = { viewModel.deleteChapter(it) },
      )
    }
    is AdminSubRoute.UploadNote -> {
      UploadNoteScreen(
        uiState = uiState,
        existingNote = route.editNote,
        onBack = { subRoute = AdminSubRoute.None },
        onReadPickedPdf = { uri -> viewModel.readPickedPdf(uri) },
        onQuickCreateClass = { name, done ->
          viewModel.saveClass(null, name, "", uiState.snapshot.classes.size + 1, done)
        },
        onQuickCreateSubject = { clsId, name, done ->
          viewModel.saveSubject(null, clsId, name, "book", "blue", "", done)
        },
        onQuickCreateChapter = { clsId, subId, title, done ->
          val nextNum = uiState.snapshot.chapters.count { it.subjectId == subId } + 1
          viewModel.saveChapter(null, clsId, subId, title, nextNum, "", done)
        },
        onSaveNote = { existing, clsId, subId, chId, title, desc, picked, pub, done ->
          viewModel.saveNote(existing, clsId, subId, chId, title, desc, picked, pub, done)
        },
      )
    }
    is AdminSubRoute.AddVideo -> {
      AddVideoScreen(
        uiState = uiState,
        existingVideo = route.editVideo,
        onBack = { subRoute = AdminSubRoute.None },
        onFetchYouTubeMetadata = { url -> viewModel.fetchYouTubeMetadata(url) },
        onQuickCreateClass = { name, done ->
          viewModel.saveClass(null, name, "", uiState.snapshot.classes.size + 1, done)
        },
        onQuickCreateSubject = { clsId, name, done ->
          viewModel.saveSubject(null, clsId, name, "book", "blue", "", done)
        },
        onQuickCreateChapter = { clsId, subId, title, done ->
          val nextNum = uiState.snapshot.chapters.count { it.subjectId == subId } + 1
          viewModel.saveChapter(null, clsId, subId, title, nextNum, "", done)
        },
        onSaveVideo = { existing, clsId, subId, chId, title, desc, url, dur, pub, done ->
          viewModel.saveVideo(existing, clsId, subId, chId, title, desc, url, dur, pub, done)
        },
      )
    }
    is AdminSubRoute.ManageContent -> {
      ManageContentScreen(
        uiState = uiState,
        initialTab = route.initialTab,
        onBack = { subRoute = AdminSubRoute.None },
        onAddNote = { subRoute = AdminSubRoute.UploadNote() },
        onEditNote = { subRoute = AdminSubRoute.UploadNote(editNote = it) },
        onDeleteNote = { viewModel.deleteNote(it) },
        onAddVideo = { subRoute = AdminSubRoute.AddVideo() },
        onEditVideo = { subRoute = AdminSubRoute.AddVideo(editVideo = it) },
        onDeleteVideo = { viewModel.deleteVideo(it) },
        onAddQuestion = { subRoute = AdminSubRoute.Questions(openAddInitially = true) },
        onEditQuestion = { q -> subRoute = AdminSubRoute.Questions(openAddInitially = true, initialEditQuestion = q) },
        onDeleteQuestion = { viewModel.deleteQuestion(it) },
      )
    }
    is AdminSubRoute.Questions -> {
      AdminQuestionsScreen(
        uiState = uiState,
        openAddInitially = route.openAddInitially,
        initialEditQuestion = route.initialEditQuestion,
        onBack = { subRoute = AdminSubRoute.None },
        onReadPickedPdf = { uri -> viewModel.readPickedPdf(uri) },
        onAddCategory = { name, onAdded -> viewModel.addCustomQuestionCategory(name, onAdded) },
        onRenameCategory = { oldCat, newName, onRenamed, onErr ->
          viewModel.renameCustomQuestionCategory(oldCat, newName, onRenamed, onErr)
        },
        onDeleteCategory = { cat, onDeleted, onErr ->
          viewModel.deleteCustomQuestionCategory(cat, onDeleted, onErr)
        },
        onSaveQuestion = { existing, clsId, subId, chId, cat, qText, aText, opts, correctIdx, pickedPdf, pub, done, onErr ->
          viewModel.saveQuestion(
            existingQuestion = existing,
            classId = clsId,
            subjectId = subId,
            chapterId = chId,
            category = cat,
            questionText = qText,
            answerText = aText,
            options = opts,
            correctOptionIndex = correctIdx,
            pickedPdf = pickedPdf,
            isPublished = pub,
            onDone = done,
            onError = onErr,
          )
        },
        onDeleteQuestion = { viewModel.deleteQuestion(it) },
      )
    }
    is AdminSubRoute.Database -> {
      AdminDatabaseScreen(
        uiState = uiState,
        isSupabaseConfigured = isSupabaseConfigured,
        hasRuntimeSupabaseOverride = viewModel.hasRuntimeSupabaseOverride,
        currentEndpointUrl = viewModel.currentEndpointUrl,
        onBack = { subRoute = AdminSubRoute.None },
        onConnectSupabase = { url, key, onResult ->
          viewModel.connectSupabaseDatabase(url, key, onResult)
        },
        onDisconnectSupabase = { viewModel.disconnectSupabaseDatabase() },
        onSyncNow = { viewModel.refreshData() },
        onRunDiagnostics = { viewModel.runDatabaseDiagnostics() },
        onExportBackup = { uri -> viewModel.exportDatabaseBackup(uri) },
        onClearViewCache = { viewModel.clearPdfViewCache() },
        onClearAllDownloads = { viewModel.clearAllDownloadedNotes() },
        onDeleteClass = { viewModel.deleteClass(it) },
        onDeleteSubject = { viewModel.deleteSubject(it) },
        onDeleteChapter = { viewModel.deleteChapter(it) },
        onDeleteNote = { viewModel.deleteNote(it) },
        onDeleteVideo = { viewModel.deleteVideo(it) },
        onDeleteStudent = { viewModel.deleteStudent(it) },
        onDeleteNotification = { viewModel.deleteNotification(it) },
        onDeleteDownload = { viewModel.removeDownloadedNote(it) },
        onShowToast = { viewModel.showToast(it) },
      )
    }
    is AdminSubRoute.Notifications -> {
      NotificationsScreen(
        uiState = uiState,
        isAdmin = true,
        onBack = { subRoute = AdminSubRoute.None },
        onMarkRead = { viewModel.markNotificationRead(it) },
        onSendNotification = { t, m, r, c, done -> viewModel.sendNotification(t, m, r, c, done) },
        onDeleteNotification = { viewModel.deleteNotification(it) },
      )
    }
    is AdminSubRoute.Profile -> {
      ProfileScreen(
        user = user,
        uiState = uiState,
        onBack = { subRoute = AdminSubRoute.None },
        onSignOut = { viewModel.signOut() },
      )
    }
    AdminSubRoute.None -> {
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(drawerContainerColor = PureWhite) {
            Column(
              modifier = Modifier.fillMaxWidth().background(HeroBannerGradient).statusBarsPadding().padding(20.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                StudyHubLogoBadge(size = 44.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                  Text("NextGen", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                  Text("Admin Panel", style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.85f))
                }
              }
            }
            Spacer(Modifier.height(10.dp))
            AdminDrawerItem("Dashboard", Icons.Rounded.Dashboard, selectedTab == AdminNavTab.DASHBOARD) {
              selectedTab = AdminNavTab.DASHBOARD
              scope.launch { drawerState.close() }
            }
            AdminDrawerItem("Class Management", Icons.Rounded.Class, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.Classes
            }
            AdminDrawerItem("Subject Management", Icons.Rounded.Book, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.Subjects
            }
            AdminDrawerItem("Chapter Management", Icons.Rounded.Folder, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.Chapters
            }
            AdminDrawerItem("Upload PDF Notes", Icons.Rounded.CloudUpload, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.UploadNote()
            }
            AdminDrawerItem("Add YouTube Video", Icons.Rounded.PlayCircle, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.AddVideo()
            }
            AdminDrawerItem("Manage Content", Icons.Rounded.Settings, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.ManageContent()
            }
            AdminDrawerItem("Manage Questions", Icons.AutoMirrored.Rounded.Help, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.Questions()
            }
            AdminDrawerItem("Manage Database", Icons.Rounded.Storage, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.Database
            }
            AdminDrawerItem("Student Management", Icons.Rounded.Group, selectedTab == AdminNavTab.STUDENTS) {
              selectedTab = AdminNavTab.STUDENTS
              scope.launch { drawerState.close() }
            }
            AdminDrawerItem("Notifications", Icons.Rounded.Notifications, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.Notifications
            }
            AdminDrawerItem("Admin Profile", Icons.Rounded.Person, false) {
              scope.launch { drawerState.close() }
              subRoute = AdminSubRoute.Profile
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            NavigationDrawerItem(
              label = { Text("Sign Out", color = Color(0xFFDC2626)) },
              icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = Color(0xFFDC2626)) },
              selected = false,
              onClick = {
                scope.launch { drawerState.close() }
                viewModel.signOut()
              },
              modifier = Modifier.padding(horizontal = 12.dp),
            )
          }
        },
      ) {
        StudyHubPastelBackground {
          Scaffold(
            containerColor = Color.Transparent,
            topBar = {
              StudyHubBrandTopBar(
                isAdmin = true,
                unreadNotifications = uiState.snapshot.notifications.size,
                avatarInitial = user.fullName.take(1).ifBlank { "A" },
                onMenuOrBackClick = { scope.launch { drawerState.open() } },
                onNotificationsClick = { subRoute = AdminSubRoute.Notifications },
                onProfileClick = { subRoute = AdminSubRoute.Profile },
              )
            },
            bottomBar = {
              AdminBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
              )
            },
          ) { padding ->
            Box(
              modifier = Modifier.fillMaxSize().padding(padding),
              contentAlignment = Alignment.TopCenter,
            ) {
              Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                when (selectedTab) {
                  AdminNavTab.DASHBOARD -> {
                    AdminDashboardScreen(
                      uiState = uiState,
                      isSupabaseConfigured = isSupabaseConfigured,
                      onUploadNotesClick = { subRoute = AdminSubRoute.UploadNote() },
                      onAddVideoClick = { subRoute = AdminSubRoute.AddVideo() },
                      onUploadQuestionsClick = { subRoute = AdminSubRoute.Questions(openAddInitially = true) },
                      onManageContentClick = { tab -> subRoute = AdminSubRoute.ManageContent(tab) },
                      onNavigateStudents = { selectedTab = AdminNavTab.STUDENTS },
                      onNavigateSubjects = { subRoute = AdminSubRoute.Subjects },
                      onNavigateSettings = { selectedTab = AdminNavTab.SETTINGS },
                      onOpenDatabase = { subRoute = AdminSubRoute.Database },
                      onEditNote = { subRoute = AdminSubRoute.UploadNote(editNote = it) },
                      onDeleteNote = { viewModel.deleteNote(it) },
                      onEditVideo = { subRoute = AdminSubRoute.AddVideo(editVideo = it) },
                      onDeleteVideo = { viewModel.deleteVideo(it.id) },
                    )
                  }
                  AdminNavTab.STUDENTS -> {
                    StudentManagementScreen(
                      uiState = uiState,
                      onSaveStudent = { id, name, email, pass, classId, active, done ->
                        viewModel.saveStudent(id, name, email, pass, classId, active, done)
                      },
                      onDeleteStudent = { viewModel.deleteStudent(it) },
                      onToggleBlockStudent = { id, block -> viewModel.setStudentBlocked(id, block) },
                      onForceLogoutStudent = { id -> viewModel.forceLogoutStudent(id) },
                    )
                  }
                  AdminNavTab.ANALYTICS -> AdminAnalyticsScreen(uiState = uiState)
                  AdminNavTab.SETTINGS -> {
                    AdminSettingsScreen(
                      uiState = uiState,
                      isSupabaseConfigured = isSupabaseConfigured,
                      onSaveSettings = { viewModel.saveAppSettings(it) },
                      onOpenClasses = { subRoute = AdminSubRoute.Classes },
                      onOpenSubjects = { subRoute = AdminSubRoute.Subjects },
                      onOpenChapters = { subRoute = AdminSubRoute.Chapters },
                      onOpenUploadNotes = { subRoute = AdminSubRoute.UploadNote() },
                      onOpenAddVideo = { subRoute = AdminSubRoute.AddVideo() },
                      onOpenManageContent = { subRoute = AdminSubRoute.ManageContent() },
                      onOpenQuestions = { subRoute = AdminSubRoute.Questions() },
                      onOpenDatabase = { subRoute = AdminSubRoute.Database },
                      onOpenNotifications = { subRoute = AdminSubRoute.Notifications },
                      onOpenProfile = { subRoute = AdminSubRoute.Profile },
                      onSignOut = { viewModel.signOut() },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminDrawerItem(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
) {
  NavigationDrawerItem(
    label = { Text(label) },
    icon = { Icon(icon, contentDescription = null) },
    selected = selected,
    onClick = onClick,
    colors =
      NavigationDrawerItemDefaults.colors(
        selectedContainerColor = SoftLavender,
        selectedIconColor = RoyalPurple,
        selectedTextColor = DarkNavy,
      ),
    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
  )
}

@Composable
private fun StudentPanelHost(
  user: UserProfile,
  uiState: StudyHubUiState,
  viewModel: StudyHubViewModel,
) {
  var selectedTab by remember { mutableStateOf(StudentNavTab.HOME) }
  var subRoute by remember { mutableStateOf<StudentSubRoute>(StudentSubRoute.None) }

  if (subRoute != StudentSubRoute.None) {
    BackHandler {
      subRoute =
        when (val current = subRoute) {
          is StudentSubRoute.ChapterDetail ->
            current.parentSubject?.let { StudentSubRoute.SubjectDetail(it) } ?: StudentSubRoute.None
          is StudentSubRoute.PdfViewer ->
            when {
              current.returnToQuestions -> StudentSubRoute.Questions
              current.returnToDownloads -> StudentSubRoute.DownloadedNotes
              else -> StudentSubRoute.None
            }
          else -> StudentSubRoute.None
        }
    }
  }

  val subjectMap = remember(uiState.snapshot.subjects) { uiState.snapshot.subjects.associateBy { it.id } }
  val classMap = remember(uiState.snapshot.classes) { uiState.snapshot.classes.associateBy { it.id } }
  val chapterMap = remember(uiState.snapshot.chapters) { uiState.snapshot.chapters.associateBy { it.id } }
  val noteBookmarks =
    remember(uiState.snapshot.bookmarks) {
      uiState.snapshot.bookmarks.filter { it.itemType == BookmarkItemType.NOTE }.map { it.itemId }.toSet()
    }
  val videoBookmarks =
    remember(uiState.snapshot.bookmarks) {
      uiState.snapshot.bookmarks.filter { it.itemType == BookmarkItemType.VIDEO }.map { it.itemId }.toSet()
    }
  val downloadedIds =
    remember(uiState.snapshot.downloadedNotes) {
      uiState.snapshot.downloadedNotes.map { it.noteId }.toSet()
    }

  if (uiState.snapshot.settings.maintenanceMode) {
    StudyHubPastelBackground {
      Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
      ) {
        EmptyStateCard(
          icon = Icons.Rounded.Build,
          title = "NextGen Maintenance",
          message = "Your Administrator has temporarily enabled maintenance mode. Please check back shortly.",
          actionLabel = "Sign Out",
          onAction = { viewModel.signOut() },
        )
      }
    }
    return
  }

  when (val route = subRoute) {
    is StudentSubRoute.BrowseCurriculum -> {
      BrowseCurriculumScreen(
        uiState = uiState,
        onBack = { subRoute = StudentSubRoute.None },
        onSubjectClick = { subRoute = StudentSubRoute.SubjectDetail(it) },
      )
    }
    is StudentSubRoute.SubjectDetail -> {
      SubjectDetailScreen(
        subject = route.subject,
        uiState = uiState,
        onBack = { subRoute = StudentSubRoute.None },
        onChapterClick = { ch -> subRoute = StudentSubRoute.ChapterDetail(ch, route.subject) },
      )
    }
    is StudentSubRoute.ChapterDetail -> {
      ChapterDetailScreen(
        chapter = route.chapter,
        uiState = uiState,
        onBack = {
          subRoute =
            route.parentSubject?.let { StudentSubRoute.SubjectDetail(it) } ?: StudentSubRoute.None
        },
        onOpenNote = { subRoute = StudentSubRoute.PdfViewer(it) },
        onDownloadNote = { n, s, c -> viewModel.downloadNote(n, s, c) },
        onOpenVideo = { subRoute = StudentSubRoute.VideoPlayer(it) },
        onToggleBookmark = { type, id -> viewModel.toggleBookmark(type, id) },
      )
    }
    is StudentSubRoute.PdfViewer -> {
      val dlMeta = uiState.snapshot.downloadedNotes.firstOrNull { it.noteId == route.note.id }
      val subName = subjectMap[route.note.subjectId]?.name ?: dlMeta?.subjectName?.ifBlank { null } ?: "Notes"
      val clsName = classMap[route.note.classId]?.name ?: dlMeta?.className?.ifBlank { null } ?: "Class"
      PdfViewerScreen(
        note = route.note,
        subjectName = subName,
        className = clsName,
        isBookmarked = noteBookmarks.contains(route.note.id),
        isDownloaded = downloadedIds.contains(route.note.id),
        onBack = {
          subRoute =
            when {
              route.returnToQuestions -> StudentSubRoute.Questions
              route.returnToDownloads -> StudentSubRoute.DownloadedNotes
              else -> StudentSubRoute.None
            }
        },
        onResolvePdf = { viewModel.resolveNotePdfForViewing(it) },
        onDownload = { viewModel.downloadNote(route.note, subName, clsName) },
        onToggleBookmark = { viewModel.toggleBookmark(BookmarkItemType.NOTE, route.note.id) },
        showBookmark = route.showBookmark,
      )
    }
    is StudentSubRoute.VideoPlayer -> {
      val subName = subjectMap[route.video.subjectId]?.name ?: "Video Lesson"
      val chTitle = chapterMap[route.video.chapterId]?.title ?: ""
      VideoPlayerScreen(
        video = route.video,
        subjectName = subName,
        chapterTitle = chTitle,
        isBookmarked = videoBookmarks.contains(route.video.id),
        onBack = { subRoute = StudentSubRoute.None },
        onToggleBookmark = { viewModel.toggleBookmark(BookmarkItemType.VIDEO, route.video.id) },
      )
    }
    is StudentSubRoute.Bookmarks -> {
      BookmarksScreen(
        uiState = uiState,
        onBack = { subRoute = StudentSubRoute.None },
        onOpenNote = { subRoute = StudentSubRoute.PdfViewer(it) },
        onDownloadNote = { n, s, c -> viewModel.downloadNote(n, s, c) },
        onOpenVideo = { subRoute = StudentSubRoute.VideoPlayer(it) },
        onToggleBookmark = { t, id -> viewModel.toggleBookmark(t, id) },
      )
    }
    is StudentSubRoute.DownloadedNotes -> {
      DownloadedNotesScreen(
        uiState = uiState,
        onBack = { subRoute = StudentSubRoute.None },
        onOpenNote = { subRoute = StudentSubRoute.PdfViewer(it, returnToDownloads = true) },
        onRemoveDownload = { viewModel.removeDownloadedNote(it) },
      )
    }
    is StudentSubRoute.Questions -> {
      StudentQuestionsScreen(
        uiState = uiState,
        onBack = { subRoute = StudentSubRoute.None },
        onOpenQuestionPdf = { q ->
          subRoute =
            StudentSubRoute.PdfViewer(
              note = q.toViewerNote(),
              returnToQuestions = true,
              showBookmark = false,
            )
        },
        onDownloadQuestionPdf = { q, subName, clsName ->
          viewModel.downloadNote(q.toViewerNote(), subName, clsName)
        },
      )
    }
    is StudentSubRoute.Search -> {
      SearchScreen(
        initialQuery = route.initialQuery,
        uiState = uiState,
        onBack = { subRoute = StudentSubRoute.None },
        onOpenNote = { subRoute = StudentSubRoute.PdfViewer(it) },
        onDownloadNote = { n, s, c -> viewModel.downloadNote(n, s, c) },
        onOpenVideo = { subRoute = StudentSubRoute.VideoPlayer(it) },
        onOpenChapter = { subRoute = StudentSubRoute.ChapterDetail(it) },
        onToggleBookmark = { t, id -> viewModel.toggleBookmark(t, id) },
      )
    }
    is StudentSubRoute.Notifications -> {
      NotificationsScreen(
        uiState = uiState,
        isAdmin = false,
        onBack = { subRoute = StudentSubRoute.None },
        onMarkRead = { viewModel.markNotificationRead(it) },
        onSendNotification = { _, _, _, _, _ -> },
        onDeleteNotification = {},
      )
    }
    is StudentSubRoute.Profile -> {
      ProfileScreen(
        user = user,
        uiState = uiState,
        onBack = { subRoute = StudentSubRoute.None },
        onSignOut = { viewModel.signOut() },
      )
    }
    StudentSubRoute.None -> {
      val unreadCount = uiState.snapshot.notifications.count { !it.isRead }
      StudyHubPastelBackground {
        Scaffold(
          containerColor = Color.Transparent,
          topBar = {
            StudyHubBrandTopBar(
              isAdmin = false,
              unreadNotifications = unreadCount,
              avatarInitial = user.fullName.take(1).ifBlank { "S" },
              onNotificationsClick = { subRoute = StudentSubRoute.Notifications },
              onProfileClick = { subRoute = StudentSubRoute.Profile },
            )
          },
          bottomBar = {
            StudentBottomNavBar(
              selectedTab = selectedTab,
              onSelectTab = { selectedTab = it },
            )
          },
        ) { padding ->
          Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
          ) {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
              when (selectedTab) {
                StudentNavTab.HOME -> {
                  StudentDashboardScreen(
                    user = user,
                    uiState = uiState,
                    onSearchSubmit = { q -> subRoute = StudentSubRoute.Search(q) },
                    onMyNotesClick = { selectedTab = StudentNavTab.NOTES },
                    onMyVideosClick = { selectedTab = StudentNavTab.VIDEOS },
                    onMyBookmarksClick = { subRoute = StudentSubRoute.Bookmarks },
                    onQuestionsClick = { subRoute = StudentSubRoute.Questions },
                    onViewAllSubjectsClick = { subRoute = StudentSubRoute.BrowseCurriculum },
                    onSubjectClick = { sub -> subRoute = StudentSubRoute.SubjectDetail(sub) },
                    onOpenNote = { subRoute = StudentSubRoute.PdfViewer(it) },
                    onDownloadNote = { n, s, c -> viewModel.downloadNote(n, s, c) },
                    onOpenVideo = { subRoute = StudentSubRoute.VideoPlayer(it) },
                    onMyDownloadsClick = { subRoute = StudentSubRoute.DownloadedNotes },
                  )
                }
                StudentNavTab.NOTES -> {
                  StudentNotesScreen(
                    uiState = uiState,
                    onOpenNote = { subRoute = StudentSubRoute.PdfViewer(it) },
                    onDownloadNote = { n, s, c -> viewModel.downloadNote(n, s, c) },
                    onToggleBookmark = { id -> viewModel.toggleBookmark(BookmarkItemType.NOTE, id) },
                  )
                }
                StudentNavTab.VIDEOS -> {
                  StudentVideosScreen(
                    uiState = uiState,
                    onOpenVideo = { subRoute = StudentSubRoute.VideoPlayer(it) },
                    onToggleBookmark = { id -> viewModel.toggleBookmark(BookmarkItemType.VIDEO, id) },
                  )
                }
                StudentNavTab.MORE -> {
                  StudentMoreScreen(
                    uiState = uiState,
                    onOpenClassesSubjects = { subRoute = StudentSubRoute.BrowseCurriculum },
                    onOpenBookmarks = { subRoute = StudentSubRoute.Bookmarks },
                    onOpenDownloadedNotes = { subRoute = StudentSubRoute.DownloadedNotes },
                    onOpenNotifications = { subRoute = StudentSubRoute.Notifications },
                    onOpenProfile = { subRoute = StudentSubRoute.Profile },
                    onSignOut = { viewModel.signOut() },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
