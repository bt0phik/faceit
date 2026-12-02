package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.model.FaceitProfile
import com.example.data.model.WidgetCustomizationState
import com.example.data.model.WidgetSizePreset
import com.example.data.preferences.WidgetPreferencesRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FaceitWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = FaceitGlanceWidget()

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    FaceitSyncWorker.schedulePeriodic(context)
  }

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    FaceitSyncWorker.cancelPeriodic(context)
  }
}

class RefreshWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    FaceitSyncWorker.enqueueImmediate(context)
  }
}

class FaceitGlanceWidget : GlanceAppWidget() {

  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val prefsRepo = WidgetPreferencesRepository(context)
    val state = prefsRepo.getCurrentState()
    val profile = state.cachedProfile
    val colors = state.colors

    // Decode/render bitmaps once per update outside provideContent to respect Glance bitmap memory limits
    val chartBitmap = if (profile != null && state.fields.showEloChart) {
      WidgetBitmapRenderer.renderEloChartBitmap(
        widthPx = 360,
        heightPx = 120,
        eloHistory = profile.eloHistory,
        chartColorArgb = colors.chartColorArgb,
      )
    } else null

    val levelBitmap = if (profile != null && state.fields.showSkillLevel) {
      WidgetBitmapRenderer.renderSkillLevelBitmap(
        sizePx = 120,
        skillLevel = profile.skillLevel,
        accentColorArgb = colors.accentColorArgb,
        textColorArgb = colors.textColorArgb,
        backgroundColorArgb = colors.backgroundColorArgb,
      )
    } else null

    val bottomBarBitmap = if (state.fields.showBottomAccentBar) {
      WidgetBitmapRenderer.renderBottomAccentBarBitmap(
        widthPx = 360,
        heightPx = 10,
        accentColorArgb = colors.accentColorArgb,
      )
    } else null

