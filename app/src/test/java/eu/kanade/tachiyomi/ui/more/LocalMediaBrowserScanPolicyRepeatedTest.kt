package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserScanPolicyRepeatedTest {
 @Test fun eachMultipleOfIntervalIsACheckpoint() { listOf(64,128,192,256).forEach { assertTrue(LocalMediaBrowserScanPolicy.shouldYield(it)) } }
}