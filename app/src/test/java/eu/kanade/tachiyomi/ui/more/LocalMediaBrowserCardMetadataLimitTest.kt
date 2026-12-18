package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardMetadataLimitTest {
 @Test fun appliesLimitAfterDeduplication() { assertEquals(listOf("Video", "1 GB"), LocalMediaBrowserCardMetadataPolicy.normalize(listOf("Video", "Video", "1 GB", "Today"), 2)) }
 @Test fun nonPositiveLimitHidesAllLabels() { assertEquals(emptyList<String>(), LocalMediaBrowserCardMetadataPolicy.normalize(listOf("Video"), 0)) }
}