package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.squareup.moshi.JsonClass

enum class FaceitGame(val slug: String, val label: String) {
  CS2("cs2", "CS2"),
  CSGO("csgo", "CS:GO"),
  DOTA2("dota2", "Dota 2"),
}

enum class WidgetSizePreset(
  val id: String,
  val label: String,
  val gridDescription: String,
  val previewWidthDp: Int,
  val previewHeightDp: Int,
) {
  COMPACT("compact", "2×2", "Компактный", 196, 196),
  WIDE("wide", "4×2", "Широкий", 328, 172),
  LARGE("large", "4×3", "Подробный", 328, 256);

  companion object {
    fun fromId(id: String?): WidgetSizePreset =
      entries.firstOrNull { it.id == id } ?: COMPACT
  }
}

@JsonClass(generateAdapter = true)
data class FaceitProfile(
  val playerId: String,
  val nickname: String,
  val avatarUrl: String = "",
  val country: String = "",
  val game: String = FaceitGame.CS2.slug,
  val elo: Int,
  val skillLevel: Int,
  val wins: Int,
  val losses: Int,
  val kdRatio: Double,
  val winRatePercent: Int,
  val headshotPercent: Int,
  val avgKills: Double = 0.0,
  val eloHistory: List<Int> = emptyList(),
  val lastEloDelta: Int = 0,
  val currentStreak: Int = 0,
  val region: String = "EU",
  val lastUpdatedMillis: Long = System.currentTimeMillis(),
)

data class WidgetColorConfig(
  val presetId: String = "obsidian_gold",
  val backgroundColorArgb: Int = Color(0xFF141416).toArgb(),
  val accentColorArgb: Int = Color(0xFFFFB800).toArgb(),
  val chartColorArgb: Int = Color(0xFFFFA000).toArgb(),
  val textColorArgb: Int = Color(0xFFFFFFFF).toArgb(),
  val winColorArgb: Int = Color(0xFF5CE642).toArgb(),
  val lossColorArgb: Int = Color(0xFFFF3B30).toArgb(),
  val badgeColorArgb: Int = Color(0xFF3A3A3D).toArgb(),
  val backgroundAlpha: Float = 0.96f,
  val cornerRadiusDp: Int = 26,
  val syncAppThemeWithWidget: Boolean = true,
)

data class ColorThemePreset(
  val id: String,
  val name: String,
  val config: WidgetColorConfig,
)

