package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoResumePolicyNormalizeTest {
 @Test fun removesBlankAndDuplicateLines() { assertEquals(listOf("a|10","b|20"), LocalVideoResumePolicy.normalize("a|10\n\na|10\nb|20")) }
}