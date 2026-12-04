package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.player.LyricsParser
import com.example.ui.theme.AppThemeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Largo Player", appName)
  }

  @Test
  fun `lrc parser resolves active lyric line by timestamp`() {
    val raw =
      """
      [00:01.00] Primera línea
      [00:05.50] Segunda línea
      [00:10.00] Tercera línea
      """.trimIndent()
    val lines = LyricsParser.parse(raw)
    assertEquals(3, lines.size)
    assertEquals(0, LyricsParser.activeIndex(lines, 1500L))
    assertEquals(1, LyricsParser.activeIndex(lines, 6000L))
    assertEquals(2, LyricsParser.activeIndex(lines, 11000L))
  }

  @Test
  fun `theme presets preserve background uri when applied`() {
    val preset = AppThemeConfig.Presets.last()
    val config = AppThemeConfig.fromPreset(preset, existingBackgroundUri = "content://test/bg.jpg")
    assertEquals(preset.id, config.presetId)
    assertEquals(preset.primaryArgb, config.primaryColorArgb)
    assertTrue(config.customBackgroundUri == "content://test/bg.jpg")
  }
}
