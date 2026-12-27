package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LocalVideoResumeProgressSubsecondDurationTest {
    @Test fun fractionHandlesExpectedInput() {
        assertEquals(null, LocalVideoResumeProgressPolicy.fraction(1L, 999L))
    }
}
