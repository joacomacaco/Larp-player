package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalLargoThemeConfig = staticCompositionLocalOf { AppThemeConfig() }

private fun contrastOn(color: Color): Color =
  if (color.luminance() > 0.52f) Color(0xFF0A0E17) else Color(0xFFFFFFFF)

fun AppThemeConfig.toColorScheme(): ColorScheme {
  val primary = primaryColor
  val secondary = secondaryColor
  val onPrimary = contrastOn(primary)
  val onSecondary = contrastOn(secondary)

  return when (surfaceMode) {
    SurfaceMode.OBSIDIAN ->
      darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.20f),
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondary.copy(alpha = 0.18f),
        onSecondaryContainer = secondary,
        tertiary = secondary,
        background = LargoPalettes.ObsidianBg,
        onBackground = LargoPalettes.ObsidianOnSurface,
        surface = LargoPalettes.ObsidianSurface,
        onSurface = LargoPalettes.ObsidianOnSurface,
        surfaceVariant = LargoPalettes.ObsidianSurfaceHigh,
        onSurfaceVariant = LargoPalettes.ObsidianOnSurfaceMuted,
        surfaceContainerLowest = Color(0xFF070A12),
        surfaceContainerLow = Color(0xFF0F1422),
        surfaceContainer = LargoPalettes.ObsidianSurface,
        surfaceContainerHigh = LargoPalettes.ObsidianSurfaceHigh,
        surfaceContainerHighest = Color(0xFF25304B),
        outline = Color(0xFF2D3956),
        outlineVariant = Color(0xFF1F2840),
        error = Color(0xFFFF5C77),
      )

    SurfaceMode.AMOLED ->
      darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.22f),
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondary.copy(alpha = 0.20f),
        onSecondaryContainer = secondary,
        tertiary = secondary,
        background = LargoPalettes.AmoledBg,
        onBackground = Color(0xFFF6F8FC),
        surface = LargoPalettes.AmoledSurface,
        onSurface = Color(0xFFF6F8FC),
        surfaceVariant = LargoPalettes.AmoledSurfaceHigh,
        onSurfaceVariant = Color(0xFF9EA6BA),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF07080C),
        surfaceContainer = LargoPalettes.AmoledSurface,
        surfaceContainerHigh = LargoPalettes.AmoledSurfaceHigh,
        surfaceContainerHighest = Color(0xFF222634),
        outline = Color(0xFF2A2F40),
        outlineVariant = Color(0xFF181B25),
        error = Color(0xFFFF5C77),
      )

    SurfaceMode.SLATE ->
      darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.20f),
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondary.copy(alpha = 0.18f),
        onSecondaryContainer = secondary,
        tertiary = secondary,
        background = LargoPalettes.SlateBg,
        onBackground = Color(0xFFF1F5F9),
        surface = LargoPalettes.SlateSurface,
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = LargoPalettes.SlateSurfaceHigh,
        onSurfaceVariant = Color(0xFF94A3B8),
        surfaceContainerLowest = Color(0xFF10131A),
        surfaceContainerLow = Color(0xFF1A1E29),
        surfaceContainer = LargoPalettes.SlateSurface,
        surfaceContainerHigh = LargoPalettes.SlateSurfaceHigh,
        surfaceContainerHighest = Color(0xFF343C50),
        outline = Color(0xFF3E475D),
        outlineVariant = Color(0xFF282F40),
        error = Color(0xFFFF5C77),
      )

    SurfaceMode.LIGHT ->
      lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.16f),
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondary.copy(alpha = 0.16f),
        onSecondaryContainer = secondary,
        tertiary = secondary,
        background = LargoPalettes.LightBg,
        onBackground = LargoPalettes.LightOnSurface,
        surface = LargoPalettes.LightSurface,
        onSurface = LargoPalettes.LightOnSurface,
        surfaceVariant = LargoPalettes.LightSurfaceHigh,
        onSurfaceVariant = LargoPalettes.LightOnSurfaceMuted,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF8FAFC),
        surfaceContainer = LargoPalettes.LightSurface,
        surfaceContainerHigh = LargoPalettes.LightSurfaceHigh,
        surfaceContainerHighest = Color(0xFFDFE5F0),
        outline = Color(0xFFCBD5E1),
        outlineVariant = Color(0xFFE2E8F0),
        error = Color(0xFFDC2626),
      )
  }
}

fun CornerStyle.toShapes(): Shapes =
  Shapes(
    extraSmall = RoundedCornerShape(smallDp.dp),
    small = RoundedCornerShape(smallDp.dp),
    medium = RoundedCornerShape(mediumDp.dp),
    large = RoundedCornerShape(largeDp.dp),
    extraLarge = RoundedCornerShape((largeDp + 6).dp),
  )

@Composable
fun LargoPlayerTheme(
  themeConfig: AppThemeConfig = AppThemeConfig(),
  content: @Composable () -> Unit,
) {
  val colorScheme = themeConfig.toColorScheme()
  val shapes = themeConfig.cornerStyle.toShapes()
  val typography = largoTypography(themeConfig.fontStyle)

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = themeConfig.isLight
        controller.isAppearanceLightNavigationBars = themeConfig.isLight
      }
    }
  }

  CompositionLocalProvider(LocalLargoThemeConfig provides themeConfig) {
    MaterialTheme(
      colorScheme = colorScheme,
      shapes = shapes,
      typography = typography,
      content = content,
    )
  }
}
