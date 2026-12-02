package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.FaceitMainScreen
import com.example.ui.theme.FaceitWidgetTheme
import com.example.ui.viewmodel.FaceitViewModel

class MainActivity : ComponentActivity() {

  private val viewModel: FaceitViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val state by viewModel.customizationState.collectAsStateWithLifecycle()
      val uiStatus by viewModel.uiStatus.collectAsStateWithLifecycle()

      val isLightAppBg = state.colors.syncAppThemeWithWidget &&
        Color(state.colors.backgroundColorArgb).luminance() > 0.45f

      LaunchedEffect(isLightAppBg) {
        val barStyle = if (isLightAppBg) {
          SystemBarStyle.light(
            scrim = android.graphics.Color.TRANSPARENT,
            darkScrim = android.graphics.Color.TRANSPARENT,
          )
        } else {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      FaceitWidgetTheme(colorConfig = state.colors) {
        FaceitMainScreen(
          state = state,
          uiStatus = uiStatus,
          onLinkAccount = viewModel::linkAccount,
          onRefreshStats = viewModel::refreshStats,
          onUnlinkAccount = viewModel::unlinkAccount,
          onSelectGame = viewModel::selectGame,
          onSelectSizePreset = viewModel::selectSizePreset,
          onSelectColorTarget = viewModel::selectColorTarget,
          onApplyColorPreset = viewModel::applyColorPreset,
          onUpdateTargetColor = viewModel::updateTargetColor,
          onUpdateColorConfig = viewModel::updateColors,
          onUpdateFields = viewModel::updateFields,
          onClearMessages = viewModel::clearMessages,
        )
      }
    }
  }
}
