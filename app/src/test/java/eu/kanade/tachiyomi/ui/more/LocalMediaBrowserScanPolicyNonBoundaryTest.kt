package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Test
class LocalMediaBrowserScanPolicyNonBoundaryTest {
 @Test fun adjacentNonBoundaryCountsDoNotYield() { listOf(62,63,65,66,127,129).forEach { assertFalse(LocalMediaBrowserScanPolicy.shouldYield(it)) } }
}