package net.craftgame.metro.protection

import net.craftgame.metro.TestNetwork
import net.craftgame.metro.WORLD
import net.craftgame.metro.addLine
import net.craftgame.metro.edge
import net.craftgame.metro.geo.Vec3
import net.craftgame.metro.railAt
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProtectionOutlineTest {
    private val defaults = ProtectionDefaults(shape = ProtectionShape(eachSide = 5, below = 2, above = 6))

    /** Two tracks along x, 4 blocks apart, as in a twin tunnel. */
    private fun twinTunnel(): ProtectionArea {
        val network = TestNetwork().apply { addLine("red", "a", "b") }
        network.putEdge(edge("east", "a:0:out", "b:0:in", points = listOf(railAt(0, 64, 0), railAt(40, 64, 0))))
        network.putEdge(edge("west", "b:0:out", "a:0:in", points = listOf(railAt(40, 64, 4), railAt(0, 64, 4))))
        return ProtectionArea.of(network, defaults)
    }

    @Test
    fun twoTracksSideBySideShowOneOutline() {
        val points = ProtectionOutline.around(twinTunnel(), WORLD, 20.0, 64.0, 2.0, 16)

        assertTrue(Vec3(20.5, 71.0, -5.0) in points)
        assertTrue(Vec3(20.5, 71.0, 10.0) in points)
        assertFalse(Vec3(20.5, 71.0, 6.0) in points)
        assertFalse(points.any { it.z > -5.0 && it.z < 10.0 && it.y > 62.0 && it.y < 71.0 })
    }

    @Test
    fun onlyTheLongEdgesAreDrawn() {
        val points = ProtectionOutline.around(twinTunnel(), WORLD, 20.0, 64.0, 2.0, 16)

        assertTrue(points.all { it.z == -5.0 || it.z == 10.0 })
        assertTrue(points.all { it.y == 62.0 || it.y == 71.0 })
    }

    @Test
    fun diagonalTrackShowsItsOuterBorder() {
        val network = TestNetwork().apply { addLine("red", "a", "b") }
        val stairs = (0..40).map { if (it % 2 == 0) railAt(it / 2, 64, it / 2) else railAt(it / 2 + 1, 64, it / 2) }
        network.putEdge(edge("east", "a:0:out", "b:0:in", points = stairs))

        val points = ProtectionOutline.around(ProtectionArea.of(network, defaults), WORLD, 10.0, 64.0, 10.0, 16)

        assertTrue(Vec3(10.5, 71.0, 21.0) in points)
        assertFalse(Vec3(10.5, 71.0, 16.0) in points)
    }

    @Test
    fun onlyPointsWithinTheRadiusAreReturned() {
        val points = ProtectionOutline.around(twinTunnel(), WORLD, 20.0, 64.0, 2.0, 10)

        assertTrue(points.isNotEmpty())
        assertTrue(points.all { it.distance(Vec3(20.0, 64.0, 2.0)) <= 10.0 })
    }
}
