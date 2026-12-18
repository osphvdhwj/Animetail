package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbCacheBlankTest {
 @Test fun blankNamesAreNotCached() { LocalMediaBrowserBreadcrumbCache.clear(); assertNull(LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","root") { " " }); assertEquals("Storage",LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","root") { "Storage" }) }
}