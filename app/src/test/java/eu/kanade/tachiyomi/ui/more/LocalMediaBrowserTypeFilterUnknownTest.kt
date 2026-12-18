package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Test
class LocalMediaBrowserTypeFilterUnknownTest {
 @Test fun rejectsUnknownFilterKey() { assertFalse(LocalMediaBrowserTypeFilterPolicy.isKnown("archive")) }
}