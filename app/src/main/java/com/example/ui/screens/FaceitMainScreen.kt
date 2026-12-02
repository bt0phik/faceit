package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CustomizableColorTarget
import com.example.data.model.FaceitGame
import com.example.data.model.FaceitProfile
import com.example.data.model.WidgetCustomizationState
import com.example.data.model.WidgetFieldConfig
import com.example.data.model.WidgetSizePreset
import com.example.ui.components.ColorCustomizationPanel
import com.example.ui.components.WidgetLivePreview
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.viewmodel.FaceitUiStatus
import com.example.widget.FaceitWidgetUpdater
import java.util.Locale
import kotlinx.coroutines.launch

private enum class MainTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  ACCOUNT("Аккаунт", Icons.Rounded.Person, Icons.Outlined.Person),
  COLORS("Цвета", Icons.Rounded.Palette, Icons.Outlined.Palette),
  WIDGET("Виджет", Icons.Rounded.Widgets, Icons.Outlined.Widgets),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaceitMainScreen(
  state: WidgetCustomizationState,
  uiStatus: FaceitUiStatus,
  onLinkAccount: (String, FaceitGame) -> Unit,
  onRefreshStats: () -> Unit,
  onUnlinkAccount: () -> Unit,
  onSelectGame: (FaceitGame) -> Unit,
  onSelectSizePreset: (WidgetSizePreset) -> Unit,
  onSelectColorTarget: (CustomizableColorTarget) -> Unit,
  onApplyColorPreset: (com.example.data.model.ColorThemePreset) -> Unit,
  onUpdateTargetColor: (Int) -> Unit,
  onUpdateColorConfig: (com.example.data.model.WidgetColorConfig) -> Unit,
  onUpdateFields: (WidgetFieldConfig) -> Unit,
  onClearMessages: () -> Unit,
) {
  var currentTab by rememberSaveable { mutableStateOf(MainTab.ACCOUNT) }
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
  val context = LocalContext.current

  if (currentTab != MainTab.ACCOUNT) {
    BackHandler { currentTab = MainTab.ACCOUNT }
  }

  LaunchedEffect(uiStatus.errorMessage, uiStatus.successMessage) {
    val msg = uiStatus.errorMessage ?: uiStatus.successMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      onClearMessages()
    }
  }

  val pinWidgetWithFeedback: () -> Boolean = {
    val launched = FaceitWidgetUpdater.requestPinWidget(context)
    if (!launched) {
      coroutineScope.launch {
        snackbarHostState.showSnackbar(
          "Удерживайте рабочий стол → «Виджеты» → «FACEIT Widget»"
        )
      }
    }
    launched
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 720.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "FACEIT Widget",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = SpaceGroteskFontFamily,
              )
              Text(
                text = if (state.linkedNickname.isNotBlank()) {
                  "${state.linkedNickname} • ${state.selectedGame.label}"
                } else {
                  "Настройка виджета ELO"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            if (state.linkedNickname.isNotBlank()) {
              IconButton(
                onClick = onRefreshStats,
                enabled = !uiStatus.isLoading,
                modifier = Modifier.testTag("topbar_refresh_button"),
              ) {
                if (uiStatus.isLoading) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Обновить статистику",
                  )
                }
              }
            }
            IconButton(
              onClick = { pinWidgetWithFeedback() },
              modifier = Modifier.testTag("topbar_pin_widget_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AddToHomeScreen,
                contentDescription = "Добавить виджет на рабочий стол",
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.primary,
          ),
        )
      },
      bottomBar = {
        if (!isExpanded) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            MainTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      if (isExpanded) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            MainTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
              )
            }
          }

          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
          ) {
            Column(
              modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight(),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              WidgetLivePreview(state = state)
              PinWidgetBanner(
                onPinClick = { pinWidgetWithFeedback() },
              )
            }
            Box(
              modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight(),
            ) {
              TabContentPane(
                currentTab = currentTab,
                state = state,
                uiStatus = uiStatus,
                includePreviewInScroll = false,
                onLinkAccount = onLinkAccount,
                onRefreshStats = onRefreshStats,
                onUnlinkAccount = onUnlinkAccount,
                onSelectGame = onSelectGame,
                onSelectSizePreset = onSelectSizePreset,
                onSelectColorTarget = onSelectColorTarget,
                onApplyColorPreset = onApplyColorPreset,
                onUpdateTargetColor = onUpdateTargetColor,
                onUpdateColorConfig = onUpdateColorConfig,
                onUpdateFields = onUpdateFields,
                onPinWidget = { FaceitWidgetUpdater.requestPinWidget(context) },
              )
            }
          }
        }
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.TopCenter,
        ) {
          TabContentPane(
            currentTab = currentTab,
            state = state,
            uiStatus = uiStatus,
            includePreviewInScroll = true,
            onLinkAccount = onLinkAccount,
            onRefreshStats = onRefreshStats,
            onUnlinkAccount = onUnlinkAccount,
            onSelectGame = onSelectGame,
            onSelectSizePreset = onSelectSizePreset,
            onSelectColorTarget = onSelectColorTarget,
            onApplyColorPreset = onApplyColorPreset,
            onUpdateTargetColor = onUpdateTargetColor,
            onUpdateColorConfig = onUpdateColorConfig,
            onUpdateFields = onUpdateFields,
            onPinWidget = { FaceitWidgetUpdater.requestPinWidget(context) },
            modifier = Modifier.widthIn(max = 600.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun TabContentPane(
  currentTab: MainTab,
  state: WidgetCustomizationState,
  uiStatus: FaceitUiStatus,
  includePreviewInScroll: Boolean,
  onLinkAccount: (String, FaceitGame) -> Unit,
  onRefreshStats: () -> Unit,
  onUnlinkAccount: () -> Unit,
  onSelectGame: (FaceitGame) -> Unit,
  onSelectSizePreset: (WidgetSizePreset) -> Unit,
  onSelectColorTarget: (CustomizableColorTarget) -> Unit,
  onApplyColorPreset: (com.example.data.model.ColorThemePreset) -> Unit,
  onUpdateTargetColor: (Int) -> Unit,
  onUpdateColorConfig: (com.example.data.model.WidgetColorConfig) -> Unit,
  onUpdateFields: (WidgetFieldConfig) -> Unit,
  onPinWidget: () -> Boolean,
  modifier: Modifier = Modifier,
) {
  var pinHintVisible by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (includePreviewInScroll) {
      item(key = "live_preview") {
        WidgetLivePreview(state = state)
      }
    }

    item(key = "tab_body_${currentTab.name}") {
      Crossfade(targetState = currentTab, label = "tabCrossfade") { tab ->
        when (tab) {
          MainTab.ACCOUNT -> {
            AccountSection(
              state = state,
              isLoading = uiStatus.isLoading,
              pinHintVisible = pinHintVisible,
              onLinkAccount = onLinkAccount,
              onRefreshStats = onRefreshStats,
              onUnlinkAccount = onUnlinkAccount,
              onSelectGame = onSelectGame,
              onPinWidget = {
                val ok = onPinWidget()
                pinHintVisible = !ok
              },
            )
          }

          MainTab.COLORS -> {
            ColorCustomizationPanel(
              colorConfig = state.colors,
              selectedTarget = uiStatus.selectedColorTarget,
              onSelectTarget = onSelectColorTarget,
              onApplyPreset = onApplyColorPreset,
              onUpdateTargetColor = onUpdateTargetColor,
              onUpdateColorConfig = onUpdateColorConfig,
            )
          }

          MainTab.WIDGET -> {
            WidgetSizeAndFieldsSection(
              sizePreset = state.sizePreset,
              fields = state.fields,
              onSelectSizePreset = onSelectSizePreset,
              onUpdateFields = onUpdateFields,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AccountSection(
  state: WidgetCustomizationState,
  isLoading: Boolean,
  pinHintVisible: Boolean,
  onLinkAccount: (String, FaceitGame) -> Unit,
  onRefreshStats: () -> Unit,
  onUnlinkAccount: () -> Unit,
  onSelectGame: (FaceitGame) -> Unit,
  onPinWidget: () -> Unit,
) {
  var nicknameInput by rememberSaveable(state.linkedNickname) {
    mutableStateOf(state.linkedNickname)
  }
  val focusManager = LocalFocusManager.current

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // Link Account Card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Link,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "Привязка аккаунта FACEIT",
          style = MaterialTheme.typography.titleMedium,
        )
      }

      Text(
        text = "Введите ваш никнейм на FACEIT или вставьте ссылку на профиль — данные обновятся автоматически.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Game selector chips
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FaceitGame.entries.forEach { game ->
          FilterChip(
            selected = state.selectedGame == game,
            onClick = { onSelectGame(game) },
            label = { Text(game.label) },
            modifier = Modifier.testTag("game_chip_${game.slug}"),
          )
        }
      }

      OutlinedTextField(
        value = nicknameInput,
        onValueChange = { nicknameInput = it },
        label = { Text("Никнейм или URL профиля") },
        placeholder = { Text("Например: s1mple или faceit.com/en/players/...") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(
          onDone = {
            focusManager.clearFocus()
            onLinkAccount(nicknameInput, state.selectedGame)
          }
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("faceit_nickname_input"),
      )

      Button(
        onClick = {
          focusManager.clearFocus()
          onLinkAccount(nicknameInput, state.selectedGame)
        },
        enabled = !isLoading && nicknameInput.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("link_account_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text("Загрузка профиля...")
        } else {
          Icon(imageVector = Icons.Rounded.Link, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (state.linkedNickname.isBlank()) "Привязать аккаунт" else "Обновить / сменить аккаунт"
          )
        }
      }
    }

    // Linked Profile Summary Card
    state.cachedProfile?.let { profile ->
      LinkedProfileSummaryCard(
        profile = profile,
        isLoading = isLoading,
        onRefresh = onRefreshStats,
        onUnlink = onUnlinkAccount,
      )
    }

    // Pin Widget to Home Screen Card
    PinWidgetBanner(onPinClick = onPinWidget)

    if (pinHintVisible) {
      Text(
        text = "На вашем лаунчере удерживайте пустое место на рабочем столе → «Виджеты» → выберите «FACEIT Widget».",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(12.dp),
      )
    }
  }
}

@Composable
private fun LinkedProfileSummaryCard(
  profile: FaceitProfile,
  isLoading: Boolean,
  onRefresh: () -> Unit,
  onUnlink: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (profile.avatarUrl.isNotBlank()) {
        AsyncImage(
          model = profile.avatarUrl,
          contentDescription = "Аватар ${profile.nickname}",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
        )
      } else {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = profile.nickname.take(1).uppercase(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = profile.nickname,
          style = MaterialTheme.typography.titleLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Уровень ${profile.skillLevel} • ${profile.elo} ELO • ${profile.region}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StatSummaryTile(
        label = "W / L",
        value = "${profile.wins} / ${profile.losses}",
        modifier = Modifier.weight(1f),
      )
      StatSummaryTile(
        label = "K/D",
        value = String.format(Locale.US, "%.2f", profile.kdRatio),
        modifier = Modifier.weight(1f),
      )
      StatSummaryTile(
        label = "WinRate",
        value = "${profile.winRatePercent}%",
        modifier = Modifier.weight(1f),
      )
      StatSummaryTile(
        label = "HS %",
        value = "${profile.headshotPercent}%",
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onRefresh,
        enabled = !isLoading,
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("refresh_stats_button"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Обновить")
      }
      OutlinedButton(
        onClick = onUnlink,
        colors = ButtonDefaults.outlinedButtonColors(
          contentColor = MaterialTheme.colorScheme.error,
        ),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("unlink_account_button"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Отвязать")
      }
    }
  }
}

@Composable
private fun StatSummaryTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .padding(vertical = 8.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun PinWidgetBanner(
  onPinClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(MaterialTheme.colorScheme.primaryContainer)
      .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
      .clickable(onClick = onPinClick)
      .padding(16.dp)
      .testTag("pin_widget_button"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.AddToHomeScreen,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(28.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Добавить виджет на рабочий стол",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = "Размер виджета также можно тянуть прямо на экране телефона",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun WidgetSizeAndFieldsSection(
  sizePreset: WidgetSizePreset,
  fields: WidgetFieldConfig,
  onSelectSizePreset: (WidgetSizePreset) -> Unit,
  onUpdateFields: (WidgetFieldConfig) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // Size Preset Selector
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "Размер виджета",
          style = MaterialTheme.typography.titleMedium,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WidgetSizePreset.entries.forEach { preset ->
          val selected = sizePreset == preset
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
              )
              .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable { onSelectSizePreset(preset) }
              .padding(vertical = 12.dp, horizontal = 8.dp)
              .testTag("size_preset_${preset.id}"),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = preset.label,
              style = MaterialTheme.typography.titleMedium,
              fontFamily = SpaceGroteskFontFamily,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = preset.gridDescription,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Field Toggles Card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Элементы на виджете",
          style = MaterialTheme.typography.titleMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = false,
            onClick = { onUpdateFields(WidgetFieldConfig()) },
            label = { Text("Как на фото") },
            modifier = Modifier.testTag("preset_fields_screenshot"),
          )
          FilterChip(
            selected = false,
            onClick = {
              onUpdateFields(
                WidgetFieldConfig(
                  showWinsLosses = true,
                  showKdRatio = true,
                  showEloChart = true,
                  showSkillLevel = true,
                  showEloValue = true,
                  showBottomAccentBar = true,
                  showNickname = true,
                  showWinRate = true,
                  showHeadshots = true,
                  showEloDelta = true,
                  showStreak = true,
                  showLastUpdated = true,
                )
              )
            },
            label = { Text("Всё") },
            modifier = Modifier.testTag("preset_fields_all"),
          )
        }
      }

      FieldToggleRow(
        title = "Рейтинг ELO",
        subtitle = "Крупное число ELO в правом нижнем углу",
        checked = fields.showEloValue,
        testTag = "toggle_elo_value",
        onCheckedChange = { onUpdateFields(fields.copy(showEloValue = it)) },
      )
      FieldToggleRow(
        title = "Уровень FACEIT (1–10)",
        subtitle = "Кольцевой индикатор уровня слева внизу",
        checked = fields.showSkillLevel,
        testTag = "toggle_skill_level",
        onCheckedChange = { onUpdateFields(fields.copy(showSkillLevel = it)) },
      )
      FieldToggleRow(
        title = "График ELO",
        subtitle = "Динамика рейтинга за последние 30 матчей",
        checked = fields.showEloChart,
        testTag = "toggle_elo_chart",
        onCheckedChange = { onUpdateFields(fields.copy(showEloChart = it)) },
      )
      FieldToggleRow(
        title = "Победы и поражения (W / L)",
        subtitle = "Зелёный и красный бейджи сверху слева",
        checked = fields.showWinsLosses,
        testTag = "toggle_wins_losses",
        onCheckedChange = { onUpdateFields(fields.copy(showWinsLosses = it)) },
      )
      FieldToggleRow(
        title = "Средний K/D",
        subtitle = "Плашка K/D с индикатором в правом верхнем углу",
        checked = fields.showKdRatio,
        testTag = "toggle_kd_ratio",
        onCheckedChange = { onUpdateFields(fields.copy(showKdRatio = it)) },
      )
      FieldToggleRow(
        title = "Никнейм и аватар",
        subtitle = "Имя игрока и игра в верхней части виджета",
        checked = fields.showNickname,
        testTag = "toggle_nickname",
        onCheckedChange = { onUpdateFields(fields.copy(showNickname = it)) },
      )
      FieldToggleRow(
        title = "Процент побед (Win Rate %)",
        subtitle = "Мини-чип WR под плашкой K/D",
        checked = fields.showWinRate,
        testTag = "toggle_win_rate",
        onCheckedChange = { onUpdateFields(fields.copy(showWinRate = it)) },
      )
      FieldToggleRow(
        title = "Хедшоты (HS %)",
        subtitle = "Процент попаданий в голову",
        checked = fields.showHeadshots,
        testTag = "toggle_headshots",
        onCheckedChange = { onUpdateFields(fields.copy(showHeadshots = it)) },
      )
      FieldToggleRow(
        title = "Дельта ELO (+/-)",
        subtitle = "Прирост или потеря ELO за последний матч",
        checked = fields.showEloDelta,
        testTag = "toggle_elo_delta",
        onCheckedChange = { onUpdateFields(fields.copy(showEloDelta = it)) },
      )
      FieldToggleRow(
        title = "Серия (Win/Loss Streak)",
        subtitle = "Текущая серия побед или поражений",
        checked = fields.showStreak,
        testTag = "toggle_streak",
        onCheckedChange = { onUpdateFields(fields.copy(showStreak = it)) },
      )
      FieldToggleRow(
        title = "Нижняя градиентная полоса",
        subtitle = "Светящийся акцентный край снизу виджета",
        checked = fields.showBottomAccentBar,
        testTag = "toggle_bottom_bar",
        onCheckedChange = { onUpdateFields(fields.copy(showBottomAccentBar = it)) },
      )
      FieldToggleRow(
        title = "Время обновления",
        subtitle = "Когда данные последний раз синхронизировались",
        checked = fields.showLastUpdated,
        testTag = "toggle_last_updated",
        onCheckedChange = { onUpdateFields(fields.copy(showLastUpdated = it)) },
      )
    }
  }
}

@Composable
private fun FieldToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 6.dp, horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
