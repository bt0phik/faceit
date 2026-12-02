package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.MainActivity

object FaceitWidgetUpdater {

  suspend fun updateAll(context: Context) {
    val widget = FaceitGlanceWidget()
    val manager = GlanceAppWidgetManager(context)
    val glanceIds = manager.getGlanceIds(FaceitGlanceWidget::class.java)
    for (glanceId in glanceIds) {
      updateAppWidgetState(context, glanceId) { prefs ->
        val rev = prefs[FaceitGlanceWidget.KEY_REVISION] ?: 0
        prefs[FaceitGlanceWidget.KEY_REVISION] = rev + 1
      }
      widget.update(context, glanceId)
    }
  }

  fun canRequestPinWidget(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val appWidgetManager = AppWidgetManager.getInstance(context)
    return appWidgetManager.isRequestPinAppWidgetSupported
  }

  fun requestPinWidget(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val appWidgetManager = AppWidgetManager.getInstance(context)
    if (!appWidgetManager.isRequestPinAppWidgetSupported) return false

    val provider = ComponentName(context, FaceitWidgetReceiver::class.java)
    val callbackIntent = Intent(context, MainActivity::class.java)
    val pendingIntent = PendingIntent.getActivity(
      context,
      1001,
      callbackIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    return appWidgetManager.requestPinAppWidget(provider, null, pendingIntent)
  }
}
