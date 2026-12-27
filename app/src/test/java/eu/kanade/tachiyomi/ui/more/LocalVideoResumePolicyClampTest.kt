package eu.kanade.tachiyomi.ui.more
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
class LocalVideoResumePolicyClampTest {
 @Test fun positionIsClampedToKnownDuration() { assertEquals(90L, LocalVideoResumePolicy.safePosition(120f,90f)) }
 @Test fun invalidPositionsBecomeZero() { assertEquals(0L, LocalVideoResumePolicy.safePosition(Float.NaN,90f)); assertEquals(0L, LocalVideoResumePolicy.safePosition(-3f,90f)) }
 @Test fun unknownDurationDoesNotClampValidPosition() { assertEquals(120L, LocalVideoResumePolicy.safePosition(120f,0f)) }
}