package eu.kanade.tachiyomi.ui.player

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DecoderCycleTest {
    @Test
    fun nextCyclesThroughEveryDecoderInDeclaredOrder() {
        assertEquals(Decoder.Auto, Decoder.AutoCopy.next())
        assertEquals(Decoder.SW, Decoder.Auto.next())
        assertEquals(Decoder.HW, Decoder.SW.next())
        assertEquals(Decoder.HWPlus, Decoder.HW.next())
    }

    @Test
    fun nextWrapsFromLastDecoderToFirst() {
        assertEquals(Decoder.AutoCopy, Decoder.HWPlus.next())
    }
}
