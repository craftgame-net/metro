package net.craftgame.metro.listener

import net.craftgame.metro.MetroPlugin
import net.craftgame.metro.util.toPoint
import org.bukkit.Tag
import org.bukkit.block.Block
import org.bukkit.block.data.Openable
import org.bukkit.block.data.type.Switch
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockIgniteEvent
import org.bukkit.event.block.BlockMultiPlaceEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.block.SignChangeEvent
import org.bukkit.event.entity.EntityChangeBlockEvent
import org.bukkit.event.entity.EntityPlaceEvent
import org.bukkit.event.player.PlayerBucketEmptyEvent
import org.bukkit.event.player.PlayerBucketFillEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.InventoryHolder

/**
 * Keeps players who are not in editor mode, and mobs, from changing or using the blocks of the protected area. A
 * platform's `board` button or plate stays usable.
 *
 * Handlers run at high priority, so a region plugin that allows a change cannot open the area, while one that denies
 * it still wins.
 */
class PlayerProtectionListener(
    private val plugin: MetroPlugin,
    private val guard: ProtectionGuard,
) : Listener {
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onBreak(event: BlockBreakEvent) {
        if (guard.refused(event.player, event.block)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onPlace(event: BlockPlaceEvent) {
        val blocks = (event as? BlockMultiPlaceEvent)?.replacedBlockStates?.map { it.block } ?: listOf(event.block)
        val block = blocks.firstOrNull(guard::isProtected) ?: return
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

    /** Minecarts, boats, armor stands and end crystals. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onEntityPlace(event: EntityPlaceEvent) {
        val player = event.player
        val refused = if (player != null) guard.refused(player, event.block) else guard.isProtected(event.block)
        if (refused) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onSignChange(event: SignChangeEvent) {
        if (guard.refused(event.player, event.block)) event.isCancelled = true
    }

    /**
     * Levers, buttons, doors, trapdoors, gates, signs, containers and every other block that reacts to a click or a
     * step. Clicking a plain block is refused without a message, so eating or aiming in a tunnel stays quiet.
     */
    @EventHandler(priority = EventPriority.HIGH)
    fun onInteract(event: PlayerInteractEvent) {
        val block = event.clickedBlock
        if (block == null || !refusesUse(event, block)) return
        val stepped = event.action == Action.PHYSICAL
        if (!stepped && event.item?.type?.let(Tag.ITEMS_HOES::isTagged) == true) {
            event.setUseItemInHand(Event.Result.DENY)
        }
        val notice = !stepped && event.useInteractedBlock() != Event.Result.DENY && reacts(block)
        event.setUseInteractedBlock(Event.Result.DENY)
        if (notice) plugin.protectionPreview.refuse(event.player, block)
    }

    /** True when [event] clicks or steps on protected [block], the player is not editing and it is not a `board`. */
    private fun refusesUse(
        event: PlayerInteractEvent,
        block: Block,
    ): Boolean {
        val handled = event.action == Action.RIGHT_CLICK_BLOCK || event.action == Action.PHYSICAL
        return handled && guard.isProtected(block) && !guard.isEditing(event.player) && !isBoard(block)
    }

    private fun isBoard(block: Block): Boolean = plugin.dataStore.boardAt(block.location.toPoint()) != null

    private fun reacts(block: Block): Boolean =
        block.blockData is Openable ||
            block.blockData is Switch ||
            Tag.ALL_SIGNS.isTagged(block.type) ||
            block.getState(false) is InventoryHolder
}
