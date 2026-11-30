package net.craftgame.metro.listener

import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.block.data.type.Chest
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockIgniteEvent
import org.bukkit.event.block.BlockMultiPlaceEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.block.SignChangeEvent
import org.bukkit.event.entity.EntityChangeBlockEvent
import org.bukkit.event.entity.EntityPlaceEvent
import org.bukkit.event.hanging.HangingPlaceEvent
import org.bukkit.event.player.PlayerBucketEmptyEvent
import org.bukkit.event.player.PlayerBucketFillEvent

/**
 * Keeps players who are not in editor mode, and mobs, from changing the blocks of the protected area or putting
 * entities into it.
 *
 * Handlers run at high priority, so a region plugin that allows a change cannot open the area, while one that denies
 * it still wins.
 */
class PlayerProtectionListener(
    private val guard: ProtectionGuard,
) : Listener {
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onBreak(event: BlockBreakEvent) {
        if (guard.refused(event.player, event.block)) {
            event.isCancelled = true
        } else if (guard.isEditing(event.player)) {
            guard.noteEditorBreak()
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onPlace(event: BlockPlaceEvent) {
        val blocks = (event as? BlockMultiPlaceEvent)?.replacedBlockStates?.map { it.block } ?: listOf(event.block)
        val block = blocks.firstOrNull(guard::isProtected) ?: protectedChestHalf(event.block) ?: return
        if (guard.refused(event.player, block)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onBucketEmpty(event: PlayerBucketEmptyEvent) {
        if (guard.refused(event.player, event.block)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onBucketFill(event: PlayerBucketFillEvent) {
        if (guard.refused(event.player, event.block)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onIgnite(event: BlockIgniteEvent) {
        val player = event.player
        val refused = if (player != null) guard.refused(player, event.block) else guard.isProtected(event.block)
        if (refused) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onEntityChange(event: EntityChangeBlockEvent) {
        val player = event.entity as? Player
        val refused = if (player != null) guard.refused(player, event.block) else guard.isProtected(event.block)
        if (refused) event.isCancelled = true
    }

    /** Minecarts, boats, armor stands and end crystals. The clicked block may be on the other side of the edge. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onEntityPlace(event: EntityPlaceEvent) {
        val player = event.player
        val target = event.entity.location.block
        val refused = if (player != null) guard.refused(player, target) else guard.isProtected(target)
        if (refused) event.isCancelled = true
    }

    /** Paintings and item frames. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onHangingPlace(event: HangingPlaceEvent) {
        val player = event.player
        val target = event.block.getRelative(event.blockFace)
        val refused = if (player != null) guard.refused(player, target) else guard.isProtected(target)
        if (refused) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onSignChange(event: SignChangeEvent) {
        if (guard.refused(event.player, event.block)) event.isCancelled = true
    }

    /**
     * Returns the protected chest that [block] joined into one double chest, or null. Opening the joined half from
     * outside the area would show the content of both.
     */
    private fun protectedChestHalf(block: Block): Block? {
        val chest = block.blockData as? Chest
        if (chest == null || chest.type == Chest.Type.SINGLE) return null
        return SIDES
            .filter { it != chest.facing && it != chest.facing.oppositeFace }
            .map { block.getRelative(it) }
            .firstOrNull { guard.isProtected(it) && (it.blockData as? Chest)?.facing == chest.facing }
    }

    private companion object {
        val SIDES = listOf(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST)
    }
}
