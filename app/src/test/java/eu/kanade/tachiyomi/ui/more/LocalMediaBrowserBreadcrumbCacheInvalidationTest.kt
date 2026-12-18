package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbCacheInvalidationTest {
 @Test fun invalidatingTreeReloadsItsNames() { LocalMediaBrowserBreadcrumbCache.clear(); LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","root") { "Old" }; LocalMediaBrowserBreadcrumbCache.invalidateTree("tree"); assertEquals("New",LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","root") { "New" }) }
}