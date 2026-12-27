package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LocalVideoResumeProgressNoDurationTest {
    @Test fun fractionHandlesExpectedInput() {
        assertEquals(null, LocalVideoResumeProgressPolicy.fraction(30L, 0L))
    }
}
