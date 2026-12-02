package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.FaceitProfile
import com.example.data.model.WidgetCustomizationState
import com.example.data.model.WidgetSizePreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun WidgetLivePreview(
  state: WidgetCustomizationState,
  modifier: Modifier = Modifier,
) {
  val colors = state.colors
  val fields = state.fields
  val profile = state.cachedProfile

  val targetWidth by animateDpAsState(
    targetValue = state.sizePreset.previewWidthDp.dp,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "widgetWidth",
  )
  val targetHeight by animateDpAsState(
    targetValue = state.sizePreset.previewHeightDp.dp,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "widgetHeight",
  )

  val bgColor = Color(colors.backgroundColorArgb).copy(alpha = colors.backgroundAlpha)
  val accentColor = Color(colors.accentColorArgb)
  val chartColor = Color(colors.chartColorArgb)
  val textColor = Color(colors.textColorArgb)
  val winColor = Color(colors.winColorArgb)
  val lossColor = Color(colors.lossColorArgb)
  val badgeColor = Color(colors.badgeColorArgb)
  val cornerShape = RoundedCornerShape(colors.cornerRadiusDp.dp)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(
        Brush.linearGradient(
          colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
          )
        )
      )
      .border(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        shape = RoundedCornerShape(24.dp),
      )
      .padding(vertical = 20.dp, horizontal = 16.dp),
    contentAlignment = Alignment.Center,
  ) {
    val clampedWidth = minOf(targetWidth, maxWidth)

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Предпросмотр (${state.sizePreset.label})",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = state.sizePreset.gridDescription,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      // Actual Home-Screen Widget Card
      Box(
        modifier = Modifier
          .width(clampedWidth)
          .height(targetHeight)
          .clip(cornerShape)
          .background(bgColor)
          .border(
            width = 1.dp,
            color = textColor.copy(alpha = 0.08f),
            shape = cornerShape,
          )
          .animateContentSize()
          .testTag("widget_live_preview_card"),
      ) {
        if (profile == null) {
          UnlinkedWidgetPreviewContent(
            textColor = textColor,
            accentColor = accentColor,
            chartColor = chartColor,
            winColor = winColor,
            lossColor = lossColor,
            badgeColor = badgeColor,
            state = state,
          )
        } else {
          LinkedWidgetPreviewContent(
            profile = profile,
            state = state,
            textColor = textColor,
            accentColor = accentColor,
            chartColor = chartColor,
            winColor = winColor,
            lossColor = lossColor,
            badgeColor = badgeColor,
          )
        }

        // Bottom glowing gradient accent bar
        if (fields.showBottomAccentBar) {
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .fillMaxWidth()
              .padding(horizontal = 12.dp)
              .height(4.dp)
              .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
              .background(
                Brush.horizontalGradient(
                  colors = listOf(
                    accentColor.copy(alpha = 0.75f),
                    accentColor,
                    lerp(accentColor, Color.White, 0.3f),
                    accentColor.copy(alpha = 0.65f),
                  )
                )
              ),
          )
        }
      }
    }
  }
}

