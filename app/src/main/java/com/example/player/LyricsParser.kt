package com.example.player

data class LyricLine(
  val timeMs: Long?,
  val text: String,
)

object LyricsParser {
  private val lrcRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]\s*(.*)""")

  fun parse(rawLyrics: String): List<LyricLine> {
    if (rawLyrics.isBlank()) return emptyList()
    val lines = rawLyrics.lines()
    val parsed = mutableListOf<LyricLine>()
    for (line in lines) {
      val trimmed = line.trim()
      if (trimmed.isEmpty()) continue
      val match = lrcRegex.matchEntire(trimmed)
      if (match != null) {
        val minutes = match.groupValues[1].toLongOrNull() ?: 0L
        val seconds = match.groupValues[2].toLongOrNull() ?: 0L
        val fracRaw = match.groupValues[3]
        val millis =
          when (fracRaw.length) {
            0 -> 0L
            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
            else -> fracRaw.take(3).toLongOrNull() ?: 0L
          }
        val text = match.groupValues[4].trim()
        if (text.isNotEmpty()) {
          parsed.add(LyricLine(timeMs = (minutes * 60_000L) + (seconds * 1_000L) + millis, text = text))
        }
      } else {
        parsed.add(LyricLine(timeMs = null, text = trimmed))
      }
    }
    return parsed
  }

  fun activeIndex(lines: List<LyricLine>, positionMs: Long): Int {
    var active = -1
    for (i in lines.indices) {
      val t = lines[i].timeMs ?: continue
      if (t <= positionMs + 150L) {
        active = i
      } else {
        break
      }
    }
    return active
  }
}
