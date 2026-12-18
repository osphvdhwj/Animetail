package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserBreadcrumbPolicyEmptyTest {
 @Test fun emptyPathHasNoSegments() { assertTrue(LocalMediaBrowserBreadcrumbPolicy.visibleIndices(0).isEmpty()) }
}