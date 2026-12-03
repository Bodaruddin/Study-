package com.example.data.remote

import com.example.data.model.YouTubeMetadata
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class YouTubeOEmbedResponse(
  val title: String? = null,
  @Json(name = "author_name") val authorName: String? = null,
  @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
)

interface YouTubeOEmbedApi {
  @GET("oembed")
  suspend fun getOEmbed(
    @Query("url") videoUrl: String,
    @Query("format") format: String = "json",
  ): YouTubeOEmbedResponse
}

object YouTubeHelper {
  private val idRegexes =
    listOf(
      Regex("""(?:youtube\.com/watch\?.*?v=|youtu\.be/|youtube\.com/embed/|youtube\.com/shorts/|youtube\.com/live/)([A-Za-z0-9_-]{11})"""),
      Regex("""^[A-Za-z0-9_-]{11}$"""),
    )

  private val api: YouTubeOEmbedApi by lazy {
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    Retrofit.Builder()
      .baseUrl("https://www.youtube.com/")
      .client(OkHttpClient.Builder().build())
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(YouTubeOEmbedApi::class.java)
  }

  fun extractVideoId(input: String): String? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null
    for (regex in idRegexes) {
      val match = regex.find(trimmed)
      if (match != null) {
        return if (match.groupValues.size > 1) match.groupValues[1] else match.value
      }
    }
    return null
  }

  fun thumbnailUrlForId(videoId: String): String =
    "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

  fun watchUrlForId(videoId: String): String =
    "https://www.youtube.com/watch?v=$videoId"

  suspend fun fetchMetadata(rawUrl: String): Result<YouTubeMetadata> =
    withContext(Dispatchers.IO) {
      val videoId =
        extractVideoId(rawUrl)
          ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid YouTube URL or 11-character video ID."))
      val canonicalUrl = watchUrlForId(videoId)
      val fallbackThumb = thumbnailUrlForId(videoId)
      return@withContext try {
        val res = api.getOEmbed(canonicalUrl)
        Result.success(
          YouTubeMetadata(
            videoId = videoId,
            title = res.title.orEmpty(),
            authorName = res.authorName.orEmpty(),
            thumbnailUrl = res.thumbnailUrl?.takeIf { it.isNotBlank() } ?: fallbackThumb,
          )
        )
      } catch (_: Exception) {
        Result.success(
          YouTubeMetadata(
            videoId = videoId,
            title = "",
            authorName = "",
            thumbnailUrl = fallbackThumb,
          )
        )
      }
    }
}
