package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "tracks")
data class TrackEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val uri: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val artworkUri: String? = null,
  val fallbackCoverKey: String = "lofi",
  val lyrics: String = "",
  val isFavorite: Boolean = false,
  val playCount: Int = 0,
  val lastPlayedAt: Long = 0L,
  val addedAt: Long = System.currentTimeMillis(),
  val isVideo: Boolean = false,
  val mimeType: String = "audio/mpeg",
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "playlist_track_cross_ref",
  primaryKeys = ["playlistId", "trackId"],
  foreignKeys =
    [
      ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = TrackEntity::class,
        parentColumns = ["id"],
        childColumns = ["trackId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index("trackId")],
)
data class PlaylistTrackCrossRef(
  val playlistId: Long,
  val trackId: Long,
  val addedOrder: Long = System.currentTimeMillis(),
)

data class PlaylistWithTracks(
  @Embedded val playlist: PlaylistEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "id",
    associateBy =
      Junction(
        value = PlaylistTrackCrossRef::class,
        parentColumn = "playlistId",
        entityColumn = "trackId",
      ),
  )
  val tracks: List<TrackEntity>,
)
