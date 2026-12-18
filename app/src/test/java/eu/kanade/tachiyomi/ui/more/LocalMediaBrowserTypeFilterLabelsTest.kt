package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserTypeFilterLabelsTest {
 @Test fun exposesReadableLabels() {
  assertEquals(listOf("All","Video","Audio","Images","Documents","Other"), LocalMediaBrowserTypeFilterPolicy.filters.map { it.label })
 }
}