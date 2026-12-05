package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AuthSession
import com.example.data.model.QuestionCategory
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.sessionDataStore by preferencesDataStore(name = "studyhub_session")
private val Context.backendConfigDataStore by preferencesDataStore(name = "studyhub_backend_config")

data class StoredSupabaseConfig(
  val url: String,
  val anonKey: String,
)

class SessionPreferences(private val context: Context) {
  private object Keys {
    val USER_ID = stringPreferencesKey("user_id")
    val USER_EMAIL = stringPreferencesKey("user_email")
    val FULL_NAME = stringPreferencesKey("full_name")
    val ROLE = stringPreferencesKey("role")
    val CLASS_ID = stringPreferencesKey("class_id")
    val ACCESS_TOKEN = stringPreferencesKey("access_token")
    val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
  }

  private object BackendKeys {
    val SUPABASE_URL = stringPreferencesKey("supabase_url")
    val SUPABASE_ANON_KEY = stringPreferencesKey("supabase_anon_key")
    val DEFAULT_ADMIN_SEEDED = booleanPreferencesKey("default_admin_seeded")
    val CUSTOM_QUESTION_CATEGORIES = stringSetPreferencesKey("custom_question_categories")
    val QUESTION_CATEGORIES_CONFIG = stringPreferencesKey("question_categories_config")
  }

  suspend fun saveSession(session: AuthSession) {
    context.sessionDataStore.edit { prefs ->
      prefs[Keys.USER_ID] = session.user.id
      prefs[Keys.USER_EMAIL] = session.user.email
      prefs[Keys.FULL_NAME] = session.user.fullName
      prefs[Keys.ROLE] = session.user.role.raw
      if (session.user.classId != null) prefs[Keys.CLASS_ID] = session.user.classId
      else prefs.remove(Keys.CLASS_ID)
      prefs[Keys.ACCESS_TOKEN] = session.accessToken
      prefs[Keys.REFRESH_TOKEN] = session.refreshToken
    }
  }

  suspend fun loadSession(): AuthSession? {
    val prefs = context.sessionDataStore.data.first()
    val uid = prefs[Keys.USER_ID] ?: return null
    val email = prefs[Keys.USER_EMAIL] ?: return null
    val fullName = prefs[Keys.FULL_NAME] ?: email
    val role = UserRole.fromRaw(prefs[Keys.ROLE])
    val classId = prefs[Keys.CLASS_ID]
    val token = prefs[Keys.ACCESS_TOKEN] ?: ""
    val refresh = prefs[Keys.REFRESH_TOKEN] ?: ""
    return AuthSession(
      user =
        UserProfile(
          id = uid,
          email = email,
          fullName = fullName,
          role = role,
          classId = classId,
          isActive = true,
        ),
      accessToken = token,
      refreshToken = refresh,
    )
  }

  suspend fun clearSession() {
    context.sessionDataStore.edit { it.clear() }
  }

  suspend fun saveSupabaseConfig(url: String, anonKey: String) {
    context.backendConfigDataStore.edit { prefs ->
      prefs[BackendKeys.SUPABASE_URL] = url
      prefs[BackendKeys.SUPABASE_ANON_KEY] = anonKey
    }
  }

  suspend fun loadSupabaseConfig(): StoredSupabaseConfig? {
    val prefs = context.backendConfigDataStore.data.first()
    val url = prefs[BackendKeys.SUPABASE_URL]?.trim().orEmpty()
    val key = prefs[BackendKeys.SUPABASE_ANON_KEY]?.trim().orEmpty()
    if (url.isBlank() || key.isBlank()) return null
    return StoredSupabaseConfig(url = url, anonKey = key)
  }

  suspend fun clearSupabaseConfig() {
    context.backendConfigDataStore.edit { prefs ->
      prefs.remove(BackendKeys.SUPABASE_URL)
      prefs.remove(BackendKeys.SUPABASE_ANON_KEY)
    }
  }

  suspend fun isDefaultAdminSeeded(): Boolean =
    context.backendConfigDataStore.data.first()[BackendKeys.DEFAULT_ADMIN_SEEDED] == true

