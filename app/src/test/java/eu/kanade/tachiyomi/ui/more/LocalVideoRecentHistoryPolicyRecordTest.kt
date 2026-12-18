package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoRecentHistoryPolicyRecordTest {
 @Test fun recordsAtFrontAndReplacesPrevious() { assertEquals("9|u|New\n2|v|Other", LocalVideoRecentHistoryPolicy.record("1|u|Old\n2|v|Other","u","New",9)) }
 @Test fun clampsNegativeTimestamp() { assertEquals("0|u|Title", LocalVideoRecentHistoryPolicy.record("","u","Title",-4)) }
}