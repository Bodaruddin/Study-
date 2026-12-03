package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.IceBackgroundBottom
import com.example.ui.theme.IceBackgroundTop

@Composable
fun StudyHubPastelBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(IceBackgroundTop, Color(0xFFF6F9FF), IceBackgroundBottom)
          )
        )
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0x287C3AED), Color.Transparent),
            center = Offset(size.width * 0.55f, size.height * 0.04f),
            radius = size.width * 0.55f,
          ),
        radius = size.width * 0.55f,
        center = Offset(size.width * 0.55f, size.height * 0.04f),
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0x2238BDF8), Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.35f),
            radius = size.width * 0.50f,
          ),
        radius = size.width * 0.50f,
        center = Offset(size.width * 0.12f, size.height * 0.35f),
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0x1EA855F7), Color.Transparent),
            center = Offset(size.width * 0.90f, size.height * 0.78f),
            radius = size.width * 0.50f,
          ),
        radius = size.width * 0.50f,
        center = Offset(size.width * 0.90f, size.height * 0.78f),
      )
    }
    content()
  }
}

@Composable
fun StudyHubLogoBadge(modifier: Modifier = Modifier, size: Dp = 44.dp) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height

    // Open book shadow
    drawOval(
      color = Color(0x281D4ED8),
      topLeft = Offset(w * 0.10f, h * 0.80f),
      size = Size(w * 0.80f, h * 0.14f),
    )

    // Left book cover
    val leftCover =
      Path().apply {
        moveTo(w * 0.08f, h * 0.56f)
        lineTo(w * 0.50f, h * 0.65f)
        lineTo(w * 0.50f, h * 0.88f)
        lineTo(w * 0.08f, h * 0.78f)
        close()
      }
    drawPath(
      path = leftCover,
      brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))),
    )

    // Right book cover
    val rightCover =
      Path().apply {
        moveTo(w * 0.92f, h * 0.56f)
        lineTo(w * 0.50f, h * 0.65f)
        lineTo(w * 0.50f, h * 0.88f)
        lineTo(w * 0.92f, h * 0.78f)
        close()
      }
    drawPath(
      path = rightCover,
      brush = Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF5B21B6))),
    )

    // Open pages
    val leftPage =
      Path().apply {
        moveTo(w * 0.13f, h * 0.52f)
        lineTo(w * 0.49f, h * 0.60f)
        lineTo(w * 0.49f, h * 0.82f)
        lineTo(w * 0.13f, h * 0.72f)
        close()
      }
    drawPath(path = leftPage, color = Color(0xFFE0F2FE))

    val rightPage =
      Path().apply {
        moveTo(w * 0.87f, h * 0.52f)
        lineTo(w * 0.51f, h * 0.60f)
        lineTo(w * 0.51f, h * 0.82f)
        lineTo(w * 0.87f, h * 0.72f)
        close()
      }
    drawPath(path = rightPage, color = Color.White)

    // Graduation cap base
    val capBase =
      Path().apply {
        moveTo(w * 0.28f, h * 0.34f)
        lineTo(w * 0.72f, h * 0.34f)
        lineTo(w * 0.72f, h * 0.47f)
        quadraticTo(w * 0.50f, h * 0.55f, w * 0.28f, h * 0.47f)
        close()
      }
    drawPath(
      path = capBase,
      brush = Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF4C1D95))),
    )

    // Graduation cap top diamond
    val capTop =
      Path().apply {
        moveTo(w * 0.50f, h * 0.12f)
        lineTo(w * 0.90f, h * 0.29f)
        lineTo(w * 0.50f, h * 0.45f)
        lineTo(w * 0.10f, h * 0.29f)
        close()
      }
    drawPath(
      path = capTop,
      brush = Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF334155))),
    )

    // Gold tassel
    drawLine(
      color = Color(0xFFFBBF24),
      start = Offset(w * 0.81f, h * 0.32f),
      end = Offset(w * 0.81f, h * 0.54f),
      strokeWidth = w * 0.045f,
      cap = StrokeCap.Round,
    )
    drawCircle(
      color = Color(0xFFF59E0B),
      radius = w * 0.045f,
      center = Offset(w * 0.81f, h * 0.55f),
    )
  }
}