@Composable
private fun LinkedWidgetPreviewContent(
  profile: FaceitProfile,
  state: WidgetCustomizationState,
  textColor: Color,
  accentColor: Color,
  chartColor: Color,
  winColor: Color,
  lossColor: Color,
  badgeColor: Color,
) {
  val fields = state.fields
  val isCompact = state.sizePreset == WidgetSizePreset.COMPACT

  Box(modifier = Modifier.fillMaxSize()) {
    // Background ELO area sparkline
    if (fields.showEloChart) {
      EloSparklineCanvas(
        eloHistory = profile.eloHistory,
        chartColor = chartColor,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(if (state.sizePreset == WidgetSizePreset.LARGE) 120.dp else 88.dp)
          .padding(bottom = if (fields.showBottomAccentBar) 4.dp else 0.dp),
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(
          horizontal = if (isCompact) 14.dp else 18.dp,
          vertical = if (isCompact) 13.dp else 15.dp,
        ),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Optional Nickname & Avatar header
      Column {
        if (fields.showNickname) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (profile.avatarUrl.isNotBlank()) {
              AsyncImage(
                model = profile.avatarUrl,
                contentDescription = "Аватар ${profile.nickname}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(20.dp)
                  .clip(CircleShape)
                  .border(1.dp, accentColor, CircleShape),
              )
            }
            Text(
              text = profile.nickname,
              color = textColor,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = profile.game.uppercase(),
              color = accentColor,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
        }

        // Top section: W/L left + K/D pill right
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          if (fields.showWinsLosses) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              WinLossRow(
                badgeLetter = "W",
                count = profile.wins,
                color = winColor,
              )
              WinLossRow(
                badgeLetter = "L",
                count = profile.losses,
                color = lossColor,
              )
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }

          Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            if (fields.showKdRatio) {
              KdBadgePill(
                kdRatio = profile.kdRatio,
                badgeColor = badgeColor,
                textColor = textColor,
              )
            }

            if (fields.showWinRate || fields.showHeadshots || fields.showStreak) {
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (fields.showWinRate) {
                  MiniMetricChip(
                    text = "WR ${profile.winRatePercent}%",
                    badgeColor = badgeColor,
                    textColor = textColor,
                  )
                }
                if (fields.showHeadshots) {
                  MiniMetricChip(
                    text = "HS ${profile.headshotPercent}%",
                    badgeColor = badgeColor,
                    textColor = textColor,
                  )
                }
                if (fields.showStreak && profile.currentStreak != 0) {
                  val streakStr =
                    if (profile.currentStreak > 0) "${profile.currentStreak}W" else "${-profile.currentStreak}L"
                  MiniMetricChip(
                    text = streakStr,
                    badgeColor = badgeColor,
                    textColor = if (profile.currentStreak > 0) winColor else lossColor,
                  )
                }
              }
            }
          }
        }
      }

      // Bottom section: Skill Level left + ELO right
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        if (fields.showSkillLevel) {
          SkillLevelGauge(
            skillLevel = profile.skillLevel,
            accentColor = accentColor,
            textColor = textColor,
            bgColor = Color(state.colors.backgroundColorArgb),
            modifier = Modifier.size(if (isCompact) 48.dp else 54.dp),
          )
        } else {
          Spacer(modifier = Modifier.width(1.dp))
        }

        Column(horizontalAlignment = Alignment.End) {
          if (fields.showEloDelta && profile.lastEloDelta != 0) {
            val deltaText =
              if (profile.lastEloDelta > 0) "+${profile.lastEloDelta}" else profile.lastEloDelta.toString()
            Text(
              text = deltaText,
              color = if (profile.lastEloDelta > 0) winColor else lossColor,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
            )
          }
          if (fields.showEloValue) {
            Text(
              text = profile.elo.toString(),
              color = textColor,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = if (isCompact) 30.sp else 34.sp,
              lineHeight = 32.sp,
            )
          }
          if (fields.showLastUpdated) {
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault())
              .format(Date(profile.lastUpdatedMillis))
            Text(
              text = "обн. $timeStr",
              color = textColor.copy(alpha = 0.55f),
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun UnlinkedWidgetPreviewContent(
  textColor: Color,
  accentColor: Color,
  chartColor: Color,
  winColor: Color,
  lossColor: Color,
  badgeColor: Color,
  state: WidgetCustomizationState,
) {
  val fields = state.fields
  Box(modifier = Modifier.fillMaxSize()) {
    if (fields.showEloChart) {
      EloSparklineCanvas(
        eloHistory = listOf(1000, 1025, 1012, 1040, 1030, 1050),
        chartColor = chartColor.copy(alpha = 0.45f),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(74.dp),
      )
    }
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (fields.showWinsLosses) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            WinLossRow(badgeLetter = "W", count = null, color = winColor.copy(alpha = 0.65f))
            WinLossRow(badgeLetter = "L", count = null, color = lossColor.copy(alpha = 0.65f))
          }
        }
        if (fields.showKdRatio) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(7.dp))
              .background(badgeColor)
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = "—,—",
              color = textColor.copy(alpha = 0.7f),
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Link,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Привяжите FACEIT аккаунт",
          color = textColor.copy(alpha = 0.9f),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        if (fields.showSkillLevel) {
          SkillLevelGauge(
            skillLevel = 4,
            accentColor = accentColor.copy(alpha = 0.55f),
            textColor = textColor.copy(alpha = 0.55f),
            bgColor = Color(state.colors.backgroundColorArgb),
            modifier = Modifier.size(40.dp),
            labelOverride = "?",
          )
        }
        if (fields.showEloValue) {
          Text(
            text = "— ELO",
            color = textColor.copy(alpha = 0.65f),
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun WinLossRow(
  badgeLetter: String,
  count: Int?,
  color: Color,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(20.dp)
        .clip(RoundedCornerShape(5.dp))
        .background(color),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = badgeLetter,
        color = Color.Black,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
      )
    }
    Spacer(modifier = Modifier.width(7.dp))
    Text(
      text = count?.toString() ?: "—",
      color = color,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 16.sp,
    )
  }
}

