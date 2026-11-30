package net.craftgame.metro.preview

import net.craftgame.metro.MetroPlugin
import net.craftgame.metro.geo.Point
import net.craftgame.metro.platform.Scheduler
import net.craftgame.metro.protection.ProtectionArea
import net.craftgame.metro.protection.ProtectionOutline
import net.craftgame.metro.util.Text
import net.craftgame.metro.util.toPoint
import org.bukkit.Bukkit
import org.bukkit.Particle
import org.bukkit.block.Block
import org.bukkit.entity.Player
import java.util.UUID

/**
 * Draws the outline of the protected area as particles: around players in editor mode, and for a moment around a
 * block that a player was not allowed to change. Main thread only.
 */
class ProtectionPreview(
    private val plugin: MetroPlugin,
) {
    private var task: Scheduler.Task? = null

    /** The refused block and the frames left to draw around it, per player. */
    private val flashes = HashMap<UUID, Flash>()

    /** When each player last got the refusal message, in milliseconds since the epoch. */
    private val lastNotice = HashMap<UUID, Long>()

    private class Flash(
        val centre: Point,
        var framesLeft: Int,
    )

    /** Starts the repeating draw task, replacing a running one. Its period is `preview.interval` ticks. */
    fun start() {
        task?.cancel()
        val interval = plugin.metroConfig.previewInterval.toLong()
        task = plugin.scheduler.repeat(interval, interval) { render() }
    }

    /**
     * Tells [player] that [block] is protected and outlines the area around it for a moment. Repeats within
     * [NOTICE_GAP_MS] are dropped, so holding the mouse button does not flood the action bar.
     */
    fun refuse(
        player: Player,
        block: Block,
    ) {
        val now = System.currentTimeMillis()
        val last = lastNotice[player.uniqueId]
        if (last != null && now - last < NOTICE_GAP_MS) return
        lastNotice[player.uniqueId] = now
        player.sendActionBar(Text.of(plugin.metroConfig.message("protection.refused")))
        if (!plugin.metroConfig.previewEnabled) return
        val flash = Flash(block.location.toPoint(), FLASH_FRAMES)
        flashes[player.uniqueId] = flash
        draw(player, plugin.protection.area(), flash.centre, FLASH_RADIUS)
    }

    fun forget(player: Player) {
        flashes.remove(player.uniqueId)
        lastNotice.remove(player.uniqueId)
    }

    private fun render() {
        if (!plugin.metroConfig.previewEnabled) {
            flashes.clear()
            return
        }
        val area = plugin.protection.area()
        val radius = plugin.metroConfig.previewRadius
        for (player in Bukkit.getOnlinePlayers()) {
            if (plugin.editManager.isEditing(player)) {
                draw(player, area, player.location.toPoint(), radius)
            }
        }
        val iterator = flashes.entries.iterator()
        while (iterator.hasNext()) {
            val (id, flash) = iterator.next()
            val player = Bukkit.getPlayer(id)
            if (player != null) draw(player, area, flash.centre, FLASH_RADIUS)
            flash.framesLeft--
            if (player == null || flash.framesLeft <= 0) iterator.remove()
        }
    }

    private fun draw(
        player: Player,
        area: ProtectionArea,
        centre: Point,
        radius: Int,
    ) {
        if (player.world.name != centre.world) return
        val options = Particle.DustOptions(plugin.metroConfig.protectionColor, DUST_SIZE)
        for (point in ProtectionOutline.around(area, centre.world, centre.x, centre.y, centre.z, radius)) {
            player.spawnParticle(Particle.DUST, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0, options)
        }
    }

    private companion object {
        /** Milliseconds between two refusal messages to one player. */
        const val NOTICE_GAP_MS = 1000L

        /** Preview frames the outline stays around a refused block. */
        const val FLASH_FRAMES = 4

        /** Blocks around a refused block within which the outline is drawn. */
        const val FLASH_RADIUS = 10

        const val DUST_SIZE = 1.0f
    }
}
