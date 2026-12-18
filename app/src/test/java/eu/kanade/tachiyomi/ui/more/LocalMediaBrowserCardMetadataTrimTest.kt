package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardMetadataTrimTest {
 @Test fun trimsLabels() { assertEquals(listOf("1080p", "1.2 GB"), LocalMediaBrowserCardMetadataPolicy.normalize(listOf(" 1080p ", "\t1.2 GB "))) }
}