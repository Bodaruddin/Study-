package com.example

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.PdfFileManager
import com.example.data.local.SessionPreferences
import com.example.data.local.StudyHubDatabase
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseConfig
import com.example.data.repository.StudyHubRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class StudyHubApplication : Application() {
  lateinit var repository: StudyHubRepository
    private set

  override fun onCreate() {
    super.onCreate()
    val migration1To2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `questions` (
              `id` TEXT NOT NULL,
              `classId` TEXT NOT NULL,
              `subjectId` TEXT NOT NULL,
              `chapterId` TEXT NOT NULL,
              `questionText` TEXT NOT NULL,
              `answerText` TEXT NOT NULL,
              `optionsJson` TEXT NOT NULL,
              `correctOptionIndex` INTEGER,
              `isPublished` INTEGER NOT NULL,
              `createdAtMillis` INTEGER NOT NULL,
              `updatedAtMillis` INTEGER NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
        }
      }
    val migration2To3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `questions` ADD COLUMN `category` TEXT NOT NULL DEFAULT 'important'")
          db.execSQL("ALTER TABLE `questions` ADD COLUMN `pdfUrl` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `questions` ADD COLUMN `storagePath` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `questions` ADD COLUMN `fileSizeBytes` INTEGER NOT NULL DEFAULT 0")
        }
      }
    val db =
      Room.databaseBuilder(applicationContext, StudyHubDatabase::class.java, "studyhub.db")
        .addMigrations(migration1To2, migration2To3)
        .fallbackToDestructiveMigration(dropAllTables = false)
        .build()

    val logging =
      HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
      }
    val httpClient = OkHttpClient.Builder().addInterceptor(logging).build()
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    val createSupabaseApi: (String) -> SupabaseApiService = { baseUrl ->
      val cleanBase = baseUrl.trim().trimEnd('/')
      Retrofit.Builder()
        .baseUrl("$cleanBase/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(SupabaseApiService::class.java)
    }

    repository =
      StudyHubRepository(
        context = applicationContext,
        dao = db.dao(),
        sessionPrefs = SessionPreferences(applicationContext),
        pdfManager = PdfFileManager(applicationContext),
        createSupabaseApi = createSupabaseApi,
        httpClient = httpClient,
      )
  }
}
