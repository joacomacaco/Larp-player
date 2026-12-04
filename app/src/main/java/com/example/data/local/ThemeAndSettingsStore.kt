package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeConfig
import com.example.ui.theme.CardStyle
import com.example.ui.theme.CornerStyle
import com.example.ui.theme.FontStyleOption
import com.example.ui.theme.PlayerVisualStyle
import com.example.ui.theme.SurfaceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.largoDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "largo_settings")

data class EqualizerConfig(
  val enabled: Boolean = true,
  val presetIndex: Int = 0, // 0 = Normal, -1 = Custom
  val bandLevels: List<Int> = listOf(0, 0, 0, 0, 0), // millibels (-1500..1500)
  val bassBoostStrength: Int = 250, // 0..1000
  val reverbPreset: Int = 0, // 0 = None .. 6
  val playbackSpeed: Float = 1.0f,
)

class ThemeAndSettingsStore(private val context: Context) {
  private object Keys {
    val PRESET_ID = stringPreferencesKey("theme_preset_id")
    val PRIMARY_ARGB = intPreferencesKey("theme_primary_argb")
    val SECONDARY_ARGB = intPreferencesKey("theme_secondary_argb")
    val SURFACE_MODE = stringPreferencesKey("theme_surface_mode")
    val CORNER_STYLE = stringPreferencesKey("theme_corner_style")
    val CARD_STYLE = stringPreferencesKey("theme_card_style")
    val PLAYER_VISUAL = stringPreferencesKey("theme_player_visual")
    val FONT_STYLE = stringPreferencesKey("theme_font_style")
    val AMBIENT_GLOW = floatPreferencesKey("theme_ambient_glow")
    val CUSTOM_BG_URI = stringPreferencesKey("theme_custom_bg_uri")

    val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
    val EQ_PRESET_INDEX = intPreferencesKey("eq_preset_index")
    val EQ_BANDS = stringPreferencesKey("eq_bands")
    val EQ_BASS_BOOST = intPreferencesKey("eq_bass_boost")
    val EQ_REVERB = intPreferencesKey("eq_reverb")
    val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
  }

  val themeConfigFlow: Flow<AppThemeConfig> =
    context.largoDataStore.data.map { prefs ->
      val defaults = AppThemeConfig()
      AppThemeConfig(
        presetId = prefs[Keys.PRESET_ID] ?: defaults.presetId,
        primaryColorArgb = prefs[Keys.PRIMARY_ARGB] ?: defaults.primaryColorArgb,
        secondaryColorArgb = prefs[Keys.SECONDARY_ARGB] ?: defaults.secondaryColorArgb,
        surfaceMode =
          prefs[Keys.SURFACE_MODE]?.let { runCatching { SurfaceMode.valueOf(it) }.getOrNull() }
            ?: defaults.surfaceMode,
        cornerStyle =
          prefs[Keys.CORNER_STYLE]?.let { runCatching { CornerStyle.valueOf(it) }.getOrNull() }
            ?: defaults.cornerStyle,
        cardStyle =
          prefs[Keys.CARD_STYLE]?.let { runCatching { CardStyle.valueOf(it) }.getOrNull() }
            ?: defaults.cardStyle,
        playerVisualStyle =
          prefs[Keys.PLAYER_VISUAL]?.let {
            runCatching { PlayerVisualStyle.valueOf(it) }.getOrNull()
          } ?: defaults.playerVisualStyle,
        fontStyle =
          prefs[Keys.FONT_STYLE]?.let { runCatching { FontStyleOption.valueOf(it) }.getOrNull() }
            ?: defaults.fontStyle,
        ambientGlowIntensity = prefs[Keys.AMBIENT_GLOW] ?: defaults.ambientGlowIntensity,
        customBackgroundUri = prefs[Keys.CUSTOM_BG_URI]?.takeIf { it.isNotBlank() },
      )
    }

  val equalizerConfigFlow: Flow<EqualizerConfig> =
    context.largoDataStore.data.map { prefs ->
      val bands =
        prefs[Keys.EQ_BANDS]?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 5 }
          ?: listOf(0, 0, 0, 0, 0)
      EqualizerConfig(
        enabled = prefs[Keys.EQ_ENABLED] ?: true,
        presetIndex = prefs[Keys.EQ_PRESET_INDEX] ?: 0,
        bandLevels = bands,
        bassBoostStrength = prefs[Keys.EQ_BASS_BOOST] ?: 250,
        reverbPreset = prefs[Keys.EQ_REVERB] ?: 0,
        playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
      )
    }

  suspend fun saveThemeConfig(config: AppThemeConfig) {
    context.largoDataStore.edit { prefs ->
      prefs[Keys.PRESET_ID] = config.presetId
      prefs[Keys.PRIMARY_ARGB] = config.primaryColorArgb
      prefs[Keys.SECONDARY_ARGB] = config.secondaryColorArgb
      prefs[Keys.SURFACE_MODE] = config.surfaceMode.name
      prefs[Keys.CORNER_STYLE] = config.cornerStyle.name
      prefs[Keys.CARD_STYLE] = config.cardStyle.name
      prefs[Keys.PLAYER_VISUAL] = config.playerVisualStyle.name
      prefs[Keys.FONT_STYLE] = config.fontStyle.name
      prefs[Keys.AMBIENT_GLOW] = config.ambientGlowIntensity
      if (config.customBackgroundUri != null) {
        prefs[Keys.CUSTOM_BG_URI] = config.customBackgroundUri
      } else {
        prefs.remove(Keys.CUSTOM_BG_URI)
      }
    }
  }

  suspend fun saveEqualizerConfig(config: EqualizerConfig) {
    context.largoDataStore.edit { prefs ->
      prefs[Keys.EQ_ENABLED] = config.enabled
      prefs[Keys.EQ_PRESET_INDEX] = config.presetIndex
      prefs[Keys.EQ_BANDS] = config.bandLevels.joinToString(",")
      prefs[Keys.EQ_BASS_BOOST] = config.bassBoostStrength
      prefs[Keys.EQ_REVERB] = config.reverbPreset
      prefs[Keys.PLAYBACK_SPEED] = config.playbackSpeed
    }
  }
}