  suspend fun markDefaultAdminSeeded() {
    context.backendConfigDataStore.edit { prefs ->
      prefs[BackendKeys.DEFAULT_ADMIN_SEEDED] = true
    }
  }

  private fun decodeCategories(
    jsonRaw: String?,
    legacyCustomNames: Set<String>,
  ): List<QuestionCategory> {
    if (!jsonRaw.isNullOrBlank()) {
      val parsed =
        runCatching {
          val arr = JSONArray(jsonRaw)
          buildList {
            for (i in 0 until arr.length()) {
              val obj = arr.optJSONObject(i) ?: continue
              val raw = obj.optString("raw").trim()
              if (raw.isBlank()) continue
              val label = obj.optString("label").trim().ifBlank { raw }
              val shortLabel = obj.optString("shortLabel").trim().ifBlank { label }
              add(QuestionCategory(raw = raw, label = label, shortLabel = shortLabel))
            }
          }
        }.getOrDefault(emptyList())
      if (parsed.isNotEmpty()) return parsed
    }
    val legacyCustom = legacyCustomNames.sortedBy { it.lowercase() }.map { QuestionCategory.custom(it) }
    val ordered = LinkedHashMap<String, QuestionCategory>()
    (QuestionCategory.defaults + legacyCustom).forEach { cat ->
      val key = cat.raw.trim().lowercase()
      if (key.isNotBlank() && !ordered.containsKey(key)) {
        ordered[key] = cat
      }
    }
    return ordered.values.toList()
  }

  private fun encodeCategories(categories: List<QuestionCategory>): String =
    JSONArray().apply {
      categories.forEach { cat ->
        put(
          JSONObject()
            .put("raw", cat.raw)
            .put("label", cat.label)
            .put("shortLabel", cat.shortLabel)
        )
      }
    }.toString()

  fun observeCustomQuestionCategories(): Flow<List<QuestionCategory>> =
    context.backendConfigDataStore.data.map { prefs ->
      decodeCategories(
        jsonRaw = prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG],
        legacyCustomNames = prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES].orEmpty(),
      )
    }

  suspend fun getQuestionCategories(): List<QuestionCategory> {
    val prefs = context.backendConfigDataStore.data.first()
    return decodeCategories(
      jsonRaw = prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG],
      legacyCustomNames = prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES].orEmpty(),
    )
  }

  suspend fun addCustomQuestionCategory(name: String) {
    val clean = name.trim()
    if (clean.isBlank()) return
    context.backendConfigDataStore.edit { prefs ->
      val current =
        decodeCategories(
          jsonRaw = prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG],
          legacyCustomNames = prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES].orEmpty(),
        )
      if (current.none { it.raw.equals(clean, ignoreCase = true) || it.label.equals(clean, ignoreCase = true) }) {
        val added = QuestionCategory(raw = clean, label = clean, shortLabel = clean)
        prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG] = encodeCategories(current + added)
      } else if (prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG] == null) {
        prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG] = encodeCategories(current)
      }
    }
  }

  suspend fun renameCustomQuestionCategory(oldRaw: String, newCategory: QuestionCategory) {
    val cleanOld = oldRaw.trim()
    if (cleanOld.isBlank() || newCategory.raw.isBlank()) return
    context.backendConfigDataStore.edit { prefs ->
      val current =
        decodeCategories(
          jsonRaw = prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG],
          legacyCustomNames = prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES].orEmpty(),
        )
      val updated = mutableListOf<QuestionCategory>()
      var inserted = false
      current.forEach { cat ->
        if (cat.raw.equals(cleanOld, ignoreCase = true)) {
          if (!inserted && updated.none { it.raw.equals(newCategory.raw, ignoreCase = true) }) {
            updated.add(newCategory)
            inserted = true
          }
        } else if (!cat.raw.equals(newCategory.raw, ignoreCase = true)) {
          updated.add(cat)
        }
      }
      if (!inserted) {
        updated.add(newCategory)
      }
      prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG] = encodeCategories(updated)
      val legacy = prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES].orEmpty()
      if (legacy.any { it.equals(cleanOld, ignoreCase = true) }) {
        prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES] =
          legacy.filterNot { it.equals(cleanOld, ignoreCase = true) }.toSet()
      }
    }
  }

  suspend fun deleteCustomQuestionCategory(raw: String) {
    val clean = raw.trim()
    if (clean.isBlank()) return
    context.backendConfigDataStore.edit { prefs ->
      val current =
        decodeCategories(
          jsonRaw = prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG],
          legacyCustomNames = prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES].orEmpty(),
        )
      val remaining = current.filterNot { it.raw.equals(clean, ignoreCase = true) }
      if (remaining.isNotEmpty()) {
        prefs[BackendKeys.QUESTION_CATEGORIES_CONFIG] = encodeCategories(remaining)
      }
      val legacy = prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES].orEmpty()
      if (legacy.any { it.equals(clean, ignoreCase = true) }) {
        prefs[BackendKeys.CUSTOM_QUESTION_CATEGORIES] =
          legacy.filterNot { it.equals(clean, ignoreCase = true) }.toSet()
      }
    }
  }
}

