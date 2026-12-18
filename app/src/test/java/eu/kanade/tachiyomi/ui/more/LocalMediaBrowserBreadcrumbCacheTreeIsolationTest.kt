package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbCacheTreeIsolationTest {
 @Test fun sameDocumentIdInDifferentTreesDoesNotCollide() { LocalMediaBrowserBreadcrumbCache.clear(); assertEquals("A",LocalMediaBrowserBreadcrumbCache.getOrLoad("tree-a","root") { "A" }); assertEquals("B",LocalMediaBrowserBreadcrumbCache.getOrLoad("tree-b","root") { "B" }) }
}