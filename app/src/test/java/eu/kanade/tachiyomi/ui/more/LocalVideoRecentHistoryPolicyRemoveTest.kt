package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoRecentHistoryPolicyRemoveTest {
 @Test fun removesOnlyMatchingUri() { assertEquals("2|b|B", LocalVideoRecentHistoryPolicy.remove("1|a|A\n2|b|B","a")) }
}