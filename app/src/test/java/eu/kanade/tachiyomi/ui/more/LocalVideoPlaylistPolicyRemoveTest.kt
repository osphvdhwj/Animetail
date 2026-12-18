package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoPlaylistPolicyRemoveTest {
 @Test fun removeUsesStableKeys() {
  assertEquals(listOf("b"), LocalVideoPlaylistPolicy.remove(listOf("a","b","c"),setOf("a","c")) { it })
 }
 @Test fun emptyRemovalKeepsAllItems() {
  assertEquals(listOf("a","b"), LocalVideoPlaylistPolicy.remove(listOf("a","b"),emptySet()) { it })
 }
}