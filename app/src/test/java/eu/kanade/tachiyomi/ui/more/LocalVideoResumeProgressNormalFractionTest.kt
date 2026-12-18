package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoResumeProgressNormalFractionTest {
    @Test fun fractionHandlesExpectedInput() {
        assertEquals(0.25f, LocalVideoResumeProgressPolicy.fraction(30L, 120_000L)!!, 0.001f)
    }
}
