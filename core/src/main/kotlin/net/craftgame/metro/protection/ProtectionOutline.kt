package net.craftgame.metro.protection

import net.craftgame.metro.geo.Vec3
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

/**
 * Points on the outer edges of a [ProtectionArea], for drawing it: where its side faces meet its top and bottom
 * faces. A face that touches another protected block is left out, so two tracks side by side show one outline.
 */
object ProtectionOutline {
    /** Steps to the four horizontal neighbours of a column, as x and z. */
    private val SIDES = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

    /**
     * Returns points within [radius] blocks of [x], [y], [z] in the world named [world], one per block along each
     * edge. Coordinates are in blocks.
     */
    fun around(
        area: ProtectionArea,
        world: String,
        x: Double,
        y: Double,
        z: Double,
        radius: Int,
    ): Set<Vec3> {
        val centre = Vec3(x, y, z)
        val drawer = Drawer(area, world, centre, radius.toDouble() * radius)
        val viewerX = floor(x).toInt()
        val viewerZ = floor(z).toInt()
        for (stretch in area.stretchesNear(world, viewerX, viewerZ, radius)) {
            val track = stretch.track
            val near = radius + stretch.shape.eachSide
            for (i in stretch.from..stretch.to) {
                if (abs(track.xs[i] - viewerX) <= near && abs(track.zs[i] - viewerZ) <= near) {
                    drawer.ring(stretch, i)
                }
            }
        }
        return drawer.points
    }

    /** Collects the visible points of one call. */
    private class Drawer(
        private val area: ProtectionArea,
        private val world: String,
        private val centre: Vec3,
        private val radiusSq: Double,
    ) {
        val points = LinkedHashSet<Vec3>()

        /**
         * Column and side pairs already drawn per track, so a column shared by many rail blocks is checked once.
         * Tracks are kept apart because one above another share columns at other heights.
         */
        private val done = HashMap<ProtectionArea.Track, HashSet<Long>>()

        /**
         * Draws the edges on the border of the columns that rail block [i] of [stretch] protects. A side that the
         * rail blocks next to it also cover lies inside the area and is skipped.
         */
        fun ring(
            stretch: ProtectionArea.Stretch,
            i: Int,
        ) {
            val track = stretch.track
            val reach = stretch.shape.eachSide
            val railX = track.xs[i]
            val railZ = track.zs[i]
            for (offset in -reach..reach) {
                border(stretch, i, railX + offset, railZ - reach)
                border(stretch, i, railX + offset, railZ + reach)
            }
            for (offset in -reach + 1 until reach) {
                border(stretch, i, railX - reach, railZ + offset)
                border(stretch, i, railX + reach, railZ + offset)
            }
        }

        /**
         * Draws the sides of column [x], [z] that face out of the square of rail block [i]. A column that a
         * neighbouring rail block also reaches and is nearer to is left to that block, which draws what is needed.
         */
        private fun border(
            stretch: ProtectionArea.Stretch,
            i: Int,
            x: Int,
            z: Int,
        ) {
            val track = stretch.track
            val reach = stretch.shape.eachSide
            if (nearerNeighbour(track, i, x, z, reach)) return
            for ((side, step) in SIDES.withIndex()) {
                val outX = x + step.first
                val outZ = z + step.second
                val outward = max(abs(outX - track.xs[i]), abs(outZ - track.zs[i])) > reach
                if (outward && !coveredByNeighbour(stretch, i, outX, outZ)) edge(stretch, x, z, side)
            }
        }

        private fun nearerNeighbour(
            track: ProtectionArea.Track,
            i: Int,
            x: Int,
            z: Int,
            reach: Int,
        ): Boolean {
            val distance = abs(track.xs[i] - x) + abs(track.zs[i] - z)

            fun nearer(j: Int): Boolean {
                if (j !in 0 until track.size) return false
                val dx = abs(track.xs[j] - x)
                val dz = abs(track.zs[j] - z)
                return dx <= reach && dz <= reach && dx + dz < distance
            }
            return nearer(i - 1) || nearer(i + 1)
        }

        private fun coveredByNeighbour(
            stretch: ProtectionArea.Stretch,
            i: Int,
            x: Int,
            z: Int,
        ): Boolean {
            val track = stretch.track
            val reach = stretch.shape.eachSide

            fun covers(j: Int): Boolean {
                if (j !in 0 until track.size) return false
                return abs(track.xs[j] - x) <= reach && abs(track.zs[j] - z) <= reach
            }
            return covers(i - 1) || covers(i + 1)
        }

        /** Draws the top and bottom edge of column [x], [z] on side [side] of [SIDES], unless a neighbour hides it. */
        private fun edge(
            stretch: ProtectionArea.Stretch,
            x: Int,
            z: Int,
            side: Int,
        ) {
            if (!done.getOrPut(stretch.track) { HashSet() }.add(key(x, z, side))) return
            val rail = stretch.railY(x, z) ?: return
            val (stepX, stepZ) = SIDES[side]
            val outX = x + stepX
            val outZ = z + stepZ
            val faceX = if (stepX == 0) x + HALF else x + max(stepX, 0).toDouble()
            val faceZ = if (stepZ == 0) z + HALF else z + max(stepZ, 0).toDouble()
            val top = rail + stretch.shape.above
            val bottom = rail - stretch.shape.below
            if (!protected(outX, top, outZ) && !protected(x, top + 1, z)) add(faceX, top + 1.0, faceZ)
            if (!protected(outX, bottom, outZ) && !protected(x, bottom - 1, z)) add(faceX, bottom.toDouble(), faceZ)
        }

        private fun protected(
            x: Int,
            y: Int,
            z: Int,
        ): Boolean = area.contains(world, x, y, z)

        private fun add(
            x: Double,
            y: Double,
            z: Double,
        ) {
            val point = Vec3(x, y, z)
            if (point.distanceSquared(centre) <= radiusSq) points += point
        }

        /** Packs a column and a side into one key: 30 bits for each axis are enough for any world. */
        private fun key(
            x: Int,
            z: Int,
            side: Int,
        ): Long {
            val column = (x.toLong() and AXIS_MASK) shl AXIS_BITS or (z.toLong() and AXIS_MASK)
            return column shl SIDE_BITS or side.toLong()
        }
    }

    /** Puts a point in the middle of its block. */
    private const val HALF = 0.5
    private const val AXIS_BITS = 30
    private const val AXIS_MASK = (1L shl AXIS_BITS) - 1
    private const val SIDE_BITS = 2
}
