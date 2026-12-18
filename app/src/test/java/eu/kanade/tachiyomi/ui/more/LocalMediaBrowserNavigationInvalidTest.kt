package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserNavigationInvalidTest {
 @Test fun blankRootProducesEmptyPathAndBlankChildIsIgnored() { assertEquals(emptyList<String>(), LocalMediaBrowserNavigation.normalize("",listOf("a"))); assertEquals(listOf("root"), LocalMediaBrowserNavigation.enter(listOf("root")," ")) }
}