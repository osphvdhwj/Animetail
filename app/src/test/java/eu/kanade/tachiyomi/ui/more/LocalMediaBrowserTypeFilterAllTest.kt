package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserTypeFilterAllTest {
 @Test fun recognizesAllFilter() { assertTrue(LocalMediaBrowserTypeFilterPolicy.isKnown("all")) }
}