package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Central palette presets and customizable accent swatches.
 * Edit these hex values directly or customize live inside the app's "Estilos" tab.
 */
object LargoPalettes {
  val DefaultPrimary = Color(0xFF00E5FF)
  val DefaultSecondary = Color(0xFFFF6B6B)

  val AccentSwatches: List<Pair<String, Color>> =
    listOf(
      "Cian Eléctrico" to Color(0xFF00E5FF),
      "Coral Neón" to Color(0xFFFF6B6B),
      "Esmeralda" to Color(0xFF10B981),
      "Ámbar Solar" to Color(0xFFFFB020),
      "Violeta Aura" to Color(0xFFA855F7),
      "Azul Cobalto" to Color(0xFF3B82F6),
      "Magenta Vivo" to Color(0xFFEC4899),
      "Lima Ácido" to Color(0xFF84CC16),
      "Rubí" to Color(0xFFEF4444),
      "Turquesa" to Color(0xFF14B8A6),
      "Índigo" to Color(0xFF6366F1),
      "Oro Cálido" to Color(0xFFF59E0B),
    )

  // Obsidian Electric (Default Lark-inspired dark studio)
  val ObsidianBg = Color(0xFF0B0F19)
  val ObsidianSurface = Color(0xFF131A2A)
  val ObsidianSurfaceHigh = Color(0xFF1C253B)
  val ObsidianOnSurface = Color(0xFFF3F6FC)
  val ObsidianOnSurfaceMuted = Color(0xFF9AA5BE)

  // AMOLED Pure Black
  val AmoledBg = Color(0xFF000000)
  val AmoledSurface = Color(0xFF0C0D12)
  val AmoledSurfaceHigh = Color(0xFF171923)

  // Slate Soft Dark
  val SlateBg = Color(0xFF161922)
  val SlateSurface = Color(0xFF1F2430)
  val SlateSurfaceHigh = Color(0xFF2A3040)

  // Paper Minimal Light
  val LightBg = Color(0xFFF6F7FB)
  val LightSurface = Color(0xFFFFFFFF)
  val LightSurfaceHigh = Color(0xFFEAEEF6)
  val LightOnSurface = Color(0xFF111827)
  val LightOnSurfaceMuted = Color(0xFF5C667A)
}
