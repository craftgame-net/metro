package net.craftgame.metro.preview

import net.craftgame.metro.MetroPlugin
import net.craftgame.metro.platform.Scheduler
import net.craftgame.metro.protection.ProtectionArea
import net.craftgame.metro.protection.ProtectionOutline
import net.craftgame.metro.util.Text
import net.craftgame.metro.util.toPoint
import org.bukkit.Bukkit
import org.bukkit.Particle
import org.bukkit.entity.Player
import java.util.UUID

/**
 * Draws the outline of the protected area as particles around players in editor mode, and tells other players that
 * a block is protected. Main thread only.
 */
class ProtectionPreview(
    private val plugin: MetroPlugin,
) {
    private var task: Scheduler.Task? = null

    /** When each player last got the refusal message, in milliseconds since the epoch. */
    private val lastNotice = HashMap<UUID, Long>()

    /** Starts the repeating draw task, replacing a running one. Its period is `preview.interval` ticks. */
    fun start() {
        task?.cancel()
        val interval = plugin.metroConfig.previewInterval.toLong()
        task = plugin.scheduler.repeat(interval, interval) { render() }
    }

    /**
     * Tells [player] that a block is protected. Repeats within [NOTICE_GAP_MS] are dropped, so holding the mouse
     * button does not flood the action bar.
     */
    fun refuse(player: Player) {
        val now = System.currentTimeMillis()
        val last = lastNotice[player.uniqueId]
        if (last != null && now - last < NOTICE_GAP_MS) return
        lastNotice[player.uniqueId] = now
        player.sendActionBar(Text.of(plugin.metroConfig.message("protection.refused")))
    }

    fun forget(player: Player) {
        lastNotice.remove(player.uniqueId)
    }

    private fun render() {
        if (!plugin.metroConfig.previewEnabled) return
        val area = plugin.protection.area()
        for (player in Bukkit.getOnlinePlayers()) {
            if (plugin.editManager.isEditing(player)) draw(player, area)
        }
    }

    private fun draw(
        player: Player,
        area: ProtectionArea,
    ) {
        val centre = player.location.toPoint()
        val radius = plugin.metroConfig.previewRadius
        val options = Particle.DustOptions(plugin.metroConfig.protectionColor, DUST_SIZE)
        for (point in ProtectionOutline.around(area, centre.world, centre.x, centre.y, centre.z, radius)) {
            player.spawnParticle(Particle.DUST, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0, options)
        }
    }

    private companion object {
        /** Milliseconds between two refusal messages to one player. */
        const val NOTICE_GAP_MS = 1000L

        const val DUST_SIZE = 1.0f
    }
}
