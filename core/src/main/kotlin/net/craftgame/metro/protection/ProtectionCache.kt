package net.craftgame.metro.protection

import net.craftgame.metro.data.Network

/**
 * Keeps the current [ProtectionArea]. It is built on first use and again only on [refresh], so edits that save the
 * network do not change it until the next rebuild. Server thread only.
 */
class ProtectionCache(
    private val network: Network,
    private val defaults: () -> ProtectionDefaults,
) {
    private var area: ProtectionArea? = null

    fun area(): ProtectionArea = area ?: refresh()

    /** Builds the area from the network and the defaults as they are now, and returns it. */
    fun refresh(): ProtectionArea = ProtectionArea.of(network, defaults()).also { area = it }
}