object WidgetColorPresets {
  val all: List<ColorThemePreset> =
    listOf(
      ColorThemePreset(
        id = "obsidian_gold",
        name = "Obsidian Gold",
        config =
          WidgetColorConfig(
            presetId = "obsidian_gold",
            backgroundColorArgb = Color(0xFF141416).toArgb(),
            accentColorArgb = Color(0xFFFFB800).toArgb(),
            chartColorArgb = Color(0xFFC88A1E).toArgb(),
            textColorArgb = Color(0xFFFFFFFF).toArgb(),
            winColorArgb = Color(0xFF5CE642).toArgb(),
            lossColorArgb = Color(0xFFFF3B30).toArgb(),
            badgeColorArgb = Color(0xFF3A3A3D).toArgb(),
          ),
      ),
      ColorThemePreset(
        id = "faceit_orange",
        name = "FACEIT Pro",
        config =
          WidgetColorConfig(
            presetId = "faceit_orange",
            backgroundColorArgb = Color(0xFF121318).toArgb(),
            accentColorArgb = Color(0xFFFF5500).toArgb(),
            chartColorArgb = Color(0xFFFF6E24).toArgb(),
            textColorArgb = Color(0xFFFFFFFF).toArgb(),
            winColorArgb = Color(0xFF4ADE80).toArgb(),
            lossColorArgb = Color(0xFFFF453A).toArgb(),
            badgeColorArgb = Color(0xFF282B36).toArgb(),
          ),
      ),
      ColorThemePreset(
        id = "cyber_emerald",
        name = "Cyber Mint",
        config =
          WidgetColorConfig(
            presetId = "cyber_emerald",
            backgroundColorArgb = Color(0xFF0D1614).toArgb(),
            accentColorArgb = Color(0xFF00E676).toArgb(),
            chartColorArgb = Color(0xFF00C853).toArgb(),
            textColorArgb = Color(0xFFF0FDF4).toArgb(),
            winColorArgb = Color(0xFF34D399).toArgb(),
            lossColorArgb = Color(0xFFFB7185).toArgb(),
            badgeColorArgb = Color(0xFF1B2E29).toArgb(),
          ),
      ),
      ColorThemePreset(
        id = "crimson_pulse",
        name = "Crimson",
        config =
          WidgetColorConfig(
            presetId = "crimson_pulse",
            backgroundColorArgb = Color(0xFF180E12).toArgb(),
            accentColorArgb = Color(0xFFFF3355).toArgb(),
            chartColorArgb = Color(0xFFE11D48).toArgb(),
            textColorArgb = Color(0xFFFFF1F2).toArgb(),
            winColorArgb = Color(0xFF4ADE80).toArgb(),
            lossColorArgb = Color(0xFFFF4D6D).toArgb(),
            badgeColorArgb = Color(0xFF321B23).toArgb(),
          ),
      ),
      ColorThemePreset(
        id = "ice_cobalt",
        name = "Ice Cobalt",
        config =
          WidgetColorConfig(
            presetId = "ice_cobalt",
            backgroundColorArgb = Color(0xFF0E1420).toArgb(),
            accentColorArgb = Color(0xFF38BDF8).toArgb(),
            chartColorArgb = Color(0xFF0EA5E9).toArgb(),
            textColorArgb = Color(0xFFF0F9FF).toArgb(),
            winColorArgb = Color(0xFF4ADE80).toArgb(),
            lossColorArgb = Color(0xFFF43F5E).toArgb(),
            badgeColorArgb = Color(0xFF1E293B).toArgb(),
          ),
      ),
      ColorThemePreset(
        id = "violet_neon",
        name = "Ultraviolet",
        config =
          WidgetColorConfig(
            presetId = "violet_neon",
            backgroundColorArgb = Color(0xFF14101F).toArgb(),
            accentColorArgb = Color(0xFFA855F7).toArgb(),
            chartColorArgb = Color(0xFF9333EA).toArgb(),
            textColorArgb = Color(0xFFFAF5FF).toArgb(),
            winColorArgb = Color(0xFF34D399).toArgb(),
            lossColorArgb = Color(0xFFFB7185).toArgb(),
            badgeColorArgb = Color(0xFF271F3D).toArgb(),
          ),
      ),
      ColorThemePreset(
        id = "arctic_light",
        name = "Arctic Light",
        config =
          WidgetColorConfig(
            presetId = "arctic_light",
            backgroundColorArgb = Color(0xFFF4F5F8).toArgb(),
            accentColorArgb = Color(0xFFFF5500).toArgb(),
            chartColorArgb = Color(0xFFFF6D1F).toArgb(),
            textColorArgb = Color(0xFF121318).toArgb(),
            winColorArgb = Color(0xFF16A34A).toArgb(),
            lossColorArgb = Color(0xFFDC2626).toArgb(),
            badgeColorArgb = Color(0xFFE2E5EC).toArgb(),
          ),
      ),
    )
}

data class WidgetFieldConfig(
  val showWinsLosses: Boolean = true,
  val showKdRatio: Boolean = true,
  val showEloChart: Boolean = true,
  val showSkillLevel: Boolean = true,
  val showEloValue: Boolean = true,
  val showBottomAccentBar: Boolean = true,
  val showNickname: Boolean = false,
  val showWinRate: Boolean = false,
  val showHeadshots: Boolean = false,
  val showEloDelta: Boolean = false,
  val showStreak: Boolean = false,
  val showLastUpdated: Boolean = false,
)

data class WidgetCustomizationState(
  val linkedNickname: String = "",
  val selectedGame: FaceitGame = FaceitGame.CS2,
  val sizePreset: WidgetSizePreset = WidgetSizePreset.COMPACT,
  val colors: WidgetColorConfig = WidgetColorConfig(),
  val fields: WidgetFieldConfig = WidgetFieldConfig(),
  val cachedProfile: FaceitProfile? = null,
)

enum class CustomizableColorTarget(val label: String) {
  BACKGROUND("Фон виджета"),
  ACCENT("Основной акцент"),
  CHART("График ELO"),
  TEXT("Текст и ELO"),
  WIN("Цвет побед (W)"),
  LOSS("Цвет поражений (L)"),
  BADGE("Плашка K/D и карточек"),
}
