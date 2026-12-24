package net.craftgame.metro.util

import java.util.Locale

/** Reads and writes colours as `#RRGGBB`. */
object HexColor {
    private const val RADIX = 16
    private val pattern = Regex("#?([0-9a-fA-F]{6})")

    /** Returns the colour as `0xRRGGBB`, or null for other text. The `#` may be left out. */
    fun parse(raw: String): Int? = pattern.matchEntire(raw.trim())?.let { it.groupValues[1].toInt(RADIX) }

    fun format(rgb: Int): String = String.format(Locale.ROOT, "#%06X", rgb)
}
