package com.example.data.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.TrackEntity
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaImporter(private val context: Context) {
  private val fallbackKeys = listOf("lofi", "synth", "acoustic", "ambient")

  suspend fun importUris(uris: List<Uri>, forceVideo: Boolean? = null): List<TrackEntity> =
    withContext(Dispatchers.IO) {
      uris.mapNotNull { uri -> importSingleUri(uri, forceVideo) }
    }

  private fun importSingleUri(uri: Uri, forceVideo: Boolean?): TrackEntity? {
    try {
      context.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    } catch (_: SecurityException) {
      // Some providers (e.g., Photo Picker) grant temporary or non-persistable read access.
    }

    val mimeType = context.contentResolver.getType(uri) ?: if (forceVideo == true) "video/mp4" else "audio/mpeg"
    val isVideo = forceVideo ?: mimeType.startsWith("video/")
    val displayName = queryDisplayName(uri) ?: if (isVideo) "Video sin título" else "Pista sin título"
    val cleanFileTitle = displayName.substringBeforeLast('.').ifBlank { displayName }

    val retriever = MediaMetadataRetriever()
    var title = cleanFileTitle
    var artist = if (isVideo) "Video local" else "Artista desconocido"
    var album = if (isVideo) "Videos del dispositivo" else "Biblioteca local"
    var durationMs = 0L
    var artworkUri: String? = null

    try {
      retriever.setDataSource(context, uri)
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let {
        title = it
      }
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let {
        artist = it
      }
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let {
        album = it
      }
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let {
        durationMs = it
      }

      val artDir = File(context.filesDir, "artwork").apply { mkdirs() }
      val artFile = File(artDir, "art_${abs(uri.toString().hashCode())}.jpg")

      if (isVideo) {
        val frame =
          retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(0L)
        if (frame != null) {
          FileOutputStream(artFile).use { out ->
            frame.compress(Bitmap.CompressFormat.JPEG, 85, out)
          }
          frame.recycle()
          artworkUri = Uri.fromFile(artFile).toString()
        }
      } else {
        val embedded = retriever.embeddedPicture
        if (embedded != null && embedded.isNotEmpty()) {
          FileOutputStream(artFile).use { out -> out.write(embedded) }
          artworkUri = Uri.fromFile(artFile).toString()
        }
      }
    } catch (_: Exception) {
      // Proceed with fallback metadata if MediaMetadataRetriever fails on a specific format.
    } finally {
      runCatching { retriever.release() }
    }

    val fallbackKey = fallbackKeys[abs(title.hashCode()) % fallbackKeys.size]

    return TrackEntity(
      uri = uri.toString(),
      title = title,
      artist = artist,
      album = album,
      durationMs = durationMs.coerceAtLeast(0L),
      artworkUri = artworkUri,
      fallbackCoverKey = fallbackKey,
      isVideo = isVideo,
      mimeType = mimeType,
    )
  }

  private fun queryDisplayName(uri: Uri): String? {
    if (uri.scheme == "file") return uri.lastPathSegment
    return runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (index >= 0) cursor.getString(index) else null
        } else null
      }
    }.getOrNull()
  }
}
