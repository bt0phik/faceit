package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.max
import kotlin.math.min

object WidgetBitmapRenderer {

  fun renderEloChartBitmap(
    widthPx: Int,
    heightPx: Int,
    eloHistory: List<Int>,
    chartColorArgb: Int,
  ): Bitmap {
    val w = widthPx.coerceIn(120, 640)
    val h = heightPx.coerceIn(60, 260)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val points = when {
      eloHistory.size >= 2 -> eloHistory
      eloHistory.size == 1 -> listOf(eloHistory.first() - 15, eloHistory.first(), eloHistory.first() + 12, eloHistory.first())
      else -> listOf(1020, 1045, 1030, 1068, 1042, 1050)
    }

    val minVal = points.minOrNull() ?: 0
    val maxVal = points.maxOrNull() ?: 100
    val range = max(20, maxVal - minVal).toFloat()

    val topPad = h * 0.14f
    val bottomPad = h * 0.12f
    val usableHeight = (h - topPad - bottomPad).coerceAtLeast(10f)
    val stepX = w.toFloat() / (points.size - 1).coerceAtLeast(1)

    val linePath = Path()
    val fillPath = Path()

    points.forEachIndexed { index, value ->
      val x = index * stepX
      val norm = (value - minVal) / range
      val y = topPad + usableHeight * (1f - norm)
      if (index == 0) {
        linePath.moveTo(x, y)
        fillPath.moveTo(x, h.toFloat())
        fillPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
    }
    fillPath.lineTo(w.toFloat(), h.toFloat())
    fillPath.close()

    val r = Color.red(chartColorArgb)
    val g = Color.green(chartColorArgb)
    val b = Color.blue(chartColorArgb)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      shader = LinearGradient(
        0f,
        0f,
        0f,
        h.toFloat(),
        Color.argb(95, r, g, b),
        Color.argb(6, r, g, b),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawPath(fillPath, fillPaint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = max(2.5f, h * 0.032f)
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
      color = Color.argb(230, r, g, b)
    }
    canvas.drawPath(linePath, strokePaint)

    return bitmap
  }

  fun renderSkillLevelBitmap(
    sizePx: Int,
    skillLevel: Int,
    accentColorArgb: Int,
    textColorArgb: Int,
    backgroundColorArgb: Int,
  ): Bitmap {
    val size = sizePx.coerceIn(64, 220)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val clampedLevel = skillLevel.coerceIn(1, 10)
    val cx = size / 2f
    val cy = size / 2f
    val strokeW = size * 0.105f
    val radius = (size / 2f) - strokeW * 0.7f
    val arcBounds = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

    // Subtle dark inner circle
    val innerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      val bgR = (Color.red(backgroundColorArgb) * 0.7f).toInt()
      val bgG = (Color.green(backgroundColorArgb) * 0.7f).toInt()
      val bgB = (Color.blue(backgroundColorArgb) * 0.7f).toInt()
      color = Color.argb(220, bgR, bgG, bgB)
    }
    canvas.drawCircle(cx, cy, radius - strokeW * 0.4f, innerBgPaint)

    // Track ring
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = strokeW
      strokeCap = Paint.Cap.ROUND
      color = Color.argb(
        64,
        Color.red(textColorArgb),
        Color.green(textColorArgb),
        Color.blue(textColorArgb),
      )
    }
    canvas.drawArc(arcBounds, 135f, 270f, false, trackPaint)

    // Active progress arc (1..10 mapped across 270deg gauge like FACEIT level)
    val sweepAngle = (clampedLevel / 10f) * 270f
    val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = strokeW
      strokeCap = Paint.Cap.ROUND
      color = accentColorArgb
    }
    canvas.drawArc(arcBounds, 135f, sweepAngle, false, activePaint)

    // Center level number
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = textColorArgb
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      textSize = size * 0.42f
    }
    val fontMetrics = textPaint.fontMetrics
    val textY = cy - (fontMetrics.ascent + fontMetrics.descent) / 2f
    canvas.drawText(clampedLevel.toString(), cx, textY, textPaint)

    return bitmap
  }

  fun renderBottomAccentBarBitmap(
    widthPx: Int,
    heightPx: Int,
    accentColorArgb: Int,
  ): Bitmap {
    val w = widthPx.coerceIn(100, 640)
    val h = heightPx.coerceIn(4, 24)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val r = Color.red(accentColorArgb)
    val g = Color.green(accentColorArgb)
    val b = Color.blue(accentColorArgb)
    val lighter = Color.argb(
      255,
      min(255, r + 45),
      min(255, g + 45),
      min(255, b + 20),
    )

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        w.toFloat(),
        0f,
        intArrayOf(
          Color.argb(180, r, g, b),
          accentColorArgb,
          lighter,
          Color.argb(140, r, g, b),
        ),
        floatArrayOf(0f, 0.35f, 0.72f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), h / 2f, h / 2f, paint)
    return bitmap
  }
}
