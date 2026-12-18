package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbCacheClearTest {
 @Test fun clearRemovesEveryCachedTree() { LocalMediaBrowserBreadcrumbCache.clear(); LocalMediaBrowserBreadcrumbCache.getOrLoad("a","root") { "A" }; LocalMediaBrowserBreadcrumbCache.getOrLoad("b","root") { "B" }; LocalMediaBrowserBreadcrumbCache.clear(); assertEquals(0,LocalMediaBrowserBreadcrumbCache.size()) }
}