package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardMetadataEmptyTest {
 @Test fun emptyInputStaysEmpty() { assertEquals(emptyList<String>(), LocalMediaBrowserCardMetadataPolicy.normalize(emptyList())) }
}