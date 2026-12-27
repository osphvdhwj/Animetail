package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LocalVideoResumeProgressExactEndTest {
    @Test fun fractionHandlesExpectedInput() {
        assertEquals(1f, LocalVideoResumeProgressPolicy.fraction(120L, 120_000L)!!, 0.001f)
    }
}
