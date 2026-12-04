package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.ai.AiPlaylistDraft
import com.example.ai.AiPlaylistGenerator
import com.example.ai.WebDownloadStatus
import com.example.data.local.EqualizerConfig
import com.example.data.local.LargoDatabase
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.ThemeAndSettingsStore
import com.example.data.local.TrackEntity
import com.example.data.media.LargoRepository
import com.example.data.media.MediaImporter
import com.example.data.media.SampleAudioGenerator
import com.example.data.media.WebAudioDownloader
import com.example.data.media.WebAudioSource
import com.example.player.AudioEffectsEngine
import com.example.player.EqPresets
import com.example.player.PlaybackService
import com.example.ui.theme.AppThemeConfig
import com.example.ui.theme.CardStyle
import com.example.ui.theme.CornerStyle
import com.example.ui.theme.FontStyleOption
import com.example.ui.theme.PlayerVisualStyle
import com.example.ui.theme.SurfaceMode
import com.example.ui.theme.ThemePreset
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "LargoViewModel"

enum class MainTab {
  MUSIC,
  VIDEOS,
  EQUALIZER,
  STYLES,
}

enum class MusicSubTab {
  SONGS,
  ARTISTS,
  ALBUMS,
  PLAYLISTS,
  SOURCES,
}

data class PlaybackUiState(
  val currentTrack: TrackEntity? = null,
  val queue: List<TrackEntity> = emptyList(),
  val currentQueueIndex: Int = -1,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val shuffleEnabled: Boolean = false,
  val repeatMode: Int = Player.REPEAT_MODE_OFF,
  val playbackSpeed: Float = 1.0f,
  val sleepTimerRemainingSec: Int = 0,
  val activeVideoTrack: TrackEntity? = null,
  val isVideoFloating: Boolean = false,
)

sealed interface AiPlaylistUiState {
  data object Idle : AiPlaylistUiState

  data class Generating(val message: String, val previousDraft: AiPlaylistDraft? = null) :
    AiPlaylistUiState

  data class Reviewing(
    val draft: AiPlaylistDraft,
    val selectedSource: WebAudioSource = WebAudioSource.AUTO,
  ) : AiPlaylistUiState

  data class Downloading(
    val draft: AiPlaylistDraft,
    val selectedSource: WebAudioSource,
    val completedCount: Int,
    val totalCount: Int,
  ) : AiPlaylistUiState

  data class Completed(
    val draft: AiPlaylistDraft,
    val playlistId: Long,
    val downloadedTracks: List<TrackEntity>,
  ) : AiPlaylistUiState

  data class Error(
    val message: String,
    val previousDraft: AiPlaylistDraft? = null,
    val selectedSource: WebAudioSource = WebAudioSource.AUTO,
  ) : AiPlaylistUiState
}

class LargoViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: LargoRepository
  private val aiPlaylistGenerator by lazy { AiPlaylistGenerator() }
  private val webAudioDownloader = WebAudioDownloader(application)

  init {
    val db = LargoDatabase.getInstance(application)
    val store = ThemeAndSettingsStore(application)
    repository =
      LargoRepository(
        dao = db.largoDao(),
        settingsStore = store,
        importer = MediaImporter(application),
        sampleGenerator = SampleAudioGenerator(application),
      )
  }

  val audioTracks: StateFlow<List<TrackEntity>> =
    repository.audioTracks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val videoTracks: StateFlow<List<TrackEntity>> =
    repository.videoTracks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val favoriteTracks: StateFlow<List<TrackEntity>> =
    repository.favoriteTracks.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val playlists: StateFlow<List<PlaylistWithTracks>> =
    repository.playlistsWithTracks.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val themeConfig: StateFlow<AppThemeConfig> =
    repository.themeConfig.stateIn(
      viewModelScope,
      SharingStarted.Eagerly,
      AppThemeConfig(),
    )

  val equalizerConfig: StateFlow<EqualizerConfig> =
    repository.equalizerConfig.stateIn(
      viewModelScope,
      SharingStarted.Eagerly,
      EqualizerConfig(),
    )

  private val _playbackState = MutableStateFlow(PlaybackUiState())
  val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

  private val _aiPlaylistState = MutableStateFlow<AiPlaylistUiState>(AiPlaylistUiState.Idle)
  val aiPlaylistState: StateFlow<AiPlaylistUiState> = _aiPlaylistState.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var sleepTimerJob: Job? = null
  private var aiJob: Job? = null

  init {
    connectMediaController()
    viewModelScope.launch {
      val initialEq = repository.equalizerConfig.first()
      AudioEffectsEngine.applyConfig(initialEq)
      _playbackState.update { it.copy(playbackSpeed = initialEq.playbackSpeed) }
    }
    viewModelScope.launch {
      while (true) {
        val controller = mediaController
        if (controller != null && controller.isPlaying) {
          val pos = controller.currentPosition.coerceAtLeast(0L)
          val dur =
            controller.duration.takeIf { it > 0L }
              ?: _playbackState.value.currentTrack?.durationMs
              ?: 0L
          _playbackState.update { it.copy(positionMs = pos, durationMs = dur) }
        }
        delay(250L)
      }
    }
  }

  private fun connectMediaController() {
    val app = getApplication<Application>()
    val sessionToken = SessionToken(app, ComponentName(app, PlaybackService::class.java))
    val future = MediaController.Builder(app, sessionToken).buildAsync()
    controllerFuture = future
    future.addListener(
      {
        runCatching { future.get() }
          .onSuccess { controller ->
            mediaController = controller
            controller.addListener(playerListener)
            controller.setPlaybackParameters(
              PlaybackParameters(equalizerConfig.value.playbackSpeed)
            )
            syncStateFromController(controller)
          }
      },
      ContextCompat.getMainExecutor(app),
    )
  }

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _playbackState.update { it.copy(isPlaying = isPlaying) }
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val controller = mediaController ?: return
        syncStateFromController(controller)
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        val controller = mediaController ?: return
        syncStateFromController(controller)
      }

      override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        _playbackState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
      }

      override fun onRepeatModeChanged(repeatMode: Int) {
        _playbackState.update { it.copy(repeatMode = repeatMode) }
      }
    }

  private fun syncStateFromController(controller: MediaController) {
    val idx = controller.currentMediaItemIndex
    val queue = _playbackState.value.queue
    val matchedTrack =
      if (idx in queue.indices) {
        queue[idx]
      } else {
        val mediaId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        audioTracks.value.firstOrNull { it.id == mediaId }
      }
    val dur =
      controller.duration.takeIf { it > 0L }
        ?: matchedTrack?.durationMs
        ?: _playbackState.value.durationMs

    _playbackState.update {
      it.copy(
        currentTrack = matchedTrack ?: it.currentTrack,
        currentQueueIndex = if (idx in queue.indices) idx else it.currentQueueIndex,
        isPlaying = controller.isPlaying,
        positionMs = controller.currentPosition.coerceAtLeast(0L),
        durationMs = dur,
        shuffleEnabled = controller.shuffleModeEnabled,
        repeatMode = controller.repeatMode,
      )
    }
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  // --- AI Playlist Creator & Confirmed-Only Web Downloader ---

  fun generateAiPlaylist(prompt: String) {
    val cleanPrompt = prompt.trim()
    if (cleanPrompt.isEmpty()) return
    val currentSource =
      when (val st = _aiPlaylistState.value) {
        is AiPlaylistUiState.Reviewing -> st.selectedSource
        is AiPlaylistUiState.Error -> st.selectedSource
        else -> WebAudioSource.AUTO
      }

    aiJob?.cancel()
    aiJob =
      viewModelScope.launch {
        _aiPlaylistState.value = AiPlaylistUiState.Generating("Creando tu playlist con Gemini…")
        try {
          val draft = aiPlaylistGenerator.generatePlaylist(cleanPrompt)
          _aiPlaylistState.value =
            AiPlaylistUiState.Reviewing(draft = draft, selectedSource = currentSource)
        } catch (e: TimeoutCancellationException) {
          Log.e(TAG, "AI playlist generation timed out", e)
          _aiPlaylistState.value =
            AiPlaylistUiState.Error(
              message = "La solicitud tardó demasiado. Intenta de nuevo.",
              selectedSource = currentSource,
            )
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "AI playlist generation failed", e)
          _aiPlaylistState.value =
            AiPlaylistUiState.Error(
              message = e.localizedMessage ?: "No se pudo generar la playlist con IA.",
              selectedSource = currentSource,
            )
        }
      }
  }

  fun modifyAiPlaylist(modificationPrompt: String) {
    val cleanMod = modificationPrompt.trim()
    val current = _aiPlaylistState.value as? AiPlaylistUiState.Reviewing ?: return
    if (cleanMod.isEmpty()) return

    aiJob?.cancel()
    aiJob =
      viewModelScope.launch {
        _aiPlaylistState.value =
          AiPlaylistUiState.Generating(
            message = "Modificando playlist con Gemini…",
            previousDraft = current.draft,
          )
        try {
          val updated = aiPlaylistGenerator.modifyPlaylist(current.draft, cleanMod)
          _aiPlaylistState.value =
            AiPlaylistUiState.Reviewing(draft = updated, selectedSource = current.selectedSource)
        } catch (e: TimeoutCancellationException) {
          Log.e(TAG, "AI playlist modification timed out", e)
          _aiPlaylistState.value =
            AiPlaylistUiState.Error(
              message = "La modificación tardó demasiado. Puedes volver al borrador o reintentar.",
              previousDraft = current.draft,
              selectedSource = current.selectedSource,
            )
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "AI playlist modification failed", e)
          _aiPlaylistState.value =
            AiPlaylistUiState.Error(
              message = e.localizedMessage ?: "No se pudo modificar la playlist.",
              previousDraft = current.draft,
              selectedSource = current.selectedSource,
            )
        }
      }
  }

  fun restoreDraftFromError() {
    val err = _aiPlaylistState.value as? AiPlaylistUiState.Error ?: return
    val prev = err.previousDraft
    if (prev != null) {
      _aiPlaylistState.value =
        AiPlaylistUiState.Reviewing(draft = prev, selectedSource = err.selectedSource)
    } else {
      _aiPlaylistState.value = AiPlaylistUiState.Idle
    }
  }

  fun updateDraftPlaylistName(newName: String) {
    val current = _aiPlaylistState.value as? AiPlaylistUiState.Reviewing ?: return
    _aiPlaylistState.value = current.copy(draft = current.draft.copy(playlistName = newName))
  }

  fun removeSuggestedTrack(localId: String) {
    val current = _aiPlaylistState.value as? AiPlaylistUiState.Reviewing ?: return
    val updated = current.draft.tracks.filterNot { it.localId == localId }
    _aiPlaylistState.value = current.copy(draft = current.draft.copy(tracks = updated))
  }

  fun updateSuggestedTrack(localId: String, newTitle: String, newArtist: String) {
    val current = _aiPlaylistState.value as? AiPlaylistUiState.Reviewing ?: return
    val cleanTitle = newTitle.trim().ifEmpty { "Sin título" }
    val cleanArtist = newArtist.trim().ifEmpty { "Artista" }
    val updated =
      current.draft.tracks.map { t ->
        if (t.localId == localId) {
          t.copy(
            title = cleanTitle,
            artist = cleanArtist,
            searchQuery = "$cleanArtist $cleanTitle",
          )
        } else {
          t
        }
      }
    _aiPlaylistState.value = current.copy(draft = current.draft.copy(tracks = updated))
  }

  fun setAiWebSource(source: WebAudioSource) {
    val current = _aiPlaylistState.value as? AiPlaylistUiState.Reviewing ?: return
    _aiPlaylistState.value = current.copy(selectedSource = source)
  }

  fun confirmAndDownloadAiPlaylist() {
    val current = _aiPlaylistState.value as? AiPlaylistUiState.Reviewing ?: return
    val confirmedTracks = current.draft.tracks
    if (confirmedTracks.isEmpty()) return

    val initialQueued =
      current.draft.copy(
        playlistName = current.draft.playlistName.trim().ifEmpty { "Playlist IA" },
        tracks = confirmedTracks.map { it.copy(downloadStatus = WebDownloadStatus.QUEUED) },
      )

    aiJob?.cancel()
    aiJob =
      viewModelScope.launch {
        _aiPlaylistState.value =
          AiPlaylistUiState.Downloading(
            draft = initialQueued,
            selectedSource = current.selectedSource,
            completedCount = 0,
            totalCount = initialQueued.tracks.size,
          )

        val playlistId = repository.createPlaylist(initialQueued.playlistName)
        val savedTracks = mutableListOf<TrackEntity>()
        var workingDraft = initialQueued

        initialQueued.tracks.forEachIndexed { idx, item ->
          workingDraft =
            workingDraft.copy(
              tracks =
                workingDraft.tracks.map { t ->
                  if (t.localId == item.localId) {
                    t.copy(downloadStatus = WebDownloadStatus.SEARCHING, downloadProgress = 0)
                  } else {
                    t
                  }
                }
            )
          _aiPlaylistState.value =
            AiPlaylistUiState.Downloading(
              draft = workingDraft,
              selectedSource = current.selectedSource,
              completedCount = idx,
              totalCount = initialQueued.tracks.size,
            )

          val result =
            webAudioDownloader.downloadConfirmedTrack(
              suggestion = item,
              source = current.selectedSource,
              onProgress = { pct ->
                workingDraft =
                  workingDraft.copy(
                    tracks =
                      workingDraft.tracks.map { t ->
                        if (t.localId == item.localId) {
                          t.copy(
                            downloadStatus = WebDownloadStatus.DOWNLOADING,
                            downloadProgress = pct,
                          )
                        } else {
                          t
                        }
                      }
                  )
                _aiPlaylistState.value =
                  AiPlaylistUiState.Downloading(
                    draft = workingDraft,
                    selectedSource = current.selectedSource,
                    completedCount = idx,
                    totalCount = initialQueued.tracks.size,
                  )
              },
            )

          if (result != null) {
            val savedEntity = repository.insertOrGetTrack(result.track)
            if (playlistId > 0L) {
              repository.addTrackToPlaylist(playlistId, savedEntity.id)
            }
            savedTracks.add(savedEntity)
            workingDraft =
              workingDraft.copy(
                tracks =
                  workingDraft.tracks.map { t ->
                    if (t.localId == item.localId) {
                      t.copy(
                        downloadStatus = WebDownloadStatus.COMPLETED,
                        downloadProgress = 100,
                        errorDetail = result.sourceLabel,
                        downloadedTrackId = savedEntity.id,
                      )
                    } else {
                      t
                    }
                  }
              )
          } else {
            workingDraft =
              workingDraft.copy(
                tracks =
                  workingDraft.tracks.map { t ->
                    if (t.localId == item.localId) {
                      t.copy(
                        downloadStatus = WebDownloadStatus.FAILED,
                        errorDetail = "No disponible en la fuente web seleccionada",
                      )
                    } else {
                      t
                    }
                  }
              )
          }

          _aiPlaylistState.value =
            AiPlaylistUiState.Downloading(
              draft = workingDraft,
              selectedSource = current.selectedSource,
              completedCount = idx + 1,
              totalCount = initialQueued.tracks.size,
            )
        }

        _aiPlaylistState.value =
          AiPlaylistUiState.Completed(
            draft = workingDraft,
            playlistId = playlistId,
            downloadedTracks = savedTracks,
          )
        _statusMessage.value =
          if (savedTracks.isNotEmpty()) {
            "Playlist '${workingDraft.playlistName}' lista con ${savedTracks.size} canciones"
          } else {
            "No se pudieron descargar canciones de esa fuente web"
          }
      }
  }

  fun playAiCompletedPlaylist() {
    val completed = _aiPlaylistState.value as? AiPlaylistUiState.Completed ?: return
    val tracks = completed.downloadedTracks
    if (tracks.isNotEmpty()) {
      playTrack(tracks.first(), tracks)
    }
  }

  fun resetAiPlaylistCreator() {
    aiJob?.cancel()
    _aiPlaylistState.value = AiPlaylistUiState.Idle
  }

  // --- Local Library & Playback ---

  fun importAudioUris(uris: List<Uri>) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      val imported = repository.importUris(uris, forceVideo = false)
      _statusMessage.value =
        if (imported.size == 1) "1 canción importada" else "${imported.size} canciones importadas"
    }
  }

  fun importVideoUris(uris: List<Uri>) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      val imported = repository.importUris(uris, forceVideo = true)
      _statusMessage.value =
        if (imported.size == 1) "1 video importado" else "${imported.size} videos importados"
    }
  }

  fun loadSampleTracks(autoPlayFirst: Boolean = true) {
    viewModelScope.launch {
      val samples = repository.loadSampleTracks()
      if (samples.isNotEmpty()) {
        _statusMessage.value = "4 pistas de estudio cargadas"
        if (autoPlayFirst && _playbackState.value.currentTrack == null) {
          playTrack(samples.first(), samples)
        }
      }
    }
  }

  fun playTrack(track: TrackEntity, queueSource: List<TrackEntity> = audioTracks.value) {
    val activeQueue = if (queueSource.any { it.id == track.id }) queueSource else listOf(track)
    val startIndex = activeQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

    if (_playbackState.value.activeVideoTrack != null) {
      _playbackState.update { it.copy(activeVideoTrack = null, isVideoFloating = false) }
    }

    _playbackState.update {
      it.copy(
        queue = activeQueue,
        currentTrack = track,
        currentQueueIndex = startIndex,
        positionMs = 0L,
        durationMs = track.durationMs,
      )
    }

    val controller = mediaController
    if (controller != null) {
      val mediaItems = activeQueue.map { it.toMediaItem() }
      controller.setMediaItems(mediaItems, startIndex, 0L)
      controller.prepare()
      controller.setPlaybackParameters(PlaybackParameters(equalizerConfig.value.playbackSpeed))
      controller.play()
    }

    viewModelScope.launch { repository.recordPlay(track.id) }
  }

  fun playNextInQueue(track: TrackEntity) {
    val currentQueue = _playbackState.value.queue.toMutableList()
    if (currentQueue.isEmpty()) {
      playTrack(track, listOf(track))
      return
    }
    val insertAt = (_playbackState.value.currentQueueIndex + 1).coerceIn(0, currentQueue.size)
    currentQueue.add(insertAt, track)
    _playbackState.update { it.copy(queue = currentQueue) }
    mediaController?.addMediaItem(insertAt, track.toMediaItem())
    _statusMessage.value = "Añadida a continuación: ${track.title}"
  }

  fun jumpToQueueIndex(index: Int) {
    val queue = _playbackState.value.queue
    if (index !in queue.indices) return
    mediaController?.seekToDefaultPosition(index)
    mediaController?.play()
    _playbackState.update { it.copy(currentQueueIndex = index, currentTrack = queue[index]) }
  }

  fun removeFromQueue(index: Int) {
    val queue = _playbackState.value.queue.toMutableList()
    if (index !in queue.indices || queue.size <= 1) return
    queue.removeAt(index)
    mediaController?.removeMediaItem(index)
    val newIdx =
      when {
        index < _playbackState.value.currentQueueIndex -> _playbackState.value.currentQueueIndex - 1
        index == _playbackState.value.currentQueueIndex -> index.coerceAtMost(queue.lastIndex)
        else -> _playbackState.value.currentQueueIndex
      }
    _playbackState.update {
      it.copy(
        queue = queue,
        currentQueueIndex = newIdx,
        currentTrack = queue.getOrNull(newIdx),
      )
    }
  }

  fun togglePlayPause() {
    val controller = mediaController ?: return
    if (controller.isPlaying) {
      controller.pause()
    } else {
      if (controller.mediaItemCount == 0 && _playbackState.value.currentTrack != null) {
        playTrack(_playbackState.value.currentTrack!!, _playbackState.value.queue)
      } else {
        controller.play()
      }
    }
  }

  fun seekTo(positionMs: Long) {
    val clamped = positionMs.coerceAtLeast(0L)
    mediaController?.seekTo(clamped)
    _playbackState.update { it.copy(positionMs = clamped) }
  }

  fun skipNext() {
    val controller = mediaController ?: return
    if (controller.hasNextMediaItem()) {
      controller.seekToNextMediaItem()
    } else if (_playbackState.value.queue.isNotEmpty()) {
      controller.seekTo(0, 0L)
    }
  }

  fun skipPrevious() {
    val controller = mediaController ?: return
    if (controller.currentPosition > 3500L) {
      controller.seekTo(0L)
    } else if (controller.hasPreviousMediaItem()) {
      controller.seekToPreviousMediaItem()
    } else {
      controller.seekTo(0L)
    }
  }

  fun toggleShuffle() {
    val controller = mediaController ?: return
    val next = !controller.shuffleModeEnabled
    controller.shuffleModeEnabled = next
    _playbackState.update { it.copy(shuffleEnabled = next) }
  }

  fun cycleRepeatMode() {
    val controller = mediaController ?: return
    val next =
      when (controller.repeatMode) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_OFF
      }
    controller.repeatMode = next
    _playbackState.update { it.copy(repeatMode = next) }
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    mediaController?.setPlaybackParameters(PlaybackParameters(clamped))
    _playbackState.update { it.copy(playbackSpeed = clamped) }
    val updated = equalizerConfig.value.copy(playbackSpeed = clamped)
    viewModelScope.launch { repository.saveEqualizerConfig(updated) }
  }

  fun setSleepTimerMinutes(minutes: Int) {
    sleepTimerJob?.cancel()
    if (minutes <= 0) {
      _playbackState.update { it.copy(sleepTimerRemainingSec = 0) }
      return
    }
    val totalSec = minutes * 60
    _playbackState.update { it.copy(sleepTimerRemainingSec = totalSec) }
    sleepTimerJob =
      viewModelScope.launch {
        var remaining = totalSec
        while (remaining > 0) {
          delay(1000L)
          remaining--
          _playbackState.update { it.copy(sleepTimerRemainingSec = remaining) }
        }
        mediaController?.pause()
        _statusMessage.value = "Temporizador finalizado: reproducción pausada"
      }
  }

  fun openVideo(track: TrackEntity) {
    if (mediaController?.isPlaying == true) {
      mediaController?.pause()
    }
    _playbackState.update { it.copy(activeVideoTrack = track, isVideoFloating = false) }
    viewModelScope.launch { repository.recordPlay(track.id) }
  }

  fun setVideoFloating(floating: Boolean) {
    _playbackState.update { it.copy(isVideoFloating = floating) }
  }

  fun closeVideo() {
    _playbackState.update { it.copy(activeVideoTrack = null, isVideoFloating = false) }
  }

  fun toggleFavorite(track: TrackEntity) {
    val newFav = !track.isFavorite
    viewModelScope.launch { repository.toggleFavorite(track.id, newFav) }
    if (_playbackState.value.currentTrack?.id == track.id) {
      _playbackState.update { it.copy(currentTrack = track.copy(isFavorite = newFav)) }
    }
  }

  fun updateLyrics(trackId: Long, lyrics: String) {
    viewModelScope.launch { repository.updateLyrics(trackId, lyrics) }
    if (_playbackState.value.currentTrack?.id == trackId) {
      _playbackState.update { it.copy(currentTrack = it.currentTrack?.copy(lyrics = lyrics)) }
    }
    _statusMessage.value = "Letra guardada"
  }

  fun deleteTrack(track: TrackEntity) {
    viewModelScope.launch { repository.deleteTrack(track.id) }
    if (_playbackState.value.currentTrack?.id == track.id) {
      mediaController?.stop()
      _playbackState.update { it.copy(currentTrack = null, isPlaying = false) }
    }
  }

  fun createPlaylist(name: String) {
    viewModelScope.launch {
      val id = repository.createPlaylist(name)
      if (id > 0L) {
        _statusMessage.value = "Lista '$name' creada"
      }
    }
  }

  fun deletePlaylist(playlistId: Long) {
    viewModelScope.launch { repository.deletePlaylist(playlistId) }
  }

  fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
    viewModelScope.launch {
      repository.addTrackToPlaylist(playlistId, trackId)
      _statusMessage.value = "Canción añadida a la lista"
    }
  }

  fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
    viewModelScope.launch { repository.removeTrackFromPlaylist(playlistId, trackId) }
  }

  // --- Equalizer ---

  fun setEqEnabled(enabled: Boolean) {
    updateEqConfig(equalizerConfig.value.copy(enabled = enabled))
  }

  fun selectEqPreset(presetIndex: Int) {
    val preset = EqPresets.All.getOrNull(presetIndex) ?: return
    updateEqConfig(
      equalizerConfig.value.copy(
        enabled = true,
        presetIndex = presetIndex,
        bandLevels = preset.bandsMillibels,
      )
    )
  }

  fun setEqBandLevel(bandIndex: Int, levelMillibels: Int) {
    val bands = equalizerConfig.value.bandLevels.toMutableList()
    if (bandIndex !in bands.indices) return
    bands[bandIndex] = levelMillibels.coerceIn(-1500, 1500)
    updateEqConfig(
      equalizerConfig.value.copy(enabled = true, presetIndex = -1, bandLevels = bands)
    )
  }

  fun setBassBoostStrength(strength: Int) {
    updateEqConfig(equalizerConfig.value.copy(bassBoostStrength = strength.coerceIn(0, 1000)))
  }

  fun setReverbPreset(reverbPreset: Int) {
    updateEqConfig(equalizerConfig.value.copy(reverbPreset = reverbPreset))
  }

  private fun updateEqConfig(newConfig: EqualizerConfig) {
    AudioEffectsEngine.applyConfig(newConfig)
    viewModelScope.launch { repository.saveEqualizerConfig(newConfig) }
  }

  // --- Theme & Style Studio ---

  fun applyThemePreset(preset: ThemePreset) {
    val updated = AppThemeConfig.fromPreset(preset, themeConfig.value.customBackgroundUri)
    saveTheme(updated)
  }

  fun setPrimaryColor(argb: Int) {
    saveTheme(themeConfig.value.copy(presetId = "custom", primaryColorArgb = argb))
  }

  fun setSecondaryColor(argb: Int) {
    saveTheme(themeConfig.value.copy(presetId = "custom", secondaryColorArgb = argb))
  }

  fun setSurfaceMode(mode: SurfaceMode) {
    saveTheme(themeConfig.value.copy(presetId = "custom", surfaceMode = mode))
  }

  fun setCornerStyle(cornerStyle: CornerStyle) {
    saveTheme(themeConfig.value.copy(presetId = "custom", cornerStyle = cornerStyle))
  }

  fun setCardStyle(cardStyle: CardStyle) {
    saveTheme(themeConfig.value.copy(presetId = "custom", cardStyle = cardStyle))
  }

  fun setPlayerVisualStyle(visualStyle: PlayerVisualStyle) {
    saveTheme(themeConfig.value.copy(playerVisualStyle = visualStyle))
  }

  fun setFontStyle(fontStyle: FontStyleOption) {
    saveTheme(themeConfig.value.copy(fontStyle = fontStyle))
  }

  fun setAmbientGlowIntensity(intensity: Float) {
    saveTheme(themeConfig.value.copy(ambientGlowIntensity = intensity.coerceIn(0f, 1f)))
  }

  fun setCustomBackgroundUri(uri: Uri?) {
    saveTheme(themeConfig.value.copy(customBackgroundUri = uri?.toString()))
  }

  fun resetThemeDefaults() {
    saveTheme(AppThemeConfig())
    _statusMessage.value = "Estilos restablecidos"
  }

  private fun saveTheme(config: AppThemeConfig) {
    viewModelScope.launch { repository.saveThemeConfig(config) }
  }

  private fun TrackEntity.toMediaItem(): MediaItem {
    val metadata =
      MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .apply { artworkUri?.let { setArtworkUri(Uri.parse(it)) } }
        .build()
    return MediaItem.Builder()
      .setMediaId(id.toString())
      .setUri(Uri.parse(uri))
      .setMediaMetadata(metadata)
      .build()
  }

  override fun onCleared() {
    mediaController?.removeListener(playerListener)
    controllerFuture?.let { MediaController.releaseFuture(it) }
    super.onCleared()
  }
}
