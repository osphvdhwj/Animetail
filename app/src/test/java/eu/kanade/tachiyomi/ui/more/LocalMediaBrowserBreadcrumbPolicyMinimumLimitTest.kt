package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbPolicyMinimumLimitTest {
 @Test fun minimumLimitKeepsRootEllipsisAndTail() { assertEquals(listOf(0, null, 4, 5), LocalMediaBrowserBreadcrumbPolicy.visibleIndices(6, 1)) }
}