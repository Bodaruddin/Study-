package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
  val url: String
    get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

  val anonKey: String
    get() = BuildConfig.SUPABASE_ANON_KEY.trim()

  val isConfigured: Boolean
    get() =
      url.startsWith("https://") &&
        url != "MY_SUPABASE_URL" &&
        anonKey.isNotBlank() &&
        anonKey != "MY_SUPABASE_ANON_KEY"
}