    provideContent {
      // Observe revision key so Glance recomposes reliably on updateAppWidgetState
      @Suppress("UNUSED_VARIABLE")
      val revision = currentState<Preferences>()[KEY_REVISION] ?: 0
      val widgetSize = LocalSize.current

      WidgetRootContent(
        state = state,
        profile = profile,
        widgetSize = widgetSize,
        chartBitmap = chartBitmap,
        levelBitmap = levelBitmap,
        bottomBarBitmap = bottomBarBitmap,
      )
    }
  }

  override fun onCompositionError(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
    throwable: Throwable,
  ) {
    val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "FACEIT Widget: нажмите для настройки")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  @Composable
  private fun WidgetRootContent(
    state: WidgetCustomizationState,
    profile: FaceitProfile?,
    widgetSize: DpSize,
    chartBitmap: android.graphics.Bitmap?,
    levelBitmap: android.graphics.Bitmap?,
    bottomBarBitmap: android.graphics.Bitmap?,
  ) {
    val colors = state.colors
    val fields = state.fields
    val bgColor = Color(colors.backgroundColorArgb).copy(alpha = colors.backgroundAlpha)
    val accentColor = Color(colors.accentColorArgb)
    val textColor = Color(colors.textColorArgb)
    val winColor = Color(colors.winColorArgb)
    val lossColor = Color(colors.lossColorArgb)
    val badgeColor = Color(colors.badgeColorArgb)
    val cornerRadius = colors.cornerRadiusDp.dp

    val isWideOrLarge =
      widgetSize.width >= 240.dp || state.sizePreset != WidgetSizePreset.COMPACT

    Box(
      modifier = GlanceModifier
        .fillMaxSize()
        .background(bgColor)
        .cornerRadius(cornerRadius)
        .clickable(actionStartActivity<MainActivity>()),
      contentAlignment = Alignment.BottomCenter,
    ) {
      if (profile == null) {
        EmptyWidgetContent(
          textColor = textColor,
          accentColor = accentColor,
          badgeColor = badgeColor,
        )
      } else {
        // Background ELO chart anchored behind the lower half
        if (fields.showEloChart && chartBitmap != null) {
          Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Bottom,
          ) {
            Image(
              provider = ImageProvider(chartBitmap),
              contentDescription = "График ELO",
              contentScale = ContentScale.FillBounds,
              modifier = GlanceModifier
                .fillMaxWidth()
                .height(if (widgetSize.height >= 200.dp) 104.dp else 78.dp),
            )
            if (fields.showBottomAccentBar) {
              Spacer(modifier = GlanceModifier.height(4.dp))
            }
          }
        }

        // Foreground metrics
        Column(
          modifier = GlanceModifier
            .fillMaxSize()
            .padding(
              horizontal = if (isWideOrLarge) 14.dp else 12.dp,
              vertical = if (isWideOrLarge) 12.dp else 10.dp,
            ),
          verticalAlignment = Alignment.Top,
        ) {
          // Optional nickname header
          if (fields.showNickname) {
            Row(
              modifier = GlanceModifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = profile.nickname,
                style = TextStyle(
                  color = ColorProvider(textColor),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
              )
              Spacer(modifier = GlanceModifier.defaultWeight())
              Text(
                text = "↻",
                style = TextStyle(
                  color = ColorProvider(accentColor),
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier
                  .padding(horizontal = 4.dp)
                  .clickable(actionRunCallback<RefreshWidgetAction>()),
              )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
          }

          // Top row: W/L badges on left, K/D pill (+ optional extra pills) on right
          Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
          ) {
            if (fields.showWinsLosses) {
              Column(verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = GlanceModifier
                      .size(18.dp)
                      .background(winColor)
                      .cornerRadius(5.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "W",
                      style = TextStyle(
                        color = ColorProvider(Color.Black),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                      ),
                    )
                  }
                  Spacer(modifier = GlanceModifier.width(6.dp))
                  Text(
                    text = profile.wins.toString(),
                    style = TextStyle(
                      color = ColorProvider(winColor),
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                  )
                }
                Spacer(modifier = GlanceModifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = GlanceModifier
                      .size(18.dp)
                      .background(lossColor)
                      .cornerRadius(5.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "L",
                      style = TextStyle(
                        color = ColorProvider(Color.Black),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                      ),
                    )
                  }
                  Spacer(modifier = GlanceModifier.width(6.dp))
                  Text(
                    text = profile.losses.toString(),
                    style = TextStyle(
                      color = ColorProvider(lossColor),
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                  )
                }
              }
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Column(horizontalAlignment = Alignment.End) {
              if (fields.showKdRatio) {
                Column(
                  modifier = GlanceModifier
                    .background(badgeColor)
                    .cornerRadius(7.dp)
                    .clickable(actionRunCallback<RefreshWidgetAction>()),
                  horizontalAlignment = Alignment.Start,
                ) {
                  Text(
                    text = String.format(Locale.US, "%.2f", profile.kdRatio).replace('.', ','),
                    style = TextStyle(
                      color = ColorProvider(textColor),
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                    modifier = GlanceModifier.padding(horizontal = 9.dp, vertical = 5.dp),
                  )
                  Row(modifier = GlanceModifier.width(52.dp).height(3.dp)) {
                    Box(
                      modifier = GlanceModifier
                        .width(28.dp)
                        .height(3.dp)
                        .background(textColor),
                    ) {}
                    Box(
                      modifier = GlanceModifier
                        .width(24.dp)
                        .height(3.dp)
                        .background(textColor.copy(alpha = 0.25f)),
                    ) {}
                  }
                }
              }

              if (fields.showWinRate || fields.showHeadshots || fields.showStreak) {
                Spacer(modifier = GlanceModifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (fields.showWinRate) {
                    StatChip(
                      label = "WR ${profile.winRatePercent}%",
                      badgeColor = badgeColor,
                      textColor = textColor,
                    )
                  }
                  if (fields.showHeadshots) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    StatChip(
                      label = "HS ${profile.headshotPercent}%",
                      badgeColor = badgeColor,
                      textColor = textColor,
                    )
                  }
                  if (fields.showStreak && profile.currentStreak != 0) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    val streakText = if (profile.currentStreak > 0) "${profile.currentStreak}W" else "${-profile.currentStreak}L"
                    StatChip(
                      label = streakText,
                      badgeColor = badgeColor,
                      textColor = if (profile.currentStreak > 0) winColor else lossColor,
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = GlanceModifier.defaultWeight())

          // Bottom row: Skill Level gauge on left, ELO (and optional delta/sync time) on right
          Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
          ) {
            if (fields.showSkillLevel && levelBitmap != null) {
              Image(
                provider = ImageProvider(levelBitmap),
                contentDescription = "Уровень FACEIT ${profile.skillLevel}",
                modifier = GlanceModifier.size(if (isWideOrLarge) 48.dp else 44.dp),
              )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Column(horizontalAlignment = Alignment.End) {
              if (fields.showEloDelta && profile.lastEloDelta != 0) {
                val deltaText = if (profile.lastEloDelta > 0) "+${profile.lastEloDelta}" else profile.lastEloDelta.toString()
                Text(
                  text = deltaText,
                  style = TextStyle(
                    color = ColorProvider(if (profile.lastEloDelta > 0) winColor else lossColor),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                )
              }
              if (fields.showEloValue) {
                Text(
                  text = profile.elo.toString(),
                  style = TextStyle(
                    color = ColorProvider(textColor),
                    fontSize = if (isWideOrLarge) 30.sp else 26.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                )
              }
              if (fields.showLastUpdated) {
                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault())
                  .format(Date(profile.lastUpdatedMillis))
                Text(
                  text = timeStr,
                  style = TextStyle(
                    color = ColorProvider(textColor.copy(alpha = 0.6f)),
                    fontSize = 10.sp,
                  ),
                )
              }
            }
          }
        }
      }

      // Bottom glowing gradient accent stripe
      if (fields.showBottomAccentBar && bottomBarBitmap != null) {
        Image(
          provider = ImageProvider(bottomBarBitmap),
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier = GlanceModifier
            .fillMaxWidth()
            .height(4.dp)
            .padding(horizontal = 10.dp),
        )
      }
    }
  }

  @Composable
  private fun StatChip(
    label: String,
    badgeColor: Color,
    textColor: Color,
  ) {
    Box(
      modifier = GlanceModifier
        .background(badgeColor)
        .cornerRadius(6.dp)
        .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
      Text(
        text = label,
        style = TextStyle(
          color = ColorProvider(textColor),
          fontSize = 10.sp,
          fontWeight = FontWeight.Medium,
        ),
      )
    }
  }

  @Composable
  private fun EmptyWidgetContent(
    textColor: Color,
    accentColor: Color,
    badgeColor: Color,
  ) {
    Column(
      modifier = GlanceModifier
        .fillMaxSize()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = GlanceModifier
          .background(accentColor)
          .cornerRadius(8.dp)
          .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        Text(
          text = "FACEIT",
          style = TextStyle(
            color = ColorProvider(Color.Black),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
      }
      Spacer(modifier = GlanceModifier.height(8.dp))
      Text(
        text = "Привяжите аккаунт",
        style = TextStyle(
          color = ColorProvider(textColor),
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
        ),
      )
      Spacer(modifier = GlanceModifier.height(4.dp))
      Box(
        modifier = GlanceModifier
          .background(badgeColor)
          .cornerRadius(6.dp)
          .padding(horizontal = 8.dp, vertical = 3.dp),
      ) {
        Text(
          text = "Нажмите для входа",
          style = TextStyle(
            color = ColorProvider(textColor.copy(alpha = 0.8f)),
            fontSize = 11.sp,
          ),
        )
      }
    }
  }

  companion object {
    val KEY_REVISION = intPreferencesKey("widget_revision")
    private val RESPONSIVE_BUCKETS = setOf(
      DpSize(120.dp, 120.dp),
      DpSize(240.dp, 120.dp),
      DpSize(240.dp, 220.dp),
    )
  }
}
