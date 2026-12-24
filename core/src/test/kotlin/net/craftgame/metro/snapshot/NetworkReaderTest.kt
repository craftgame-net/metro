package net.craftgame.metro.snapshot

import net.craftgame.metro.TestNetwork
import net.craftgame.metro.addLine
import net.craftgame.metro.addPlatform
import net.craftgame.metro.at
import net.craftgame.metro.data.Platform
import net.craftgame.metro.edge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class NetworkReaderTest {
    private val store = TestNetwork()

    private var unreadable = false

    private fun reader() = NetworkReader(store) { unreadable }

    private fun platform() = Platform(begin = at(0), outbound = at(1), inbound = at(2), eject = at(3))

    @Test
    fun showsLinesStationsAndTracks() {
        store.addLine("red", "a", "b").apply {
            display = "Red"
            color = 0xFF0000
        }
        store.addPlatform("a", platform())
        store.putEdge(edge("e", "a:0:out", "junction.j.x", points = listOf(at(1), at(9))))

        val network = reader().network
        val line = network.lines.getValue("red")
        assertEquals("Red", line.name)
        assertEquals(0xFF0000, line.color)
        assertEquals(listOf("a", "b"), line.stationIds)

        val station = network.stations.getValue("a")
        assertEquals("red", station.lineId)
        assertNull(station.platforms.single().name)
        val outbound = station.platforms.single().outbound
        assertEquals(listOf("world", 1.0, 0.0, 0.0), outbound?.let { listOf(it.world, it.x, it.y, it.z) })

        val track = network.tracks.getValue("e")
        assertEquals("a", track.from.stationId)
        assertEquals("0", track.from.platformId)
        assertNull(track.to.stationId)
        assertEquals(2, track.points.size)
    }

    @Test
    fun keepsTheInstanceUntilSomethingItShowsChanges() {
        val line = store.addLine("red", "a")
        val reader = reader()
        val before = reader.network

        line.speed = 0.9
        store.save()
        assertFalse(reader.refresh())
        assertSame(before, reader.network)

        line.color = 0x00FF00
        store.save()
        assertSame(before, reader.network)
        assertTrue(reader.refresh())
        assertNotSame(before, reader.network)
        assertNull(before.lines.getValue("red").color)
        assertEquals(
            0x00FF00,
            reader.network.lines
                .getValue("red")
                .color,
        )
    }

    @Test
    fun aNewOrderOfLinesIsAChange() {
        store.addLine("red")
        store.addLine("blue")
        val reader = reader()

        val red = store.lines.getValue("red")
        store.deleteLine("red")
        store.addLine("red").display = red.display
        assertTrue(reader.refresh())
        assertEquals(
            listOf("blue", "red"),
            reader.network.lines.keys
                .toList(),
        )
    }

    @Test
    fun callersCannotChangeTheSnapshot() {
        store.addLine("red", "a")
        val network = reader().network

        assertFailsWith<UnsupportedOperationException> { (network.lines as MutableMap).clear() }
        assertFailsWith<UnsupportedOperationException> {
            (network.lines.getValue("red").stationIds as MutableList).clear()
        }
    }

    @Test
    fun keepsTheLastNetworkWhileTheFileCannotBeRead() {
        store.addLine("red", "a")
        val reader = reader()
        val before = reader.network

        unreadable = true
        store.deleteLine("red")
        assertFalse(reader.refresh())
        assertSame(before, reader.network)

        unreadable = false
        assertTrue(reader.refresh())
        assertEquals(emptySet(), reader.network.lines.keys)
    }
}
