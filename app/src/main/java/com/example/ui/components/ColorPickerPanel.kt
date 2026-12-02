package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ColorThemePreset
import com.example.data.model.CustomizableColorTarget
import com.example.data.model.WidgetColorConfig
import com.example.data.model.WidgetColorPresets
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorCustomizationPanel(
  colorConfig: WidgetColorConfig,
  selectedTarget: CustomizableColorTarget,
  onSelectTarget: (CustomizableColorTarget) -> Unit,
  onApplyPreset: (ColorThemePreset) -> Unit,
  onUpdateTargetColor: (Int) -> Unit,
  onUpdateColorConfig: (WidgetColorConfig) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeTargetArgb = when (selectedTarget) {
    CustomizableColorTarget.BACKGROUND -> colorConfig.backgroundColorArgb
    CustomizableColorTarget.ACCENT -> colorConfig.accentColorArgb
    CustomizableColorTarget.CHART -> colorConfig.chartColorArgb
    CustomizableColorTarget.TEXT -> colorConfig.textColorArgb
    CustomizableColorTarget.WIN -> colorConfig.winColorArgb
    CustomizableColorTarget.LOSS -> colorConfig.lossColorArgb
    CustomizableColorTarget.BADGE -> colorConfig.badgeColorArgb
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Sync entire app UI toggle
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
        Text(
          text = "Окрашивать весь интерфейс",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "Выбранные цвета меняют тему и всего приложения, и виджета",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = colorConfig.syncAppThemeWithWidget,
        onCheckedChange = { enabled ->
          onUpdateColorConfig(colorConfig.copy(syncAppThemeWithWidget = enabled))
        },
        modifier = Modifier.testTag("sync_app_theme_switch"),
      )
    }

    // Curated presets
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Готовые палитры",
        style = MaterialTheme.typography.titleMedium,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WidgetColorPresets.all.forEach { preset ->
          val isSelected = colorConfig.presetId == preset.id
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
              )
              .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable { onApplyPreset(preset) }
              .padding(horizontal = 12.dp, vertical = 10.dp)
              .testTag("color_preset_${preset.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(Color(preset.config.backgroundColorArgb))
                .border(2.dp, Color(preset.config.accentColorArgb), CircleShape),
            )
            Text(
              text = preset.name,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }

    // Target selector
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Что перекрасить",
        style = MaterialTheme.typography.titleMedium,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CustomizableColorTarget.entries.forEach { target ->
          val targetColor = when (target) {
            CustomizableColorTarget.BACKGROUND -> Color(colorConfig.backgroundColorArgb)
            CustomizableColorTarget.ACCENT -> Color(colorConfig.accentColorArgb)
            CustomizableColorTarget.CHART -> Color(colorConfig.chartColorArgb)
            CustomizableColorTarget.TEXT -> Color(colorConfig.textColorArgb)
            CustomizableColorTarget.WIN -> Color(colorConfig.winColorArgb)
            CustomizableColorTarget.LOSS -> Color(colorConfig.lossColorArgb)
            CustomizableColorTarget.BADGE -> Color(colorConfig.badgeColorArgb)
          }
          FilterChip(
            selected = selectedTarget == target,
            onClick = { onSelectTarget(target) },
            label = { Text(target.label) },
            leadingIcon = {
              Box(
                modifier = Modifier
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(targetColor)
                  .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
              )
            },
            modifier = Modifier.testTag("color_target_${target.name.lowercase()}"),
          )
        }
      }
    }

    // Full HSV Picker + Hex Input
    HsvColorPickerCard(
      colorArgb = activeTargetArgb,
      targetLabel = selectedTarget.label,
      onColorChanged = onUpdateTargetColor,
    )

    // Alpha and Corner Radius sliders
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Прозрачность фона виджета", style = MaterialTheme.typography.bodyLarge)
          Text(
            text = "${(colorConfig.backgroundAlpha * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = colorConfig.backgroundAlpha,
          onValueChange = { alpha ->
            onUpdateColorConfig(colorConfig.copy(backgroundAlpha = alpha))
          },
          valueRange = 0.25f..1.0f,
          modifier = Modifier.testTag("background_alpha_slider"),
        )
      }

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Скругление углов", style = MaterialTheme.typography.bodyLarge)
          Text(
            text = "${colorConfig.cornerRadiusDp} dp",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = colorConfig.cornerRadiusDp.toFloat(),
          onValueChange = { radius ->
            onUpdateColorConfig(colorConfig.copy(cornerRadiusDp = radius.roundToInt()))
          },
          valueRange = 10f..36f,
          modifier = Modifier.testTag("corner_radius_slider"),
        )
      }
    }
  }
}

