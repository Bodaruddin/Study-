package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
  @Volatile
  private var runtimeUrl: String = ""

  @Volatile
  private var runtimeAnonKey: String = ""

  fun setRuntimeConfig(url: String?, anonKey: String?) {
    runtimeUrl = normalizeUrl(url.orEmpty())
    runtimeAnonKey = anonKey.orEmpty().trim()
  }

  fun clearRuntimeConfig() {
    runtimeUrl = ""
    runtimeAnonKey = ""
  }

  val hasRuntimeOverride: Boolean
    get() = isValidPair(runtimeUrl, runtimeAnonKey)

  private const val DEFAULT_SUPABASE_URL = "https://veyxaycnyeycstakowjc.supabase.co"
  private const val DEFAULT_SUPABASE_PUBLISHABLE_KEY = "sb_publishable_zkTNy6odf8p3MWoQR9yQKg_FXJZAT5z"

  private val buildUrl: String
    get() = normalizeUrl(BuildConfig.SUPABASE_URL)

  private val buildAnonKey: String
    get() = BuildConfig.SUPABASE_ANON_KEY.trim()

  val url: String
    get() =
      when {
        isValidPair(runtimeUrl, runtimeAnonKey) -> runtimeUrl
        isValidPair(buildUrl, buildAnonKey) -> buildUrl
        else -> DEFAULT_SUPABASE_URL
      }

  val anonKey: String
    get() =
      when {
        isValidPair(runtimeUrl, runtimeAnonKey) -> runtimeAnonKey
        isValidPair(buildUrl, buildAnonKey) -> buildAnonKey
        else -> DEFAULT_SUPABASE_PUBLISHABLE_KEY
      }

  val isConfigured: Boolean
    get() = isValidPair(url, anonKey)

  fun normalizeUrl(raw: String): String {
    val trimmed = raw.trim().trimEnd('/')
    if (trimmed.isBlank() || trimmed == "MY_SUPABASE_URL") return trimmed
    return if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
      "https://$trimmed"
    } else {
      trimmed
    }
  }

  fun isServiceRoleKey(key: String): Boolean {
    val trimmed = key.trim()
    if (trimmed.startsWith("sb_secret_", ignoreCase = true)) return true
    val parts = trimmed.split('.')
    if (parts.size == 3) {
      val decoded = decodeBase64UrlToUtf8(parts[1])
      if (decoded != null && decoded.contains("\"service_role\"", ignoreCase = true)) {
        return true
      }
    }
    return false
  }

  private fun decodeBase64UrlToUtf8(segment: String): String? =
    runCatching {
      val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
      val clean = segment.replace('-', '+').replace('_', '/').filter { it != '=' }
      val out = ArrayList<Byte>(clean.length * 3 / 4)
      var buffer = 0
      var bitsCollected = 0
      for (ch in clean) {
        val value = alphabet.indexOf(ch)
        if (value < 0) return null
        buffer = (buffer shl 6) or value
        bitsCollected += 6
        if (bitsCollected >= 8) {
          bitsCollected -= 8
          out.add(((buffer shr bitsCollected) and 0xFF).toByte())
        }
      }
      String(out.toByteArray(), Charsets.UTF_8)
    }.getOrNull()

  fun isValidPair(urlCandidate: String, keyCandidate: String): Boolean {
    val cleanUrl = normalizeUrl(urlCandidate)
    val cleanKey = keyCandidate.trim()
    if (!cleanUrl.startsWith("https://") || cleanUrl == "MY_SUPABASE_URL" || cleanUrl.length < 12) {
      return false
    }
    if (cleanKey.isBlank() || cleanKey == "MY_SUPABASE_ANON_KEY" || isServiceRoleKey(cleanKey)) {
      return false
    }
    return true
  }
}

