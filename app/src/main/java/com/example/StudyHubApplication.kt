package com.example

import android.app.Application
import androidx.room.Room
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
    val db =
      Room.databaseBuilder(applicationContext, StudyHubDatabase::class.java, "studyhub.db")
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
