package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardMetadataDistinctTest {
 @Test fun removesRepeatedLabelsWithoutReordering() { assertEquals(listOf("Video", "1.2 GB", "Today"), LocalMediaBrowserCardMetadataPolicy.normalize(listOf("Video", "1.2 GB", "Video", "Today", "1.2 GB"))) }
}