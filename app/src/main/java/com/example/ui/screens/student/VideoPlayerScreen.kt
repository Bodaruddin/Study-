package com.example.ui.screens.student

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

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
  val hostView = LocalView.current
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
  var isAppFullscreen by remember { mutableStateOf(false) }
  var isLandscapeLocked by remember { mutableStateOf(false) }

  val isAnyFullscreen = isAppFullscreen || fullscreenView != null

  LaunchedEffect(isAnyFullscreen, isLandscapeLocked) {
    val activity = context.findActivity() ?: return@LaunchedEffect
    val controller = WindowCompat.getInsetsController(activity.window, hostView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (isAnyFullscreen) {
      controller.hide(WindowInsetsCompat.Type.systemBars())
      activity.requestedOrientation =
        if (isLandscapeLocked) {
          ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
          ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    } else {
      controller.show(WindowInsetsCompat.Type.systemBars())
      activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
  }

  BackHandler(enabled = isAnyFullscreen) {
    if (fullscreenView != null) {
      fullscreenCallback?.onCustomViewHidden()
      fullscreenView = null
      fullscreenCallback = null
    }
    isAppFullscreen = false
    isLandscapeLocked = false
  }

  DisposableEffect(Unit) {
    onDispose {
      context.findActivity()?.let { activity ->
        val controller = WindowCompat.getInsetsController(activity.window, hostView)
        controller.show(WindowInsetsCompat.Type.systemBars())
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      }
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
      Column(
        modifier =
          Modifier.fillMaxSize()
            .then(if (isAppFullscreen) Modifier.background(Color.Black) else Modifier)
      ) {
        if (!isAppFullscreen) {
          SubScreenTopBar(
            title = video.title,
            subtitle = subjectName,
            onBackClick = onBack,
            actions = {
              IconButton(
                onClick = { isAppFullscreen = true },
                modifier = Modifier.testTag("video_fullscreen_top_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Fullscreen,
                  contentDescription = "Full screen",
                  tint = DarkNavy,
                )
              }
              IconButton(onClick = onToggleBookmark) {
                Icon(
                  imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                  contentDescription = "Bookmark video",
                  tint = if (isBookmarked) RoyalPurple else DarkNavy,
                )
              }
            },
          )
        } else {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(Color(0xFF0B0F19))
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = {
                isAppFullscreen = false
                isLandscapeLocked = false
              },
              modifier = Modifier.testTag("exit_fullscreen_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Exit full screen",
                tint = PureWhite,
              )
            }
            Text(
              text = video.title,
              style = MaterialTheme.typography.titleSmall,
              color = PureWhite,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { isLandscapeLocked = !isLandscapeLocked },
              modifier = Modifier.testTag("fullscreen_rotate_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ScreenRotation,
                contentDescription = if (isLandscapeLocked) "Switch to vertical" else "Switch to landscape",
                tint = PureWhite,
              )
            }
            IconButton(
              onClick = {
                isAppFullscreen = false
                isLandscapeLocked = false
              },
              modifier = Modifier.testTag("exit_fullscreen_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.FullscreenExit,
                contentDescription = "Exit full screen",
                tint = PureWhite,
              )
            }
          }
        }

        val playerModifier =
          if (isAppFullscreen) {
            Modifier.weight(1f).fillMaxWidth().background(Color.Black)
          } else {
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp)
              .aspectRatio(16f / 9f)
              .shadow(10.dp, RoundedCornerShape(20.dp))
              .clip(RoundedCornerShape(20.dp))
              .background(Color(0xFF0F172A))
          }

        key("yt_player_host") {
          Box(
            modifier = playerModifier,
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
                          override fun getDefaultVideoPoster(): Bitmap =
                            Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply {
                              eraseColor(android.graphics.Color.parseColor("#0F172A"))
                            }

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
        }

        if (!isAppFullscreen) {
          Column(
            modifier =
              Modifier.weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // Fullscreen & Orientation Controls
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = {
                  isLandscapeLocked = false
                  isAppFullscreen = true
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier =
                  Modifier.weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("video_fullscreen_button"),
              ) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Full Screen", fontWeight = FontWeight.SemiBold, maxLines = 1)
              }

              OutlinedButton(
                onClick = {
                  isLandscapeLocked = true
                  isAppFullscreen = true
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.4f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalPurple),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier =
                  Modifier.weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("video_landscape_button"),
              ) {
                Icon(Icons.Rounded.ScreenRotation, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text("Landscape", fontWeight = FontWeight.SemiBold, maxLines = 1)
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

    // Native WebChromeClient fullscreen overlay when YouTube's built-in fullscreen icon is tapped
    fullscreenView?.let { customView ->
      key(customView) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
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

          Row(
            modifier =
              Modifier.align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .background(Color(0xAA0F172A))
                  .border(1.dp, PureWhite.copy(alpha = 0.25f), CircleShape)
                  .clickable { isLandscapeLocked = !isLandscapeLocked }
                  .testTag("custom_fullscreen_rotate_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.ScreenRotation,
                contentDescription = if (isLandscapeLocked) "Switch to vertical" else "Switch to landscape",
                tint = PureWhite,
                modifier = Modifier.size(20.dp),
              )
            }
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .background(Color(0xAA0F172A))
                  .border(1.dp, PureWhite.copy(alpha = 0.25f), CircleShape)
                  .clickable {
                    fullscreenCallback?.onCustomViewHidden()
                    fullscreenView = null
                    fullscreenCallback = null
                    isLandscapeLocked = false
                  }
                  .testTag("custom_fullscreen_exit_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.FullscreenExit,
                contentDescription = "Exit full screen",
                tint = PureWhite,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }
      }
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
        allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen"
        allowfullscreen="allowfullscreen"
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
