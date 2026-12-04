package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

enum class SurfaceMode(val label: String) {
  OBSIDIAN("Obsidiana"),
  AMOLED("Negro AMOLED"),
  SLATE("Pizarra"),
  LIGHT("Claro"),
}

enum class CornerStyle(val label: String, val smallDp: Int, val mediumDp: Int, val largeDp: Int) {
  SHARP("Recto", 4, 6, 8),
  ROUNDED("Suave", 10, 16, 22),
  PILL("Píldora", 16, 24, 32),
}

enum class CardStyle(val label: String) {
  GLASS("Cristal"),
  ELEVATED("Elevado"),
  OUTLINED("Contorno"),
}

enum class PlayerVisualStyle(val label: String) {
  VINYL("Vinilo"),
  MODERN_COVER("Portada"),
  SPECTRUM("Espectro"),
}

enum class FontStyleOption(val label: String) {
  JAKARTA("Jakarta Sans"),
  SPACE_GROTESK("Space Grotesk"),
  OUTFIT("Outfit"),
  MONO("JetBrains Mono"),
}

data class ThemePreset(
  val id: String,
  val name: String,
  val primaryArgb: Int,
  val secondaryArgb: Int,
  val surfaceMode: SurfaceMode,
  val cornerStyle: CornerStyle,
  val cardStyle: CardStyle,
  val playerVisualStyle: PlayerVisualStyle,
  val fontStyle: FontStyleOption,
)

/**
 * Single source of truth for app colors, shapes, typography, and visual style.
 * Persisted via DataStore and editable live in-app or directly here in code.
 */
data class AppThemeConfig(
  val presetId: String = "obsidian_electric",
  val primaryColorArgb: Int = LargoPalettes.DefaultPrimary.toArgb(),
  val secondaryColorArgb: Int = LargoPalettes.DefaultSecondary.toArgb(),
  val surfaceMode: SurfaceMode = SurfaceMode.OBSIDIAN,
  val cornerStyle: CornerStyle = CornerStyle.ROUNDED,
  val cardStyle: CardStyle = CardStyle.GLASS,
  val playerVisualStyle: PlayerVisualStyle = PlayerVisualStyle.VINYL,
  val fontStyle: FontStyleOption = FontStyleOption.JAKARTA,
  val ambientGlowIntensity: Float = 0.75f,
  val customBackgroundUri: String? = null,
) {
  val primaryColor: Color
    get() = Color(primaryColorArgb)

  val secondaryColor: Color
    get() = Color(secondaryColorArgb)

  val isLight: Boolean
    get() = surfaceMode == SurfaceMode.LIGHT

  companion object {
    val Presets: List<ThemePreset> =
      listOf(
        ThemePreset(
          id = "obsidian_electric",
          name = "Obsidiana Eléctrica",
          primaryArgb = 0xFF00E5FF.toInt(),
          secondaryArgb = 0xFFFF6B6B.toInt(),
          surfaceMode = SurfaceMode.OBSIDIAN,
          cornerStyle = CornerStyle.ROUNDED,
          cardStyle = CardStyle.GLASS,
          playerVisualStyle = PlayerVisualStyle.VINYL,
          fontStyle = FontStyleOption.JAKARTA,
        ),
        ThemePreset(
          id = "emerald_forest",
          name = "Bosque Esmeralda",
          primaryArgb = 0xFF10B981.toInt(),
          secondaryArgb = 0xFF84CC16.toInt(),
          surfaceMode = SurfaceMode.SLATE,
          cornerStyle = CornerStyle.ROUNDED,
          cardStyle = CardStyle.ELEVATED,
          playerVisualStyle = PlayerVisualStyle.SPECTRUM,
          fontStyle = FontStyleOption.OUTFIT,
        ),
        ThemePreset(
          id = "coral_sunset",
          name = "Atardecer Coral",
          primaryArgb = 0xFFFF6B6B.toInt(),
          secondaryArgb = 0xFFFFB020.toInt(),
          surfaceMode = SurfaceMode.OBSIDIAN,
          cornerStyle = CornerStyle.PILL,
          cardStyle = CardStyle.GLASS,
          playerVisualStyle = PlayerVisualStyle.MODERN_COVER,
          fontStyle = FontStyleOption.SPACE_GROTESK,
        ),
        ThemePreset(
          id = "cyber_amoled",
          name = "Neón AMOLED",
          primaryArgb = 0xFFA855F7.toInt(),
          secondaryArgb = 0xFF00E5FF.toInt(),
          surfaceMode = SurfaceMode.AMOLED,
          cornerStyle = CornerStyle.SHARP,
          cardStyle = CardStyle.OUTLINED,
          playerVisualStyle = PlayerVisualStyle.SPECTRUM,
          fontStyle = FontStyleOption.MONO,
        ),
        ThemePreset(
          id = "minimal_paper",
          name = "Papel Minimal",
          primaryArgb = 0xFF3B82F6.toInt(),
          secondaryArgb = 0xFF14B8A6.toInt(),
          surfaceMode = SurfaceMode.LIGHT,
          cornerStyle = CornerStyle.ROUNDED,
          cardStyle = CardStyle.ELEVATED,
          playerVisualStyle = PlayerVisualStyle.MODERN_COVER,
          fontStyle = FontStyleOption.JAKARTA,
        ),
        ThemePreset(
          id = "crimson_cinema",
          name = "Rubí Cinemático",
          primaryArgb = 0xFFEF4444.toInt(),
          secondaryArgb = 0xFFF59E0B.toInt(),
          surfaceMode = SurfaceMode.AMOLED,
          cornerStyle = CornerStyle.ROUNDED,
          cardStyle = CardStyle.GLASS,
          playerVisualStyle = PlayerVisualStyle.VINYL,
          fontStyle = FontStyleOption.OUTFIT,
        ),
      )

    fun fromPreset(preset: ThemePreset, existingBackgroundUri: String? = null): AppThemeConfig =
      AppThemeConfig(
        presetId = preset.id,
        primaryColorArgb = preset.primaryArgb,
        secondaryColorArgb = preset.secondaryArgb,
        surfaceMode = preset.surfaceMode,
        cornerStyle = preset.cornerStyle,
        cardStyle = preset.cardStyle,
        playerVisualStyle = preset.playerVisualStyle,
        fontStyle = preset.fontStyle,
        customBackgroundUri = existingBackgroundUri,
      )
  }
}
