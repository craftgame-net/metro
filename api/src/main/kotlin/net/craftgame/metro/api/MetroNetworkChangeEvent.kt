package net.craftgame.metro.api

import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called on the server thread after an edit, a rebuild or a reload changed what [MetroApi.network] returns. Changes
 * made in one tick give one event. It is not called for the network Metro starts with.
 */
public class MetroNetworkChangeEvent(
    public val network: MetroNetwork,
) : Event() {
    override fun getHandlers(): HandlerList = handlerList

    public companion object {
        private val handlerList = HandlerList()

        /** Bukkit finds the listeners of the event through this method. */
        @JvmStatic
        public fun getHandlerList(): HandlerList = handlerList
    }
}
