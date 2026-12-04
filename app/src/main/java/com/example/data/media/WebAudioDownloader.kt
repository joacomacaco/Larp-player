package com.example.data.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.ai.AiSuggestedTrack
import com.example.data.local.TrackEntity
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

private const val TAG = "WebAudioDownloader"

enum class WebAudioSource(val label: String, val subtitle: String) {
  AUTO(
    "Automático (Web abierta + Catálogo HD)",
    "Busca primero pistas completas libres (Audius / Archive.org) y si no, muestra HD del catálogo web.",
  ),
  AUDIUS_INDIE(
    "Audius (Completas independientes)",
    "Música independiente completa sin DRM.",
  ),
  ARCHIVE_CC(
    "Internet Archive (Completas CC)",
    "Audio de dominio público y Creative Commons en MP3.",
  ),
  ITUNES_CATALOG(
    "Catálogo Web (Muestras HD + Portada)",
    "Encuentra casi cualquier canción comercial con carátula HD.",
  ),
}

data class WebDownloadResult(
  val track: TrackEntity,
  val sourceLabel: String,
)

class WebAudioDownloader(private val context: Context) {
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val fallbackKeys = listOf("lofi", "synth", "acoustic", "ambient")

  private data class ResolvedRemoteAudio(
    val audioUrl: String,
    val extension: String,
    val mimeType: String,
    val artworkUrl: String?,
    val resolvedTitle: String?,
    val resolvedArtist: String?,
    val resolvedAlbum: String?,
    val sourceLabel: String,
  )

  suspend fun downloadConfirmedTrack(
    suggestion: AiSuggestedTrack,
    source: WebAudioSource,
    onProgress: (Int) -> Unit,
  ): WebDownloadResult? =
    withContext(Dispatchers.IO) {
      val query = suggestion.searchQuery.ifBlank { "${suggestion.artist} ${suggestion.title}" }
      val resolved =
        when (source) {
          WebAudioSource.AUTO ->
            resolveFromAudius(query)
              ?: resolveFromInternetArchive(query)
              ?: resolveFromItunes(query)
          WebAudioSource.AUDIUS_INDIE -> resolveFromAudius(query)
          WebAudioSource.ARCHIVE_CC -> resolveFromInternetArchive(query)
          WebAudioSource.ITUNES_CATALOG -> resolveFromItunes(query)
        } ?: return@withContext null

      val downloadDir = File(context.filesDir, "downloads").apply { mkdirs() }
      val safeBase =
        "${suggestion.artist}_${suggestion.title}"
          .lowercase()
          .replace(Regex("[^a-z0-9]+"), "_")
          .trim('_')
          .take(48)
          .ifBlank { "track" }
      val outFile = File(downloadDir, "${safeBase}_${abs(resolved.audioUrl.hashCode())}.${resolved.extension}")

      if (!outFile.exists() || outFile.length() < 1024L) {
        val ok = downloadFileWithProgress(resolved.audioUrl, outFile, onProgress)
        if (!ok) {
          runCatching { outFile.delete() }
          return@withContext null
        }
      } else {
        onProgress(100)
      }

      val localArtUri = resolved.artworkUrl?.let { downloadArtwork(it) }
      val durationMs = extractDurationMs(outFile)

      val finalTitle = resolved.resolvedTitle?.takeIf { it.isNotBlank() } ?: suggestion.title
      val finalArtist = resolved.resolvedArtist?.takeIf { it.isNotBlank() } ?: suggestion.artist
      val finalAlbum = resolved.resolvedAlbum?.takeIf { it.isNotBlank() } ?: suggestion.album

      val entity =
        TrackEntity(
          uri = Uri.fromFile(outFile).toString(),
          title = finalTitle,
          artist = finalArtist,
          album = finalAlbum,
          durationMs = durationMs,
          artworkUri = localArtUri,
          fallbackCoverKey = fallbackKeys[abs(finalTitle.hashCode()) % fallbackKeys.size],
          isVideo = false,
          mimeType = resolved.mimeType,
        )
      WebDownloadResult(track = entity, sourceLabel = resolved.sourceLabel)
    }

  private fun resolveFromItunes(query: String): ResolvedRemoteAudio? =
    runCatching {
      val encoded = URLEncoder.encode(query, "UTF-8")
      val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=3"
      val body = executeGetString(url) ?: return null
      val results = JSONObject(body).optJSONArray("results") ?: return null
      for (i in 0 until results.length()) {
        val item = results.getJSONObject(i)
        val previewUrl = item.optString("previewUrl")
        if (previewUrl.startsWith("http")) {
          val art =
            item.optString("artworkUrl100")
              .takeIf { it.startsWith("http") }
              ?.replace("100x100bb", "600x600bb")
          return ResolvedRemoteAudio(
            audioUrl = previewUrl,
            extension = "m4a",
            mimeType = "audio/mp4",
            artworkUrl = art,
            resolvedTitle = item.optString("trackName"),
            resolvedArtist = item.optString("artistName"),
            resolvedAlbum = item.optString("collectionName"),
            sourceLabel = "Catálogo Web",
          )
        }
      }
      null
    }.onFailure { Log.w(TAG, "iTunes lookup failed for '$query'", it) }.getOrNull()

