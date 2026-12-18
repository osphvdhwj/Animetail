package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserTypeFilterFallbackTest {
 @Test fun unknownLabelFallsBackToAll() { assertEquals("All", LocalMediaBrowserTypeFilterPolicy.label("archive")) }
}