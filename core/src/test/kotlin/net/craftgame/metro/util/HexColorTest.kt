package net.craftgame.metro.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HexColorTest {
    @Test
    fun readsSixDigitsWithOrWithoutTheHash() {
        assertEquals(0x00AA0F, HexColor.parse("#00aa0F"))
        assertEquals(0x00AA0F, HexColor.parse(" 00AA0F "))
    }

    @Test
    fun rejectsOtherText() {
        for (raw in listOf("", "#", "#FFF", "#00AA0F00", "-0AA0F", "red")) assertNull(HexColor.parse(raw), raw)
    }

    @Test
    fun writesLeadingZeros() {
        assertEquals("#00000F", HexColor.format(0x0F))
    }
}
