package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EqualizerConfig
import com.example.player.EqPresets
import com.example.ui.components.LargoSurfaceCard
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
  config: EqualizerConfig,
  onToggleEnabled: (Boolean) -> Unit,
  onSelectPreset: (Int) -> Unit,
  onBandLevelChange: (Int, Int) -> Unit,
  onBassBoostChange: (Int) -> Unit,
  onReverbChange: (Int) -> Unit,
  bottomContentPadding: Dp,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.equalizer_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (config.enabled) "Procesamiento DSP activo en tiempo real"
              else "Ecualizador desactivado (Bypass)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = config.enabled,
          onCheckedChange = onToggleEnabled,
          modifier = Modifier.testTag("eq_master_switch"),
        )
      }
    }

    // Presets strip
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Preajustes de sonido", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          EqPresets.All.forEachIndexed { idx, spec ->
            FilterChip(
              selected = config.presetIndex == idx,
              onClick = { onSelectPreset(idx) },
              label = { Text(spec.name) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.testTag("eq_preset_$idx"),
            )
          }
          if (config.presetIndex == -1) {
            FilterChip(
              selected = true,
              onClick = {},
              label = { Text("Personalizado") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.secondary,
                  selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                ),
            )
          }
        }
      }
    }

    // 5-band graphic EQ with frequency curve
    item {
      LargoSurfaceCard(modifier = Modifier.fillMaxWidth(), accentBorder = config.enabled) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text("Bandas de frecuencia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
              text = "±15 dB",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(Modifier.height(14.dp))

          // Frequency response curve preview
          val primary = MaterialTheme.colorScheme.primary
          val secondary = MaterialTheme.colorScheme.secondary
          val gridColor = MaterialTheme.colorScheme.outlineVariant
          Canvas(
            modifier =
              Modifier.fillMaxWidth()
                .height(84.dp)
                .background(
                  MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f),
                  MaterialTheme.shapes.small,
                )
          ) {
            val midY = size.height / 2f
            drawLine(gridColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 2f)
            val points =
              config.bandLevels.mapIndexed { idx, mb ->
                val x = (idx.toFloat() / (config.bandLevels.size - 1).coerceAtLeast(1)) * (size.width - 40f) + 20f
                val norm = ((-mb).coerceIn(-1500, 1500) + 1500f) / 3000f
                val y = 12f + norm * (size.height - 24f)
                Offset(x, y)
              }
            val curve = Path()
            points.forEachIndexed { idx, pt ->
              if (idx == 0) curve.moveTo(pt.x, pt.y)
              else {
                val prev = points[idx - 1]
                val cx = (prev.x + pt.x) / 2f
                curve.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
              }
            }
            drawPath(
              path = curve,
              brush = Brush.horizontalGradient(listOf(primary, secondary)),
              style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
            points.forEach { pt ->
              drawCircle(color = primary, radius = 6f, center = pt)
            }
          }

          Spacer(Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            config.bandLevels.forEachIndexed { bandIndex, levelMb ->
              val db = (levelMb / 100f).roundToInt()
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  text = if (db > 0) "+${db}dB" else "${db}dB",
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (config.enabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.Bold,
                )
                Box(
                  modifier = Modifier.height(150.dp).width(48.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Slider(
                    value = levelMb.toFloat(),
                    onValueChange = { onBandLevelChange(bandIndex, it.roundToInt()) },
                    valueRange = -1500f..1500f,
                    enabled = config.enabled,
                    colors =
                      SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                      ),
                    modifier =
                      Modifier.requiredWidthForVerticalSlider()
                        .graphicsLayer { rotationZ = 270f },
                  )
                }
                Text(
                  text = EqPresets.BandLabels.getOrElse(bandIndex) { "" },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Bass Boost
    item {
      LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
              Text(stringResource(R.string.bass_boost), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
              text = "${(config.bassBoostStrength / 10f).roundToInt()}%",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.Bold,
            )
          }
          Slider(
            value = config.bassBoostStrength.toFloat(),
            onValueChange = { onBassBoostChange(it.roundToInt()) },
            valueRange = 0f..1000f,
            enabled = config.enabled,
            colors =
              SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.secondary,
                activeTrackColor = MaterialTheme.colorScheme.secondary,
              ),
          )
        }
      }
    }

    // Reverb / Surround
    item {
      LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.SurroundSound, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.reverb_effect), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          }
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EqPresets.ReverbOptions.forEach { (presetId, label) ->
              FilterChip(
                selected = config.reverbPreset == presetId,
                onClick = { onReverbChange(presetId) },
                enabled = config.enabled,
                label = { Text(label) },
              )
            }
          }
        }
      }
    }
  }
}

private fun Modifier.requiredWidthForVerticalSlider(): Modifier = this.width(136.dp)
