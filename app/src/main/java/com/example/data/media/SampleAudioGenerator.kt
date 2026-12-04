package com.example.data.media

import android.content.Context
import android.net.Uri
import com.example.data.local.TrackEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Generates real, playable PCM WAV soundscapes locally in app storage so users can immediately
 * test playback, synced LRC lyrics, and the 5-band Equalizer / Bass Boost without needing
 * pre-existing MP3 files on the device.
 */
class SampleAudioGenerator(private val context: Context) {

  private data class SampleSpec(
    val fileName: String,
    val title: String,
    val artist: String,
    val album: String,
    val coverKey: String,
    val chordFreqs: List<DoubleArray>,
    val bpm: Double,
    val lyrics: String,
  )

  suspend fun createSampleTracks(): List<TrackEntity> =
    withContext(Dispatchers.IO) {
      val dir = File(context.filesDir, "samples").apply { mkdirs() }
      val specs =
        listOf(
          SampleSpec(
            fileName = "lofi_midnight_rain.wav",
            title = "Lluvia de Medianoche",
            artist = "Estudio Lo-Fi",
            album = "Sesiones Nocturnas",
            coverKey = "lofi",
            chordFreqs =
              listOf(
                doubleArrayOf(220.0, 261.63, 329.63, 392.0), // Am7
                doubleArrayOf(174.61, 220.0, 261.63, 329.63), // Fmaj7
                doubleArrayOf(130.81, 196.0, 246.94, 329.63), // Cmaj7
                doubleArrayOf(196.0, 246.94, 293.66, 349.23), // G7
              ),
            bpm = 78.0,
            lyrics =
              """
              [00:00.50] Luces suaves tras el cristal
              [00:04.00] Cada acorde respira en calma
              [00:08.00] Sin pausas, sin ruido, solo música
              [00:12.00] El ritmo envuelve la madrugada
              [00:15.50] Sube los graves y déjate llevar
              """.trimIndent(),
          ),
          SampleSpec(
            fileName = "neon_horizon_synth.wav",
            title = "Horizonte Neón",
            artist = "Pulso Sintético",
            album = "Frecuencia 1984",
            coverKey = "synth",
            chordFreqs =
              listOf(
                doubleArrayOf(146.83, 220.0, 293.66, 349.23), // Dm
                doubleArrayOf(116.54, 174.61, 233.08, 293.66), // Bb
                doubleArrayOf(130.81, 196.0, 261.63, 329.63), // C
                doubleArrayOf(110.0, 164.81, 220.0, 277.18), // A
              ),
            bpm = 110.0,
            lyrics =
              """
              [00:00.50] Destellos cian en el horizonte
              [00:04.00] Motores encendidos bajo el neón
              [00:08.00] Ajusta el espectro a tu propio color
              [00:12.00] Frecuencias puras en alta definición
              [00:15.50] Viajando sin límites por la ciudad
              """.trimIndent(),
          ),
          SampleSpec(
            fileName = "warm_acoustic_breeze.wav",
            title = "Brisa Acústica",
            artist = "Alma de Madera",
            album = "Tarde Dorada",
            coverKey = "acoustic",
            chordFreqs =
              listOf(
                doubleArrayOf(196.0, 246.94, 293.66, 392.0), // G
                doubleArrayOf(164.81, 246.94, 329.63, 392.0), // Em7
                doubleArrayOf(130.81, 196.0, 261.63, 329.63), // C
                doubleArrayOf(146.83, 220.0, 293.66, 369.99), // D
              ),
            bpm = 92.0,
            lyrics =
              """
              [00:00.50] Cuerdas cálidas al caer el sol
              [00:04.00] Notas doradas llenan la habitación
              [00:08.00] Cada detalle suena limpio y natural
              [00:12.00] Un respiro acústico en tu reproductor
              [00:15.50] Melodía serena hasta el último compás
              """.trimIndent(),
          ),
          SampleSpec(
            fileName = "orbital_ambient_drift.wav",
            title = "Deriva Orbital",
            artist = "Eco Estelar",
            album = "Espacio Profundo",
            coverKey = "ambient",
            chordFreqs =
              listOf(
                doubleArrayOf(130.81, 196.0, 246.94, 293.66), // Cmaj9
                doubleArrayOf(110.0, 164.81, 220.0, 246.94), // Am9
                doubleArrayOf(174.61, 220.0, 261.63, 329.63), // Fmaj7
                doubleArrayOf(130.81, 196.0, 261.63, 329.63), // C
              ),
            bpm = 64.0,
            lyrics =
              """
              [00:00.50] Flotando entre ondas de baja frecuencia
              [00:04.50] El tiempo se detiene en gravedad cero
              [00:09.00] Capas armónicas en expansión constante
              [00:13.50] Sonido envolvente para concentrarse
              """.trimIndent(),
          ),
        )

      val durationSec = 18
      val durationMs = durationSec * 1000L
      specs.map { spec ->
        val file = File(dir, spec.fileName)
        if (!file.exists() || file.length() < 1024L) {
          writeWavFile(file, spec.chordFreqs, spec.bpm, durationSec)
        }
        TrackEntity(
          uri = Uri.fromFile(file).toString(),
          title = spec.title,
          artist = spec.artist,
          album = spec.album,
          durationMs = durationMs,
          artworkUri = null,
          fallbackCoverKey = spec.coverKey,
          lyrics = spec.lyrics,
          isVideo = false,
          mimeType = "audio/wav",
        )
      }
    }

