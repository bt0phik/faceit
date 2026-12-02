package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.data.model.WidgetColorConfig

fun Color.contrastContentColor(): Color =
  if (luminance() > 0.45f) Color(0xFF101114) else Color(0xFFFFFFFF)

fun buildDynamicAppColorScheme(colorConfig: WidgetColorConfig): ColorScheme {
  if (!colorConfig.syncAppThemeWithWidget) {
    return darkColorScheme(
      primary = Color(0xFFFFB800),
      onPrimary = Color(0xFF101114),
      primaryContainer = Color(0xFF332600),
      onPrimaryContainer = Color(0xFFFFE082),
      secondary = Color(0xFF5CE642),
      onSecondary = Color(0xFF0A1F06),
      tertiary = Color(0xFFFF5500),
      background = Color(0xFF0E0F12),
      onBackground = Color(0xFFF5F6FA),
      surface = Color(0xFF16181D),
      onSurface = Color(0xFFF5F6FA),
      surfaceVariant = Color(0xFF23262E),
      onSurfaceVariant = Color(0xFFB4B9C7),
      outline = Color(0xFF353945),
      error = Color(0xFFFF3B30),
    )
  }

  val baseBg = Color(colorConfig.backgroundColorArgb)
  val accent = Color(colorConfig.accentColorArgb)
  val chart = Color(colorConfig.chartColorArgb)
  val text = Color(colorConfig.textColorArgb)
  val badge = Color(colorConfig.badgeColorArgb)
  val win = Color(colorConfig.winColorArgb)
  val loss = Color(colorConfig.lossColorArgb)

  val isLightBg = baseBg.luminance() > 0.45f
  val scaffoldBg = if (isLightBg) {
    lerp(baseBg, Color(0xFFE8ECF2), 0.18f)
  } else {
    lerp(baseBg, Color.Black, 0.25f)
  }
  val surfaceCard = if (isLightBg) {
    lerp(baseBg, Color.White, 0.55f)
  } else {
    lerp(baseBg, Color.White, 0.06f)
  }
  val surfaceVariant = lerp(badge, surfaceCard, 0.35f)
  val onSurfaceColor = if (
    (isLightBg && text.luminance() > 0.6f) || (!isLightBg && text.luminance() < 0.3f)
  ) {
    baseBg.contrastContentColor()
  } else {
    text
  }
  val onSurfaceMuted = onSurfaceColor.copy(alpha = 0.70f)
  val primaryContainer = lerp(surfaceCard, accent, 0.22f)
  val outline = onSurfaceColor.copy(alpha = 0.16f)

  return if (isLightBg) {
    lightColorScheme(
      primary = accent,
      onPrimary = accent.contrastContentColor(),
      primaryContainer = primaryContainer,
      onPrimaryContainer = onSurfaceColor,
      secondary = win,
      onSecondary = win.contrastContentColor(),
      tertiary = chart,
      onTertiary = chart.contrastContentColor(),
      background = scaffoldBg,
      onBackground = onSurfaceColor,
      surface = surfaceCard,
      onSurface = onSurfaceColor,
      surfaceVariant = surfaceVariant,
      onSurfaceVariant = onSurfaceMuted,
      surfaceContainerLow = surfaceCard,
      surfaceContainer = surfaceVariant,
      surfaceContainerHigh = lerp(surfaceVariant, accent, 0.08f),
      outline = outline,
      error = loss,
      onError = loss.contrastContentColor(),
    )
  } else {
    darkColorScheme(
      primary = accent,
      onPrimary = accent.contrastContentColor(),
      primaryContainer = primaryContainer,
      onPrimaryContainer = onSurfaceColor,
      secondary = win,
      onSecondary = win.contrastContentColor(),
      tertiary = chart,
      onTertiary = chart.contrastContentColor(),
      background = scaffoldBg,
      onBackground = onSurfaceColor,
      surface = surfaceCard,
      onSurface = onSurfaceColor,
      surfaceVariant = surfaceVariant,
      onSurfaceVariant = onSurfaceMuted,
      surfaceContainerLow = surfaceCard,
      surfaceContainer = surfaceVariant,
      surfaceContainerHigh = lerp(surfaceVariant, accent, 0.08f),
      outline = outline,
      error = loss,
      onError = loss.contrastContentColor(),
    )
  }
}

@Composable
fun FaceitWidgetTheme(
  colorConfig: WidgetColorConfig = WidgetColorConfig(),
  content: @Composable () -> Unit,
) {
  val colorScheme = buildDynamicAppColorScheme(colorConfig)
  MaterialTheme(
    colorScheme = colorScheme,
    typography = FaceitTypography,
    content = content,
  )
}
