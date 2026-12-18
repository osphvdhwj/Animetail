package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserNavigationEnterTest {
 @Test fun enterAppendsChild() { assertEquals(listOf("root","folder"), LocalMediaBrowserNavigation.enter(listOf("root"),"folder")) }
}