package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSelectionVisibleTest {
 @Test fun selectAllAndRetainVisibleAreDeterministic() { assertEquals(setOf("a","b"),LocalMediaBrowserSelection.selectAll(listOf("a","b"))); assertEquals(setOf("a"),LocalMediaBrowserSelection.retainVisible(setOf("a","b"),setOf("a"))) }
}