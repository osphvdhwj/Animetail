package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbPolicyShortPathTest {
 @Test fun shortPathShowsEverySegment() { assertEquals(listOf(0, 1, 2), LocalMediaBrowserBreadcrumbPolicy.visibleIndices(3)) }
}