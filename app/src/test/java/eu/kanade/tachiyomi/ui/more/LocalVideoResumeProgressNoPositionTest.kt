package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LocalVideoResumeProgressNoPositionTest {
    @Test fun fractionHandlesExpectedInput() {
        assertEquals(null, LocalVideoResumeProgressPolicy.fraction(0L, 120_000L))
    }
}
