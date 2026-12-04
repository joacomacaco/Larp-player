package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import com.example.data.local.EqualizerConfig

data class EqPresetSpec(
  val name: String,
  val bandsMillibels: List<Int>,
)

object EqPresets {
  val BandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

  val All: List<EqPresetSpec> =
    listOf(
      EqPresetSpec("Normal", listOf(0, 0, 0, 0, 0)),
      EqPresetSpec("Clásica", listOf(450, 300, -150, 350, 450)),
      EqPresetSpec("Dance", listOf(600, 100, 250, 450, 200)),
      EqPresetSpec("Flat", listOf(0, 0, 0, 0, 0)),
      EqPresetSpec("Folk", listOf(300, 100, 0, 200, -150)),
      EqPresetSpec("Heavy Metal", listOf(450, 150, 750, 300, 100)),
      EqPresetSpec("Hip Hop", listOf(550, 350, 0, 150, 350)),
      EqPresetSpec("Jazz", listOf(400, 200, -200, 250, 500)),
      EqPresetSpec("Pop", listOf(-150, 250, 450, 200, -150)),
      EqPresetSpec("Rock", listOf(500, 300, -100, 350, 550)),
    )

  val ReverbOptions: List<Pair<Int, String>> =
    listOf(
      PresetReverb.PRESET_NONE.toInt() to "Ninguna",
      PresetReverb.PRESET_SMALLROOM.toInt() to "Sala pequeña",
      PresetReverb.PRESET_MEDIUMROOM.toInt() to "Sala mediana",
      PresetReverb.PRESET_LARGEROOM.toInt() to "Sala grande",
      PresetReverb.PRESET_MEDIUMHALL.toInt() to "Auditorio",
      PresetReverb.PRESET_PLATE.toInt() to "Plato",
    )
}

/**
 * Safely attaches Android's hardware/DSP Equalizer, BassBoost, and PresetReverb to the active
 * Media3 ExoPlayer audio session.
 */
object AudioEffectsEngine {
  private var currentSessionId: Int = 0
  private var equalizer: Equalizer? = null
  private var bassBoost: BassBoost? = null
  private var presetReverb: PresetReverb? = null
  private var latestConfig: EqualizerConfig = EqualizerConfig()

  @Synchronized
  fun attachToSession(audioSessionId: Int) {
    if (audioSessionId == 0 || audioSessionId == currentSessionId) {
      applyConfig(latestConfig)
      return
    }
    releaseEffects()
    currentSessionId = audioSessionId

    runCatching { equalizer = Equalizer(0, audioSessionId) }
    runCatching { bassBoost = BassBoost(0, audioSessionId) }
    runCatching { presetReverb = PresetReverb(0, audioSessionId) }

    applyConfig(latestConfig)
  }

  @Synchronized
  fun applyConfig(config: EqualizerConfig) {
    latestConfig = config
    val eq = equalizer
    if (eq != null) {
      runCatching {
        eq.enabled = config.enabled
        val numBands = eq.numberOfBands.toInt()
        val range = eq.bandLevelRange
        val minLevel = range[0].toInt()
        val maxLevel = range[1].toInt()
        for (band in 0 until minOf(numBands, config.bandLevels.size)) {
          val clamped = config.bandLevels[band].coerceIn(minLevel, maxLevel).toShort()
          eq.setBandLevel(band.toShort(), clamped)
        }
      }
    }

    val bb = bassBoost
    if (bb != null) {
      runCatching {
        bb.enabled = config.enabled && config.bassBoostStrength > 0
        if (bb.strengthSupported) {
          bb.setStrength(config.bassBoostStrength.coerceIn(0, 1000).toShort())
        }
      }
    }

    val rev = presetReverb
    if (rev != null) {
      runCatching {
        rev.enabled = config.enabled && config.reverbPreset != PresetReverb.PRESET_NONE.toInt()
        rev.preset = config.reverbPreset.toShort()
      }
    }
  }

  @Synchronized
  fun releaseEffects() {
    runCatching { equalizer?.release() }
    runCatching { bassBoost?.release() }
    runCatching { presetReverb?.release() }
    equalizer = null
    bassBoost = null
    presetReverb = null
    currentSessionId = 0
  }
}
