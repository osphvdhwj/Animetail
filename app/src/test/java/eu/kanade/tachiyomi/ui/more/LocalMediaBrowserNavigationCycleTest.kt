package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserNavigationCycleTest {
 @Test fun enteringExistingAncestorTruncatesCycle() { assertEquals(listOf("root","a"), LocalMediaBrowserNavigation.enter(listOf("root","a","b"),"a")) }
}