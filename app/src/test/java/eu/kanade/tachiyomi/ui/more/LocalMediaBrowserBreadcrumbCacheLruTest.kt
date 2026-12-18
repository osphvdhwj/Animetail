package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbCacheLruTest {
 @Test fun leastRecentlyUsedEntryIsEvicted() { LocalMediaBrowserBreadcrumbCache.clear(); repeat(LocalMediaBrowserBreadcrumbCache.MAX_ENTRIES) { i -> LocalMediaBrowserBreadcrumbCache.getOrLoad("tree",i.toString()) { "N$i" } }; LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","0") { "unused" }; LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","new") { "New" }; assertEquals("Reloaded",LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","1") { "Reloaded" }) }
}