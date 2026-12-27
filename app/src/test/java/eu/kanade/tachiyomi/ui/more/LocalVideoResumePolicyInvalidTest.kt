package eu.kanade.tachiyomi.ui.more
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
class LocalVideoResumePolicyInvalidTest {
 @Test fun malformedAndNegativeValuesAreIgnored() { assertEquals(0L, LocalVideoResumePolicy.read("a|bad\na|-2","a")) }
 @Test fun invalidFirstDuplicateCanFallThroughToValidRecord() { assertEquals(12L, LocalVideoResumePolicy.read("a|bad\na|12","a")) }
}