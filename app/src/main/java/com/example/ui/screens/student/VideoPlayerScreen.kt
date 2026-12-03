package com.example.ui.screens.student

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.StudyVideo
import com.example.data.remote.YouTubeHelper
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
import java.net.URLEncoder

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
  val resolvedVideoId =
    remember(video.id, video.youtubeVideoId, video.youtubeUrl) {
      video.youtubeVideoId.takeIf { it.length == 11 }
        ?: YouTubeHelper.extractVideoId(video.youtubeUrl).orEmpty()
    }
  val appOrigin = remember(context) { "https://${context.packageName}" }

  var isPlayerReady by remember { mutableStateOf(false) }
  var playerErrorCode by remember {
    mutableStateOf<Int?>(if (resolvedVideoId.isBlank()) 2 else null)
  }
  var networkErrorDetail by remember { mutableStateOf<String?>(null) }
  var reloadKey by remember { mutableIntStateOf(0) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var fullscreenView by remember { mutableStateOf<View?>(null) }
  var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

  if (fullscreenView != null) {
    BackHandler {
      fullscreenCallback?.onCustomViewHidden()
      fullscreenView = null
      fullscreenCallback = null
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      fullscreenCallback?.onCustomViewHidden()
      fullscreenView = null
      fullscreenCallback = null
      webViewRef?.apply {
        stopLoading()
        loadUrl("about:blank")
        destroy()
      }
      webViewRef = null
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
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
            if (playerErrorCode == null && networkErrorDetail == null) {
              key(reloadKey) {
                AndroidView(
                  factory = { ctx ->
                    WebView(ctx).apply {
                      layoutParams =
                        ViewGroup.LayoutParams(
                          ViewGroup.LayoutParams.MATCH_PARENT,
                          ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                      setBackgroundColor(android.graphics.Color.parseColor("#0F172A"))
                      CookieManager.getInstance().setAcceptCookie(true)
                      CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                      settings.javaScriptEnabled = true
                      settings.domStorageEnabled = true
                      settings.mediaPlaybackRequiresUserGesture = false
                      settings.loadWithOverviewMode = true
                      settings.useWideViewPort = true
                      settings.cacheMode = WebSettings.LOAD_DEFAULT
                      settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                      webChromeClient =
                        object : WebChromeClient() {
                          override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            if (view == null) return
                            fullscreenCallback?.onCustomViewHidden()
                            fullscreenView = view
                            fullscreenCallback = callback
                          }

                          override fun onHideCustomView() {
                            fullscreenView = null
                            fullscreenCallback = null
                          }
                        }
                      webViewClient =
                        object : WebViewClient() {
                          override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                          ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            if (url.startsWith("https://www.youtube.com/embed/") ||
                              url.startsWith("https://www.youtube-nocookie.com/embed/") ||
                              url.startsWith(appOrigin)
                            ) {
                              return false
                            }
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                              runCatching {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                              }
                              return true
                            }
                            return false
                          }

                          override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                          ) {
                            val reqUrl = request?.url?.toString().orEmpty()
                            if (request?.isForMainFrame == true &&
                              reqUrl.startsWith("https://") &&
                              reqUrl != "$appOrigin/"
                            ) {
                              post {
                                networkErrorDetail =
                                  error?.description?.toString()?.takeIf { it.isNotBlank() }
                                    ?: "Unable to load video stream."
                              }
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
                        "$appOrigin/",
                        buildYouTubeEmbedHtml(resolvedVideoId, appOrigin),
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
                  101, 150, 153 -> "Embedding is restricted by the video owner or player policy."
                  2 -> "Invalid YouTube video ID or link."
                  5 -> "HTML5 player failed to start this video stream."
                  else -> networkErrorDetail ?: "Unable to load video stream. Check your internet connection."
                }
              Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Icon(
                  Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint = Color(0xFFFCA5A5),
                  modifier = Modifier.size(34.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                  text = message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = PureWhite,
                  textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = {
                      playerErrorCode = if (resolvedVideoId.isBlank()) 2 else null
                      networkErrorDetail = null
                      isPlayerReady = false
                      reloadKey++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                  ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retry")
                  }
                  if (video.youtubeUrl.isNotBlank()) {
                    OutlinedButton(
                      onClick = {
                        runCatching {
                          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.youtubeUrl)))
                        }
                      },
                    ) {
                      Icon(
                        Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(16.dp),
                      )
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

    // Fullscreen overlay when user taps fullscreen inside the YouTube player
    fullscreenView?.let { customView ->
      AndroidView(
        factory = { ctx ->
          FrameLayout(ctx).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            (customView.parent as? ViewGroup)?.removeView(customView)
            addView(
              customView,
              FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
              ),
            )
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

private fun buildYouTubeEmbedHtml(videoId: String, appOrigin: String): String {
  val encodedOrigin = URLEncoder.encode(appOrigin, "UTF-8")
  val embedSrc =
    "https://www.youtube.com/embed/$videoId?enablejsapi=1&playsinline=1&rel=0&modestbranding=1&fs=1&origin=$encodedOrigin"
  return """
  <!DOCTYPE html>
  <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
      <meta name="referrer" content="strict-origin-when-cross-origin"/>
      <style>
        html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #0F172A; overflow: hidden; }
        #ytplayer { width: 100%; height: 100%; border: 0; }
      </style>
    </head>
    <body>
      <iframe
        id="ytplayer"
        src="$embedSrc"
        referrerpolicy="strict-origin-when-cross-origin"
        allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
        allowfullscreen
        onload="if (window.StudyHubPlayer) window.StudyHubPlayer.notifyReady();">
      </iframe>
      <script src="https://www.youtube.com/iframe_api"></script>
      <script>
        var player;
        function onYouTubeIframeAPIReady() {
          try {
            player = new YT.Player('ytplayer', {
              events: {
                'onReady': function() {
                  if (window.StudyHubPlayer) window.StudyHubPlayer.notifyReady();
                },
                'onError': function(e) {
                  if (window.StudyHubPlayer) window.StudyHubPlayer.notifyError(e && e.data ? e.data : 5);
                }
              }
            });
          } catch (_) {}
        }
      </script>
    </body>
  </html>
  """.trimIndent()
}
