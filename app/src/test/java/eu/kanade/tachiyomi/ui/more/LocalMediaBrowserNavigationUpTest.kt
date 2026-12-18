package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserNavigationUpTest {
 @Test fun upMovesOneLevelAndKeepsRoot() { assertEquals(listOf("root","a"), LocalMediaBrowserNavigation.up(listOf("root","a","b"))); assertEquals(listOf("root"), LocalMediaBrowserNavigation.up(listOf("root"))) }
}