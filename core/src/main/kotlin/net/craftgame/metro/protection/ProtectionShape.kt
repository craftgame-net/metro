package net.craftgame.metro.protection

/**
 * The cross-section of the protected area around one rail, in blocks from the rail block. The rail block itself is
 * always inside.
 */
data class ProtectionShape(
    /** Blocks to the left and to the right of the rail. */
    val eachSide: Int = DEFAULT_EACH_SIDE,
    /** Blocks under the rail block. */
    val below: Int = DEFAULT_BELOW,
    /** Blocks over the rail block. */
    val above: Int = DEFAULT_ABOVE,
) {
    /**
     * One size of the shape, with the key that config.yml, data.yml and the command use for it, and its smallest
     * value. With less, the blocks the rail rests on, the blocks next to it or the space the cart passes through on a
     * slope would be open.
     */
    enum class Size(
        val key: String,
        val min: Int,
    ) {
        EACH_SIDE("each-side", 1),
        BELOW("below", 1),
        ABOVE("above", 2),
        ;

        /** True when [blocks] is an allowed value of this size. */
        fun valid(blocks: Int): Boolean = blocks in min..MAX

        companion object {
            /** Returns the size with this key, or null. */
            fun of(key: String): Size? = entries.firstOrNull { it.key == key }
        }
    }

    operator fun get(size: Size): Int =
        when (size) {
            Size.EACH_SIDE -> eachSide
            Size.BELOW -> below
            Size.ABOVE -> above
        }

    /** Clamps every size into its allowed range, calling [warn] once per change. [section] names the config section. */
    fun validated(
        section: String,
        warn: (String) -> Unit,
    ): ProtectionShape {
        fun clamp(size: Size): Int {
            val value = this[size]
            if (size.valid(value)) return value
            return value.coerceIn(size.min, MAX).also {
                warn("$section.${size.key}: $value is outside ${size.min}..$MAX, using $it")
            }
        }
        return ProtectionShape(clamp(Size.EACH_SIDE), clamp(Size.BELOW), clamp(Size.ABOVE))
    }

    companion object {
        const val DEFAULT_EACH_SIDE = 5
        const val DEFAULT_BELOW = 2
        const val DEFAULT_ABOVE = 6

        /** Largest size in blocks. More would reach far into the buildings next to the track. */
        const val MAX = 16
    }
}
