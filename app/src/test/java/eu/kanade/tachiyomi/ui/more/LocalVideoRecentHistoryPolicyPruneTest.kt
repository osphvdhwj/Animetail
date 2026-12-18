package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoRecentHistoryPolicyPruneTest {
 @Test fun removesEntriesNotInAvailableSet() { assertEquals("2|b|B", LocalVideoRecentHistoryPolicy.prune("1|a|A\n2|b|B",setOf("b"))) }
}