  private fun writeWavFile(
    file: File,
    chords: List<DoubleArray>,
    bpm: Double,
    durationSec: Int,
  ) {
    val sampleRate = 22050
    val totalSamples = sampleRate * durationSec
    val bytesOut = ByteArrayOutputStream(totalSamples * 2 + 44)

    // 44-byte WAV header (PCM 16-bit mono)
    val dataSize = totalSamples * 2
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray())
    header.putInt(36 + dataSize)
    header.put("WAVE".toByteArray())
    header.put("fmt ".toByteArray())
    header.putInt(16) // PCM chunk size
    header.putShort(1.toShort()) // AudioFormat = PCM
    header.putShort(1.toShort()) // Channels = 1
    header.putInt(sampleRate)
    header.putInt(sampleRate * 2) // ByteRate
    header.putShort(2.toShort()) // BlockAlign
    header.putShort(16.toShort()) // BitsPerSample
    header.put("data".toByteArray())
    header.putInt(dataSize)
    bytesOut.write(header.array())

    val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
    val chordDuration = durationSec.toDouble() / chords.size
    val beatPeriod = 60.0 / bpm

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / sampleRate
      val chordIndex = ((t / chordDuration).toInt()).coerceIn(0, chords.lastIndex)
      val localT = t - chordIndex * chordDuration
      val chord = chords[chordIndex]

      // Gentle fade in/out on each chord & at track boundaries
      val chordEnv =
        (localT / 0.12).coerceAtMost(1.0) *
          ((chordDuration - localT) / 0.25).coerceAtMost(1.0)
      val globalEnv = (t / 0.3).coerceAtMost(1.0) * ((durationSec - t) / 0.6).coerceAtMost(1.0)

      // Subtle rhythmic pulse / pluck envelope per beat
      val beatPhase = (t % beatPeriod) / beatPeriod
      val pulse = 0.65 + 0.35 * exp(-beatPhase * 4.5)

      var sampleSum = 0.0
      for (n in chord.indices) {
        val freq = chord[n]
        // Warm fundamental + soft 2nd harmonic + gentle sub bass on root
        sampleSum += sin(2.0 * PI * freq * t) * 0.24
        sampleSum += sin(2.0 * PI * (freq * 2.0) * t) * 0.06
        if (n == 0) {
          sampleSum += sin(2.0 * PI * (freq * 0.5) * t) * 0.18
        }
      }

      val finalVal = (sampleSum * chordEnv * globalEnv * pulse).coerceIn(-0.95, 0.95)
      pcmBuffer.putShort((finalVal * Short.MAX_VALUE).toInt().toShort())
    }

    bytesOut.write(pcmBuffer.array())
    FileOutputStream(file).use { it.write(bytesOut.toByteArray()) }
  }
}
