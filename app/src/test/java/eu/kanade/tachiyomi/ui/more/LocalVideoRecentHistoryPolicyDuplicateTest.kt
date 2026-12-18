package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoRecentHistoryPolicyDuplicateTest {
 @Test fun keepsNewestOccurrence() { assertEquals(listOf("1|u|New"), LocalVideoRecentHistoryPolicy.parse("1|u|New\n2|u|Old").map { it.encode() }) }
}