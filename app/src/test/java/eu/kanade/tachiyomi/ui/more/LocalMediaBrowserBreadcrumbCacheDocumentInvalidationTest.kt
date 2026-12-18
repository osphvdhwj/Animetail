package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbCacheDocumentInvalidationTest {
 @Test fun invalidatingOneDocumentKeepsOtherEntries() { LocalMediaBrowserBreadcrumbCache.clear(); LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","a") { "A" }; LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","b") { "B" }; LocalMediaBrowserBreadcrumbCache.invalidateDocument("tree","a"); assertEquals("A2",LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","a") { "A2" }); assertEquals("B",LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","b") { "B2" }) }
}