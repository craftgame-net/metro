package net.craftgame.metro.edit

import net.craftgame.metro.MetroPlugin
import net.craftgame.metro.util.HexColor
import net.craftgame.metro.util.Text
import org.bukkit.entity.Player

/** Sets the colour of a line from text typed in a command. */
object LineColorEditor {
    /** Sets the colour of line [lineId] from [raw]: `#RRGGBB`, or `auto` to unset it. */
    fun set(
        plugin: MetroPlugin,
        player: Player,
        lineId: String,
        raw: String,
    ) {
        val config = plugin.metroConfig
        val line = plugin.dataStore.lines[lineId]
        val color = HexColor.parse(raw)
        when {
            line == null -> player.sendMessage(Text.of(config.message("editor.line-not-found")))
            color == null && !raw.equals("auto", ignoreCase = true) ->
                player.sendMessage(Text.of(config.message("editor.invalid-color", "color" to raw)))
            else -> {
                line.color = color
                if (plugin.editManager.save(player)) {
                    val shown = color?.let { "&${HexColor.format(it)}${HexColor.format(it)}" }
                    val value = shown ?: config.message("item.auto")
                    val text = config.message("editor.line-color-set", "id" to line.id, "color" to value)
                    player.sendMessage(Text.of(text))
                }
            }
        }
    }
}
