package com.example.data.repository

import android.content.Context
import com.example.data.model.FaceitGame
import com.example.data.model.FaceitProfile
import com.example.data.model.WidgetColorConfig
import com.example.data.model.WidgetCustomizationState
import com.example.data.model.WidgetFieldConfig
import com.example.data.model.WidgetSizePreset
import com.example.data.network.FaceitApiService
import com.example.data.preferences.WidgetPreferencesRepository
import kotlinx.coroutines.flow.Flow

class FaceitRepository(
  private val context: Context,
  private val apiService: FaceitApiService = FaceitApiService(),
  val preferences: WidgetPreferencesRepository = WidgetPreferencesRepository(context),
) {
  val customizationFlow: Flow<WidgetCustomizationState> = preferences.stateFlow

  suspend fun linkAndFetchAccount(nicknameOrUrl: String, game: FaceitGame): Result<FaceitProfile> =
    runCatching {
      val profile = apiService.fetchPlayerProfile(nicknameOrUrl, game)
      preferences.saveLinkedProfile(profile.nickname, game, profile)
      profile
    }

  suspend fun refreshLinkedAccount(): Result<FaceitProfile> =
    runCatching {
      val current = preferences.getCurrentState()
      val nick = current.linkedNickname
      require(nick.isNotBlank()) { "Аккаунт FACEIT не привязан" }
      val profile = apiService.fetchPlayerProfile(nick, current.selectedGame)
      preferences.updateCachedProfile(profile)
      profile
    }

  suspend fun unlinkAccount() {
    preferences.unlinkAccount()
  }

  suspend fun updateSizePreset(preset: WidgetSizePreset) {
    preferences.updateSizePreset(preset)
  }

  suspend fun updateColors(colors: WidgetColorConfig) {
    preferences.updateColorConfig(colors)
  }

  suspend fun updateFields(fields: WidgetFieldConfig) {
    preferences.updateFieldConfig(fields)
  }

  suspend fun changeGame(game: FaceitGame): Result<FaceitProfile?> =
    runCatching {
      preferences.updateSelectedGame(game)
      val current = preferences.getCurrentState()
      if (current.linkedNickname.isNotBlank()) {
        val profile = apiService.fetchPlayerProfile(current.linkedNickname, game)
        preferences.updateCachedProfile(profile)
        profile
      } else {
        null
      }
    }
}
