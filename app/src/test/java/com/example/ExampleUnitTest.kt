package com.example

import com.example.data.local.PasswordHasher
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.YouTubeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun youtubeUrlExtraction_handlesStandardShortAndEmbedLinks() {
    assertEquals("dQw4w9WgXcQ", YouTubeHelper.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    assertEquals("dQw4w9WgXcQ", YouTubeHelper.extractVideoId("https://youtu.be/dQw4w9WgXcQ?t=12"))
    assertEquals("dQw4w9WgXcQ", YouTubeHelper.extractVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
    assertEquals("dQw4w9WgXcQ", YouTubeHelper.extractVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
    assertNull(YouTubeHelper.extractVideoId("https://example.com/not-youtube"))
  }

  @Test
  fun passwordHasher_verifiesCorrectAndRejectsWrongPasswords() {
    val salt = PasswordHasher.generateSalt()
    val hash = PasswordHasher.hash("StudyHub@2026", salt)
    assertTrue(PasswordHasher.verify("StudyHub@2026", salt, hash))
    assertFalse(PasswordHasher.verify("WrongPassword", salt, hash))
  }

  @Test
  fun supabaseConfig_validatesUrlsAndRejectsServiceRoleKeys() {
    assertEquals("https://demo.supabase.co", SupabaseConfig.normalizeUrl("demo.supabase.co/"))
    assertTrue(SupabaseConfig.isServiceRoleKey("sb_secret_dummy_token"))
    // Base64URL of {"role":"service_role"} = eyJyb2xlIjoic2VydmljZV9yb2xlIn0
    assertTrue(SupabaseConfig.isServiceRoleKey("eyJhbGciOiJIUzI1NiJ9.eyJyb2xlIjoic2VydmljZV9yb2xlIn0.sig"))
    assertFalse(SupabaseConfig.isServiceRoleKey("sb_publishable_demo_token"))
    assertFalse(SupabaseConfig.isValidPair("https://demo.supabase.co", "sb_secret_dummy_token"))
    assertTrue(SupabaseConfig.isValidPair("https://demo.supabase.co", "sb_publishable_demo_token"))

    SupabaseConfig.setRuntimeConfig("demo.supabase.co/", "sb_publishable_demo_token")
    assertTrue(SupabaseConfig.hasRuntimeOverride)
    assertEquals("https://demo.supabase.co", SupabaseConfig.url)
    SupabaseConfig.clearRuntimeConfig()
    assertFalse(SupabaseConfig.hasRuntimeOverride)
  }
}
