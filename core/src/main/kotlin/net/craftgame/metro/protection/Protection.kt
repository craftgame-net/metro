package net.craftgame.metro.protection

/** A line's own protection settings. Each null value is unset (`auto`), so the config default applies. */
data class Protection(
    var enabled: Boolean? = null,
    var eachSide: Int? = null,
    var below: Int? = null,
    var above: Int? = null,
) {
    /** True when nothing is set, so the line follows the config. */
    val isAuto: Boolean get() = enabled == null && eachSide == null && below == null && above == null

    operator fun get(size: ProtectionShape.Size): Int? =
        when (size) {
            ProtectionShape.Size.EACH_SIDE -> eachSide
            ProtectionShape.Size.BELOW -> below
            ProtectionShape.Size.ABOVE -> above
        }

    operator fun set(
        size: ProtectionShape.Size,
        blocks: Int?,
    ) {
        when (size) {
            ProtectionShape.Size.EACH_SIDE -> eachSide = blocks
            ProtectionShape.Size.BELOW -> below = blocks
            ProtectionShape.Size.ABOVE -> above = blocks
        }
    }

    /** Returns the shape with unset sizes taken from [defaults], or null when the line is not protected. */
    fun resolve(defaults: ProtectionDefaults): ProtectionShape? {
        if (!(enabled ?: defaults.enabled)) return null
        val shape = defaults.shape
        return ProtectionShape(
            eachSide ?: shape.eachSide,
            below ?: shape.below,
            above ?: shape.above,
        )
    }
}
