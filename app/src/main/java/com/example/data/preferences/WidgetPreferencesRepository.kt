package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FaceitGame
import com.example.data.model.FaceitProfile
import com.example.data.model.WidgetColorConfig
import com.example.data.model.WidgetCustomizationState
import com.example.data.model.WidgetFieldConfig
import com.example.data.model.WidgetSizePreset
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.faceitDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "faceit_widget_prefs"
)

class WidgetPreferencesRepository(private val context: Context) {

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val profileAdapter = moshi.adapter(FaceitProfile::class.java)

  val stateFlow: Flow<WidgetCustomizationState> =
    context.faceitDataStore.data.map { prefs -> mapPreferencesToState(prefs) }

  suspend fun getCurrentState(): WidgetCustomizationState =
    mapPreferencesToState(context.faceitDataStore.data.first())

  suspend fun saveLinkedProfile(nickname: String, game: FaceitGame, profile: FaceitProfile) {
    val profileJson = profileAdapter.toJson(profile)
    context.faceitDataStore.edit { prefs ->
      prefs[KEY_LINKED_NICKNAME] = nickname
      prefs[KEY_SELECTED_GAME] = game.slug
      prefs[KEY_CACHED_PROFILE_JSON] = profileJson
    }
  }

  suspend fun updateCachedProfile(profile: FaceitProfile) {
    val profileJson = profileAdapter.toJson(profile)
    context.faceitDataStore.edit { prefs ->
      prefs[KEY_CACHED_PROFILE_JSON] = profileJson
    }
  }

  suspend fun unlinkAccount() {
    context.faceitDataStore.edit { prefs ->
      prefs.remove(KEY_LINKED_NICKNAME)
      prefs.remove(KEY_CACHED_PROFILE_JSON)
    }
  }

  suspend fun updateSizePreset(preset: WidgetSizePreset) {
    context.faceitDataStore.edit { prefs ->
      prefs[KEY_SIZE_PRESET] = preset.id
    }
  }

  suspend fun updateColorConfig(colors: WidgetColorConfig) {
    context.faceitDataStore.edit { prefs ->
      prefs[KEY_COLOR_PRESET_ID] = colors.presetId
      prefs[KEY_COLOR_BACKGROUND] = colors.backgroundColorArgb
      prefs[KEY_COLOR_ACCENT] = colors.accentColorArgb
      prefs[KEY_COLOR_CHART] = colors.chartColorArgb
      prefs[KEY_COLOR_TEXT] = colors.textColorArgb
      prefs[KEY_COLOR_WIN] = colors.winColorArgb
      prefs[KEY_COLOR_LOSS] = colors.lossColorArgb
      prefs[KEY_COLOR_BADGE] = colors.badgeColorArgb
      prefs[KEY_BACKGROUND_ALPHA] = colors.backgroundAlpha
      prefs[KEY_CORNER_RADIUS_DP] = colors.cornerRadiusDp
      prefs[KEY_SYNC_APP_THEME] = colors.syncAppThemeWithWidget
    }
  }

  suspend fun updateFieldConfig(fields: WidgetFieldConfig) {
    context.faceitDataStore.edit { prefs ->
      prefs[KEY_SHOW_WL] = fields.showWinsLosses
      prefs[KEY_SHOW_KD] = fields.showKdRatio
      prefs[KEY_SHOW_CHART] = fields.showEloChart
      prefs[KEY_SHOW_LEVEL] = fields.showSkillLevel
      prefs[KEY_SHOW_ELO] = fields.showEloValue
      prefs[KEY_SHOW_BOTTOM_BAR] = fields.showBottomAccentBar
      prefs[KEY_SHOW_NICKNAME] = fields.showNickname
      prefs[KEY_SHOW_WIN_RATE] = fields.showWinRate
      prefs[KEY_SHOW_HEADSHOTS] = fields.showHeadshots
      prefs[KEY_SHOW_ELO_DELTA] = fields.showEloDelta
      prefs[KEY_SHOW_STREAK] = fields.showStreak
      prefs[KEY_SHOW_LAST_UPDATED] = fields.showLastUpdated
    }
  }

  suspend fun updateSelectedGame(game: FaceitGame) {
    context.faceitDataStore.edit { prefs ->
      prefs[KEY_SELECTED_GAME] = game.slug
    }
  }

