package com.example.data.media

import android.net.Uri
import com.example.data.local.EqualizerConfig
import com.example.data.local.LargoDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.ThemeAndSettingsStore
import com.example.data.local.TrackEntity
import com.example.ui.theme.AppThemeConfig
import kotlinx.coroutines.flow.Flow

class LargoRepository(
  private val dao: LargoDao,
  private val settingsStore: ThemeAndSettingsStore,
  private val importer: MediaImporter,
  private val sampleGenerator: SampleAudioGenerator,
) {
  val audioTracks: Flow<List<TrackEntity>> = dao.observeAudioTracks()
  val videoTracks: Flow<List<TrackEntity>> = dao.observeVideoTracks()
  val favoriteTracks: Flow<List<TrackEntity>> = dao.observeFavoriteTracks()
  val playlistsWithTracks: Flow<List<PlaylistWithTracks>> = dao.observePlaylistsWithTracks()
  val themeConfig: Flow<AppThemeConfig> = settingsStore.themeConfigFlow
  val equalizerConfig: Flow<EqualizerConfig> = settingsStore.equalizerConfigFlow

  suspend fun importUris(uris: List<Uri>, forceVideo: Boolean? = null): List<TrackEntity> {
    val imported = importer.importUris(uris, forceVideo)
    val saved = mutableListOf<TrackEntity>()
    for (track in imported) {
      val existing = dao.findByUri(track.uri)
      if (existing != null) {
        saved.add(existing)
      } else {
        val newId = dao.insertTrack(track)
        saved.add(track.copy(id = newId))
      }
    }
    return saved
  }

  suspend fun insertOrGetTrack(track: TrackEntity): TrackEntity {
    val existing = dao.findByUri(track.uri)
    if (existing != null) return existing
    val newId = dao.insertTrack(track)
    return track.copy(id = newId)
  }

  suspend fun loadSampleTracks(): List<TrackEntity> {
    val samples = sampleGenerator.createSampleTracks()
    val saved = mutableListOf<TrackEntity>()
    for (track in samples) {
      val existing = dao.findByUri(track.uri)
      if (existing != null) {
        saved.add(existing)
      } else {
        val newId = dao.insertTrack(track)
        saved.add(track.copy(id = newId))
      }
    }
    return saved
  }

  suspend fun toggleFavorite(trackId: Long, newFavorite: Boolean) {
    dao.setFavorite(trackId, newFavorite)
  }

  suspend fun updateLyrics(trackId: Long, lyrics: String) {
    dao.updateLyrics(trackId, lyrics)
  }

  suspend fun recordPlay(trackId: Long) {
    dao.recordPlay(trackId)
  }

  suspend fun deleteTrack(trackId: Long) {
    dao.deleteTrack(trackId)
  }

  suspend fun createPlaylist(name: String): Long {
    val clean = name.trim()
    if (clean.isEmpty()) return -1L
    return dao.insertPlaylist(PlaylistEntity(name = clean))
  }

  suspend fun deletePlaylist(playlistId: Long) {
    dao.deletePlaylist(playlistId)
  }

  suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
    dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId))
  }

  suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
    dao.removeTrackFromPlaylist(playlistId = playlistId, trackId = trackId)
  }

  suspend fun saveThemeConfig(config: AppThemeConfig) {
    settingsStore.saveThemeConfig(config)
  }

  suspend fun saveEqualizerConfig(config: EqualizerConfig) {
    settingsStore.saveEqualizerConfig(config)
  }
}
