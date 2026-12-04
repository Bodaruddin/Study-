package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

@JsonClass(generateAdapter = true)
data class SupabasePasswordSignInRequest(
  val email: String,
  val password: String,
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthUserDto(
  val id: String = "",
  val email: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseRefreshTokenRequest(
  @Json(name = "refresh_token") val refreshToken: String,
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponseDto(
  val id: String? = null,
  @Json(name = "access_token") val accessToken: String = "",
  @Json(name = "refresh_token") val refreshToken: String = "",
  val user: SupabaseAuthUserDto? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseProfileDto(
  val id: String = "",
  val email: String = "",
  @Json(name = "full_name") val fullName: String = "",
  val role: String = "student",
  @Json(name = "class_id") val classId: String? = null,
  @Json(name = "is_active") val isActive: Boolean = true,
  @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseClassDto(
  val id: String = "",
  val name: String = "",
  val description: String = "",
  @Json(name = "sort_order") val sortOrder: Int = 0,
  @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseSubjectDto(
  val id: String = "",
  @Json(name = "class_id") val classId: String = "",
  val name: String = "",
  @Json(name = "icon_key") val iconKey: String = "book",
  @Json(name = "color_key") val colorKey: String = "blue",
  val description: String = "",
  @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseChapterDto(
  val id: String = "",
  @Json(name = "class_id") val classId: String = "",
  @Json(name = "subject_id") val subjectId: String = "",
  val title: String = "",
  @Json(name = "chapter_number") val chapterNumber: Int = 1,
  val description: String = "",
  @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseNoteDto(
  val id: String = "",
  @Json(name = "class_id") val classId: String = "",
  @Json(name = "subject_id") val subjectId: String = "",
  @Json(name = "chapter_id") val chapterId: String = "",
  val title: String = "",
  val description: String = "",
  @Json(name = "pdf_url") val pdfUrl: String = "",
  @Json(name = "storage_path") val storagePath: String = "",
  @Json(name = "file_size_bytes") val fileSizeBytes: Long = 0L,
  @Json(name = "is_published") val isPublished: Boolean = true,
  @Json(name = "created_at") val createdAt: String? = null,
  @Json(name = "updated_at") val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseVideoDto(
  val id: String = "",
  @Json(name = "class_id") val classId: String = "",
  @Json(name = "subject_id") val subjectId: String = "",
  @Json(name = "chapter_id") val chapterId: String = "",
  val title: String = "",
  val description: String = "",
  @Json(name = "youtube_url") val youtubeUrl: String = "",
  @Json(name = "youtube_video_id") val youtubeVideoId: String = "",
  @Json(name = "thumbnail_url") val thumbnailUrl: String = "",
  @Json(name = "duration_text") val durationText: String = "",
  @Json(name = "is_published") val isPublished: Boolean = true,
  @Json(name = "created_at") val createdAt: String? = null,
  @Json(name = "updated_at") val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseQuestionDto(
  val id: String = "",
  @Json(name = "class_id") val classId: String = "",
  @Json(name = "subject_id") val subjectId: String = "",
  @Json(name = "chapter_id") val chapterId: String? = null,
  val category: String? = null,
  @Json(name = "question_text") val questionText: String = "",
  @Json(name = "answer_text") val answerText: String? = null,
  val options: List<String>? = null,
  @Json(name = "correct_option_index") val correctOptionIndex: Int? = null,
  @Json(name = "pdf_url") val pdfUrl: String? = null,
  @Json(name = "storage_path") val storagePath: String? = null,
  @Json(name = "file_size_bytes") val fileSizeBytes: Long? = null,
  @Json(name = "is_published") val isPublished: Boolean = true,
  @Json(name = "created_at") val createdAt: String? = null,
  @Json(name = "updated_at") val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseBookmarkDto(
  val id: String = "",
  @Json(name = "user_id") val userId: String = "",
  @Json(name = "item_type") val itemType: String = "note",
  @Json(name = "item_id") val itemId: String = "",
  @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseNotificationDto(
  val id: String = "",
  val title: String = "",
  val message: String = "",
  @Json(name = "target_role") val targetRole: String = "student",
  @Json(name = "target_class_id") val targetClassId: String? = null,
  @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseAppSettingsDto(
  val id: Int = 1,
  @Json(name = "app_status") val appStatus: String = "All Systems Working",
  @Json(name = "maintenance_mode") val maintenanceMode: Boolean = false,
  @Json(name = "allow_downloads") val allowDownloads: Boolean = true,
  @Json(name = "welcome_banner_text") val welcomeBannerText: String = "Keep Learning and Achieve More...",
)

@JsonClass(generateAdapter = true)
data class SupabaseAdminCreateStudentRequest(
  @Json(name = "p_email") val email: String,
  @Json(name = "p_password") val password: String,
  @Json(name = "p_full_name") val fullName: String,
  @Json(name = "p_class_id") val classId: String?,
  @Json(name = "p_is_active") val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class SupabaseAdminLogoutStudentRequest(
  @Json(name = "p_student_id") val studentId: String,
)

interface SupabaseApiService {
  // Auth
  @POST("auth/v1/token?grant_type=password")
  suspend fun signInWithPassword(
    @Header("apikey") apiKey: String,
    @Body body: SupabasePasswordSignInRequest,
  ): Response<SupabaseAuthResponseDto>

  @POST("auth/v1/token?grant_type=refresh_token")
  suspend fun refreshSession(
    @Header("apikey") apiKey: String,
    @Body body: SupabaseRefreshTokenRequest,
  ): Response<SupabaseAuthResponseDto>

  @GET("auth/v1/user")
  suspend fun getAuthUser(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
  ): Response<SupabaseAuthUserDto>

  @POST("auth/v1/signup")
  suspend fun signUpStudentAccount(
    @Header("apikey") apiKey: String,
    @Body body: SupabasePasswordSignInRequest,
  ): Response<SupabaseAuthResponseDto>

  @POST("rest/v1/rpc/admin_create_student")
  suspend fun adminCreateStudentRpc(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Body body: SupabaseAdminCreateStudentRequest,
  ): Response<ResponseBody>

  @POST("rest/v1/rpc/admin_logout_student")
  suspend fun adminLogoutStudentRpc(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Body body: SupabaseAdminLogoutStudentRequest,
  ): Response<Unit>

  @POST("auth/v1/logout")
  suspend fun signOut(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
  ): Response<Unit>

  // Profiles
  @GET("rest/v1/profiles")
  suspend fun getProfiles(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String? = null,
    @Query("role") roleFilter: String? = null,
    @Query("order") order: String = "created_at.desc",
  ): Response<List<SupabaseProfileDto>>

  @POST("rest/v1/profiles")
  suspend fun upsertProfile(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseProfileDto>>

  @PATCH("rest/v1/profiles")
  suspend fun updateProfile(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseProfileDto>>

  @DELETE("rest/v1/profiles")
  suspend fun deleteProfile(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // Classes
  @GET("rest/v1/classes")
  suspend fun getClasses(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("order") order: String = "sort_order.asc,created_at.asc",
  ): Response<List<SupabaseClassDto>>

  @POST("rest/v1/classes")
  suspend fun createClass(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseClassDto>>

  @PATCH("rest/v1/classes")
  suspend fun updateClass(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<Unit>

  @DELETE("rest/v1/classes")
  suspend fun deleteClass(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // Subjects
  @GET("rest/v1/subjects")
  suspend fun getSubjects(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("order") order: String = "created_at.asc",
  ): Response<List<SupabaseSubjectDto>>

  @POST("rest/v1/subjects")
  suspend fun createSubject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseSubjectDto>>

  @PATCH("rest/v1/subjects")
  suspend fun updateSubject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<Unit>

  @DELETE("rest/v1/subjects")
  suspend fun deleteSubject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // Chapters
  @GET("rest/v1/chapters")
  suspend fun getChapters(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("order") order: String = "chapter_number.asc,created_at.asc",
  ): Response<List<SupabaseChapterDto>>

  @POST("rest/v1/chapters")
  suspend fun createChapter(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseChapterDto>>

  @PATCH("rest/v1/chapters")
  suspend fun updateChapter(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<Unit>

  @DELETE("rest/v1/chapters")
  suspend fun deleteChapter(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // Notes
  @GET("rest/v1/notes")
  suspend fun getNotes(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("order") order: String = "created_at.desc",
  ): Response<List<SupabaseNoteDto>>

  @POST("rest/v1/notes")
  suspend fun createNote(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseNoteDto>>

  @PATCH("rest/v1/notes")
  suspend fun updateNote(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<Unit>

  @DELETE("rest/v1/notes")
  suspend fun deleteNote(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // Videos
  @GET("rest/v1/videos")
  suspend fun getVideos(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("order") order: String = "created_at.desc",
  ): Response<List<SupabaseVideoDto>>

  @POST("rest/v1/videos")
  suspend fun createVideo(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseVideoDto>>

  @PATCH("rest/v1/videos")
  suspend fun updateVideo(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<Unit>

  @DELETE("rest/v1/videos")
  suspend fun deleteVideo(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // Questions
  @GET("rest/v1/questions")
  suspend fun getQuestions(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("order") order: String = "created_at.desc",
  ): Response<List<SupabaseQuestionDto>>

  @POST("rest/v1/questions")
  suspend fun createQuestion(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseQuestionDto>>

  @PATCH("rest/v1/questions")
  suspend fun updateQuestion(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<Unit>

  @DELETE("rest/v1/questions")
  suspend fun deleteQuestion(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // Bookmarks
  @GET("rest/v1/bookmarks")
  suspend fun getBookmarks(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("user_id") userIdFilter: String,
  ): Response<List<SupabaseBookmarkDto>>

  @POST("rest/v1/bookmarks")
  suspend fun createBookmark(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseBookmarkDto>>

  @DELETE("rest/v1/bookmarks")
  suspend fun deleteBookmark(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("user_id") userIdFilter: String,
    @Query("item_type") itemTypeFilter: String,
    @Query("item_id") itemIdFilter: String,
  ): Response<Unit>

  // Notifications
  @GET("rest/v1/notifications")
  suspend fun getNotifications(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("order") order: String = "created_at.desc",
  ): Response<List<SupabaseNotificationDto>>

  @POST("rest/v1/notifications")
  suspend fun createNotification(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Prefer") prefer: String = "return=representation",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<List<SupabaseNotificationDto>>

  @DELETE("rest/v1/notifications")
  suspend fun deleteNotification(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // Settings
  @GET("rest/v1/app_settings")
  suspend fun getAppSettings(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String = "eq.1",
  ): Response<List<SupabaseAppSettingsDto>>

  @PATCH("rest/v1/app_settings")
  suspend fun updateAppSettings(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Query("id") idFilter: String = "eq.1",
    @Body body: Map<String, @JvmSuppressWildcards Any?>,
  ): Response<Unit>

  // Storage (study-materials bucket)
  @POST("storage/v1/object/study-materials/{path}")
  suspend fun uploadStorageObject(
    @Path(value = "path", encoded = true) objectPath: String,
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
    @Header("Content-Type") contentType: String,
    @Header("x-upsert") upsert: String = "true",
    @Body fileBody: RequestBody,
  ): Response<ResponseBody>

  @Streaming
  @GET("storage/v1/object/authenticated/study-materials/{path}")
  suspend fun downloadStorageObject(
    @Path(value = "path", encoded = true) objectPath: String,
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearer: String,
  ): Response<ResponseBody>
}
