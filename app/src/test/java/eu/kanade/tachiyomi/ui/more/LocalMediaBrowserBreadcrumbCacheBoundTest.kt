package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserBreadcrumbCacheBoundTest {
 @Test fun cacheNeverExceedsConfiguredCapacity() { LocalMediaBrowserBreadcrumbCache.clear(); repeat(LocalMediaBrowserBreadcrumbCache.MAX_ENTRIES+10) { i -> LocalMediaBrowserBreadcrumbCache.getOrLoad("tree",i.toString()) { "Folder $i" } }; assertTrue(LocalMediaBrowserBreadcrumbCache.size() <= LocalMediaBrowserBreadcrumbCache.MAX_ENTRIES); assertEquals(LocalMediaBrowserBreadcrumbCache.MAX_ENTRIES,LocalMediaBrowserBreadcrumbCache.size()) }
}