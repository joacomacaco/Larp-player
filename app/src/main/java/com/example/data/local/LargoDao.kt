package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LargoDao {
  @Query("SELECT * FROM tracks WHERE isVideo = 0 ORDER BY addedAt DESC")
  fun observeAudioTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE isVideo = 1 ORDER BY addedAt DESC")
  fun observeVideoTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE isFavorite = 1 AND isVideo = 0 ORDER BY title ASC")
  fun observeFavoriteTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE uri = :uri LIMIT 1")
  suspend fun findByUri(uri: String): TrackEntity?

  @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
  suspend fun findById(id: Long): TrackEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTrack(track: TrackEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTracks(tracks: List<TrackEntity>)

  @Query("UPDATE tracks SET isFavorite = :isFavorite WHERE id = :trackId")
  suspend fun setFavorite(trackId: Long, isFavorite: Boolean)

  @Query("UPDATE tracks SET lyrics = :lyrics WHERE id = :trackId")
  suspend fun updateLyrics(trackId: Long, lyrics: String)

  @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedAt = :timestamp WHERE id = :trackId")
  suspend fun recordPlay(trackId: Long, timestamp: Long = System.currentTimeMillis())

  @Query("DELETE FROM tracks WHERE id = :trackId")
  suspend fun deleteTrack(trackId: Long)

  @Transaction
  @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
  fun observePlaylistsWithTracks(): Flow<List<PlaylistWithTracks>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlaylist(playlist: PlaylistEntity): Long

  @Query("DELETE FROM playlists WHERE id = :playlistId")
  suspend fun deletePlaylist(playlistId: Long)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun addTrackToPlaylist(crossRef: PlaylistTrackCrossRef)

  @Query("DELETE FROM playlist_track_cross_ref WHERE playlistId = :playlistId AND trackId = :trackId")
  suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)
}
