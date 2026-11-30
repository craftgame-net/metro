package net.craftgame.metro.listener

import com.destroystokyo.paper.event.block.BlockDestroyEvent
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.block.data.Directional
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBurnEvent
import org.bukkit.event.block.BlockDispenseEvent
import org.bukkit.event.block.BlockExplodeEvent
import org.bukkit.event.block.BlockFadeEvent
import org.bukkit.event.block.BlockFertilizeEvent
import org.bukkit.event.block.BlockFromToEvent
import org.bukkit.event.block.BlockGrowEvent
import org.bukkit.event.block.BlockPistonExtendEvent
import org.bukkit.event.block.BlockPistonRetractEvent
import org.bukkit.event.block.BlockSpreadEvent
import org.bukkit.event.block.EntityBlockFormEvent
import org.bukkit.event.block.LeavesDecayEvent
import org.bukkit.event.block.SpongeAbsorbEvent
import org.bukkit.event.entity.CreatureSpawnEvent
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.event.inventory.InventoryPickupItemEvent
import org.bukkit.event.world.StructureGrowEvent
import org.bukkit.inventory.ItemStack

/**
 * Keeps the world from changing the blocks of the protected area: explosions, fire, plants, ice, falling and
 * dropping blocks. Fluids, pistons and dispensers outside the area may not reach into it, hoppers may not move
 * items over its edge, and mobs do not spawn in it.
 *
 * Handlers run at high priority and skip cancelled events, so a region plugin that allows a change cannot open the
 * area, while one that denies it still wins.
 */
class WorldProtectionListener(
    private val guard: ProtectionGuard,
) : Listener {
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onEntityExplode(event: EntityExplodeEvent) {
        event.blockList().removeIf(guard::isProtected)
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onBlockExplode(event: BlockExplodeEvent) {
        event.blockList().removeIf(guard::isProtected)
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onBurn(event: BlockBurnEvent) {
        if (guard.isProtected(event.block)) event.isCancelled = true
    }

    /** Fire, vines, grass and sculk may grow inside the area, but not into it. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onSpread(event: BlockSpreadEvent) {
        if (entersArea(event.source, event.block)) event.isCancelled = true
    }

    /** Fluids may flow inside the area, but not into it. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onFlow(event: BlockFromToEvent) {
        if (entersArea(event.block, event.toBlock)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onPistonExtend(event: BlockPistonExtendEvent) {
        val head = event.block.getRelative(event.direction)
        if (pistonReaches(event.block, event.blocks + head, event.direction)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onPistonRetract(event: BlockPistonRetractEvent) {
        if (pistonReaches(event.block, event.blocks, event.direction)) event.isCancelled = true
    }

    /**
     * Spawns by commands and other plugins still go through, and so does a mob that turns into another one: the
     * server removes the old mob even when the new one is refused. Armor stands are not mobs.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onSpawn(event: CreatureSpawnEvent) {
        if (event.entity !is Mob || event.spawnReason in ALLOWED_SPAWNS) return
        if (guard.isProtected(event.location)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onStructureGrow(event: StructureGrowEvent) {
        if (event.player?.let(guard::isEditing) == true) return
        event.blocks.removeIf(guard::isProtected)
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onFertilize(event: BlockFertilizeEvent) {
        if (event.player?.let(guard::isEditing) == true) return
        event.blocks.removeIf(guard::isProtected)
    }

    /** Sugar cane, cactus, melons and pumpkins may not grow into the area. Crops already in it still ripen. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onBlockGrow(event: BlockGrowEvent) {
        if (event.block.isEmpty && guard.isProtected(event.block)) event.isCancelled = true
    }

    /** Melting ice would leave water that flows onto the rails. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onFade(event: BlockFadeEvent) {
        if (event.block.type == Material.ICE && guard.isProtected(event.block)) event.isCancelled = true
    }

    /** Snow golem trails, Frost Walker ice and wither roses. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onEntityForm(event: EntityBlockFormEvent) {
        if (guard.isProtected(event.block)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onLeavesDecay(event: LeavesDecayEvent) {
        if (guard.isProtected(event.block)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onSpongeAbsorb(event: SpongeAbsorbEvent) {
        event.blocks.removeIf(guard::isProtected)
    }

    /** A button or torch that would drop because the block it rests on is gone, unless an editor broke it. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onDestroy(event: BlockDestroyEvent) {
        if (!guard.editorBreaking && guard.isProtected(event.block)) event.isCancelled = true
    }

    /**
     * A dispenser outside the area may not put anything into it. One inside may not drop fluids, fire or TNT into
     * it, since inside the area they spread or explode freely.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onDispense(event: BlockDispenseEvent) {
        val facing = (event.block.blockData as? Directional)?.facing ?: return
        val target = event.block.getRelative(facing)
        if (!guard.isProtected(target)) return
        if (!guard.isProtected(event.block) || dangerous(event.item)) event.isCancelled = true
    }

    /** Hoppers may not move items over the edge of the area, in either direction. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onInventoryMove(event: InventoryMoveItemEvent) {
        val into = event.destination.location ?: return
        val from = event.source.location
        if (guard.isProtected(into) != (from != null && guard.isProtected(from))) event.isCancelled = true
    }

    /** Hoppers inside the area may not collect items that players throw in. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onInventoryPickup(event: InventoryPickupItemEvent) {
        val location = event.inventory.location ?: return
        if (guard.isProtected(location)) event.isCancelled = true
    }

    private fun entersArea(
        source: Block,
        target: Block,
    ): Boolean = guard.isProtected(target) && !guard.isProtected(source)

    /**
     * True when a piston outside the area would move [blocks] in or out of it. The direction a retracting piston
     * reports differs between versions, so a block on either side of a moved block counts.
     */
    private fun pistonReaches(
        piston: Block,
        blocks: List<Block>,
        direction: BlockFace,
    ): Boolean {
        if (guard.isProtected(piston)) return false
        return blocks.any { block ->
            guard.isProtected(block) ||
                guard.isProtected(block.getRelative(direction)) ||
                guard.isProtected(block.getRelative(direction.oppositeFace))
        }
    }

    /** Fluids in buckets of any kind, fire and TNT. An empty bucket would take a fluid out of the area. */
    private fun dangerous(item: ItemStack): Boolean {
        val type = item.type
        return type in DANGEROUS || (type.name.endsWith("BUCKET") && type != Material.MILK_BUCKET)
    }

    private companion object {
        val ALLOWED_SPAWNS =
            setOf(
                SpawnReason.COMMAND,
                SpawnReason.CUSTOM,
                SpawnReason.CURED,
                SpawnReason.DROWNED,
                SpawnReason.FROZEN,
                SpawnReason.INFECTION,
                SpawnReason.LIGHTNING,
                SpawnReason.METAMORPHOSIS,
                SpawnReason.PIGLIN_ZOMBIFIED,
                SpawnReason.SHEARED,
            )
        val DANGEROUS = setOf(Material.TNT, Material.TNT_MINECART, Material.FIRE_CHARGE, Material.FLINT_AND_STEEL)
    }
}
