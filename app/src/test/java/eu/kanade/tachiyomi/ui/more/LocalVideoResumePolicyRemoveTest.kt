package eu.kanade.tachiyomi.ui.more
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
class LocalVideoResumePolicyRemoveTest {
 @Test fun removesOnlyExactUriPrefix() { assertEquals(listOf("ab|20"), LocalVideoResumePolicy.remove("a|10\nab|20","a")) }
 @Test fun blankUriDoesNotRemoveEntries() { assertEquals(listOf("a|10"), LocalVideoResumePolicy.remove("a|10","")) }
}