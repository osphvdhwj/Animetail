package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbPolicyLongPathTest {
 @Test fun longPathCollapsesItsMiddle() { assertEquals(listOf(0, null, 4, 5, 6), LocalMediaBrowserBreadcrumbPolicy.visibleIndices(7)) }
}