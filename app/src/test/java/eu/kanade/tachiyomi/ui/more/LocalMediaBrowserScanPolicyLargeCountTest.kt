package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserScanPolicyLargeCountTest {
 @Test fun largeFolderCountsRemainPeriodic() { assertTrue(LocalMediaBrowserScanPolicy.shouldYield(64_000)) }
}