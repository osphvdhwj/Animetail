package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardMetadataOrderTest {
 @Test fun preservesFirstOccurrenceOrder() { assertEquals(listOf("Duration", "Size", "Resolution"), LocalMediaBrowserCardMetadataPolicy.normalize(listOf("Duration", "Size", "Resolution"))) }
}