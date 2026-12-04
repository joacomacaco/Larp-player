package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.R
import com.example.data.local.TrackEntity
import com.example.player.LyricsParser
import com.example.ui.PlaybackUiState
import com.example.ui.components.LargoAmbientBackground
import com.example.ui.components.LargoSurfaceCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalLargoThemeConfig
import com.example.ui.theme.PlayerVisualStyle
import kotlin.math.sin

@Composable
fun MiniPlayerBar(
  state: PlaybackUiState,
  onExpand: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val track = state.currentTrack ?: return
  val progress =
    if (state.durationMs > 0L) (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    else 0f

  LargoSurfaceCard(
    modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).testTag("mini_player_bar"),
    onClick = onExpand,
    accentBorder = true,
  ) {
    Column {
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(2.5.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TrackArtwork(track = track, size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = onTogglePlayPause,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("mini_play_pause_button"),
        ) {
          Icon(
            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.cd_play_pause),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          onClick = onNext,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("mini_next_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.cd_next),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerOverlay(
  state: PlaybackUiState,
  onCollapse: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleFavorite: (TrackEntity) -> Unit,
  onSpeedChange: (Float) -> Unit,
  onSleepTimerMinutes: (Int) -> Unit,
  onUpdateLyrics: (Long, String) -> Unit,
  onOpenEqualizer: () -> Unit,
  onJumpToQueueIndex: (Int) -> Unit,
  onRemoveQueueIndex: (Int) -> Unit,
) {
  BackHandler { onCollapse() }

  val track = state.currentTrack ?: return
  val themeConfig = LocalLargoThemeConfig.current

  var showLyrics by rememberSaveable { mutableStateOf(false) }
  var showQueueSheet by remember { mutableStateOf(false) }
  var showSpeedDialog by remember { mutableStateOf(false) }
  var showTimerDialog by remember { mutableStateOf(false) }
  var showEditLyricsDialog by remember { mutableStateOf(false) }

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubValueMs by remember { mutableFloatStateOf(0f) }

  val durationMs = state.durationMs.coerceAtLeast(1L)
  val displayedPosMs = if (isScrubbing) scrubValueMs.toLong() else state.positionMs

  LargoAmbientBackground {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onCollapse,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("collapse_player_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_close),
            modifier = Modifier.size(30.dp),
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = stringResource(R.string.now_playing),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = track.album,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          FilterChip(
            selected = showLyrics,
            onClick = { showLyrics = !showLyrics },
            leadingIcon = {
              Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text(stringResource(R.string.lyrics_title)) },
            modifier = Modifier.testTag("toggle_lyrics_chip"),
          )
        }
      }

      Spacer(Modifier.height(12.dp))

      // Centerpiece: Vinyl / Modern Cover / Spectrum OR Synced Lyrics
      Box(
        modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 540.dp),
        contentAlignment = Alignment.Center,
      ) {
        AnimatedContent(targetState = showLyrics, label = "player_centerpiece") { lyricsActive ->
          if (lyricsActive) {
            LyricsPanel(
              lyricsRaw = track.lyrics,
              positionMs = state.positionMs,
              onSeekTo = onSeekTo,
              onEditClick = { showEditLyricsDialog = true },
            )
          } else {
            PlayerArtworkVisualizer(
              track = track,
              visualStyle = themeConfig.playerVisualStyle,
              isPlaying = state.isPlaying,
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Track Info & Favorite
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = track.artist,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = { onToggleFavorite(track) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("player_favorite_button"),
        ) {
          Icon(
            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = stringResource(R.string.cd_favorite),
            tint =
              if (track.isFavorite) MaterialTheme.colorScheme.secondary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
          )
        }
      }

      Spacer(Modifier.height(8.dp))

      // SeekBar
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp)) {
        Slider(
          value = displayedPosMs.toFloat().coerceIn(0f, durationMs.toFloat()),
          onValueChange = {
            isScrubbing = true
            scrubValueMs = it
          },
          onValueChangeFinished = {
            onSeekTo(scrubValueMs.toLong())
            isScrubbing = false
          },
          valueRange = 0f..durationMs.toFloat(),
          colors =
            SliderDefaults.colors(
              thumbColor = MaterialTheme.colorScheme.primary,
              activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = formatDuration(displayedPosMs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      // Transport Controls
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onToggleShuffle,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("player_shuffle_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Shuffle,
            contentDescription = stringResource(R.string.cd_shuffle),
            tint =
              if (state.shuffleEnabled) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onPrevious,
          modifier = Modifier.size(54.dp).testTag("player_prev_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(R.string.cd_previous),
            modifier = Modifier.size(34.dp),
          )
        }

        Surface(
          onClick = onTogglePlayPause,
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary,
          shadowElevation = 8.dp,
          modifier = Modifier.size(72.dp).testTag("player_play_pause_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = stringResource(R.string.cd_play_pause),
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(38.dp),
            )
          }
        }

        IconButton(
          onClick = onNext,
          modifier = Modifier.size(54.dp).testTag("player_next_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.cd_next),
            modifier = Modifier.size(34.dp),
          )
        }

        IconButton(
          onClick = onCycleRepeat,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("player_repeat_button"),
        ) {
          Icon(
            imageVector =
              if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne
              else Icons.Rounded.Repeat,
            contentDescription = stringResource(R.string.cd_repeat),
            tint =
              if (state.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      // Secondary Lark Utility Row: Speed, Sleep Timer, Equalizer, Queue
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(onClick = { showSpeedDialog = true }) {
          Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("${state.playbackSpeed}x")
        }

        TextButton(onClick = { showTimerDialog = true }) {
          Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            if (state.sleepTimerRemainingSec > 0) formatDuration(state.sleepTimerRemainingSec * 1000L)
            else stringResource(R.string.sleep_timer)
          )
        }

        IconButton(onClick = onOpenEqualizer) {
          Icon(Icons.Rounded.Equalizer, contentDescription = stringResource(R.string.tab_equalizer))
        }

        IconButton(onClick = { showQueueSheet = true }) {
          Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = stringResource(R.string.queue_title))
        }
      }
    }
  }

  // Playback Speed Dialog
  if (showSpeedDialog) {
    AlertDialog(
      onDismissRequest = { showSpeedDialog = false },
      title = { Text(stringResource(R.string.playback_speed)) },
      text = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
            FilterChip(
              selected = state.playbackSpeed == spd,
              onClick = {
                onSpeedChange(spd)
                showSpeedDialog = false
              },
              label = { Text("${spd}x") },
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSpeedDialog = false }) { Text("Cerrar") }
      },
    )
  }

  // Sleep Timer Dialog
  if (showTimerDialog) {
    AlertDialog(
      onDismissRequest = { showTimerDialog = false },
      title = { Text(stringResource(R.string.sleep_timer)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(0 to "Desactivar", 10 to "10 minutos", 15 to "15 minutos", 30 to "30 minutos", 45 to "45 minutos", 60 to "60 minutos").forEach { (mins, label) ->
            OutlinedButton(
              onClick = {
                onSleepTimerMinutes(mins)
                showTimerDialog = false
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(label)
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showTimerDialog = false }) { Text("Cerrar") }
      },
    )
  }

  // Edit Lyrics Dialog
  if (showEditLyricsDialog) {
    var draft by remember(track.id) { mutableStateOf(track.lyrics) }
    AlertDialog(
      onDismissRequest = { showEditLyricsDialog = false },
      title = { Text(stringResource(R.string.edit_lyrics)) },
      text = {
        OutlinedTextField(
          value = draft,
          onValueChange = { draft = it },
          label = { Text("LRC [mm:ss.xx] o letra simple") },
          minLines = 6,
          maxLines = 10,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateLyrics(track.id, draft)
            showEditLyricsDialog = false
          }
        ) {
          Text("Guardar")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditLyricsDialog = false }) { Text("Cancelar") }
      },
    )
  }

  // Queue Bottom Sheet
  if (showQueueSheet) {
    ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
          text = "${stringResource(R.string.queue_title)} (${state.queue.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
        ) {
          itemsIndexed(state.queue) { index, item ->
            val current = index == state.currentQueueIndex
            LargoSurfaceCard(
              modifier = Modifier.fillMaxWidth(),
              onClick = {
                onJumpToQueueIndex(index)
                showQueueSheet = false
              },
              accentBorder = current,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TrackArtwork(track = item, size = 42.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    item.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
                if (state.queue.size > 1) {
                  IconButton(onClick = { onRemoveQueueIndex(index) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Quitar de la cola")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlayerArtworkVisualizer(
  track: TrackEntity,
  visualStyle: PlayerVisualStyle,
  isPlaying: Boolean,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "player_visual")
  val rotation by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
      label = "vinyl_spin",
    )
  val pulsePhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 6.28318f,
      animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
      label = "spectrum_phase",
    )

  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary

  when (visualStyle) {
    PlayerVisualStyle.VINYL -> {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawCircle(
            brush =
              Brush.radialGradient(
                listOf(primary.copy(alpha = 0.25f), Color.Transparent)
              )
          )
        }
        Box(
          modifier =
            Modifier.size(248.dp)
              .rotate(if (isPlaying) rotation else 0f)
              .clip(CircleShape)
              .background(Color(0xFF0E1118))
              .border(3.dp, primary.copy(alpha = 0.45f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            for (ring in listOf(0.88f, 0.78f, 0.68f)) {
              drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = r * ring,
                style = Stroke(width = 2f),
              )
            }
          }
          TrackArtwork(track = track, size = 148.dp, cornerRadius = 74.dp)
          Box(
            modifier =
              Modifier.size(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background)
                .border(2.dp, primary, CircleShape)
          )
        }
      }
    }

    PlayerVisualStyle.MODERN_COVER -> {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.size(276.dp)) {
        Box(
          modifier =
            Modifier.size(276.dp)
              .clip(MaterialTheme.shapes.extraLarge)
              .background(
                Brush.linearGradient(listOf(primary.copy(alpha = 0.35f), secondary.copy(alpha = 0.25f)))
              )
              .padding(6.dp)
        ) {
          TrackArtwork(
            track = track,
            size = 264.dp,
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }

    PlayerVisualStyle.SPECTRUM -> {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        TrackArtwork(track = track, size = 196.dp, cornerRadius = 28.dp)
        Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
          val barCount = 24
          val slotW = size.width / barCount
          val barW = slotW * 0.56f
          for (i in 0 until barCount) {
            val amp =
              if (isPlaying) {
                0.28f + 0.68f * ((sin(pulsePhase + i * 0.55f) + 1f) * 0.5f)
              } else {
                0.22f
              }
            val barH = size.height * amp
            val x = i * slotW + (slotW - barW) / 2f
            drawRoundRect(
              brush = Brush.verticalGradient(listOf(primary, secondary)),
              topLeft = Offset(x, size.height - barH),
              size = Size(barW, barH),
              cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LyricsPanel(
  lyricsRaw: String,
  positionMs: Long,
  onSeekTo: (Long) -> Unit,
  onEditClick: () -> Unit,
) {
  val lines = remember(lyricsRaw) { LyricsParser.parse(lyricsRaw) }
  val activeIdx = LyricsParser.activeIndex(lines, positionMs)
  val listState = rememberLazyListState()

  LaunchedEffect(activeIdx) {
    if (activeIdx >= 0) {
      listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
    }
  }

  LargoSurfaceCard(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.lyrics_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        TextButton(onClick = onEditClick) {
          Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(stringResource(R.string.edit_lyrics))
        }
      }

      if (lines.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Esta canción aún no tiene letra",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onEditClick) {
              Text("Pegar o escribir letra")
            }
          }
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          contentPadding = PaddingValues(vertical = 24.dp),
        ) {
          itemsIndexed(lines) { index, line ->
            val isActive = index == activeIdx
            Text(
              text = line.text,
              style =
                if (isActive) MaterialTheme.typography.titleLarge
                else MaterialTheme.typography.bodyLarge,
              fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
              color =
                if (isActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
              textAlign = TextAlign.Center,
              modifier =
                Modifier.fillMaxWidth()
                  .clip(MaterialTheme.shapes.small)
                  .clickable(enabled = line.timeMs != null) { line.timeMs?.let(onSeekTo) }
                  .padding(vertical = 4.dp, horizontal = 8.dp),
            )
          }
        }
      }
    }
  }
}
