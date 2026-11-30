package net.craftgame.metro.protection

import net.craftgame.metro.data.Edge
import net.craftgame.metro.data.Network
import net.craftgame.metro.data.Nodes
import net.craftgame.metro.geo.Point
import net.craftgame.metro.route.ChunkSet
import net.craftgame.metro.route.Polyline
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * The blocks protected around the stored routes. Indexed by chunk, so a block far from every route costs one map
 * lookup. Never changes: build a new one when the network or the defaults change.
 */
class ProtectionArea private constructor(
    private val worlds: Map<String, Map<Long, List<Stretch>>>,
) {
    /** True when the block at [x], [y], [z] in the world named [world] is protected. */
    fun contains(
        world: String,
        x: Int,
        y: Int,
        z: Int,
    ): Boolean {
        val stretches = worlds[world]?.get(ChunkSet.key(x shr CHUNK_SHIFT, z shr CHUNK_SHIFT)) ?: return false
        return stretches.any { it.contains(x, y, z) }
    }

    /** Returns the stretches in the world named [world] whose chunks are within [radius] blocks of [x], [z]. */
    internal fun stretchesNear(
        world: String,
        x: Int,
        z: Int,
        radius: Int,
    ): Collection<Stretch> {
        val chunks = worlds[world] ?: return emptyList()
        val stretches = LinkedHashSet<Stretch>()
        for (chunkX in chunkSpan(x - radius, x + radius)) {
            for (chunkZ in chunkSpan(z - radius, z + radius)) {
                chunks[ChunkSet.key(chunkX, chunkZ)]?.let(stretches::addAll)
            }
        }
        return stretches
    }

    /** The rail blocks of one edge, one per block in route order, with the shape around them. */
    internal class Track(
        val xs: IntArray,
        val ys: IntArray,
        val zs: IntArray,
        val shape: ProtectionShape,
    ) {
        val size: Int get() = xs.size
    }

    /**
     * Rail blocks [from] to [to] of [track]. Each rail block protects the columns up to `eachSide` blocks away on
     * both axes, so turns and diagonal track are covered without gaps. A column takes its height from the nearest
     * rail block, looking also at the neighbours of this stretch, so slopes keep the same height across stretches.
     */
    internal class Stretch(
        val track: Track,
        val from: Int,
        val to: Int,
    ) {
        val shape: ProtectionShape get() = track.shape
        private val reach = track.shape.eachSide
        private val first = max(0, from - reach)
        private val last = min(track.size - 1, to + reach)

        val minX = (from..to).minOf { track.xs[it] } - reach
        val maxX = (from..to).maxOf { track.xs[it] } + reach
        val minZ = (from..to).minOf { track.zs[it] } - reach
        val maxZ = (from..to).maxOf { track.zs[it] } + reach
        private val minY = (first..last).minOf { track.ys[it] } - track.shape.below
        private val maxY = (first..last).maxOf { track.ys[it] } + track.shape.above

        fun contains(
            x: Int,
            y: Int,
            z: Int,
        ): Boolean {
            if (x !in minX..maxX || z !in minZ..maxZ || y !in minY..maxY) return false
            val rail = railY(x, z)
            return rail != null && y in rail - shape.below..rail + shape.above || overOrUnderRail(x, y, z)
        }

        /** True when a rail block of this stretch is in column [x], [z] and its height range holds [y]. */
        private fun overOrUnderRail(
            x: Int,
            y: Int,
            z: Int,
        ): Boolean =
            (from..to).any {
                track.xs[it] == x && track.zs[it] == z && y in track.ys[it] - shape.below..track.ys[it] + shape.above
            }

        /**
         * Returns the y of the rail block that column [x], [z] takes its height from, or null when the column is not
         * within reach of a rail block of this stretch.
         */
        fun railY(
            x: Int,
            z: Int,
        ): Int? {
            var best = -1
            var bestDistance = Int.MAX_VALUE
            var own = false
            var i = first
            while (i <= last) {
                val dx = abs(track.xs[i] - x)
                val dz = abs(track.zs[i] - z)
                if (dx <= reach && dz <= reach) {
                    if (i in from..to) own = true
                    if (dx + dz < bestDistance) {
                        best = i
                        bestDistance = dx + dz
                    }
                }
                // Neighbouring rail blocks are at most one block apart on each axis, so the blocks skipped here are
                // all still out of reach.
                i += max(1, max(dx, dz) - reach)
            }
            return if (own) track.ys[best] else null
        }
    }

    companion object {
        /** A block coordinate shifted right by 4 is its chunk coordinate. */
        private const val CHUNK_SHIFT = 4

        /** Rail blocks per stretch: about one chunk, so a stretch reaches few chunks and has few blocks to check. */
        internal const val STRETCH_BLOCKS = 16

        val EMPTY = ProtectionArea(emptyMap())

        /** Settings of an edge that belongs to no line: all unset, so the config decides. */
        private val UNSET = Protection()

        /** Returns the chunk coordinates that hold the blocks from [min] to [max] on one axis. */
        private fun chunkSpan(
            min: Int,
            max: Int,
        ): IntRange = (min shr CHUNK_SHIFT)..(max shr CHUNK_SHIFT)

        /**
         * The blocks kept around a platform's `board` and `land` anchors: the button or plate with the block it is
         * fixed to, and the floor and head room where a rider is set down. These anchors may lie off the route.
         */
        internal val ANCHOR = ProtectionShape(eachSide = 1, below = 1, above = 2)

        /** Builds the area around every stored edge and platform anchor of [network] whose line is protected. */
        fun of(
            network: Network,
            defaults: ProtectionDefaults,
        ): ProtectionArea {
            val worlds = HashMap<String, HashMap<Long, MutableList<Stretch>>>()

            fun add(
                world: String,
                track: Track,
            ) {
                val chunks = worlds.getOrPut(world) { HashMap() }
                stretches(track).forEach { index(chunks, it) }
            }
            for (edge in network.edges.values) {
                val world = edge.points.firstOrNull()?.world
                val shape = shapeOf(network, edge, defaults)
                if (world != null && shape != null) add(world, track(edge.points, shape))
            }
            for (station in network.stations.values) {
                val line = network.lineOf(station.id)
                if ((line?.protection ?: UNSET).resolve(defaults) != null) {
                    val anchors = station.platforms.flatMap { listOfNotNull(it.board, it.land) }
                    anchors.forEach { add(it.world, track(listOf(it), ANCHOR)) }
                }
            }
            return ProtectionArea(worlds)
        }

        /** Returns the blocks along [points], one per block, placed as `Polyline.densify` places them. */
        private fun track(
            points: List<Point>,
            shape: ProtectionShape,
        ): Track {
            val segments = points.zipWithNext()
            val steps = segments.map { (a, b) -> Polyline.steps(b.x - a.x, b.y - a.y, b.z - a.z) }
            val size = steps.sum() + 1
            val xs = IntArray(size)
            val ys = IntArray(size)
            val zs = IntArray(size)
            xs[0] = points[0].blockX
            ys[0] = points[0].blockY
            zs[0] = points[0].blockZ
            var index = 1
            for ((segment, count) in segments.zip(steps)) {
                val (a, b) = segment
                for (k in 1..count) {
                    xs[index] = floor(Polyline.denseCoordinate(a.x, b.x, k, count)).toInt()
                    ys[index] = floor(Polyline.denseCoordinate(a.y, b.y, k, count)).toInt()
                    zs[index] = floor(Polyline.denseCoordinate(a.z, b.z, k, count)).toInt()
                    index++
                }
            }
            return Track(xs, ys, zs, shape)
        }

        /** Splits [track] into stretches of at most [STRETCH_BLOCKS] rail blocks. */
        internal fun stretches(track: Track): List<Stretch> =
            (0 until track.size step STRETCH_BLOCKS).map { from ->
                Stretch(track, from, min(from + STRETCH_BLOCKS, track.size) - 1)
            }

        /** Adds [stretch] to every chunk it reaches. */
        private fun index(
            chunks: MutableMap<Long, MutableList<Stretch>>,
            stretch: Stretch,
        ) {
            for (chunkX in chunkSpan(stretch.minX, stretch.maxX)) {
                for (chunkZ in chunkSpan(stretch.minZ, stretch.maxZ)) {
                    chunks.getOrPut(ChunkSet.key(chunkX, chunkZ)) { ArrayList() }.add(stretch)
                }
            }
        }

        /**
         * Returns the shape of [edge], or null when it is not protected. An edge whose station ends are all on one
         * line takes that line's settings. One that touches no station, or stations of two lines, takes the config.
         */
        private fun shapeOf(
            network: Network,
            edge: Edge,
            defaults: ProtectionDefaults,
        ): ProtectionShape? {
            val lineIds =
                listOf(edge.fromNode, edge.toNode).mapNotNullTo(HashSet()) { node ->
                    Nodes.parse(node)?.let { network.lineIdOf(it.stationId) }
                }
            val line = lineIds.singleOrNull()?.let { network.lines[it] }
            return (line?.protection ?: UNSET).resolve(defaults)
        }
    }
}