object PasswordHasher {
  private const val ITERATIONS = 10_000
  private const val KEY_LENGTH = 256

  fun generateSalt(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return bytes.toHex()
  }

  fun hash(password: String, saltHex: String): String {
    val salt = saltHex.hexToBytes()
    val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
    val factory =
      runCatching { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256") }
        .getOrElse { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1") }
    val hash = factory.generateSecret(spec).encoded
    return hash.toHex()
  }

  fun verify(password: String, saltHex: String, expectedHash: String): Boolean {
    val actual = hash(password, saltHex)
    return MessageDigest.isEqual(actual.toByteArray(Charsets.UTF_8), expectedHash.toByteArray(Charsets.UTF_8))
  }

  private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

  private fun String.hexToBytes(): ByteArray {
    if (length % 2 != 0) return ByteArray(0)
    return ByteArray(length / 2) { i ->
      substring(i * 2, i * 2 + 2).toInt(16).toByte()
    }
  }
}

data class PickedPdfFile(
  val fileName: String,
  val fileSizeBytes: Long,
  val bytes: ByteArray,
)

class PdfFileManager(private val context: Context) {
  private val uploadsDir: File
    get() = File(context.filesDir, "uploaded_notes").apply { mkdirs() }

  private val downloadsDir: File
    get() = File(context.filesDir, "downloaded_notes").apply { mkdirs() }

  suspend fun readPickedPdf(uri: Uri): Result<PickedPdfFile> =
    withContext(Dispatchers.IO) {
      try {
        val resolver = context.contentResolver
        var fileName = "document.pdf"
        var fileSize = 0L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
          val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
          if (cursor.moveToFirst()) {
            if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
            if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
          }
        }
        val bytes =
          resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext Result.failure(IllegalStateException("Unable to read selected PDF file."))
        if (fileSize <= 0L) fileSize = bytes.size.toLong()
        Result.success(PickedPdfFile(fileName = fileName, fileSizeBytes = fileSize, bytes = bytes))
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun saveLocalUpload(noteId: String, bytes: ByteArray): File =
    withContext(Dispatchers.IO) {
      val target = File(uploadsDir, "$noteId.pdf")
      target.writeBytes(bytes)
      target
    }

  suspend fun saveDownloadedPdf(noteId: String, bytes: ByteArray): File =
    withContext(Dispatchers.IO) {
      val target = File(downloadsDir, "$noteId.pdf")
      target.writeBytes(bytes)
      target
    }

  fun resolveReadableFile(pathOrUri: String): File? {
    if (pathOrUri.isBlank()) return null
    val f = File(pathOrUri)
    return if (f.exists() && f.length() > 0L) f else null
  }

  fun deleteLocalFile(path: String) {
    if (path.isBlank()) return
    runCatching { File(path).delete() }
  }
}