@Composable
fun HeroBooksGraduationIllustration(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height

    // Subtle sparkle stars
    val sparkles = listOf(Offset(w * 0.14f, h * 0.22f), Offset(w * 0.88f, h * 0.35f), Offset(w * 0.78f, h * 0.16f))
    sparkles.forEach { pt ->
      drawCircle(color = Color(0xCCFFE066), radius = w * 0.025f, center = pt)
    }

    // Bottom book (Orange/Coral)
    drawRoundRect(
      brush = Brush.horizontalGradient(listOf(Color(0xFFFB923C), Color(0xFFEA580C))),
      topLeft = Offset(w * 0.14f, h * 0.70f),
      size = Size(w * 0.72f, h * 0.18f),
      cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
    drawRoundRect(
      color = Color(0xFFFFF7ED),
      topLeft = Offset(w * 0.20f, h * 0.74f),
      size = Size(w * 0.62f, h * 0.10f),
      cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )

    // Middle book (Emerald/Teal)
    drawRoundRect(
      brush = Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF059669))),
      topLeft = Offset(w * 0.18f, h * 0.50f),
      size = Size(w * 0.64f, h * 0.18f),
      cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
    drawRoundRect(
      color = Color(0xFFECFDF5),
      topLeft = Offset(w * 0.24f, h * 0.54f),
      size = Size(w * 0.54f, h * 0.10f),
      cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )

    // Graduation cap crown
    val capBase =
      Path().apply {
        moveTo(w * 0.32f, h * 0.31f)
        lineTo(w * 0.68f, h * 0.31f)
        lineTo(w * 0.68f, h * 0.45f)
        quadraticTo(w * 0.50f, h * 0.52f, w * 0.32f, h * 0.45f)
        close()
      }
    drawPath(
      path = capBase,
      brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))),
    )

    // Cap mortarboard
    val board =
      Path().apply {
        moveTo(w * 0.50f, h * 0.09f)
        lineTo(w * 0.87f, h * 0.25f)
        lineTo(w * 0.50f, h * 0.40f)
        lineTo(w * 0.13f, h * 0.25f)
        close()
      }
    drawPath(
      path = board,
      brush = Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF1E293B))),
    )
    drawPath(
      path = board,
      color = Color(0x44FFFFFF),
      style = Stroke(width = 1.5f),
    )

    // Gold button & tassel
    drawCircle(color = Color(0xFFFBBF24), radius = w * 0.03f, center = Offset(w * 0.50f, h * 0.24f))
    drawLine(
      color = Color(0xFFFBBF24),
      start = Offset(w * 0.50f, h * 0.24f),
      end = Offset(w * 0.78f, h * 0.30f),
      strokeWidth = w * 0.025f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color(0xFFFBBF24),
      start = Offset(w * 0.78f, h * 0.30f),
      end = Offset(w * 0.78f, h * 0.63f),
      strokeWidth = w * 0.03f,
      cap = StrokeCap.Round,
    )
    val tassel =
      Path().apply {
        moveTo(w * 0.78f, h * 0.62f)
        lineTo(w * 0.84f, h * 0.74f)
        lineTo(w * 0.72f, h * 0.74f)
        close()
      }
    drawPath(path = tassel, color = Color(0xFFF59E0B))
  }
}

@Composable
fun CrownBadgeIllustration(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val crown =
      Path().apply {
        moveTo(w * 0.10f, h * 0.75f)
        lineTo(w * 0.14f, h * 0.26f)
        lineTo(w * 0.36f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.16f)
        lineTo(w * 0.64f, h * 0.50f)
        lineTo(w * 0.86f, h * 0.26f)
        lineTo(w * 0.90f, h * 0.75f)
        close()
      }
    drawPath(
      path = crown,
      brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B))),
    )
    drawRoundRect(
      color = Color(0xFFD97706),
      topLeft = Offset(w * 0.10f, h * 0.74f),
      size = Size(w * 0.80f, h * 0.14f),
      cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )
    drawCircle(color = Color(0xFFEF4444), radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.60f))
    drawCircle(color = Color(0xFF3B82F6), radius = w * 0.045f, center = Offset(w * 0.28f, h * 0.62f))
    drawCircle(color = Color(0xFF10B981), radius = w * 0.045f, center = Offset(w * 0.72f, h * 0.62f))
  }
}

@Composable
fun TrophyIllustration(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Handles
    drawArc(
      color = Color(0xFFF59E0B),
      startAngle = 90f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(w * 0.10f, h * 0.22f),
      size = Size(w * 0.22f, h * 0.30f),
      style = Stroke(width = w * 0.08f, cap = StrokeCap.Round),
    )
    drawArc(
      color = Color(0xFFF59E0B),
      startAngle = -90f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(w * 0.68f, h * 0.22f),
      size = Size(w * 0.22f, h * 0.30f),
      style = Stroke(width = w * 0.08f, cap = StrokeCap.Round),
    )
    // Cup
    val cup =
      Path().apply {
        moveTo(w * 0.24f, h * 0.14f)
        lineTo(w * 0.76f, h * 0.14f)
        lineTo(w * 0.68f, h * 0.56f)
        quadraticTo(w * 0.50f, h * 0.66f, w * 0.32f, h * 0.56f)
        close()
      }
    drawPath(
      path = cup,
      brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B))),
    )
    // Stem & Base
    drawRect(
      color = Color(0xFFD97706),
      topLeft = Offset(w * 0.43f, h * 0.58f),
      size = Size(w * 0.14f, h * 0.18f),
    )
    drawRoundRect(
      color = Color(0xFFB45309),
      topLeft = Offset(w * 0.26f, h * 0.76f),
      size = Size(w * 0.48f, h * 0.14f),
      cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )
  }
}

@Composable
fun GrowthChartIllustration(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val barColor = Color(0xFF4ADE80)
    val barWidths = w * 0.13f
    val heights = listOf(0.28f, 0.44f, 0.60f, 0.78f)
    heights.forEachIndexed { idx, frac ->
      val left = w * (0.14f + idx * 0.20f)
      val top = h * (0.90f - frac)
      drawRoundRect(
        color = barColor,
        topLeft = Offset(left, top),
        size = Size(barWidths, h * frac),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
      )
    }
    val arrow =
      Path().apply {
        moveTo(w * 0.12f, h * 0.52f)
        lineTo(w * 0.44f, h * 0.34f)
        lineTo(w * 0.64f, h * 0.26f)
        lineTo(w * 0.88f, h * 0.10f)
      }
    drawPath(
      path = arrow,
      color = Color(0xFF16A34A),
      style = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }
}
