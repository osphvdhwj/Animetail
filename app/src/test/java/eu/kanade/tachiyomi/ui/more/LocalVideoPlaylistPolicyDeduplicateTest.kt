package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoPlaylistPolicyDeduplicateTest {
 @Test fun duplicateItemsKeepFirstOccurrence() {
  assertEquals(listOf("a","b"), LocalVideoPlaylistPolicy.deduplicateItems(listOf("a","a","b")) { it })
 }
 @Test fun blankKeysAreDiscarded() {
  assertEquals(listOf("a"), LocalVideoPlaylistPolicy.deduplicateItems(listOf("","a"," ")) { it.trim() })
 }
 @Test fun mergeSelectionDoesNotAppendExistingKeysTwice() {
  assertEquals(listOf("a","b"), LocalVideoPlaylistPolicy.mergeSelection(listOf("a"),listOf("a","b","b"),setOf("a","b"),false) { it })
 }
}