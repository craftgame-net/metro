package net.craftgame.metro.api

/**
 * Read access to the metro. Get it from Bukkit's `ServicesManager`; the instance stays valid until Metro is disabled.
 * It may be called on any thread, and the objects it returns never change.
 *
 * Only Metro implements the interfaces of this package, so new members may be added to them.
 */
public interface MetroApi {
    /**
     * The network as of the start of the current tick. The same instance is returned until something changes. While
     * `data.yml` cannot be read, this is the last network that could. It is empty when there was none since the server
     * started.
     */
    public val network: MetroNetwork
}
