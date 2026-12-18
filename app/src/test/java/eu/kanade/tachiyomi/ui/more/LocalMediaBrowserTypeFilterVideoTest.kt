package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserTypeFilterVideoTest {
 @Test fun recognizesVideoFilter() { assertTrue(LocalMediaBrowserTypeFilterPolicy.isKnown("video")) }
}