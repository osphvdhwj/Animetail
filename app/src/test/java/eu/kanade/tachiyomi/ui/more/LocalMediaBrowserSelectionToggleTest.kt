package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSelectionToggleTest {
 @Test fun toggleAddsAndRemovesItem() { assertEquals(setOf("a","b"),LocalMediaBrowserSelection.toggle(setOf("a"),"b")); assertEquals(setOf("a"),LocalMediaBrowserSelection.toggle(setOf("a","b"),"b")) }
}