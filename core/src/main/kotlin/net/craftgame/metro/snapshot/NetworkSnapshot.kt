package net.craftgame.metro.snapshot

import net.craftgame.metro.api.MetroLine
import net.craftgame.metro.api.MetroNetwork
import net.craftgame.metro.api.MetroNode
import net.craftgame.metro.api.MetroPlatform
import net.craftgame.metro.api.MetroPoint
import net.craftgame.metro.api.MetroStation
import net.craftgame.metro.api.MetroTrack
import net.craftgame.metro.data.Edge
import net.craftgame.metro.data.Line
import net.craftgame.metro.data.Network
import net.craftgame.metro.data.Nodes
import net.craftgame.metro.data.Platform
import net.craftgame.metro.data.Station
import net.craftgame.metro.geo.Point
import java.util.Collections

/** An unmodifiable copy of a [Network]. Two copies are equal when everything the API shows is equal. */
data class NetworkSnapshot(
    override val lines: Map<String, MetroLine>,
    override val stations: Map<String, MetroStation>,
    override val tracks: Map<String, MetroTrack>,
) : MetroNetwork {
    companion object {
        fun of(network: Network): MetroNetwork =
            NetworkSnapshot(
                lines = network.lines.frozen { line(it) },
                stations = network.stations.frozen { station(it, network.lineIdOf(it.id).orEmpty()) },
                tracks = network.edges.frozen { track(it) },
            )

        private fun track(edge: Edge): MetroTrack =
            TrackSnapshot(
                id = edge.id,
                from = node(edge.fromNode),
                to = node(edge.toNode),
                points = edge.points.frozen { point(it) },
            )

        private fun line(line: Line): MetroLine =
            LineSnapshot(
                id = line.id,
                name = line.display,
                icon = line.icon,
                color = line.color,
                stationIds = line.stations.frozen { it },
            )

        private fun station(
            station: Station,
            lineId: String,
        ): MetroStation =
            StationSnapshot(
                id = station.id,
                name = station.display,
                icon = station.icon,
                lineId = lineId,
                world = station.world,
                terminal = station.terminal,
                platforms = station.platforms.frozen { platform(it) },
            )

        private fun platform(platform: Platform): MetroPlatform =
            PlatformSnapshot(
                id = platform.id,
                name = platform.display?.takeIf { it.isNotBlank() },
                icon = platform.icon,
                board = platform.board?.let(::point),
                begin = platform.begin?.let(::point),
                outbound = platform.outbound?.let(::point),
                inbound = platform.inbound?.let(::point),
                eject = platform.eject?.let(::point),
                land = platform.land?.let(::point),
            )

        private fun node(id: String): MetroNode {
            val ref = Nodes.parse(id)
            return NodeSnapshot(id, ref?.stationId, ref?.platform)
        }

        private fun point(point: Point): MetroPoint = PointSnapshot(point.world, point.x, point.y, point.z)

        private fun <T, R> List<T>.frozen(transform: (T) -> R): List<R> = Collections.unmodifiableList(map(transform))

        private fun <T, R> Map<String, T>.frozen(transform: (T) -> R): Map<String, R> =
            Collections.unmodifiableMap(mapValues { transform(it.value) })
    }
}

private data class LineSnapshot(
    override val id: String,
    override val name: String,
    override val icon: String,
    override val color: Int?,
    override val stationIds: List<String>,
) : MetroLine

private data class StationSnapshot(
    override val id: String,
    override val name: String,
    override val icon: String,
    override val lineId: String,
    override val world: String,
    override val terminal: Boolean,
    override val platforms: List<MetroPlatform>,
) : MetroStation

private data class PlatformSnapshot(
    override val id: String,
    override val name: String?,
    override val icon: String,
    override val board: MetroPoint?,
    override val begin: MetroPoint?,
    override val outbound: MetroPoint?,
    override val inbound: MetroPoint?,
    override val eject: MetroPoint?,
    override val land: MetroPoint?,
) : MetroPlatform

private data class TrackSnapshot(
    override val id: String,
    override val from: MetroNode,
    override val to: MetroNode,
    override val points: List<MetroPoint>,
) : MetroTrack

private data class NodeSnapshot(
    override val id: String,
    override val stationId: String?,
    override val platformId: String?,
) : MetroNode

private data class PointSnapshot(
    override val world: String,
    override val x: Double,
    override val y: Double,
    override val z: Double,
) : MetroPoint
