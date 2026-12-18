package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserTypeFilterOrderTest {
 @Test fun exposesAllTypesInStableOrder() {
  assertEquals(listOf("all","video","audio","image","documents","other"), LocalMediaBrowserTypeFilterPolicy.filters.map { it.key })
 }
}