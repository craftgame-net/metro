package net.craftgame.metro.listener

import net.craftgame.metro.MetroPlugin
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.BlockState
import org.bukkit.entity.Player

/** The checks that the protection listeners share. Main thread only. */
class ProtectionGuard(
    private val plugin: MetroPlugin,
) {
    /** True from an editor's block break until the next tick, while the blocks resting on it drop. */
    var editorBreaking = false
        private set

    fun noteEditorBreak() {
        if (editorBreaking) return
        editorBreaking = true
        plugin.scheduler.later { editorBreaking = false }
    }

    fun isProtected(block: Block): Boolean = isProtected(block.world, block.x, block.y, block.z)

    fun isProtected(state: BlockState): Boolean = isProtected(state.world, state.x, state.y, state.z)

    fun isProtected(location: Location): Boolean {
        val world = location.world ?: return false
        return isProtected(world, location.blockX, location.blockY, location.blockZ)
    }

    fun isProtected(
        world: World,
        x: Int,
        y: Int,
        z: Int,
    ): Boolean = plugin.protection.area().contains(world.name, x, y, z)

    fun isEditing(player: Player): Boolean = plugin.editManager.isEditing(player)

    /**
     * True when [block] is protected and [player] is not in editor mode. Then it also tells the player why.
     */
    fun refused(
        player: Player,
        block: Block,
    ): Boolean {
        if (!isProtected(block) || isEditing(player)) return false
        plugin.protectionPreview.refuse(player)
        return true
    }
}