@Composable
private fun HsvColorPickerCard(
  colorArgb: Int,
  targetLabel: String,
  onColorChanged: (Int) -> Unit,
) {
  val initialHsv = remember(colorArgb) {
    FloatArray(3).also { AndroidColor.colorToHSV(colorArgb, it) }
  }
  var hue by remember { mutableFloatStateOf(initialHsv[0]) }
  var sat by remember { mutableFloatStateOf(initialHsv[1]) }
  var value by remember { mutableFloatStateOf(initialHsv[2]) }
  var hexText by remember { mutableStateOf(String.format("#%06X", 0xFFFFFF and colorArgb)) }

  LaunchedEffect(colorArgb) {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(colorArgb, hsv)
    hue = hsv[0]
    sat = hsv[1]
    value = hsv[2]
    hexText = String.format("#%06X", 0xFFFFFF and colorArgb)
  }

  fun emitHsv(h: Float, s: Float, v: Float) {
    val argb = AndroidColor.HSVToColor(floatArrayOf(h, s, v))
    onColorChanged(argb)
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Палитра: $targetLabel",
        style = MaterialTheme.typography.titleMedium,
      )
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(Color(colorArgb))
          .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
      )
    }

    // 2D Saturation-Value Canvas
    val hueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(150.dp)
        .clip(RoundedCornerShape(12.dp))
        .pointerInput(hue) {
          detectTapGestures { offset ->
            val s = (offset.x / size.width).coerceIn(0f, 1f)
            val v = (1f - offset.y / size.height).coerceIn(0f, 1f)
            sat = s
            value = v
            emitHsv(hue, s, v)
          }
        }
        .pointerInput(hue) {
          detectDragGestures { change, _ ->
            change.consume()
            val s = (change.position.x / size.width).coerceIn(0f, 1f)
            val v = (1f - change.position.y / size.height).coerceIn(0f, 1f)
            sat = s
            value = v
            emitHsv(hue, s, v)
          }
        }
        .testTag("hsv_sv_picker"),
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
          brush = Brush.horizontalGradient(
            colors = listOf(Color.White, hueColor)
          )
        )
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black)
          )
        )
        val cx = sat * size.width
        val cy = (1f - value) * size.height
        drawCircle(
          color = Color.White,
          radius = 9.dp.toPx(),
          center = Offset(cx, cy),
        )
        drawCircle(
          color = Color.Black,
          radius = 9.dp.toPx(),
          center = Offset(cx, cy),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
        )
      }
    }

    // Hue Rainbow Strip
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(28.dp)
        .clip(RoundedCornerShape(14.dp))
        .pointerInput(Unit) {
          detectTapGestures { offset ->
            val h = ((offset.x / size.width).coerceIn(0f, 1f)) * 360f
            hue = h
            emitHsv(h, sat, value)
          }
        }
        .pointerInput(Unit) {
          detectDragGestures { change, _ ->
            change.consume()
            val h = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
            hue = h
            emitHsv(h, sat, value)
          }
        }
        .testTag("hsv_hue_slider"),
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val rainbow = listOf(
          Color(0xFFFF0000),
          Color(0xFFFFFF00),
          Color(0xFF00FF00),
          Color(0xFF00FFFF),
          Color(0xFF0000FF),
          Color(0xFFFF00FF),
          Color(0xFFFF0000),
        )
        drawRect(brush = Brush.horizontalGradient(rainbow))
        val indicatorX = (hue / 360f).coerceIn(0f, 1f) * size.width
        drawCircle(
          color = Color.White,
          radius = 10.dp.toPx(),
          center = Offset(indicatorX, size.height / 2f),
        )
        drawCircle(
          color = Color.Black,
          radius = 10.dp.toPx(),
          center = Offset(indicatorX, size.height / 2f),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
        )
      }
    }

    // Quick Swatches + HEX field
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      val quickSwatches = listOf(
        0xFFFF5500.toInt(),
        0xFFFFB800.toInt(),
        0xFF5CE642.toInt(),
        0xFFFF3B30.toInt(),
        0xFF38BDF8.toInt(),
        0xFFA855F7.toInt(),
        0xFF141416.toInt(),
        0xFFFFFFFF.toInt(),
      )
      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        quickSwatches.forEach { swatch ->
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(Color(swatch))
              .border(
                width = if ((swatch and 0xFFFFFF) == (colorArgb and 0xFFFFFF)) 2.dp else 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = CircleShape,
              )
              .clickable { onColorChanged(swatch) },
          )
        }
      }

      OutlinedTextField(
        value = hexText,
        onValueChange = { raw ->
          val cleaned = raw.uppercase().take(7)
          hexText = cleaned
          if (cleaned.matches(Regex("^#[0-9A-F]{6}$"))) {
            runCatching { AndroidColor.parseColor(cleaned) }
              .getOrNull()
              ?.let(onColorChanged)
          }
        },
        label = { Text("HEX") },
        singleLine = true,
        textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
        modifier = Modifier
          .width(114.dp)
          .testTag("hex_color_input"),
      )
    }
  }
}
