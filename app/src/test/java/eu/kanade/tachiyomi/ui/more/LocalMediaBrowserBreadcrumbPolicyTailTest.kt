package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbPolicyTailTest {
 @Test fun currentAndRecentAncestorsRemainVisible() { assertEquals(listOf(9, 10, 11), LocalMediaBrowserBreadcrumbPolicy.visibleIndices(12).takeLast(3)) }
}