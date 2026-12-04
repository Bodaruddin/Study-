package com.example.ui.screens.student

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyNote
import com.example.data.repository.formatDateShort
import com.example.data.repository.formatFileSize
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StudyHubPastelBackground
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MIN_PDF_ZOOM = 1f
private const val MAX_PDF_ZOOM = 4f
private const val DOUBLE_TAP_ZOOM = 2.25f

@Composable
fun PdfViewerScreen(
  note: StudyNote,
  subjectName: String,
  className: String,
  isBookmarked: Boolean,
  isDownloaded: Boolean,
  onBack: () -> Unit,
  onResolvePdf: suspend (StudyNote) -> Result<File>,
  onDownload: () -> Unit,
  onToggleBookmark: () -> Unit,
  showBookmark: Boolean = true,
) {
  var isLoading by remember { mutableStateOf(true) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var pages by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
  var zoomScale by remember { mutableFloatStateOf(MIN_PDF_ZOOM) }
  var retryTrigger by remember { mutableStateOf(0) }
  val coroutineScope = rememberCoroutineScope()

  LaunchedEffect(note.id, retryTrigger) {
    isLoading = true
    errorMsg = null
    zoomScale = MIN_PDF_ZOOM
    val res = onResolvePdf(note)
    res.fold(
      onSuccess = { file ->
        val rendered = renderPdfPages(file)
        rendered.fold(
          onSuccess = { list ->
            pages = list
            isLoading = false
          },
          onFailure = { err ->
            errorMsg = err.localizedMessage ?: "Failed to render PDF document."
            isLoading = false
          },
        )
      },
      onFailure = { err ->
        errorMsg = err.localizedMessage ?: "Unable to load PDF."
        isLoading = false
      },
    )
  }

  StudyHubPastelBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SubScreenTopBar(
          title = note.title,
          subtitle = "$subjectName • ${formatFileSize(note.fileSizeBytes)} • ${formatDateShort(note.createdAtMillis)}",
          onBackClick = onBack,
          actions = {
            if (showBookmark) {
              IconButton(onClick = onToggleBookmark) {
                Icon(
                  imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                  contentDescription = "Bookmark note",
                  tint = if (isBookmarked) RoyalPurple else DarkNavy,
                )
              }
            }
            IconButton(onClick = onDownload) {
              Icon(
                imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                contentDescription = "Download PDF",
                tint = if (isDownloaded) EmeraldGreen else RoyalPurple,
              )
            }
          },
        )
      },
      bottomBar = {
        if (pages.isNotEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth().shadow(10.dp),
            color = PureWhite,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${pages.size} Page${if (pages.size == 1) "" else "s"} • $className",
                style = MaterialTheme.typography.labelLarge,
                color = DarkNavy,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(MIN_PDF_ZOOM) },
                  enabled = zoomScale > MIN_PDF_ZOOM + 0.01f,
                  modifier = Modifier.testTag("pdf_viewer_zoom_out"),
                ) {
                  Icon(
                    Icons.Rounded.ZoomOut,
                    contentDescription = "Zoom out",
                    tint = if (zoomScale > MIN_PDF_ZOOM + 0.01f) RoyalPurple else MutedSlate.copy(alpha = 0.45f),
                  )
                }
                Text(
                  text = "${(zoomScale * 100).roundToInt()}%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (zoomScale > MIN_PDF_ZOOM + 0.01f) RoyalPurple else DarkNavy,
                  modifier =
                    Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable(enabled = zoomScale > MIN_PDF_ZOOM + 0.01f) { zoomScale = MIN_PDF_ZOOM }
                      .padding(horizontal = 8.dp, vertical = 6.dp)
                      .testTag("pdf_viewer_zoom_reset"),
                )
                IconButton(
                  onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(MAX_PDF_ZOOM) },
                  enabled = zoomScale < MAX_PDF_ZOOM - 0.01f,
                  modifier = Modifier.testTag("pdf_viewer_zoom_in"),
                ) {
                  Icon(
                    Icons.Rounded.ZoomIn,
                    contentDescription = "Zoom in",
                    tint = if (zoomScale < MAX_PDF_ZOOM - 0.01f) RoyalPurple else MutedSlate.copy(alpha = 0.45f),
                  )
                }
              }
            }
          }
        }
      },
    ) { padding ->
      Box(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp)) {
        when {
          isLoading -> LoadingStateBox("Rendering PDF inside NextGen...")
          errorMsg != null -> {
            Column(modifier = Modifier.padding(16.dp)) {
              ErrorStateCard(
                message = errorMsg!!,
                onRetry = { retryTrigger++ },
              )
            }
          }
          pages.isEmpty() -> {
            EmptyStateCard(
              icon = Icons.Rounded.Description,
              title = "Empty PDF",
              message = "This PDF document contains no renderable pages.",
            )
          }
          else -> {
            val horizontalScrollState = rememberScrollState()
            val lazyListState = rememberLazyListState()
            BoxWithConstraints(
              modifier =
                Modifier
                  .fillMaxSize()
                  .testTag("pdf_viewer_viewport")
                  .pointerInput(Unit) {
                    detectTapGestures(
                      onDoubleTap = { tapOffset ->
                        val oldScale = zoomScale
                        val newScale = if (oldScale > 1.15f) MIN_PDF_ZOOM else DOUBLE_TAP_ZOOM
                        val scaleRatio = newScale / oldScale
                        zoomScale = newScale
                        if (newScale > MIN_PDF_ZOOM) {
                          val targetX =
                            ((horizontalScrollState.value + tapOffset.x) * scaleRatio - tapOffset.x)
                              .roundToInt()
                              .coerceAtLeast(0)
                          val dy =
                            (lazyListState.firstVisibleItemScrollOffset + tapOffset.y) *
                              (scaleRatio - 1f)
                          coroutineScope.launch {
                            withFrameNanos {}
                            horizontalScrollState.animateScrollTo(targetX)
                            lazyListState.dispatchRawDelta(dy)
                          }
                        }
                      },
                    )
                  }
                  .pointerInput(Unit) {
                    awaitEachGesture {
                      awaitFirstDown(requireUnconsumed = false)
                      var hadMultiTouch = false
                      do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                          hadMultiTouch = true
                          val zoomChange = event.calculateZoom()
                          val pan = event.calculatePan()
                          val centroid = event.calculateCentroid(useCurrent = true)
                          if (zoomChange != 1f || pan != Offset.Zero) {
                            val oldScale = zoomScale
                            val newScale = (oldScale * zoomChange).coerceIn(MIN_PDF_ZOOM, MAX_PDF_ZOOM)
                            val scaleRatio = if (oldScale > 0f) newScale / oldScale else 1f
                            zoomScale = newScale

                            if (centroid != Offset.Unspecified) {
                              val dx =
                                (horizontalScrollState.value + centroid.x) * (scaleRatio - 1f) - pan.x
                              val dy =
                                (lazyListState.firstVisibleItemScrollOffset + centroid.y) *
                                  (scaleRatio - 1f) - pan.y
                              if (newScale > MIN_PDF_ZOOM) {
                                horizontalScrollState.dispatchRawDelta(dx)
                              }
                              lazyListState.dispatchRawDelta(dy)
                            }
                          }
                          event.changes.forEach {
                            if (it.positionChanged()) {
                              it.consume()
                            }
                          }
                        } else if (hadMultiTouch) {
                          event.changes.forEach {
                            if (it.positionChanged()) {
                              it.consume()
                            }
                          }
                        }
                      } while (event.changes.any { it.pressed })
                    }
                  },
            ) {
              val zoomedWidth = maxWidth * zoomScale
              LazyColumn(
                state = lazyListState,
                modifier =
                  Modifier
                    .fillMaxSize()
                    .horizontalScroll(horizontalScrollState, enabled = zoomScale > 1.01f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                itemsIndexed(pages) { index, bitmap ->
                  val ratio = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                  Surface(
                    modifier =
                      Modifier
                        .width(zoomedWidth)
                        .shadow(6.dp, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                  ) {
                    Column {
                      Image(
                        bitmap = bitmap,
                        contentDescription = "Page ${index + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().aspectRatio(ratio),
                      )
                      Text(
                        text = "Page ${index + 1} of ${pages.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                        modifier = Modifier.align(Alignment.End).padding(horizontal = 12.dp, vertical = 6.dp),
                      )
                    }
                  }
                }
                item { Spacer(Modifier.height(12.dp)) }
              }
            }
          }
        }
      }
    }
  }
}

private suspend fun renderPdfPages(file: File): Result<List<ImageBitmap>> =
  withContext(Dispatchers.IO) {
    try {
      val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
      descriptor.use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          val rendered = mutableListOf<ImageBitmap>()
          val pageCount = renderer.pageCount.coerceAtMost(60)
          val targetWidth = if (pageCount <= 20) 1440 else 1080
          for (i in 0 until pageCount) {
            renderer.openPage(i).use { page ->
              val targetHeight = (page.height.toFloat() / page.width.toFloat() * targetWidth).toInt().coerceAtLeast(1)
              val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
              bmp.eraseColor(AndroidColor.WHITE)
              page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
              rendered.add(bmp.asImageBitmap())
            }
          }
          Result.success(rendered)
        }
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
