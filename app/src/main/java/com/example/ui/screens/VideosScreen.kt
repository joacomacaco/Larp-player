package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.TrackEntity
import com.example.ui.components.AdFreeBadge
import com.example.ui.components.LargoSurfaceCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun VideosScreen(
  videos: List<TrackEntity>,
  onPickGalleryVideo: () -> Unit,
  onPickFileVideo: () -> Unit,
  onOpenVideo: (TrackEntity) -> Unit,
  onDeleteVideo: (TrackEntity) -> Unit,
  bottomContentPadding: Dp,
) {
  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = stringResource(R.string.tab_videos),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        AdFreeBadge()
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(
          onClick = onPickGalleryVideo,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("pick_gallery_video_button"),
        ) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Galería")
        }
        OutlinedButton(
          onClick = onPickFileVideo,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("pick_file_video_button"),
        ) {
          Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
        }
      }
    }

    if (videos.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier.size(84.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.secondaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.VideoLibrary,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(42.dp),
          )
        }
        Spacer(Modifier.height(16.dp))
        Text(
          text = stringResource(R.string.empty_videos_title),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.empty_videos_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onPickGalleryVideo, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.import_gallery_video))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onPickFileVideo, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.FolderOpen, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.import_file_video))
        }
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 180.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(videos, key = { it.id }) { video ->
          LargoSurfaceCard(
            modifier = Modifier.fillMaxWidth().testTag("video_card_${video.id}"),
            onClick = { onOpenVideo(video) },
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center,
              ) {
                TrackArtwork(track = video, size = 240.dp, modifier = Modifier.fillMaxSize())
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .clip(CircleShape)
                      .background(Color.Black.copy(alpha = 0.58f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                }
                Surface(
                  modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                  shape = MaterialTheme.shapes.extraSmall,
                  color = Color.Black.copy(alpha = 0.72f),
                ) {
                  Text(
                    text = formatDuration(video.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = video.mimeType.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { onDeleteVideo(video) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar video")
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerOverlay(
  track: TrackEntity,
  isFloating: Boolean,
  onSetFloating: (Boolean) -> Unit,
  onClose: () -> Unit,
) {
  val context = LocalContext.current
  val exoPlayer =
    remember(track.uri) {
      ExoPlayer.Builder(context).build().apply {
        setMediaItem(MediaItem.fromUri(Uri.parse(track.uri)))
        prepare()
        playWhenReady = true
      }
    }

  var isPlaying by remember { mutableStateOf(true) }
  var positionMs by remember { mutableLongStateOf(0L) }
  var durationMs by remember { mutableLongStateOf(track.durationMs.coerceAtLeast(1L)) }
  var speed by remember { mutableFloatStateOf(1.0f) }
  var isLocked by remember { mutableStateOf(false) }
  var showControls by remember { mutableStateOf(true) }
  var offsetX by remember { mutableFloatStateOf(24f) }
  var offsetY by remember { mutableFloatStateOf(160f) }

  DisposableEffect(exoPlayer) {
    val listener =
      object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
          isPlaying = playing
        }
      }
    exoPlayer.addListener(listener)
    onDispose {
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }

  LaunchedEffect(exoPlayer) {
    while (true) {
      positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
      durationMs = exoPlayer.duration.takeIf { it > 0L } ?: track.durationMs.coerceAtLeast(1L)
      delay(300L)
    }
  }

  if (!isFloating) {
    BackHandler { onSetFloating(true) }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black)
          .pointerInput(isLocked) {
            detectTapGestures(
              onTap = { showControls = !showControls },
              onDoubleTap = { tapOffset ->
                if (!isLocked) {
                  val delta = if (tapOffset.x < size.width / 2f) -10_000L else 10_000L
                  exoPlayer.seekTo((exoPlayer.currentPosition + delta).coerceIn(0L, durationMs))
                }
              },
            )
          },
      contentAlignment = Alignment.Center,
    ) {
      AndroidView(
        factory = { ctx ->
          PlayerView(ctx).apply {
            player = exoPlayer
            useController = false
          }
        },
        update = { it.player = exoPlayer },
        modifier = Modifier.fillMaxSize(),
      )

      if (showControls) {
        if (isLocked) {
          IconButton(
            onClick = { isLocked = false },
            modifier =
              Modifier.align(Alignment.CenterStart)
                .padding(16.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f)),
          ) {
            Icon(Icons.Rounded.Lock, contentDescription = "Desbloquear", tint = Color.White)
          }
        } else {
          Column(
            modifier =
              Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            // Top bar
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                IconButton(onClick = onClose) {
                  Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = Color.White)
                }
                Text(
                  text = track.title,
                  color = Color.White,
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Row {
                IconButton(
                  onClick = {
                    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                    val next = speeds[(speeds.indexOf(speed) + 1) % speeds.size]
                    speed = next
                    exoPlayer.setPlaybackParameters(PlaybackParameters(next))
                  }
                ) {
                  Icon(Icons.Rounded.Speed, contentDescription = stringResource(R.string.playback_speed), tint = Color.White)
                }
                IconButton(onClick = { onSetFloating(true) }) {
                  Icon(
                    Icons.Rounded.PictureInPictureAlt,
                    contentDescription = stringResource(R.string.cd_floating_mode),
                    tint = Color.White,
                  )
                }
                IconButton(onClick = { isLocked = true }) {
                  Icon(Icons.Rounded.LockOpen, contentDescription = "Bloquear pantalla", tint = Color.White)
                }
              }
            }

            // Center transport
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }
              ) {
                Icon(Icons.Rounded.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(36.dp))
              }
              IconButton(
                onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                modifier =
                  Modifier.size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
              ) {
                Icon(
                  imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                  contentDescription = stringResource(R.string.cd_play_pause),
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(36.dp),
                )
              }
              IconButton(
                onClick = { exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs)) }
              ) {
                Icon(Icons.Rounded.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(36.dp))
              }
            }

            // Seek bar
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(formatDuration(positionMs), color = Color.White, style = MaterialTheme.typography.labelMedium)
                Text("${speed}x · ${formatDuration(durationMs)}", color = Color.White, style = MaterialTheme.typography.labelMedium)
              }
              Slider(
                value = positionMs.toFloat(),
                onValueChange = { exoPlayer.seekTo(it.toLong()) },
                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
              )
            }
          }
        }
      }
    }
  } else {
    // Draggable Floating Mini-Video Window
    Surface(
      modifier =
        Modifier.offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
          .size(width = 216.dp, height = 132.dp)
          .pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
              change.consume()
              offsetX = (offsetX + dragAmount.x).coerceIn(0f, 650f)
              offsetY = (offsetY + dragAmount.y).coerceIn(40f, 1500f)
            }
          },
      shape = MaterialTheme.shapes.medium,
      shadowElevation = 12.dp,
      color = Color.Black,
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
          factory = { ctx ->
            PlayerView(ctx).apply {
              player = exoPlayer
              useController = false
            }
          },
          update = { it.player = exoPlayer },
          modifier = Modifier.fillMaxSize().clickable { onSetFloating(false) },
        )
        Row(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(4.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.6f)),
        ) {
          IconButton(onClick = { onSetFloating(false) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.OpenInFull, contentDescription = "Expandir", tint = Color.White, modifier = Modifier.size(16.dp))
          }
          IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = Color.White, modifier = Modifier.size(16.dp))
          }
        }
        IconButton(
          onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
          modifier =
            Modifier.align(Alignment.BottomStart)
              .padding(6.dp)
              .size(34.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.cd_play_pause),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
