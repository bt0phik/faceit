package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ColorThemePreset
import com.example.data.model.CustomizableColorTarget
import com.example.data.model.FaceitGame
import com.example.data.model.WidgetColorConfig
import com.example.data.model.WidgetCustomizationState
import com.example.data.model.WidgetFieldConfig
import com.example.data.model.WidgetSizePreset
import com.example.data.repository.FaceitRepository
import com.example.widget.FaceitSyncWorker
import com.example.widget.FaceitWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FaceitUiStatus(
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val successMessage: String? = null,
  val selectedColorTarget: CustomizableColorTarget = CustomizableColorTarget.ACCENT,
)

class FaceitViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = FaceitRepository(application.applicationContext)

  val customizationState: StateFlow<WidgetCustomizationState> =
    repository.customizationFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = WidgetCustomizationState(),
    )

  private val _uiStatus = MutableStateFlow(FaceitUiStatus())
  val uiStatus: StateFlow<FaceitUiStatus> = _uiStatus.asStateFlow()

  fun linkAccount(nicknameOrUrl: String, game: FaceitGame) {
    if (nicknameOrUrl.isBlank()) {
      _uiStatus.update { it.copy(errorMessage = "Введите никнейм или ссылку на профиль FACEIT") }
      return
    }
    viewModelScope.launch {
      _uiStatus.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
      val result = repository.linkAndFetchAccount(nicknameOrUrl, game)
      result.fold(
        onSuccess = { profile ->
          FaceitWidgetUpdater.updateAll(getApplication())
          FaceitSyncWorker.schedulePeriodic(getApplication())
          _uiStatus.update {
            it.copy(
              isLoading = false,
              successMessage = "Аккаунт ${profile.nickname} привязан • ${profile.elo} ELO",
            )
          }
        },
        onFailure = { err ->
          _uiStatus.update {
            it.copy(
              isLoading = false,
              errorMessage = err.message ?: "Не удалось загрузить профиль FACEIT",
            )
          }
        },
      )
    }
  }

  fun refreshStats() {
    viewModelScope.launch {
      _uiStatus.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
      val result = repository.refreshLinkedAccount()
      result.fold(
        onSuccess = { profile ->
          FaceitWidgetUpdater.updateAll(getApplication())
          _uiStatus.update {
            it.copy(
              isLoading = false,
              successMessage = "Данные обновлены: ${profile.elo} ELO (Ур. ${profile.skillLevel})",
            )
          }
        },
        onFailure = { err ->
          _uiStatus.update {
            it.copy(
              isLoading = false,
              errorMessage = err.message ?: "Ошибка обновления статистики",
            )
          }
        },
      )
    }
  }

  fun unlinkAccount() {
    viewModelScope.launch {
      repository.unlinkAccount()
      FaceitWidgetUpdater.updateAll(getApplication())
      _uiStatus.update {
        it.copy(errorMessage = null, successMessage = "Аккаунт отвязан")
      }
    }
  }

  fun selectGame(game: FaceitGame) {
    viewModelScope.launch {
      _uiStatus.update { it.copy(isLoading = true, errorMessage = null) }
      val result = repository.changeGame(game)
      FaceitWidgetUpdater.updateAll(getApplication())
      _uiStatus.update {
        it.copy(
          isLoading = false,
          errorMessage = result.exceptionOrNull()?.message,
        )
      }
    }
  }

  fun selectSizePreset(preset: WidgetSizePreset) {
    viewModelScope.launch {
      repository.updateSizePreset(preset)
      FaceitWidgetUpdater.updateAll(getApplication())
    }
  }

  fun selectColorTarget(target: CustomizableColorTarget) {
    _uiStatus.update { it.copy(selectedColorTarget = target) }
  }

  fun applyColorPreset(preset: ColorThemePreset) {
    val current = customizationState.value.colors
    val updated = preset.config.copy(
      backgroundAlpha = current.backgroundAlpha,
      cornerRadiusDp = current.cornerRadiusDp,
      syncAppThemeWithWidget = current.syncAppThemeWithWidget,
    )
    updateColors(updated)
  }

  fun updateTargetColor(argb: Int) {
    val current = customizationState.value.colors
    val target = _uiStatus.value.selectedColorTarget
    val updated = when (target) {
      CustomizableColorTarget.BACKGROUND -> current.copy(presetId = "custom", backgroundColorArgb = argb)
      CustomizableColorTarget.ACCENT -> current.copy(presetId = "custom", accentColorArgb = argb)
      CustomizableColorTarget.CHART -> current.copy(presetId = "custom", chartColorArgb = argb)
      CustomizableColorTarget.TEXT -> current.copy(presetId = "custom", textColorArgb = argb)
      CustomizableColorTarget.WIN -> current.copy(presetId = "custom", winColorArgb = argb)
      CustomizableColorTarget.LOSS -> current.copy(presetId = "custom", lossColorArgb = argb)
      CustomizableColorTarget.BADGE -> current.copy(presetId = "custom", badgeColorArgb = argb)
    }
    updateColors(updated)
  }

  fun updateColors(colors: WidgetColorConfig) {
    viewModelScope.launch {
      repository.updateColors(colors)
      FaceitWidgetUpdater.updateAll(getApplication())
    }
  }

  fun updateFields(fields: WidgetFieldConfig) {
    viewModelScope.launch {
      repository.updateFields(fields)
      FaceitWidgetUpdater.updateAll(getApplication())
    }
  }

  fun clearMessages() {
    _uiStatus.update { it.copy(errorMessage = null, successMessage = null) }
  }
}
