package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoRecentHistoryPolicyInvalidTest {
 @Test fun blankUriIsIgnored() { assertEquals(0, LocalVideoRecentHistoryPolicy.parse("1||Title").size) }
 @Test fun blankUriRecordDoesNotChangeHistory() { assertEquals("1|a|A", LocalVideoRecentHistoryPolicy.record("1|a|A","","B",2)) }
}