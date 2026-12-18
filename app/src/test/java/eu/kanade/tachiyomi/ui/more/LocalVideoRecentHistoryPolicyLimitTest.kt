package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoRecentHistoryPolicyLimitTest {
 @Test fun enforcesConfiguredLimit() { assertEquals(2, LocalVideoRecentHistoryPolicy.parse("1|a|A\n2|b|B\n3|c|C",2).size) }
 @Test fun zeroLimitReturnsEmpty() { assertEquals("", LocalVideoRecentHistoryPolicy.record("1|a|A","b","B",2,0)) }
}