  private fun mapPreferencesToState(prefs: Preferences): WidgetCustomizationState {
    val defaultColors = WidgetColorConfig()
    val defaultFields = WidgetFieldConfig()

    val cachedProfile = prefs[KEY_CACHED_PROFILE_JSON]?.let { json ->
      runCatching { profileAdapter.fromJson(json) }.getOrNull()
    }

    val gameSlug = prefs[KEY_SELECTED_GAME] ?: FaceitGame.CS2.slug
    val game = FaceitGame.entries.firstOrNull { it.slug == gameSlug } ?: FaceitGame.CS2

    return WidgetCustomizationState(
      linkedNickname = prefs[KEY_LINKED_NICKNAME].orEmpty(),
      selectedGame = game,
      sizePreset = WidgetSizePreset.fromId(prefs[KEY_SIZE_PRESET]),
      colors = WidgetColorConfig(
        presetId = prefs[KEY_COLOR_PRESET_ID] ?: defaultColors.presetId,
        backgroundColorArgb = prefs[KEY_COLOR_BACKGROUND] ?: defaultColors.backgroundColorArgb,
        accentColorArgb = prefs[KEY_COLOR_ACCENT] ?: defaultColors.accentColorArgb,
        chartColorArgb = prefs[KEY_COLOR_CHART] ?: defaultColors.chartColorArgb,
        textColorArgb = prefs[KEY_COLOR_TEXT] ?: defaultColors.textColorArgb,
        winColorArgb = prefs[KEY_COLOR_WIN] ?: defaultColors.winColorArgb,
        lossColorArgb = prefs[KEY_COLOR_LOSS] ?: defaultColors.lossColorArgb,
        badgeColorArgb = prefs[KEY_COLOR_BADGE] ?: defaultColors.badgeColorArgb,
        backgroundAlpha = prefs[KEY_BACKGROUND_ALPHA] ?: defaultColors.backgroundAlpha,
        cornerRadiusDp = prefs[KEY_CORNER_RADIUS_DP] ?: defaultColors.cornerRadiusDp,
        syncAppThemeWithWidget = prefs[KEY_SYNC_APP_THEME] ?: defaultColors.syncAppThemeWithWidget,
      ),
      fields = WidgetFieldConfig(
        showWinsLosses = prefs[KEY_SHOW_WL] ?: defaultFields.showWinsLosses,
        showKdRatio = prefs[KEY_SHOW_KD] ?: defaultFields.showKdRatio,
        showEloChart = prefs[KEY_SHOW_CHART] ?: defaultFields.showEloChart,
        showSkillLevel = prefs[KEY_SHOW_LEVEL] ?: defaultFields.showSkillLevel,
        showEloValue = prefs[KEY_SHOW_ELO] ?: defaultFields.showEloValue,
        showBottomAccentBar = prefs[KEY_SHOW_BOTTOM_BAR] ?: defaultFields.showBottomAccentBar,
        showNickname = prefs[KEY_SHOW_NICKNAME] ?: defaultFields.showNickname,
        showWinRate = prefs[KEY_SHOW_WIN_RATE] ?: defaultFields.showWinRate,
        showHeadshots = prefs[KEY_SHOW_HEADSHOTS] ?: defaultFields.showHeadshots,
        showEloDelta = prefs[KEY_SHOW_ELO_DELTA] ?: defaultFields.showEloDelta,
        showStreak = prefs[KEY_SHOW_STREAK] ?: defaultFields.showStreak,
        showLastUpdated = prefs[KEY_SHOW_LAST_UPDATED] ?: defaultFields.showLastUpdated,
      ),
      cachedProfile = cachedProfile,
    )
  }

  companion object {
    private val KEY_LINKED_NICKNAME = stringPreferencesKey("linked_nickname")
    private val KEY_SELECTED_GAME = stringPreferencesKey("selected_game")
    private val KEY_CACHED_PROFILE_JSON = stringPreferencesKey("cached_profile_json")
    private val KEY_SIZE_PRESET = stringPreferencesKey("size_preset")

    private val KEY_COLOR_PRESET_ID = stringPreferencesKey("color_preset_id")
    private val KEY_COLOR_BACKGROUND = intPreferencesKey("color_background")
    private val KEY_COLOR_ACCENT = intPreferencesKey("color_accent")
    private val KEY_COLOR_CHART = intPreferencesKey("color_chart")
    private val KEY_COLOR_TEXT = intPreferencesKey("color_text")
    private val KEY_COLOR_WIN = intPreferencesKey("color_win")
    private val KEY_COLOR_LOSS = intPreferencesKey("color_loss")
    private val KEY_COLOR_BADGE = intPreferencesKey("color_badge")
    private val KEY_BACKGROUND_ALPHA = floatPreferencesKey("background_alpha")
    private val KEY_CORNER_RADIUS_DP = intPreferencesKey("corner_radius_dp")
    private val KEY_SYNC_APP_THEME = booleanPreferencesKey("sync_app_theme")

    private val KEY_SHOW_WL = booleanPreferencesKey("show_wl")
    private val KEY_SHOW_KD = booleanPreferencesKey("show_kd")
    private val KEY_SHOW_CHART = booleanPreferencesKey("show_chart")
    private val KEY_SHOW_LEVEL = booleanPreferencesKey("show_level")
    private val KEY_SHOW_ELO = booleanPreferencesKey("show_elo")
    private val KEY_SHOW_BOTTOM_BAR = booleanPreferencesKey("show_bottom_bar")
    private val KEY_SHOW_NICKNAME = booleanPreferencesKey("show_nickname")
    private val KEY_SHOW_WIN_RATE = booleanPreferencesKey("show_win_rate")
    private val KEY_SHOW_HEADSHOTS = booleanPreferencesKey("show_headshots")
    private val KEY_SHOW_ELO_DELTA = booleanPreferencesKey("show_elo_delta")
    private val KEY_SHOW_STREAK = booleanPreferencesKey("show_streak")
    private val KEY_SHOW_LAST_UPDATED = booleanPreferencesKey("show_last_updated")
  }
}
