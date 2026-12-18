package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Test
class LocalMediaBrowserScanPolicyInitialTest {
 @Test fun doesNotYieldBeforeFirstCheckpoint() { assertFalse(LocalMediaBrowserScanPolicy.shouldYield(1)) }
}