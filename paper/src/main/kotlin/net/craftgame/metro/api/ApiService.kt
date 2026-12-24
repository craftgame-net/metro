package net.craftgame.metro.api

import net.craftgame.metro.MetroPlugin
import net.craftgame.metro.snapshot.NetworkReader
import org.bukkit.plugin.ServicePriority

/** Offers [MetroApi] to other plugins and calls [MetroNetworkChangeEvent]. */
class ApiService(
    private val plugin: MetroPlugin,
) {
    private val reader = NetworkReader(plugin.dataStore) { plugin.dataStore.loadFailed }

    /** Bukkit drops the service and the task when the plugin is disabled. */
    fun start() {
        plugin.server.servicesManager.register(MetroApi::class.java, reader, plugin, ServicePriority.Normal)
        plugin.scheduler.repeat(1L, 1L) { refresh() }
    }

    /** Runs once per tick, because a save can happen in the middle of an edit or a reload. */
    private fun refresh() {
        if (reader.refresh()) MetroNetworkChangeEvent(reader.network).callEvent()
    }
}
