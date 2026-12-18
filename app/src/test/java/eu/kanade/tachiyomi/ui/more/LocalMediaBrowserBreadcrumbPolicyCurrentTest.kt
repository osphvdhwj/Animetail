package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserBreadcrumbPolicyCurrentTest {
 @Test fun onlyEarlierSegmentsCanBeNavigated() {
  assertTrue(LocalMediaBrowserBreadcrumbPolicy.canNavigate(0, 2, true))
  assertFalse(LocalMediaBrowserBreadcrumbPolicy.canNavigate(2, 2, true))
  assertFalse(LocalMediaBrowserBreadcrumbPolicy.canNavigate(0, 2, false))
 }
}