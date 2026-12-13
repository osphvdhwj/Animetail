package tachiyomi.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import eu.kanade.tachiyomi.core.common.rust.RustDomainBridge

class NextItemsStartIndexTest {
    @Test
    fun `navigation preserves current and completed item behavior`() {
        assertEquals(2, RustDomainBridge.nextItemsStartIndexKotlin(2, false, false, 5))
        assertEquals(3, RustDomainBridge.nextItemsStartIndexKotlin(2, true, false, 5))
        assertEquals(2, RustDomainBridge.nextItemsStartIndexKotlin(2, true, true, 5))
    }

    @Test
    fun `missing current item preserves legacy behavior`() {
        assertEquals(0, RustDomainBridge.nextItemsStartIndexKotlin(-1, false, true, 5))
        assertEquals(1, RustDomainBridge.nextItemsStartIndexKotlin(-1, false, false, 5))
        assertEquals(0, RustDomainBridge.nextItemsStartIndexKotlin(-1, false, false, 0))
    }

    @Test
    fun `completed index at integer limit does not overflow`() {
        assertEquals(Int.MAX_VALUE, RustDomainBridge.nextItemsStartIndexKotlin(Int.MAX_VALUE, true, false, Int.MAX_VALUE))
    }

    @Test
    fun `index is bounded by item count`() {
        assertEquals(5, RustDomainBridge.nextItemsStartIndexKotlin(8, false, false, 5))
    }
}
