package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TrackEntity
import com.example.ui.theme.CardStyle
import com.example.ui.theme.LocalLargoThemeConfig
import java.util.Locale

fun coverDrawableForKey(key: String): Int =
  when (key) {
    "synth" -> R.drawable.img_cover_synth_1796349589518
    "acoustic" -> R.drawable.img_cover_acoustic_1796349589941
    "ambient" -> R.drawable.img_cover_ambient_1796349590145
    else -> R.drawable.img_cover_lofi_1796349590381
  }

fun formatDuration(durationMs: Long): String {
  val totalSec = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
  val hours = totalSec / 3600
  val mins = (totalSec % 3600) / 60
  val secs = totalSec % 60
  return if (hours > 0) {
    String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
  } else {
    String.format(Locale.US, "%d:%02d", mins, secs)
  }
}

@Composable
fun LargoAmbientBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val config = LocalLargoThemeConfig.current
  val bgColor = MaterialTheme.colorScheme.background
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val glow = config.ambientGlowIntensity

  Box(modifier = modifier.fillMaxSize().background(bgColor)) {
    if (config.customBackgroundUri != null) {
      AsyncImage(
        model = config.customBackgroundUri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
        alpha = if (config.isLight) 0.22f else 0.34f,
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(bgColor.copy(alpha = 0.55f), bgColor.copy(alpha = 0.90f))
              )
            )
      )
    } else if (glow > 0.02f) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
          brush =
            Brush.radialGradient(
              colors = listOf(primary.copy(alpha = 0.16f * glow), Color.Transparent),
              center = Offset(size.width * 0.15f, size.height * 0.12f),
              radius = size.maxDimension * 0.72f,
            )
        )
        drawRect(
          brush =
            Brush.radialGradient(
              colors = listOf(secondary.copy(alpha = 0.13f * glow), Color.Transparent),
              center = Offset(size.width * 0.88f, size.height * 0.65f),
              radius = size.maxDimension * 0.65f,
            )
        )
      }
    }
    content()
  }
}

@Composable
fun LargoSurfaceCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  accentBorder: Boolean = false,
  content: @Composable BoxScope.() -> Unit,
) {
  val config = LocalLargoThemeConfig.current
  val shape = MaterialTheme.shapes.medium
  val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

  when (config.cardStyle) {
    CardStyle.GLASS -> {
      val bg =
        if (config.isLight) {
          MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
        } else {
          MaterialTheme.colorScheme.surface.copy(alpha = 0.74f)
        }
      val borderColor =
        if (accentBorder) {
          MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        } else {
          MaterialTheme.colorScheme.onSurface.copy(alpha = if (config.isLight) 0.10f else 0.12f)
        }
      Surface(
        modifier = modifier.clip(shape).then(clickModifier),
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, borderColor),
      ) {
        Box(content = content)
      }
    }

    CardStyle.ELEVATED -> {
      ElevatedCard(
        modifier = modifier.clip(shape).then(clickModifier),
        shape = shape,
        colors =
          CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
          ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
      ) {
        Box(
          modifier =
            if (accentBorder) {
              Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), shape)
            } else {
              Modifier
            },
          content = content,
        )
      }
    }

    CardStyle.OUTLINED -> {
      OutlinedCard(
        modifier = modifier.clip(shape).then(clickModifier),
        shape = shape,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border =
          BorderStroke(
            width = if (accentBorder) 1.5.dp else 1.dp,
            color =
              if (accentBorder) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline,
          ),
      ) {
        Box(content = content)
      }
    }
  }
}

@Composable
fun TrackArtwork(
  track: TrackEntity?,
  size: Dp = 52.dp,
  cornerRadius: Dp? = null,
  modifier: Modifier = Modifier,
) {
  val config = LocalLargoThemeConfig.current
  val shape = RoundedCornerShape(cornerRadius ?: config.cornerStyle.smallDp.dp)
  val fallbackRes = coverDrawableForKey(track?.fallbackCoverKey ?: "lofi")

  Box(
    modifier = modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
    contentAlignment = Alignment.Center,
  ) {
    if (track?.artworkUri != null) {
      AsyncImage(
        model = track.artworkUri,
        contentDescription = stringResource(R.string.cd_artwork),
        contentScale = ContentScale.Crop,
        error = painterResource(fallbackRes),
        placeholder = painterResource(fallbackRes),
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Image(
        painter = painterResource(fallbackRes),
        contentDescription = stringResource(R.string.cd_artwork),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun MiniEqualizerBars(
  isPlaying: Boolean,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.primary,
) {
  val transition = rememberInfiniteTransition(label = "eq_bars")
  val b1 by
    transition.animateFloat(
      initialValue = 0.25f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
      label = "b1",
    )
  val b2 by
    transition.animateFloat(
      initialValue = 0.85f,
      targetValue = 0.2f,
      animationSpec =
        infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
      label = "b2",
    )
  val b3 by
    transition.animateFloat(
      initialValue = 0.35f,
      targetValue = 0.95f,
      animationSpec =
        infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
      label = "b3",
    )

  val bars = if (isPlaying) listOf(b1, b2, b3) else listOf(0.4f, 0.7f, 0.5f)
  Canvas(modifier = modifier.size(18.dp)) {
    val barW = size.width / 5f
    val gap = barW
    bars.forEachIndexed { idx, frac ->
      val h = size.height * frac
      drawRoundRect(
        color = color,
        topLeft = Offset(idx * (barW + gap), size.height - h),
        size = Size(barW, h),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
      )
    }
  }
}

@Composable
fun AdFreeBadge(modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.primaryContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.GraphicEq,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = stringResource(R.string.no_ads_badge),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
