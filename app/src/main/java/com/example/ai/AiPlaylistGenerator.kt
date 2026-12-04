package com.example.ai

import android.util.Log
import com.example.BuildConfig
import java.io.IOException
import java.io.InterruptedIOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiPlaylistGenerator"

// Si Google retira un modelo, cambiá estos nombres (lista: ai.google.dev/gemini-api/docs/models).
private const val PRIMARY_MODEL = "gemini-3.6-flash"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"

private class GeminiHttpException(val code: Int, message: String) : IOException(message)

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

  private val http = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).build()

  private fun stringSchema(description: String) =
    JSONObject().put("type", "STRING").put("description", description)

  private val playlistSchema: JSONObject =
    JSONObject().apply {
      put("type", "OBJECT")
      put(
        "properties",
        JSONObject().apply {
          put("playlistName", stringSchema("Catchy Spanish or matching-language playlist title"))
          put("description", stringSchema("Short 1-sentence description of the playlist mood"))
          put(
            "tracks",
            JSONObject().apply {
              put("type", "ARRAY")
              put("description", "List of 6 to 10 curated songs matching the user's request")
              put(
                "items",
                JSONObject().apply {
                  put("type", "OBJECT")
                  put(
                    "properties",
                    JSONObject().apply {
                      put("title", stringSchema("Song title"))
                      put("artist", stringSchema("Artist or band name"))
                      put("album", stringSchema("Album or single name"))
                      put("genre", stringSchema("Musical genre"))
                      put(
                        "searchQuery",
                        stringSchema("Clean 'artist title' query for web music search"),
                      )
                      put(
                        "reason",
                        stringSchema("Very short phrase explaining why it matches the prompt"),
                      )
                    },
                  )
                  put(
                    "required",
                    JSONArray(listOf("title", "artist", "album", "genre", "searchQuery", "reason")),
                  )
                },
              )
            },
          )
        },
      )
      put("required", JSONArray(listOf("playlistName", "description", "tracks")))
    }

  private val systemInstructionText =
    """
    Eres un curador musical experto integrado en Largo Player.
    Genera playlists coherentes, reales y variadas según el prompt del usuario (en español salvo que el prompt esté en otro idioma).
    Devuelve entre 6 y 10 canciones reales y bien conocidas o de catálogo abierto que encajen perfectamente con el estado de ánimo, género o actividad solicitada.
    El campo 'searchQuery' debe contener únicamente el nombre del artista y título de la canción sin símbolos raros para facilitar la búsqueda en catálogos web legales.
    """.trimIndent()

  private fun parseErrorMessage(body: String, code: Int): String {
    val apiMessage =
      try {
        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
      } catch (e: Exception) {
        ""
      }
    return if (apiMessage.isNotBlank()) "Error $code: $apiMessage" else "Error HTTP $code"
  }

  private fun extractText(responseJson: String): String {
    val parts =
      JSONObject(responseJson)
        .optJSONArray("candidates")
        ?.optJSONObject(0)
        ?.optJSONObject("content")
        ?.optJSONArray("parts")
    val sb = StringBuilder()
    if (parts != null) {
      for (i in 0 until parts.length()) {
        val part = parts.getJSONObject(i)
        if (part.optBoolean("thought", false)) continue
        sb.append(part.optString("text", ""))
      }
    }
    return sb.toString()
  }

  /** Llama a Gemini por REST. Es bloqueante: llamar siempre desde Dispatchers.IO. */
  private fun callModel(model: String, prompt: String, thinkingLevel: String, timeoutMs: Long): String {
    val apiKey = BuildConfig.GEMINI_API_KEY
    if (apiKey.isBlank()) {
      throw IllegalStateException(
        "Falta la GEMINI_API_KEY. Agregala en el archivo .env o como secret de GitHub y recompilá."
      )
    }

    val body =
      JSONObject().apply {
        put(
          "systemInstruction",
          JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstructionText))),
        )
        put(
          "contents",
          JSONArray()
            .put(
              JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            ),
        )
        put(
          "generationConfig",
          JSONObject().apply {
            put("responseMimeType", "application/json")
            put("responseSchema", playlistSchema)
            put("maxOutputTokens", 8192)
            put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevel))
          },
        )
      }

    val request =
      Request.Builder()
        .url("$API_BASE/$model:generateContent")
        .header("x-goog-api-key", apiKey)
        .post(body.toString().toRequestBody("application/json".toMediaType()))
        .build()

    http.newBuilder().callTimeout(timeoutMs, TimeUnit.MILLISECONDS).build().newCall(request).execute().use {
      response ->
      val text = response.body?.string().orEmpty()
      if (!response.isSuccessful) {
        throw GeminiHttpException(response.code, parseErrorMessage(text, response.code))
      }
      return extractText(text)
    }
  }

  // Errores que justifican probar con el modelo de respaldo (sobrecarga, timeout, modelo inexistente).
  private fun shouldFallback(e: Exception): Boolean =
    when (e) {
      is GeminiHttpException -> e.code in listOf(404, 429, 500, 503, 504)
      is InterruptedIOException -> true
      else -> false
    }

  private suspend fun runWithFallback(prompt: String): String =
    withContext(Dispatchers.IO) {
      try {
        callModel(PRIMARY_MODEL, prompt, "low", PRIMARY_TIMEOUT_MS)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        if (!shouldFallback(e)) throw e
        Log.w(TAG, "Modelo principal falló (${e.message}); probando respaldo", e)
        callModel(FALLBACK_MODEL, prompt, "minimal", FALLBACK_TIMEOUT_MS)
      }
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
    val jsonText = runWithFallback(prompt)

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
