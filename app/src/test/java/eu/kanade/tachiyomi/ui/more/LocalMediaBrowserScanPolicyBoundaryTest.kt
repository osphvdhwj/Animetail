package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserScanPolicyBoundaryTest {
 @Test fun boundaryIsExact() { assertFalse(LocalMediaBrowserScanPolicy.shouldYield(63)); assertTrue(LocalMediaBrowserScanPolicy.shouldYield(64)); assertFalse(LocalMediaBrowserScanPolicy.shouldYield(65)) }
}