package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoRecentHistoryPolicyParseTest {
 @Test fun parsesOrderedEntries() { assertEquals(listOf("u1","u2"), LocalVideoRecentHistoryPolicy.parse("1|u1|One\n2|u2|Two").map { it.encodedUri }) }
 @Test fun ignoresMalformedAndNegativeTimestamps() { assertEquals(listOf("u2"), LocalVideoRecentHistoryPolicy.parse("x|u1|Bad\n-1|u3|Bad\n2|u2|Good").map { it.encodedUri }) }
}