@Composable
private fun KdBadgePill(
  kdRatio: Double,
  badgeColor: Color,
  textColor: Color,
) {
  val formatted = String.format(Locale.US, "%.2f", kdRatio).replace('.', ',')
  val progressFraction = ((kdRatio - 0.5) / 1.5).coerceIn(0.15, 1.0).toFloat()
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(badgeColor),
  ) {
    Text(
      text = formatted,
      color = textColor,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 14.sp,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
    Box(
      modifier = Modifier
        .width(56.dp)
        .height(3.dp)
        .background(textColor.copy(alpha = 0.22f)),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(progressFraction)
          .height(3.dp)
          .background(textColor),
      )
    }
  }
}

@Composable
private fun MiniMetricChip(
  text: String,
  badgeColor: Color,
  textColor: Color,
) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(badgeColor.copy(alpha = 0.85f))
      .padding(horizontal = 6.dp, vertical = 2.dp),
  ) {
    Text(
      text = text,
      color = textColor,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 10.sp,
    )
  }
}

@Composable
fun EloSparklineCanvas(
  eloHistory: List<Int>,
  chartColor: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val points = when {
      eloHistory.size >= 2 -> eloHistory
      eloHistory.size == 1 -> listOf(eloHistory.first() - 10, eloHistory.first(), eloHistory.first() + 8, eloHistory.first())
      else -> return@Canvas
    }
    val minVal = points.minOrNull() ?: 0
    val maxVal = points.maxOrNull() ?: 100
    val range = max(20, maxVal - minVal).toFloat()

    val topPad = size.height * 0.14f
    val bottomPad = size.height * 0.12f
    val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(8f)
    val stepX = size.width / (points.size - 1).coerceAtLeast(1)

    val linePath = Path()
    val fillPath = Path()

    points.forEachIndexed { index, value ->
      val x = index * stepX
      val norm = (value - minVal) / range
      val y = topPad + usableHeight * (1f - norm)
      if (index == 0) {
        linePath.moveTo(x, y)
        fillPath.moveTo(x, size.height)
        fillPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
    }
    fillPath.lineTo(size.width, size.height)
    fillPath.close()

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        colors = listOf(
          chartColor.copy(alpha = 0.36f),
          chartColor.copy(alpha = 0.03f),
        )
      ),
    )

    drawPath(
      path = linePath,
      color = chartColor.copy(alpha = 0.90f),
      style = Stroke(
        width = 2.dp.toPx(),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )
  }
}

@Composable
fun SkillLevelGauge(
  skillLevel: Int,
  accentColor: Color,
  textColor: Color,
  bgColor: Color,
  modifier: Modifier = Modifier,
  labelOverride: String? = null,
) {
  val clamped = skillLevel.coerceIn(1, 10)
  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeW = size.minDimension * 0.11f
      val radius = (size.minDimension - strokeW) / 2f
      val topLeft = Offset(strokeW / 2f, strokeW / 2f)
      val arcSize = Size(radius * 2f, radius * 2f)

      drawCircle(
        color = lerp(bgColor, Color.Black, 0.35f).copy(alpha = 0.85f),
        radius = radius - strokeW * 0.25f,
      )
      drawArc(
        color = textColor.copy(alpha = 0.22f),
        startAngle = 135f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeW, cap = StrokeCap.Round),
      )
      drawArc(
        color = accentColor,
        startAngle = 135f,
        sweepAngle = (clamped / 10f) * 270f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeW, cap = StrokeCap.Round),
      )
    }
    Text(
      text = labelOverride ?: clamped.toString(),
      color = textColor,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 18.sp,
    )
  }
}
