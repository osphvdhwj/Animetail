package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserTypeFilterAudioTest {
 @Test fun recognizesAudioFilter() { assertTrue(LocalMediaBrowserTypeFilterPolicy.isKnown("audio")) }
}