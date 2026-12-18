package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Test
class LocalMediaBrowserScanPolicyNegativeTest {
 @Test fun negativeCountDoesNotYield() { assertFalse(LocalMediaBrowserScanPolicy.shouldYield(-64)) }
}