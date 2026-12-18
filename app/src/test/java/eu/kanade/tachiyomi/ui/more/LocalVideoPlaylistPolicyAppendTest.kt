package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoPlaylistPolicyAppendTest {
 @Test fun appendPreservesExistingOrderAndAddsOnlyNewItems() {
  assertEquals(listOf("a","b","c"), LocalVideoPlaylistPolicy.append(listOf("a","b"),listOf("b","c")) { it })
 }
 @Test fun appendIgnoresBlankKeys() {
  assertEquals(listOf("a"), LocalVideoPlaylistPolicy.append(listOf("a"),listOf(""," ")) { it })
 }
 @Test fun selectionMergeRemovesUncheckedAvailableItems() {
  assertEquals(listOf("a"), LocalVideoPlaylistPolicy.mergeSelection(listOf("a","b"),listOf("a"),setOf("a","b"),false) { it })
 }
}