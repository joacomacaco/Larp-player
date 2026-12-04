package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.LargoViewModel
import com.example.ui.MainTab
import com.example.ui.components.LargoAmbientBackground
import com.example.ui.screens.AiPlaylistCreatorOverlay
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.FullPlayerOverlay
import com.example.ui.screens.MiniPlayerBar
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.StyleStudioScreen
import com.example.ui.screens.VideoPlayerOverlay
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.LargoPlayerTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent { LargoPlayerApp() }
  }
}

@Composable
fun LargoPlayerApp(viewModel: LargoViewModel = viewModel()) {
  val context = LocalContext.current
  val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
  val eqConfig by viewModel.equalizerConfig.collectAsStateWithLifecycle()
  val audioTracks by viewModel.audioTracks.collectAsStateWithLifecycle()
  val videoTracks by viewModel.videoTracks.collectAsStateWithLifecycle()
  val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
  val playlists by viewModel.playlists.collectAsStateWithLifecycle()
  val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
  val aiPlaylistState by viewModel.aiPlaylistState.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

  var selectedTab by rememberSaveable { mutableStateOf(MainTab.MUSIC) }
  var isFullPlayerOpen by rememberSaveable { mutableStateOf(false) }
  var isAiPlaylistOpen by rememberSaveable { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  // Request POST_NOTIFICATIONS on Android 13+ for foreground playback controls
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  LaunchedEffect(statusMessage) {
    statusMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  // SAF & Photo Picker Launchers
  val audioPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      viewModel.importAudioUris(uris)
    }

  val videoGalleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      uri?.let { viewModel.importVideoUris(listOf(it)) }
    }

  val videoFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      viewModel.importVideoUris(uris)
    }

  val backgroundImageLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      uri?.let {
        try {
          context.contentResolver.takePersistableUriPermission(
            it,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        } catch (_: SecurityException) {
        }
        viewModel.setCustomBackgroundUri(it)
      }
    }

  val navItems =
    listOf(
      Triple(MainTab.MUSIC, R.string.tab_music, Icons.Rounded.LibraryMusic to Icons.Outlined.LibraryMusic),
      Triple(MainTab.VIDEOS, R.string.tab_videos, Icons.Rounded.VideoLibrary to Icons.Outlined.VideoLibrary),
      Triple(MainTab.EQUALIZER, R.string.tab_equalizer, Icons.Rounded.Equalizer to Icons.Outlined.Equalizer),
      Triple(MainTab.STYLES, R.string.tab_styles, Icons.Rounded.Palette to Icons.Outlined.Palette),
    )

  LargoPlayerTheme(themeConfig = themeConfig) {
    LargoAmbientBackground {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val hasMiniPlayer = playbackState.currentTrack != null
        val bottomPadding = if (hasMiniPlayer) 92.dp else 16.dp

        Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { SnackbarHost(snackbarHostState) },
          bottomBar = {
            if (!useRail) {
              Column(modifier = Modifier.fillMaxWidth()) {
                if (hasMiniPlayer) {
                  MiniPlayerBar(
                    state = playbackState,
                    onExpand = { isFullPlayerOpen = true },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onNext = viewModel::skipNext,
                  )
                }
                NavigationBar(
                  containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                ) {
                  navItems.forEach { (tab, labelRes, icons) ->
                    val selected = selectedTab == tab
                    NavigationBarItem(
                      selected = selected,
                      onClick = { selectedTab = tab },
                      icon = {
                        Icon(
                          imageVector = if (selected) icons.first else icons.second,
                          contentDescription = stringResource(labelRes),
                        )
                      },
                      label = { Text(stringResource(labelRes), maxLines = 1) },
                      modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    )
                  }
                }
              }
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (useRail) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                modifier = Modifier.fillMaxHeight(),
              ) {
                navItems.forEach { (tab, labelRes, icons) ->
                  val selected = selectedTab == tab
                  NavigationRailItem(
                    selected = selected,
                    onClick = { selectedTab = tab },
                    icon = {
                      Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = stringResource(labelRes),
                      )
                    },
                    label = { Text(stringResource(labelRes)) },
                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                  )
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
              when (selectedTab) {
                MainTab.MUSIC ->
                  MusicLibraryScreen(
                    tracks = audioTracks,
                    favoriteTracks = favoriteTracks,
                    playlists = playlists,
                    currentTrackId = playbackState.currentTrack?.id,
                    isPlaying = playbackState.isPlaying,
                    searchQuery = searchQuery,
                    onSearchQueryChange = viewModel::setSearchQuery,
                    onImportAudioClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    onLoadSamplesClick = { viewModel.loadSampleTracks(autoPlayFirst = true) },
                    onOpenAiPlaylistCreator = { isAiPlaylistOpen = true },
                    onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                    onShuffleAll = { queue ->
                      if (queue.isNotEmpty()) {
                        if (!playbackState.shuffleEnabled) viewModel.toggleShuffle()
                        viewModel.playTrack(queue.random(), queue)
                      }
                    },
                    onPlayNext = viewModel::playNextInQueue,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onUpdateLyrics = viewModel::updateLyrics,
                    onDeleteTrack = viewModel::deleteTrack,
                    onCreatePlaylist = viewModel::createPlaylist,
                    onDeletePlaylist = viewModel::deletePlaylist,
                    onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                    onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                    bottomContentPadding = bottomPadding,
                  )

                MainTab.VIDEOS ->
                  VideosScreen(
                    videos = videoTracks,
                    onPickGalleryVideo = {
                      videoGalleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                      )
                    },
                    onPickFileVideo = { videoFileLauncher.launch(arrayOf("video/*")) },
                    onOpenVideo = viewModel::openVideo,
                    onDeleteVideo = viewModel::deleteTrack,
                    bottomContentPadding = bottomPadding,
                  )

                MainTab.EQUALIZER ->
                  EqualizerScreen(
                    config = eqConfig,
                    onToggleEnabled = viewModel::setEqEnabled,
                    onSelectPreset = viewModel::selectEqPreset,
                    onBandLevelChange = viewModel::setEqBandLevel,
                    onBassBoostChange = viewModel::setBassBoostStrength,
                    onReverbChange = viewModel::setReverbPreset,
                    bottomContentPadding = bottomPadding,
                  )

                MainTab.STYLES ->
                  StyleStudioScreen(
                    config = themeConfig,
                    onApplyPreset = viewModel::applyThemePreset,
                    onPrimaryColorChange = viewModel::setPrimaryColor,
                    onSecondaryColorChange = viewModel::setSecondaryColor,
                    onSurfaceModeChange = viewModel::setSurfaceMode,
                    onCornerStyleChange = viewModel::setCornerStyle,
                    onCardStyleChange = viewModel::setCardStyle,
                    onPlayerVisualStyleChange = viewModel::setPlayerVisualStyle,
                    onFontStyleChange = viewModel::setFontStyle,
                    onAmbientGlowChange = viewModel::setAmbientGlowIntensity,
                    onPickBackgroundImage = {
                      backgroundImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    onClearBackgroundImage = { viewModel.setCustomBackgroundUri(null) },
                    onResetDefaults = viewModel::resetThemeDefaults,
                    bottomContentPadding = bottomPadding,
                  )
              }

              if (useRail && hasMiniPlayer) {
                MiniPlayerBar(
                  state = playbackState,
                  onExpand = { isFullPlayerOpen = true },
                  onTogglePlayPause = viewModel::togglePlayPause,
                  onNext = viewModel::skipNext,
                  modifier = Modifier.align(Alignment.BottomCenter),
                )
              }
            }
          }
        }

        // Full Now Playing Modal Overlay
        AnimatedVisibility(
          visible = isFullPlayerOpen && playbackState.currentTrack != null,
          enter = slideInVertically { it },
          exit = slideOutVertically { it },
        ) {
          FullPlayerOverlay(
            state = playbackState,
            onCollapse = { isFullPlayerOpen = false },
            onTogglePlayPause = viewModel::togglePlayPause,
            onSeekTo = viewModel::seekTo,
            onPrevious = viewModel::skipPrevious,
            onNext = viewModel::skipNext,
            onToggleShuffle = viewModel::toggleShuffle,
            onCycleRepeat = viewModel::cycleRepeatMode,
            onToggleFavorite = viewModel::toggleFavorite,
            onSpeedChange = viewModel::setPlaybackSpeed,
            onSleepTimerMinutes = viewModel::setSleepTimerMinutes,
            onUpdateLyrics = viewModel::updateLyrics,
            onOpenEqualizer = {
              isFullPlayerOpen = false
              selectedTab = MainTab.EQUALIZER
            },
            onJumpToQueueIndex = viewModel::jumpToQueueIndex,
            onRemoveQueueIndex = viewModel::removeFromQueue,
          )
        }

        // AI Playlist Creator Overlay
        AnimatedVisibility(
          visible = isAiPlaylistOpen,
          enter = slideInVertically { it },
          exit = slideOutVertically { it },
        ) {
          AiPlaylistCreatorOverlay(
            state = aiPlaylistState,
            onClose = { isAiPlaylistOpen = false },
            onGenerate = viewModel::generateAiPlaylist,
            onModify = viewModel::modifyAiPlaylist,
            onRestoreDraftFromError = viewModel::restoreDraftFromError,
            onUpdatePlaylistName = viewModel::updateDraftPlaylistName,
            onRemoveTrack = viewModel::removeSuggestedTrack,
            onUpdateTrack = viewModel::updateSuggestedTrack,
            onSelectSource = viewModel::setAiWebSource,
            onConfirmAndDownload = viewModel::confirmAndDownloadAiPlaylist,
            onPlayCompleted = {
              viewModel.playAiCompletedPlaylist()
              isAiPlaylistOpen = false
              isFullPlayerOpen = true
            },
            onReset = viewModel::resetAiPlaylistCreator,
          )
        }

        // Fullscreen / Floating Video Player Overlay
        playbackState.activeVideoTrack?.let { videoTrack ->
          Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            VideoPlayerOverlay(
              track = videoTrack,
              isFloating = playbackState.isVideoFloating,
              onSetFloating = viewModel::setVideoFloating,
              onClose = viewModel::closeVideo,
            )
          }
        }
      }
    }
  }
}
