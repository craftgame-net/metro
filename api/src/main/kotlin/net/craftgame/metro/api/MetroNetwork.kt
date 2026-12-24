package net.craftgame.metro.api

/**
 * The whole metro at one moment. Maps are keyed by id and keep the stored order. Stations and tracks of worlds that
 * were not loaded when Metro read its file are left out until `/metro reload`.
 *
 * Names are as the owner typed them and may hold formatting codes: `&c` and `&#RRGGBB`.
 */
public interface MetroNetwork {
    public val lines: Map<String, MetroLine>

    public val stations: Map<String, MetroStation>

    /** The tracks found by the last `/metro rebuild`, without those of stations and junctions deleted since. */
    public val tracks: Map<String, MetroTrack>
}

/** An ordered group of stations. */
public interface MetroLine {
    public val id: String

    /** The name riders see. */
    public val name: String

    /** An item name such as `COMPASS`. */
    public val icon: String

    /** The colour as `0xRRGGBB`, or null when none is set. */
    public val color: Int?

    /**
     * Station ids in menu order, which may differ from the order along the track. An id that is missing from
     * [MetroNetwork.stations] belongs to a world that is not loaded.
     */
    public val stationIds: List<String>
}

/** A stop of one line. */
public interface MetroStation {
    public val id: String

    /** The name riders see. */
    public val name: String

    /** An item name such as `COMPASS`. */
    public val icon: String

    public val lineId: String

    /** The world name. */
    public val world: String

    /** Rides may start or end here, but do not pass through and return along the same line. */
    public val terminal: Boolean

    public val platforms: List<MetroPlatform>
}

/** One side of a station. An anchor is null when it is not set. */
public interface MetroPlatform {
    /** Unique within the station only. */
    public val id: String

    /** The name riders see, or null when none is set. */
    public val name: String?

    /** An item name such as `OAK_SIGN`. */
    public val icon: String

    /** The button or plate that starts boarding. */
    public val board: MetroPoint?

    /** Where the cart appears. */
    public val begin: MetroPoint?

    /** Where the cart joins the main track. */
    public val outbound: MetroPoint?

    /** Where the cart leaves the main track. */
    public val inbound: MetroPoint?

    /** Where the cart stops. */
    public val eject: MetroPoint?

    /** Where the rider is set down. */
    public val land: MetroPoint?
}

/** A one-way piece of rail between two nodes. */
public interface MetroTrack {
    /** May change when a rebuild links the nodes in another way. */
    public val id: String

    public val from: MetroNode

    public val to: MetroNode

    /** The path in travel order: the ends and every bend. The rail between two neighbours is straight. */
    public val points: List<MetroPoint>
}

/** Where tracks meet: an anchor of a platform or a junction. */
public interface MetroNode {
    /** Equal for tracks that connect. Do not parse it. */
    public val id: String

    /** Null for a junction. */
    public val stationId: String?

    /** Null for a junction. */
    public val platformId: String?
}

/** A position in blocks. */
public interface MetroPoint {
    /** The world name. */
    public val world: String

    public val x: Double

    public val y: Double

    public val z: Double
}
