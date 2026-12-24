package net.craftgame.metro.snapshot

import net.craftgame.metro.api.MetroApi
import net.craftgame.metro.api.MetroNetwork
import net.craftgame.metro.data.Network

/** Answers [MetroApi] calls from the last copy of the live [store]. Only [refresh] reads the store. */
class NetworkReader(
    private val store: Network,
    /** True while the store is empty only because its file could not be read. */
    private val unreadable: () -> Boolean,
) : MetroApi {
    private var version = store.version

    @Volatile
    override var network: MetroNetwork = NetworkSnapshot.of(store)
        private set

    /** Copies the store if it changed. Returns whether [network] is a new one. Server thread only. */
    fun refresh(): Boolean {
        if (version == store.version || unreadable()) return false
        version = store.version
        val fresh = NetworkSnapshot.of(store)
        // Many edits change nothing the API shows. Keeping the instance lets callers compare by identity.
        val changed = fresh != network || !sameOrder(fresh, network)
        if (changed) network = fresh
        return changed
    }

    /** Equal maps may differ in order, and the order is part of what the API shows. */
    private fun sameOrder(
        a: MetroNetwork,
        b: MetroNetwork,
    ): Boolean = a.lines.keys.toList() == b.lines.keys.toList() && a.stations.keys.toList() == b.stations.keys.toList()
}
