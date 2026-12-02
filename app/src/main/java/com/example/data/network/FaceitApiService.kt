package com.example.data.network

import com.example.BuildConfig
import com.example.data.model.FaceitGame
import com.example.data.model.FaceitProfile
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject

class FaceitApiException(message: String, cause: Throwable? = null) : Exception(message, cause)

class FaceitApiService(
  private val client: OkHttpClient = defaultOkHttpClient(),
) {

  suspend fun fetchPlayerProfile(
    rawInput: String,
    game: FaceitGame,
  ): FaceitProfile = withContext(Dispatchers.IO) {
    val nickname = extractNickname(rawInput)
    if (nickname.isBlank()) {
      throw FaceitApiException("Введите корректный никнейм или ссылку на профиль FACEIT")
    }

    val apiKey = BuildConfig.FACEIT_API_KEY.trim()
    val hasValidKey = apiKey.isNotEmpty() && apiKey != "MY_FACEIT_API_KEY"

    if (hasValidKey) {
      try {
        return@withContext fetchViaOfficialV4(nickname, game, apiKey)
      } catch (e: FaceitApiException) {
        // Fallback to public FACEIT endpoints only if auth failed; rethrow genuine 404
        if (e.message?.contains("не найден", ignoreCase = true) == true) throw e
      }
    }

    fetchViaPublicWebApi(nickname, game)
  }

  private fun fetchViaOfficialV4(
    nickname: String,
    game: FaceitGame,
    apiKey: String,
  ): FaceitProfile {
    val encodedNick = URLEncoder.encode(nickname, "UTF-8")
    val playerJson = executeJsonGet(
      url = "https://open.faceit.com/data/v4/players?nickname=$encodedNick",
      bearerToken = apiKey,
    )

    val playerId = playerJson.optString("player_id")
    if (playerId.isBlank()) {
      throw FaceitApiException("Игрок «$nickname» не найден на FACEIT")
    }

    val resolvedNickname = playerJson.optString("nickname", nickname)
    val avatar = playerJson.optString("avatar", "")
    val country = playerJson.optString("country", "")
    val gamesObj = playerJson.optJSONObject("games")
    val gameObj = gamesObj?.optJSONObject(game.slug)
      ?: gamesObj?.optJSONObject("cs2")
      ?: gamesObj?.optJSONObject("csgo")

    val elo = gameObj?.optInt("faceit_elo", 0) ?: 0
    val skillLevel = (gameObj?.optInt("skill_level", 1) ?: 1).coerceIn(1, 10)
    val region = gameObj?.optString("region", "EU").orEmpty().ifBlank { "EU" }

    var kdRatio = 0.0
    var winRatePercent = 0
    var headshotPercent = 0
    var totalWins = 0
    var totalMatches = 0
    var currentStreak = 0
    var recentWins = 0
    var recentLosses = 0

    runCatching {
      val statsJson = executeJsonGet(
        url = "https://open.faceit.com/data/v4/players/$playerId/stats/${game.slug}",
        bearerToken = apiKey,
      )
      val lifetime = statsJson.optJSONObject("lifetime")
      if (lifetime != null) {
        kdRatio = parseDoubleFlexible(lifetime.opt("Average K/D Ratio"))
        winRatePercent = parseDoubleFlexible(lifetime.opt("Win Rate %")).roundToInt()
        headshotPercent = parseDoubleFlexible(lifetime.opt("Average Headshots %")).roundToInt()
        totalMatches = parseIntFlexible(lifetime.opt("Matches"))
        totalWins = parseIntFlexible(lifetime.opt("Wins"))
        currentStreak = parseIntFlexible(lifetime.opt("Current Win Streak"))
        val recentArr = lifetime.optJSONArray("Recent Results")
        if (recentArr != null) {
          for (i in 0 until recentArr.length()) {
            val res = recentArr.optString(i)
            if (res == "1" || res.equals("W", ignoreCase = true)) recentWins++ else recentLosses++
          }
        }
      }
    }

    // Try enriching recent 30-match W/L & ELO history via public stats time endpoint
    val timeStats = runCatching { fetchPublicTimeSeries(playerId, game.slug) }.getOrNull()
    val wins = timeStats?.wins ?: if (recentWins + recentLosses > 0) recentWins else totalWins
    val losses = timeStats?.losses ?: if (recentWins + recentLosses > 0) recentLosses else (totalMatches - totalWins).coerceAtLeast(0)
    val finalKd = if (timeStats != null && timeStats.avgKd > 0.0) timeStats.avgKd else kdRatio
    val finalHs = if (timeStats != null && timeStats.avgHs > 0) timeStats.avgHs else headshotPercent
    val finalWr = if (wins + losses > 0) ((wins * 100.0) / (wins + losses)).roundToInt() else winRatePercent
    val history = timeStats?.eloHistory?.takeIf { it.size >= 2 } ?: listOf(elo)
    val delta = if (history.size >= 2) history.last() - history[history.size - 2] else 0

    return FaceitProfile(
      playerId = playerId,
      nickname = resolvedNickname,
      avatarUrl = avatar,
      country = country,
      game = game.slug,
      elo = if (elo > 0) elo else history.lastOrNull() ?: 1000,
      skillLevel = skillLevel,
      wins = wins,
      losses = losses,
      kdRatio = finalKd,
      winRatePercent = finalWr,
      headshotPercent = finalHs,
      avgKills = timeStats?.avgKills ?: 0.0,
      eloHistory = history,
      lastEloDelta = delta,
      currentStreak = timeStats?.streak ?: currentStreak,
      region = region,
      lastUpdatedMillis = System.currentTimeMillis(),
    )
  }

  private fun fetchViaPublicWebApi(
    nickname: String,
    game: FaceitGame,
  ): FaceitProfile {
    val encodedNick = URLEncoder.encode(nickname, "UTF-8")
    val userResponse = executeJsonGet(
      url = "https://www.faceit.com/api/users/v1/nicknames/$encodedNick",
      bearerToken = null,
    )

    val payload = userResponse.optJSONObject("payload") ?: userResponse
    val playerId = payload.optString("id").ifBlank { payload.optString("player_id") }
    if (playerId.isBlank()) {
      throw FaceitApiException("Игрок «$nickname» не найден на FACEIT")
    }

    val resolvedNickname = payload.optString("nickname", nickname)
    val avatar = payload.optString("avatar", "")
    val country = payload.optString("country", "")
    val gamesObj = payload.optJSONObject("games")
    val gameObj = gamesObj?.optJSONObject(game.slug)
      ?: gamesObj?.optJSONObject("cs2")
      ?: gamesObj?.optJSONObject("csgo")

    val elo = gameObj?.optInt("faceit_elo", 0) ?: 0
    val skillLevel = (gameObj?.optInt("skill_level", 1) ?: 1).coerceIn(1, 10)
    val region = gameObj?.optString("region", "EU").orEmpty().ifBlank { "EU" }

    val timeStats = runCatching { fetchPublicTimeSeries(playerId, game.slug) }.getOrNull()
    val lifetimeFallback = if (timeStats == null) {
      runCatching { fetchPublicLifetimeStats(playerId, game.slug) }.getOrNull()
    } else null

    val wins = timeStats?.wins ?: lifetimeFallback?.wins ?: 0
    val losses = timeStats?.losses ?: lifetimeFallback?.losses ?: 0
    val kd = timeStats?.avgKd ?: lifetimeFallback?.avgKd ?: 0.0
    val hs = timeStats?.avgHs ?: lifetimeFallback?.avgHs ?: 0
    val wr = if (wins + losses > 0) ((wins * 100.0) / (wins + losses)).roundToInt() else (lifetimeFallback?.winRate ?: 0)
    val history = timeStats?.eloHistory?.takeIf { it.size >= 2 } ?: listOf(elo)
    val delta = if (history.size >= 2) history.last() - history[history.size - 2] else 0

    return FaceitProfile(
      playerId = playerId,
      nickname = resolvedNickname,
      avatarUrl = avatar,
      country = country,
      game = game.slug,
      elo = if (elo > 0) elo else history.lastOrNull() ?: 1000,
      skillLevel = skillLevel,
      wins = wins,
      losses = losses,
      kdRatio = kd,
      winRatePercent = wr,
      headshotPercent = hs,
      avgKills = timeStats?.avgKills ?: 0.0,
      eloHistory = history,
      lastEloDelta = delta,
      currentStreak = timeStats?.streak ?: lifetimeFallback?.streak ?: 0,
      region = region,
      lastUpdatedMillis = System.currentTimeMillis(),
    )
  }

  private data class ParsedMatchSeries(
    val wins: Int,
    val losses: Int,
    val avgKd: Double,
    val avgHs: Int,
    val avgKills: Double,
    val eloHistory: List<Int>,
    val streak: Int,
  )

  private data class ParsedLifetime(
    val wins: Int,
    val losses: Int,
    val avgKd: Double,
    val avgHs: Int,
    val winRate: Int,
    val streak: Int,
  )

  private fun fetchPublicTimeSeries(playerId: String, gameSlug: String): ParsedMatchSeries? {
    val raw = executeRawGet(
      url = "https://www.faceit.com/api/stats/v1/stats/time/users/$playerId/games/$gameSlug?size=30&page=0",
      bearerToken = null,
    )
    val trimmed = raw.trim()
    val array: JSONArray = when {
      trimmed.startsWith("[") -> JSONArray(trimmed)
      trimmed.startsWith("{") -> {
        val obj = JSONObject(trimmed)
        obj.optJSONArray("payload") ?: return null
      }
      else -> return null
    }
    if (array.length() == 0) return null

    var wins = 0
    var losses = 0
    var kdSum = 0.0
    var kdCount = 0
    var hsSum = 0.0
    var hsCount = 0
    var killsSum = 0.0
    var killsCount = 0
    val eloPointsNewestFirst = mutableListOf<Int>()
    val resultsNewestFirst = mutableListOf<Boolean>()

    for (i in 0 until array.length()) {
      val item = array.optJSONObject(i) ?: continue
      val stats = item.optJSONObject("stats") ?: item

      val resultRaw = item.optString("i10").ifBlank { stats.optString("Result") }
      val isWin = resultRaw == "1" || resultRaw.equals("true", ignoreCase = true) || resultRaw.equals("W", ignoreCase = true)
      if (resultRaw.isNotBlank()) {
        if (isWin) wins++ else losses++
        resultsNewestFirst.add(isWin)
      }

      val kdVal = parseDoubleFlexible(
        item.opt("c2")?.takeIf { it.toString().isNotBlank() } ?: stats.opt("K/D Ratio")
      )
      if (kdVal > 0.0) {
        kdSum += kdVal
        kdCount++
      }

      val hsVal = parseDoubleFlexible(
        item.opt("c4")?.takeIf { it.toString().isNotBlank() } ?: stats.opt("Headshots %")
      )
      if (hsVal > 0.0) {
        hsSum += hsVal
        hsCount++
      }

      val killsVal = parseDoubleFlexible(
        item.opt("i6")?.takeIf { it.toString().isNotBlank() } ?: stats.opt("Kills")
      )
      if (killsVal > 0.0) {
        killsSum += killsVal
        killsCount++
      }

      val eloVal = parseIntFlexible(
        item.opt("elo")?.takeIf { parseIntFlexible(it) > 0 } ?: stats.opt("Elo")
      )
      if (eloVal > 0) {
        eloPointsNewestFirst.add(eloVal)
      }
    }

    var streak = 0
    if (resultsNewestFirst.isNotEmpty()) {
      val first = resultsNewestFirst.first()
      for (r in resultsNewestFirst) {
        if (r == first) {
          streak += if (first) 1 else -1
        } else {
          break
        }
      }
    }

    return ParsedMatchSeries(
      wins = wins,
      losses = losses,
      avgKd = if (kdCount > 0) kdSum / kdCount else 0.0,
      avgHs = if (hsCount > 0) (hsSum / hsCount).roundToInt() else 0,
      avgKills = if (killsCount > 0) killsSum / killsCount else 0.0,
      eloHistory = eloPointsNewestFirst.reversed(),
      streak = streak,
    )
  }

  private fun fetchPublicLifetimeStats(playerId: String, gameSlug: String): ParsedLifetime? {
    val json = executeJsonGet(
      url = "https://www.faceit.com/api/stats/v1/stats/users/$playerId/games/$gameSlug",
      bearerToken = null,
    )
    val lifetime = json.optJSONObject("lifetime") ?: return null
    val matches = parseIntFlexible(lifetime.opt("m1"))
    val wins = parseIntFlexible(lifetime.opt("m2"))
    val losses = (matches - wins).coerceAtLeast(0)
    val kd = parseDoubleFlexible(lifetime.opt("k5"))
    val wr = parseDoubleFlexible(lifetime.opt("k6")).roundToInt()
    val hs = parseDoubleFlexible(lifetime.opt("k8")).roundToInt()
    val streak = parseIntFlexible(lifetime.opt("s1"))
    return ParsedLifetime(
      wins = wins,
      losses = losses,
      avgKd = kd,
      avgHs = hs,
      winRate = wr,
      streak = streak,
    )
  }

  private fun executeJsonGet(url: String, bearerToken: String?): JSONObject {
    val body = executeRawGet(url, bearerToken)
    return runCatching { JSONObject(body) }
      .getOrElse { throw FaceitApiException("Некорректный ответ от сервера FACEIT", it) }
  }

  private fun executeRawGet(url: String, bearerToken: String?): String {
    val requestBuilder = Request.Builder()
      .url(url)
      .header("Accept", "application/json")
      .header(
        "User-Agent",
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
      )
    if (!bearerToken.isNullOrBlank()) {
      requestBuilder.header("Authorization", "Bearer $bearerToken")
    }

    val response = try {
      client.newCall(requestBuilder.build()).execute()
    } catch (e: IOException) {
      throw FaceitApiException("Ошибка сети. Проверьте подключение к интернету.", e)
    }

    response.use { res ->
      val body = res.body?.string().orEmpty()
      when (res.code) {
        in 200..299 -> return body
        404 -> throw FaceitApiException("Игрок не найден на FACEIT")
        401, 403 -> throw FaceitApiException(
          "Доступ к FACEIT API отклонён (${res.code}). Проверьте FACEIT_API_KEY в AI Studio Secrets или повторите позже."
        )
        429 -> throw FaceitApiException("Превышен лимит запросов к FACEIT. Повторите через минуту.")
        else -> throw FaceitApiException("Сервер FACEIT вернул ошибку ${res.code}")
      }
    }
  }

  companion object {
    fun extractNickname(input: String): String {
      val trimmed = input.trim().trimEnd('/')
      if (trimmed.isBlank()) return ""
      val playersMarker = "/players/"
      val idx = trimmed.indexOf(playersMarker, ignoreCase = true)
      if (idx >= 0) {
        val after = trimmed.substring(idx + playersMarker.length)
        return after.substringBefore('/').substringBefore('?').trim()
      }
      val modalMarker = "/players-modal/"
      val modalIdx = trimmed.indexOf(modalMarker, ignoreCase = true)
      if (modalIdx >= 0) {
        val after = trimmed.substring(modalIdx + modalMarker.length)
        return after.substringBefore('/').substringBefore('?').trim()
      }
      return trimmed.removePrefix("@").substringBefore('?').trim()
    }

    internal fun parseDoubleFlexible(value: Any?): Double {
      if (value == null) return 0.0
      return when (value) {
        is Number -> value.toDouble()
        else -> value.toString().replace(",", ".").replace("%", "").trim().toDoubleOrNull() ?: 0.0
      }
    }

    internal fun parseIntFlexible(value: Any?): Int {
      if (value == null) return 0
      return when (value) {
        is Number -> value.toInt()
        else -> value.toString().replace(",", "").replace(" ", "").trim().toIntOrNull()
          ?: value.toString().replace(",", ".").trim().toDoubleOrNull()?.roundToInt()
          ?: 0
      }
    }

    fun defaultOkHttpClient(): OkHttpClient {
      val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
      }
      return OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(logging)
        .build()
    }
  }
}
