package net.craftgame.metro.edit

import net.craftgame.metro.MetroPlugin
import net.craftgame.metro.data.Line
import net.craftgame.metro.protection.ProtectionShape
import net.craftgame.metro.util.Text
import org.bukkit.entity.Player

/** Sets a line's protection from text typed in a command. The area changes with the next rebuild. */
object ProtectionEditor {
    private const val AUTO = "auto"

    /** Sets whether line [lineId] is protected from [raw]: `on`, `off` or `auto` (follow `protection.enabled`). */
    fun setEnabled(
        plugin: MetroPlugin,
        player: Player,
        lineId: String,
        raw: String,
    ) {
        val line = plugin.dataStore.lines[lineId]
        val value =
            when (raw.lowercase()) {
                "on" -> true
                "off" -> false
                else -> null
            }
        when {
            line == null -> player.sendMessage(Text.of(plugin.metroConfig.message("editor.line-not-found")))
            value == null && !raw.equals(AUTO, true) -> {
                val text = plugin.metroConfig.message("editor.invalid-protection-state", "state" to raw)
                player.sendMessage(Text.of(text))
            }
            else -> {
                line.protection.enabled = value
                saved(plugin, player, line)
            }
        }
    }

    /** Sets [size] of line [lineId] from [raw]: blocks from the size's minimum to [ProtectionShape.MAX], or `auto`. */
    fun setSize(
        plugin: MetroPlugin,
        player: Player,
        lineId: String,
        size: ProtectionShape.Size,
        raw: String,
    ) {
        val line = plugin.dataStore.lines[lineId]
        val auto = raw.equals(AUTO, true)
        val blocks = raw.toIntOrNull()?.takeIf(size::valid)
        when {
            line == null -> player.sendMessage(Text.of(plugin.metroConfig.message("editor.line-not-found")))
            blocks == null && !auto -> {
                val text =
                    plugin.metroConfig.message(
                        "editor.invalid-protection-size",
                        "blocks" to raw,
                        "min" to size.min.toString(),
                        "max" to ProtectionShape.MAX.toString(),
                    )
                player.sendMessage(Text.of(text))
            }
            else -> {
                line.protection[size] = blocks
                saved(plugin, player, line)
            }
        }
    }

    /** Returns the protection [line] gets, with the config filling what it does not set: `off` or its sizes. */
    fun describe(
        plugin: MetroPlugin,
        line: Line,
    ): String {
        val config = plugin.metroConfig
        val shape = line.protection.resolve(config.protection) ?: return config.message("item.state-off")
        return config.message(
            "editor.protection-shape",
            "each-side" to shape.eachSide.toString(),
            "below" to shape.below.toString(),
            "above" to shape.above.toString(),
        )
    }

    private fun saved(
        plugin: MetroPlugin,
        player: Player,
        line: Line,
    ) {
        if (!plugin.editManager.save(player)) return
        val value = describe(plugin, line)
        val text = plugin.metroConfig.message("editor.line-protection-set", "id" to line.id, "value" to value)
        player.sendMessage(Text.of(text))
        plugin.editManager.promptRebuild(player)
    }
}
