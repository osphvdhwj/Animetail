package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LocalVideoResumeProgressCapsAtDurationTest {
    @Test fun fractionHandlesExpectedInput() {
        assertEquals(1f, LocalVideoResumeProgressPolicy.fraction(150L, 120_000L)!!, 0.001f)
    }
}
