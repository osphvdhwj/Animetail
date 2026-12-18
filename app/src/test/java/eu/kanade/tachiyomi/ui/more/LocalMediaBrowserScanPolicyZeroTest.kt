package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Test
class LocalMediaBrowserScanPolicyZeroTest {
 @Test fun zeroRowsDoesNotYield() { assertFalse(LocalMediaBrowserScanPolicy.shouldYield(0)) }
}