  private fun resolveFromAudius(query: String): ResolvedRemoteAudio? =
    runCatching {
      val hostsJson = executeGetString("https://api.audius.co") ?: return null
      val hosts = JSONObject(hostsJson).optJSONArray("data") ?: return null
      if (hosts.length() == 0) return null
      val host = hosts.getString(0).trimEnd('/')
      val encoded = URLEncoder.encode(query, "UTF-8")
      val searchJson =
        executeGetString("$host/v1/tracks/search?query=$encoded&app_name=LargoPlayer") ?: return null
      val data = JSONObject(searchJson).optJSONArray("data") ?: return null
      for (i in 0 until minOf(data.length(), 3)) {
        val trackObj = data.getJSONObject(i)
        val id = trackObj.optString("id")
        if (id.isBlank()) continue
        val title = trackObj.optString("title")
        val userObj = trackObj.optJSONObject("user")
        val artist = userObj?.optString("name")
        val artObj = trackObj.optJSONObject("artwork")
        val art = artObj?.optString("480x480")?.takeIf { it.startsWith("http") }
          ?: artObj?.optString("150x150")?.takeIf { it.startsWith("http") }
        return ResolvedRemoteAudio(
          audioUrl = "$host/v1/tracks/$id/stream?app_name=LargoPlayer",
          extension = "mp3",
          mimeType = "audio/mpeg",
          artworkUrl = art,
          resolvedTitle = title,
          resolvedArtist = artist,
          resolvedAlbum = "Audius",
          sourceLabel = "Audius",
        )
      }
      null
    }.onFailure { Log.w(TAG, "Audius lookup failed for '$query'", it) }.getOrNull()

  private fun resolveFromInternetArchive(query: String): ResolvedRemoteAudio? =
    runCatching {
      val cleanQ = query.replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").trim()
      if (cleanQ.isBlank()) return null
      val encoded = URLEncoder.encode("$cleanQ AND mediatype:(audio)", "UTF-8")
      val searchUrl =
        "https://archive.org/advancedsearch.php?q=$encoded&fl[]=identifier,title,creator&rows=3&output=json"
      val searchBody = executeGetString(searchUrl) ?: return null
      val docs =
        JSONObject(searchBody).optJSONObject("response")?.optJSONArray("docs") ?: return null
      for (i in 0 until docs.length()) {
        val doc = docs.getJSONObject(i)
        val identifier = doc.optString("identifier")
        if (identifier.isBlank()) continue
        val filesJson =
          executeGetString("https://archive.org/metadata/$identifier/files") ?: continue
        val files = JSONObject(filesJson).optJSONArray("result") ?: continue
        for (j in 0 until files.length()) {
          val fileObj = files.getJSONObject(j)
          val name = fileObj.optString("name")
          val sizeBytes = fileObj.optString("size").toLongOrNull() ?: 0L
          val lower = name.lowercase()
          if ((lower.endsWith(".mp3") || lower.endsWith(".m4a")) && sizeBytes in 50_000L..25_000_000L) {
            val encodedFile = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
            val ext = if (lower.endsWith(".m4a")) "m4a" else "mp3"
            val mime = if (ext == "m4a") "audio/mp4" else "audio/mpeg"
            return ResolvedRemoteAudio(
              audioUrl = "https://archive.org/download/$identifier/$encodedFile",
              extension = ext,
              mimeType = mime,
              artworkUrl = "https://archive.org/services/img/$identifier",
              resolvedTitle = doc.optString("title"),
              resolvedArtist = doc.optString("creator"),
              resolvedAlbum = "Internet Archive",
              sourceLabel = "Internet Archive",
            )
          }
        }
      }
      null
    }.onFailure { Log.w(TAG, "Archive.org lookup failed for '$query'", it) }.getOrNull()

  private fun executeGetString(url: String): String? {
    val req = Request.Builder().url(url).header("User-Agent", "LargoPlayer/1.0").build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) return null
      return resp.body?.string()
    }
  }

  private fun downloadFileWithProgress(
    url: String,
    targetFile: File,
    onProgress: (Int) -> Unit,
  ): Boolean {
    return runCatching {
      val req = Request.Builder().url(url).header("User-Agent", "LargoPlayer/1.0").build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return false
        val body = resp.body ?: return false
        val totalBytes = body.contentLength()
        var downloaded = 0L
        val buffer = ByteArray(8192)
        body.byteStream().use { input ->
          FileOutputStream(targetFile).use { output ->
            while (true) {
              val read = input.read(buffer)
              if (read == -1) break
              output.write(buffer, 0, read)
              downloaded += read
              if (totalBytes > 0L) {
                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                onProgress(pct)
              }
            }
          }
        }
        onProgress(100)
        targetFile.length() > 1024L
      }
    }.onFailure { Log.w(TAG, "File download failed for $url", it) }.getOrDefault(false)
  }

  private fun downloadArtwork(artworkUrl: String): String? =
    runCatching {
      val artDir = File(context.filesDir, "artwork").apply { mkdirs() }
      val artFile = File(artDir, "web_art_${abs(artworkUrl.hashCode())}.jpg")
      if (artFile.exists() && artFile.length() > 512L) {
        return Uri.fromFile(artFile).toString()
      }
      val req = Request.Builder().url(artworkUrl).header("User-Agent", "LargoPlayer/1.0").build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        val bytes = resp.body?.bytes() ?: return null
        if (bytes.size < 512) return null
        FileOutputStream(artFile).use { it.write(bytes) }
        Uri.fromFile(artFile).toString()
      }
    }.getOrNull()

  private fun extractDurationMs(file: File): Long {
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(file.absolutePath)
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
      0L
    } finally {
      runCatching { retriever.release() }
    }
  }
}
