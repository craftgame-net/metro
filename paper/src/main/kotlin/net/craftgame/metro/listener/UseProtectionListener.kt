package net.craftgame.metro.listener

import net.craftgame.metro.MetroPlugin
import net.craftgame.metro.util.toPoint
import org.bukkit.GameMode
import org.bukkit.Material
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
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.InventoryHolder

/**
 * Keeps players who are not in editor mode from using the blocks of the protected area. A platform's `board` button
 * or plate stays usable.
 *
 * Runs at high priority, so a region plugin that allows a use cannot open the area, while one that denies it still
 * wins.
 */
class UseProtectionListener(
    private val plugin: MetroPlugin,
    private val guard: ProtectionGuard,
) : Listener {
    /**
     * A click or a step on a protected block. A click with an item that does nothing to a plain block is refused
     * without a message, so eating or aiming in a tunnel stays quiet.
     */
    @EventHandler(priority = EventPriority.HIGH)
    fun onInteract(event: PlayerInteractEvent) {
        val block = event.clickedBlock
        if (block == null || !refusesUse(event, block)) return
        val stepped = event.action == Action.PHYSICAL
        if (!stepped && placesAgainst(event, block)) {
            sneakForClick(event.player)
            return
        }
        val allowed = !stepped && event.useInteractedBlock() != Event.Result.DENY
        val notice = allowed && (reacts(block) || worksOnBlocks(event.item?.type))
        event.setUseInteractedBlock(Event.Result.DENY)
        if (notice) plugin.protectionPreview.refuse(event.player)
    }

    /**
     * True when the click places a block, an entity or fire next to [block] without using it. A block that reacts to
     * a click counts only for a sneaking player. A spectator opens containers even while sneaking.
     */
    private fun placesAgainst(
        event: PlayerInteractEvent,
        block: Block,
    ): Boolean {
        val type = event.item?.type
        val places = type != null && (type in PLACERS || type.asItemType().let { it != null && it.hasBlockType() })
        val player = event.player
        val allowed = event.useInteractedBlock() != Event.Result.DENY && player.gameMode != GameMode.SPECTATOR
        return places && allowed && (player.isSneaking || !reacts(block))
    }

    /**
     * Makes the server treat the current click as a sneaking one until the next tick. It then uses the item in hand
     * and not the clicked block. Denying that use instead would also skip the item, so nothing could be placed
     * against the area from outside. The place events still refuse what would land inside it.
     */
    private fun sneakForClick(player: Player) {
        if (player.isSneaking) return
        player.isSneaking = true
        plugin.scheduler.later { player.isSneaking = false }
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
            block.type in USABLE ||
            USABLE_TAGS.any { it.isTagged(block.type) } ||
            block.getState(false) is InventoryHolder

    private fun worksOnBlocks(item: Material?): Boolean {
        if (item == null) return false
        return item in BLOCK_TOOLS || BLOCK_TOOL_TAGS.any { it.isTagged(item) }
    }

    private companion object {
        /** Items that are not blocks and place an entity or fire. The place events refuse these inside the area. */
        val PLACERS =
            setOf(
                Material.MINECART,
                Material.CHEST_MINECART,
                Material.FURNACE_MINECART,
                Material.HOPPER_MINECART,
                Material.TNT_MINECART,
                Material.ARMOR_STAND,
                Material.END_CRYSTAL,
                Material.PAINTING,
                Material.ITEM_FRAME,
                Material.GLOW_ITEM_FRAME,
                Material.FLINT_AND_STEEL,
                Material.FIRE_CHARGE,
            )

        /** Blocks with a use of their own that no data type or tag tells apart. */
        val USABLE =
            setOf(
                Material.CRAFTING_TABLE,
                Material.ENDER_CHEST,
                Material.ENCHANTING_TABLE,
                Material.GRINDSTONE,
                Material.LOOM,
                Material.STONECUTTER,
                Material.CARTOGRAPHY_TABLE,
                Material.SMITHING_TABLE,
                Material.BELL,
                Material.BEACON,
                Material.NOTE_BLOCK,
                Material.REPEATER,
                Material.COMPARATOR,
                Material.DAYLIGHT_DETECTOR,
                Material.CAKE,
                Material.RESPAWN_ANCHOR,
            )
        val USABLE_TAGS = listOf(Tag.ALL_SIGNS, Tag.ANVIL, Tag.BEDS, Tag.CAULDRONS, Tag.FLOWER_POTS)

        val BLOCK_TOOLS = setOf(Material.BONE_MEAL, Material.HONEYCOMB)
        val BLOCK_TOOL_TAGS = listOf(Tag.ITEMS_AXES, Tag.ITEMS_HOES, Tag.ITEMS_SHOVELS)
    }
}
