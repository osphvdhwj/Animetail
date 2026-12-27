package eu.kanade.tachiyomi.ui.more
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
class LocalVideoResumePolicyReadTest {
 @Test fun readsMatchingUriPosition() { assertEquals(42L, LocalVideoResumePolicy.read("a|10\nb|42\nc|9","b")) }
 @Test fun missingUriReturnsZero() { assertEquals(0L, LocalVideoResumePolicy.read("a|10","missing")) }
}