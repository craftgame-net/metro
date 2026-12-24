package net.craftgame.metro.data

import net.craftgame.metro.protection.Protection

/**
 * An ordered group of stations, kept as ids. [icon] is an item name such as `COMPASS`. [speed] is blocks per tick;
 * null is unset, so `speed.cruise` applies. [color] is `0xRRGGBB`; null is unset. [protection] holds the line's own
 * protection settings.
 */
data class Line(
    val id: String,
    var display: String,
    var icon: String = "COMPASS",
    val stations: MutableList<String> = ArrayList(),
    var speed: Double? = null,
    var color: Int? = null,
    val protection: Protection = Protection(),
)
