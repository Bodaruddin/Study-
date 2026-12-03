package com.example.ui.screens.student

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.StudyVideo
import com.example.data.repository.formatDateShort
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.screens.admin.BadgePill
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftMint

private class YouTubePlayerBridge(
  private val onReady: () -> Unit,
  private val onPlayerError: (Int) -> Unit,
) {
  @JavascriptInterface
  fun notifyReady() {
    onReady()
  }

  @JavascriptInterface
  fun notifyError(errorCode: Int) {
    onPlayerError(errorCode)
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoPlayerScreen(
  video: StudyVideo,
  subjectName: String,
  chapterTitle: String,
  isBookmarked: Boolean,
  onBack: () -> Unit,
  onToggleBookmark: () -> Unit,
) {
  val context = LocalContext.current
  var isPlayerReady by remember { mutableStateOf(false) }
  var playerErrorCode by remember { mutableStateOf<Int?>(null) }
  var networkError by remember { mutableStateOf(false) }
  var reloadKey by remember { mutableIntStateOf(0) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      webViewRef?.apply {
        stopLoading()
        loadUrl("about:blank")
        destroy()
      }
      webViewRef = null
    }
  }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SubScreenTopBar(
          title = video.title,
          subtitle = subjectName,
          onBackClick = onBack,
          actions = {
            IconButton(onClick = onToggleBookmark) {
              Icon(
                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = "Bookmark video",
                tint = if (isBookmarked) RoyalPurple else DarkNavy,
              )
            }
          },
        )
      },
    ) { padding ->
      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // In-App YouTube Player Container
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .aspectRatio(16f / 9f)
              .shadow(10.dp, RoundedCornerShape(20.dp))
              .clip(RoundedCornerShape(20.dp))
              .background(Color(0xFF0F172A)),
          contentAlignment = Alignment.Center,
        ) {
          if (playerErrorCode == null && !networkError) {
            key(reloadKey) {
              AndroidView(
                factory = { ctx ->
                WebView(ctx).apply {
                  layoutParams =
                    ViewGroup.LayoutParams(
                      ViewGroup.LayoutParams.MATCH_PARENT,
                      ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                  settings.javaScriptEnabled = true
                  settings.domStorageEnabled = true
                  settings.mediaPlaybackRequiresUserGesture = false
                  settings.loadWithOverviewMode = true
                  settings.useWideViewPort = true
                  settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                  webChromeClient = WebChromeClient()
                  webViewClient =
                    object : WebViewClient() {
                      override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                      ) {
                        if (request?.isForMainFrame == true) {
                          networkError = true
                        }
                      }
                    }
                  val bridge =
                    YouTubePlayerBridge(
                      onReady = { post { isPlayerReady = true } },
                      onPlayerError = { code -> post { playerErrorCode = code } },
                    )
                  addJavascriptInterface(bridge, "StudyHubPlayer")
                  loadDataWithBaseURL(
                    "https://www.youtube.com",
                    buildYouTubeIFrameHtml(video.youtubeVideoId),
                    "text/html",
                    "utf-8",
                    null,
                  )
                  webViewRef = this
                }
                },
                modifier = Modifier.fillMaxSize(),
              )
            }
            if (!isPlayerReady) {
              CircularProgressIndicator(color = PureWhite)
            }
          } else {
            val message =
              when (playerErrorCode) {
                100 -> "This video is private, removed, or unavailable."
                101, 150, 153 -> "Embedding is restricted by the video owner."
                2 -> "Invalid YouTube video ID."
                else -> "Unable to load video stream. Check your internet connection."
              }
            Column(
              modifier = Modifier.padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(34.dp))
              Spacer(Modifier.height(8.dp))
              Text(message, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
              Spacer(Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = {
                    playerErrorCode = null
                    networkError = false
                    isPlayerReady = false
                    reloadKey++
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                ) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Retry")
                }
                if (playerErrorCode == 101 || playerErrorCode == 150 || playerErrorCode == 153) {
                  OutlinedButton(
                    onClick = {
                      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(video.youtubeUrl))
                      context.startActivity(intent)
                    },
                  ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open YouTube", color = PureWhite)
                  }
                }
              }
            }
          }
        }

        // Video Metadata Card
        Surface(
          modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(20.dp)),
          shape = RoundedCornerShape(20.dp),
          color = PureWhite,
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(video.title, style = MaterialTheme.typography.titleLarge, color = DarkNavy)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              BadgePill(text = subjectName, bg = SoftLavender, fg = RoyalPurple)
              if (video.durationText.isNotBlank()) {
                BadgePill(text = video.durationText, bg = SoftMint, fg = EmeraldGreen)
              }
              Text(formatDateShort(video.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            }
            if (chapterTitle.isNotBlank()) {
              Text("Chapter: $chapterTitle", style = MaterialTheme.typography.labelLarge, color = RoyalPurple)
            }
            if (video.description.isNotBlank()) {
              Text(video.description, style = MaterialTheme.typography.bodyMedium, color = SlateText)
            }
          }
        }
      }
    }
  }
}

private fun buildYouTubeIFrameHtml(videoId: String): String =
  """
  <!DOCTYPE html>
  <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
      <style>
        html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #0F172A; overflow: hidden; }
        #player { width: 100%; height: 100%; }
      </style>
    </head>
    <body>
      <div id="player"></div>
      <script src="https://www.youtube.com/iframe_api"></script>
      <script>
        var player;
        function onYouTubeIframeAPIReady() {
          player = new YT.Player('player', {
            videoId: '$videoId',
            playerVars: {
              'playsinline': 1,
              'rel': 0,
              'modestbranding': 1,
              'fs': 1
            },
            events: {
              'onReady': function() {
                if (window.StudyHubPlayer) window.StudyHubPlayer.notifyReady();
              },
              'onError': function(e) {
                if (window.StudyHubPlayer) window.StudyHubPlayer.notifyError(e.data || 5);
              }
            }
          });
        }
      </script>
    </body>
  </html>
  """.trimIndent()
