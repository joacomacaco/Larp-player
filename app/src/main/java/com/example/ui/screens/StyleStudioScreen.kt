package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LargoSurfaceCard
import com.example.ui.components.MiniEqualizerBars
import com.example.ui.theme.AppThemeConfig
import com.example.ui.theme.CardStyle
import com.example.ui.theme.CornerStyle
import com.example.ui.theme.FontStyleOption
import com.example.ui.theme.LargoPalettes
import com.example.ui.theme.PlayerVisualStyle
import com.example.ui.theme.SurfaceMode
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.toFontFamily
import kotlin.math.roundToInt

@Composable
fun StyleStudioScreen(
  config: AppThemeConfig,
  onApplyPreset: (ThemePreset) -> Unit,
  onPrimaryColorChange: (Int) -> Unit,
  onSecondaryColorChange: (Int) -> Unit,
  onSurfaceModeChange: (SurfaceMode) -> Unit,
  onCornerStyleChange: (CornerStyle) -> Unit,
  onCardStyleChange: (CardStyle) -> Unit,
  onPlayerVisualStyleChange: (PlayerVisualStyle) -> Unit,
  onFontStyleChange: (FontStyleOption) -> Unit,
  onAmbientGlowChange: (Float) -> Unit,
  onPickBackgroundImage: () -> Unit,
  onClearBackgroundImage: () -> Unit,
  onResetDefaults: () -> Unit,
  bottomContentPadding: Dp,
) {
  var colorDialogTarget by remember { mutableStateOf<String?>(null) } // "primary" or "secondary"
  var showThemeCodeDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.style_studio_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = stringResource(R.string.style_studio_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row {
          IconButton(
            onClick = { showThemeCodeDialog = true },
            modifier = Modifier.testTag("view_theme_code_button"),
          ) {
            Icon(Icons.Rounded.Code, contentDescription = "Ver código del tema")
          }
          IconButton(
            onClick = onResetDefaults,
            modifier = Modifier.testTag("reset_styles_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.reset_styles))
          }
        }
      }
    }

    // Live Preview Card
    item {
      LargoSurfaceCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier =
              Modifier.size(58.dp)
                .clip(
                  if (config.playerVisualStyle == PlayerVisualStyle.VINYL) CircleShape
                  else MaterialTheme.shapes.medium
                )
                .background(
                  Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                  )
                ),
            contentAlignment = Alignment.Center,
          ) {
            when (config.playerVisualStyle) {
              PlayerVisualStyle.VINYL ->
                Icon(Icons.Rounded.Album, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp))
              PlayerVisualStyle.SPECTRUM ->
                MiniEqualizerBars(isPlaying = true, color = MaterialTheme.colorScheme.onPrimary)
              PlayerVisualStyle.MODERN_COVER ->
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
            }
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Vista Previa en Vivo",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${config.surfaceMode.label} · ${config.cardStyle.label} · ${config.fontStyle.label}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
          ) {
            Icon(
              Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    }

    // 1. Curated One-Tap Theme Presets
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Temas predefinidos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AppThemeConfig.Presets.forEach { preset ->
            val selected = config.presetId == preset.id
            Surface(
              onClick = { onApplyPreset(preset) },
              shape = MaterialTheme.shapes.medium,
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
              border =
                BorderStroke(
                  width = if (selected) 2.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
              modifier = Modifier.width(142.dp).testTag("theme_preset_${preset.id}"),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(Color(preset.primaryArgb)))
                  Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(Color(preset.secondaryArgb)))
                  Spacer(Modifier.weight(1f))
                  if (selected) {
                    Icon(
                      Icons.Rounded.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Text(
                  text = preset.name,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    // 2. Custom Primary & Secondary Colors (Swatches + Custom RGB/Hex)
    item {
      LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text("Color Primario", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            TextButton(
              onClick = { colorDialogTarget = "primary" },
              modifier = Modifier.testTag("custom_primary_hex_button"),
            ) {
              Icon(Icons.Rounded.Colorize, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(argbToHex(config.primaryColorArgb))
            }
          }

          ColorSwatchStrip(
            selectedArgb = config.primaryColorArgb,
            onSelectArgb = onPrimaryColorChange,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Color Secundario", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            TextButton(
              onClick = { colorDialogTarget = "secondary" },
              modifier = Modifier.testTag("custom_secondary_hex_button"),
            ) {
              Icon(Icons.Rounded.Colorize, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(argbToHex(config.secondaryColorArgb))
            }
          }

          ColorSwatchStrip(
            selectedArgb = config.secondaryColorArgb,
            onSelectArgb = onSecondaryColorChange,
          )
        }
      }
    }

    // 3. Surface Mode & Cards & Corners
    item {
      LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Fondo y superficie", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SurfaceMode.entries.forEach { mode ->
              FilterChip(
                selected = config.surfaceMode == mode,
                onClick = { onSurfaceModeChange(mode) },
                label = { Text(mode.label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.testTag("surface_mode_${mode.name.lowercase()}"),
              )
            }
          }

          Text("Estilo de tarjetas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardStyle.entries.forEach { style ->
              FilterChip(
                selected = config.cardStyle == style,
                onClick = { onCardStyleChange(style) },
                label = { Text(style.label) },
                modifier = Modifier.testTag("card_style_${style.name.lowercase()}"),
              )
            }
          }

          Text("Bordes y esquinas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CornerStyle.entries.forEach { corner ->
              FilterChip(
                selected = config.cornerStyle == corner,
                onClick = { onCornerStyleChange(corner) },
                label = { Text(corner.label) },
                modifier = Modifier.testTag("corner_style_${corner.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // 4. Player Visual Style & Typography
    item {
      LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Estilo del reproductor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayerVisualStyle.entries.forEach { visual ->
              FilterChip(
                selected = config.playerVisualStyle == visual,
                onClick = { onPlayerVisualStyleChange(visual) },
                label = { Text(visual.label) },
                modifier = Modifier.testTag("player_visual_${visual.name.lowercase()}"),
              )
            }
          }

          Text("Tipografía de la app", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FontStyleOption.entries.forEach { fontOpt ->
              FilterChip(
                selected = config.fontStyle == fontOpt,
                onClick = { onFontStyleChange(fontOpt) },
                label = {
                  Text(
                    text = fontOpt.label,
                    fontFamily = fontOpt.toFontFamily(),
                  )
                },
                modifier = Modifier.testTag("font_style_${fontOpt.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // 5. Ambient Glow & Custom Background Photo
    item {
      LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Brillo ambiental", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
              text = "${(config.ambientGlowIntensity * 100).roundToInt()}%",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = config.ambientGlowIntensity,
            onValueChange = onAmbientGlowChange,
            valueRange = 0f..1f,
          )

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(
              onClick = onPickBackgroundImage,
              modifier = Modifier.weight(1f).testTag("pick_bg_image_button"),
            ) {
              Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (config.customBackgroundUri != null) "Cambiar fondo" else "Fondo desde galería")
            }
            if (config.customBackgroundUri != null) {
              OutlinedButton(onClick = onClearBackgroundImage) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar fondo")
              }
            }
          }
        }
      }
    }
  }

  // Custom RGB + Hex Color Picker Dialog
  colorDialogTarget?.let { target ->
    val initialArgb =
      if (target == "primary") config.primaryColorArgb else config.secondaryColorArgb
    CustomColorPickerDialog(
      title = if (target == "primary") "Color Primario Personalizado" else "Color Secundario Personalizado",
      initialArgb = initialArgb,
      onDismiss = { colorDialogTarget = null },
      onConfirm = { newArgb ->
        if (target == "primary") onPrimaryColorChange(newArgb)
        else onSecondaryColorChange(newArgb)
        colorDialogTarget = null
      },
    )
  }

  // Exportable Code/Config Dialog for easy developer modification
  if (showThemeCodeDialog) {
    val snippet =
      """
      AppThemeConfig(
        primaryColorArgb = 0x${Integer.toHexString(config.primaryColorArgb).uppercase()}.toInt(),
        secondaryColorArgb = 0x${Integer.toHexString(config.secondaryColorArgb).uppercase()}.toInt(),
        surfaceMode = SurfaceMode.${config.surfaceMode.name},
        cornerStyle = CornerStyle.${config.cornerStyle.name},
        cardStyle = CardStyle.${config.cardStyle.name},
        playerVisualStyle = PlayerVisualStyle.${config.playerVisualStyle.name},
        fontStyle = FontStyleOption.${config.fontStyle.name},
        ambientGlowIntensity = ${"%.2f".format(config.ambientGlowIntensity)}f,
      )
      """.trimIndent()

    AlertDialog(
      onDismissRequest = { showThemeCodeDialog = false },
      title = { Text("Configuración actual de estilos") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Puedes modificar estos valores en ui/theme/AppThemeConfig.kt o en Color.kt:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = snippet,
              style = MaterialTheme.typography.bodySmall,
              fontFamily = FontStyleOption.MONO.toFontFamily(),
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      },
      confirmButton = {
        Button(onClick = { showThemeCodeDialog = false }) { Text("Listo") }
      },
    )
  }
}

@Composable
private fun ColorSwatchStrip(
  selectedArgb: Int,
  onSelectArgb: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    LargoPalettes.AccentSwatches.forEach { (name, color) ->
      val argb = color.toArgb()
      val isSelected = argb == selectedArgb
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(
              width = if (isSelected) 3.dp else 1.dp,
              color =
                if (isSelected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              shape = CircleShape,
            )
            .clickable { onSelectArgb(argb) },
        contentAlignment = Alignment.Center,
      ) {
        if (isSelected) {
          Icon(
            Icons.Rounded.Check,
            contentDescription = name,
            tint = if (color == Color.White) Color.Black else Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CustomColorPickerDialog(
  title: String,
  initialArgb: Int,
  onDismiss: () -> Unit,
  onConfirm: (Int) -> Unit,
) {
  var r by remember { mutableIntStateOf((initialArgb shr 16) and 0xFF) }
  var g by remember { mutableIntStateOf((initialArgb shr 8) and 0xFF) }
  var b by remember { mutableIntStateOf(initialArgb and 0xFF) }
  var hexText by remember { mutableStateOf(argbToHex(initialArgb)) }

  val currentArgb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(52.dp)
              .clip(MaterialTheme.shapes.medium)
              .background(Color(currentArgb)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = argbToHex(currentArgb),
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }

        OutlinedTextField(
          value = hexText,
          onValueChange = { input ->
            hexText = input
            val cleaned = input.trim().removePrefix("#")
            if (cleaned.length == 6) {
              cleaned.toIntOrNull(16)?.let { rgb ->
                r = (rgb shr 16) and 0xFF
                g = (rgb shr 8) and 0xFF
                b = rgb and 0xFF
              }
            }
          },
          label = { Text("Código Hex (#RRGGBB)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        RgbChannelSlider("Rojo (R)", r, Color(0xFFEF4444)) {
          r = it
          hexText = argbToHex((0xFF shl 24) or (r shl 16) or (g shl 8) or b)
        }
        RgbChannelSlider("Verde (G)", g, Color(0xFF10B981)) {
          g = it
          hexText = argbToHex((0xFF shl 24) or (r shl 16) or (g shl 8) or b)
        }
        RgbChannelSlider("Azul (B)", b, Color(0xFF3B82F6)) {
          b = it
          hexText = argbToHex((0xFF shl 24) or (r shl 16) or (g shl 8) or b)
        }
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(currentArgb) }) { Text("Aplicar color") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    },
  )
}

@Composable
private fun RgbChannelSlider(
  label: String,
  value: Int,
  tint: Color,
  onChange: (Int) -> Unit,
) {
  Column {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.labelMedium)
      Text("$value", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
    Slider(
      value = value.toFloat(),
      onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
      valueRange = 0f..255f,
      colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint),
    )
  }
}

private fun argbToHex(argb: Int): String =
  String.format("#%06X", 0xFFFFFF and argb)
