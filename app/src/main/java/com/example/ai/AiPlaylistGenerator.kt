package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiPlaylistGenerator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

enum class WebDownloadStatus {
  PENDING_CONFIRMATION,
  QUEUED,
  SEARCHING,
  DOWNLOADING,
  COMPLETED,
  FAILED,
}

data class AiSuggestedTrack(
  val localId: String = UUID.randomUUID().toString(),
  val title: String,
  val artist: String,
  val album: String,
  val genre: String,
  val searchQuery: String,
  val reason: String,
  val downloadStatus: WebDownloadStatus = WebDownloadStatus.PENDING_CONFIRMATION,
  val downloadProgress: Int = 0,
  val errorDetail: String? = null,
  val downloadedTrackId: Long? = null,
)

data class AiPlaylistDraft(
  val playlistName: String,
  val description: String,
  val tracks: List<AiSuggestedTrack>,
)

class AiPlaylistGenerator {

  private val playlistSchema =
    Schema.obj(
      properties =
        mapOf(
          "playlistName" to
            Schema.string(description = "Catchy Spanish or matching-language playlist title"),
          "description" to
            Schema.string(description = "Short 1-sentence description of the playlist mood"),
          "tracks" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "title" to Schema.string(description = "Song title"),
                      "artist" to Schema.string(description = "Artist or band name"),
                      "album" to Schema.string(description = "Album or single name"),
                      "genre" to Schema.string(description = "Musical genre"),
                      "searchQuery" to
                        Schema.string(
                          description = "Clean 'artist title' query for web music search"
                        ),
                      "reason" to
                        Schema.string(
                          description = "Very short phrase explaining why it matches the prompt"
                        ),
                    )
                ),
              description = "List of 6 to 10 curated songs matching the user's request",
            ),
        )
    )

  private val systemInstructionContent =
    content {
      text(
        """
        Eres un curador musical experto integrado en Largo Player.
        Genera playlists coherentes, reales y variadas según el prompt del usuario (en español salvo que el prompt esté en otro idioma).
        Devuelve entre 6 y 10 canciones reales y bien conocidas o de catálogo abierto que encajen perfectamente con el estado de ánimo, género o actividad solicitada.
        El campo 'searchQuery' debe contener únicamente el nombre del artista y título de la canción sin símbolos raros para facilitar la búsqueda en catálogos web legales.
        """.trimIndent()
      )
    }

  private fun buildConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = playlistSchema
    maxOutputTokens = 4096
    thinkingConfig = thinkingConfig { thinkingLevel = level }
  }

  private val primaryModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = buildConfig(ThinkingLevel.LOW),
      systemInstruction = systemInstructionContent,
    )
  }

  private val fallbackModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = buildConfig(ThinkingLevel.MINIMAL),
      systemInstruction = systemInstructionContent,
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) throw e
      Log.w(TAG, "Primary model hit transient error; failing over", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun generatePlaylist(userPrompt: String): AiPlaylistDraft {
    val prompt =
      "Crea una playlist basada en esta petición del usuario: \"$userPrompt\""
    return streamAndParse(prompt)
  }

  suspend fun modifyPlaylist(
    currentDraft: AiPlaylistDraft,
    modificationInstruction: String,
  ): AiPlaylistDraft {
    val currentJson = JSONObject().apply {
      put("playlistName", currentDraft.playlistName)
      put("description", currentDraft.description)
      put(
        "tracks",
        JSONArray().apply {
          currentDraft.tracks.forEach { t ->
            put(
              JSONObject().apply {
                put("title", t.title)
                put("artist", t.artist)
                put("album", t.album)
                put("genre", t.genre)
                put("searchQuery", t.searchQuery)
                put("reason", t.reason)
              }
            )
          }
        },
      )
    }

    val prompt =
      """
      Esta es la playlist actual en borrador:
      $currentJson

      El usuario quiere modificarla con esta instrucción: "$modificationInstruction"
      Conserva las canciones que sigan aplicando y ajusta, reemplaza, quita o agrega canciones según la petición.
      """.trimIndent()

    return streamAndParse(prompt)
  }

  private suspend fun streamAndParse(prompt: String): AiPlaylistDraft {
    val jsonText =
      runWithFallback { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }

    if (jsonText.isBlank()) {
      throw IllegalStateException("La IA devolvió una respuesta vacía.")
    }

    val root = JSONObject(jsonText)
    val name = root.optString("playlistName", "Playlist IA").ifBlank { "Playlist IA" }
    val desc = root.optString("description", "").trim()
    val arr = root.getJSONArray("tracks")
    val tracks =
      (0 until arr.length()).map { i ->
        val obj = arr.getJSONObject(i)
        val title = obj.optString("title", "Sin título").ifBlank { "Sin título" }
        val artist = obj.optString("artist", "Artista").ifBlank { "Artista" }
        AiSuggestedTrack(
          title = title,
          artist = artist,
          album = obj.optString("album", "Selección IA").ifBlank { "Selección IA" },
          genre = obj.optString("genre", "Música").ifBlank { "Música" },
          searchQuery =
            obj.optString("searchQuery", "$artist $title").ifBlank { "$artist $title" },
          reason = obj.optString("reason", ""),
        )
      }

    return AiPlaylistDraft(playlistName = name, description = desc, tracks = tracks)
  }
}
