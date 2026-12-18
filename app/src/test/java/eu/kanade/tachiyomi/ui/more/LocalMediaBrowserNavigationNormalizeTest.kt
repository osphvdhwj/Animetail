package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserNavigationNormalizeTest {
 @Test fun normalizeRemovesDuplicatesAndForeignPrefix() { assertEquals(listOf("root","a","b"), LocalMediaBrowserNavigation.normalize("root",listOf("wrong","root","a","a","b"))) }
}