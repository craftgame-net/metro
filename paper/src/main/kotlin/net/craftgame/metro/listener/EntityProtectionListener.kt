package net.craftgame.metro.listener

import org.bukkit.Material
import org.bukkit.entity.Minecart
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityInteractEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.world.PortalCreateEvent

/**
 * Keeps entities from triggering blocks of the protected area, and portals from being built into it.
 *
 * Handlers run at high priority and skip cancelled events, so a region plugin that denies a change still wins.
 */
class EntityProtectionListener(
    private val guard: ProtectionGuard,
) : Listener {
    /**
     * Mobs, items and arrows on plates, tripwires and wooden buttons. Players fire another event. Minecarts still
     * count, so a tripwire across the track can detect them.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onEntityInteract(event: EntityInteractEvent) {
        val ignored = event.entity !is Player && event.entity !is Minecart
        if (ignored && guard.isProtected(event.block)) event.isCancelled = true
    }

    /** A target block gives a signal when hit. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onProjectileHit(event: ProjectileHitEvent) {
        val block = event.hitBlock ?: return
        if (block.type != Material.TARGET || !guard.isProtected(block)) return
        if ((event.entity.shooter as? Player)?.let(guard::isEditing) != true) event.isCancelled = true
    }

    /** A nether portal carves a room for itself. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onPortalCreate(event: PortalCreateEvent) {
        if ((event.entity as? Player)?.let(guard::isEditing) == true) return
        if (event.blocks.any(guard::isProtected)) event.isCancelled = true
    }
}
