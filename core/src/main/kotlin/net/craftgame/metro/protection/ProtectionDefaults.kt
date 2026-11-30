package net.craftgame.metro.protection

/** The `protection:` section of config.yml: what a line without its own settings gets. */
data class ProtectionDefaults(
    /** Whether lines without their own on or off are protected. */
    val enabled: Boolean = true,
    val shape: ProtectionShape = ProtectionShape(),
)
