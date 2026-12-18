package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserScanPolicyIntervalTest {
 @Test fun checkpointOccursAtSixtyFourRows() { assertTrue(LocalMediaBrowserScanPolicy.shouldYield(64)) }
}