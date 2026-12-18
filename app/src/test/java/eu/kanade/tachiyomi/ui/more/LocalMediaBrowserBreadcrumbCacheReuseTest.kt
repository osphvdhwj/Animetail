package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbCacheReuseTest {
 @Test fun reusesLoadedName() { LocalMediaBrowserBreadcrumbCache.clear(); var calls=0; val first=LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","root") { calls++; "Storage" }; val second=LocalMediaBrowserBreadcrumbCache.getOrLoad("tree","root") { calls++; "Other" }; assertEquals("Storage",first); assertEquals("Storage",second); assertEquals(1,calls) }
}