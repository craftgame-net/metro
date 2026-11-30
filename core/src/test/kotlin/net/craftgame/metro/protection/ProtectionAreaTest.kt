package net.craftgame.metro.protection

import net.craftgame.metro.TestNetwork
import net.craftgame.metro.WORLD
import net.craftgame.metro.addLine
import net.craftgame.metro.data.Network
import net.craftgame.metro.data.Platform
import net.craftgame.metro.edge
import net.craftgame.metro.railAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ProtectionAreaTest {
    private val shape = ProtectionShape(eachSide = 5, below = 2, above = 6)
    private val defaults = ProtectionDefaults(enabled = true, shape = shape)

    /** A network with line `red` (stations a, b) and line `blue` (station c). */
    private fun network(): TestNetwork =
        TestNetwork().apply {
            addLine("red", "a", "b")
            addLine("blue", "c")
        }

    /** Adds an edge from [from] to [to] along the rail blocks [rails], all at rail level y 64. */
    private fun Network.track(
        from: String,
        to: String,
        vararg rails: Pair<Int, Int>,
    ) = putEdge(edge("$from->$to", from, to, points = rails.map { (x, z) -> railAt(x, 64, z) }))

    private fun ProtectionArea.has(
        x: Int,
        y: Int,
        z: Int,
    ) = contains(WORLD, x, y, z)

    @Test
    fun theShapeFollowsAStraightRail() {
        val network = network().apply { track("a:0:out", "b:0:in", 0 to 0, 20 to 0) }

        val area = ProtectionArea.of(network, defaults)

        assertTrue(area.has(10, 64, 0))
        assertTrue(area.has(10, 64, 5))
        assertTrue(area.has(10, 64, -5))
        assertFalse(area.has(10, 64, 6))
        assertFalse(area.has(10, 64, -6))
        assertTrue(area.has(10, 62, 0))
        assertFalse(area.has(10, 61, 0))
        assertTrue(area.has(10, 70, 0))
        assertFalse(area.has(10, 71, 0))
        assertFalse(ProtectionArea.of(network, defaults).contains("nether", 10, 64, 0))
    }

    @Test
    fun theEndsReachOneSideFurtherSoTheOuterCornerOfATurnIsCovered() {
        val network = network().apply { track("a:0:out", "b:0:in", 0 to 0, 10 to 0, 10 to 10) }

        val area = ProtectionArea.of(network, defaults)

        assertTrue(area.has(15, 64, -5))
        assertFalse(area.has(16, 64, 0))
        assertFalse(area.has(15, 64, -6))
    }

    @Test
    fun theHeightFollowsASlope() {
        val network = network()
        network.putEdge(edge("up", "a:0:out", "b:0:in", points = listOf(railAt(0, 64), railAt(4, 68))))

        val area = ProtectionArea.of(network, defaults)

        assertTrue(area.has(2, 64, 0))
        assertFalse(area.has(2, 63, 0))
        assertTrue(area.has(2, 72, 0))
        assertFalse(area.has(2, 73, 0))
    }

    @Test
    fun anEdgeOnOneLineTakesTheLineSettings() {
        val network = network().apply { track("a:0:out", "b:0:in", 0 to 0, 20 to 0) }
        val red = network.lines.getValue("red")
        red.protection.below = 3

        assertTrue(ProtectionArea.of(network, defaults).has(10, 61, 0))

        red.protection.enabled = false
        assertFalse(ProtectionArea.of(network, defaults).has(10, 64, 0))
    }

    @Test
    fun anEdgeToAJunctionTakesTheLineOfItsStation() {
        val network = network()
        network.lines
            .getValue("red")
            .protection.enabled = false
        network.track("a:0:out", "junction.j.x", 0 to 0, 20 to 0)

        assertFalse(ProtectionArea.of(network, defaults).has(10, 64, 0))
    }

    @Test
    fun anEdgeBetweenTwoLinesOrTwoJunctionsTakesTheConfig() {
        val network = network()
        network.lines
            .getValue("red")
            .protection.enabled = false
        network.track("b:0:out", "c:0:in", 0 to 0, 20 to 0)
        network.track("junction.j.x", "junction.k.x", 0 to 30, 20 to 30)

        val area = ProtectionArea.of(network, defaults)

        assertTrue(area.has(10, 64, 0))
        assertTrue(area.has(10, 64, 30))
        assertFalse(ProtectionArea.of(network, defaults.copy(enabled = false)).has(10, 64, 0))
    }

    @Test
    fun aLineCanBeOnWhileTheConfigIsOff() {
        val network = network().apply { track("a:0:out", "b:0:in", 0 to 0, 20 to 0) }
        network.lines
            .getValue("red")
            .protection.enabled = true

        assertTrue(ProtectionArea.of(network, defaults.copy(enabled = false)).has(10, 64, 0))
    }

    @Test
    fun aRunCrossesChunkBorders() {
        val network = network().apply { track("a:0:out", "b:0:in", -40 to -3, 40 to -3) }

        val area = ProtectionArea.of(network, defaults)

        for (x in -40..40) assertTrue(area.has(x, 64, -8), "x=$x")
        assertTrue(area.has(-45, 64, 2))
    }

    @Test
    fun boardAndLandAnchorsOffTheRouteAreKept() {
        val network = network()
        network.stations.getValue("a").addPlatform(Platform(board = railAt(100, 64, 100), land = railAt(200, 70, 200)))

        val area = ProtectionArea.of(network, defaults)

        assertTrue(area.has(100, 64, 100))
        assertTrue(area.has(101, 63, 99))
        assertFalse(area.has(102, 64, 100))
        assertTrue(area.has(200, 72, 200))
        assertFalse(area.has(200, 73, 200))
        network.lines
            .getValue("red")
            .protection.enabled = false
        assertFalse(ProtectionArea.of(network, defaults).has(100, 64, 100))
    }

    @Test
    fun theCacheBuildsAgainOnlyOnRefresh() {
        val network = network().apply { track("a:0:out", "b:0:in", 0 to 0, 20 to 0) }
        var current = defaults
        val cache = ProtectionCache(network) { current }

        val first = cache.area()
        network.save()
        current = defaults.copy(shape = shape.copy(eachSide = 2))
        assertSame(first, cache.area())

        val second = cache.refresh()
        assertNotSame(first, second)
        assertSame(second, cache.area())
        assertFalse(cache.area().has(10, 64, 3))
    }

    @Test
    fun diagonalTrackIsCoveredAlongItsLength() {
        val stairs = (0..40).map { if (it % 2 == 0) it / 2 to it / 2 else it / 2 + 1 to it / 2 }
        val network = network()
        network.track("a:0:out", "b:0:in", *stairs.toTypedArray())

        val area = ProtectionArea.of(network, defaults)

        for (i in 0..20) {
            assertTrue(area.has(i, 64, i + 5), "i=$i")
            assertTrue(area.has(i + 5, 64, i), "i=$i")
        }
        assertFalse(area.has(0, 64, 12))
    }

    @Test
    fun aLongSlopeKeepsItsHeightWhereStretchesMeet() {
        val network = network()
        network.putEdge(edge("up", "a:0:out", "b:0:in", points = listOf(railAt(0, 64), railAt(40, 104))))

        val area = ProtectionArea.of(network, defaults)

        for (x in 0..40) {
            val rail = 64 + x
            assertTrue(area.has(x, rail - 2, 3), "x=$x")
            assertFalse(area.has(x, rail - 3, 3), "x=$x")
            assertTrue(area.has(x, rail + 6, 3), "x=$x")
            assertFalse(area.has(x, rail + 7, 3), "x=$x")
        }
    }

    @Test
    fun bothLevelsOfTrackStackedInOneColumnAreCovered() {
        val network = network()
        val points = listOf(railAt(0, 64), railAt(4, 64), railAt(4, 80, 4), railAt(0, 80, 4), railAt(0, 80))
        network.putEdge(edge("spiral", "a:0:out", "b:0:in", points = points))

        val area = ProtectionArea.of(network, defaults.copy(shape = ProtectionShape(1, 1, 2)))

        assertTrue(area.has(0, 64, 0))
        assertTrue(area.has(0, 80, 0))
        assertTrue(area.has(0, 82, 0))
        assertFalse(area.has(0, 72, 0))
    }

    @Test
    fun lineSettingsFallBackToTheDefaultsOneByOne() {
        val protection = Protection(eachSide = 3)

        assertEquals(ProtectionShape(3, 2, 6), protection.resolve(defaults))
        assertTrue(Protection().isAuto)
        assertNull(Protection(enabled = false).resolve(defaults))
    }

    @Test
    fun outOfRangeConfigSizesAreClampedWithAWarning() {
        val warnings = ArrayList<String>()

        val clamped = ProtectionShape(eachSide = 0, below = 2, above = 1).validated("protection") { warnings += it }

        assertEquals(ProtectionShape(1, 2, 2), clamped)
        assertEquals(2, warnings.size)
        assertEquals(ProtectionShape.MAX, ProtectionShape(above = 40).validated("protection") {}.above)
    }
}
