package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoPlaylistPolicyAvailableTest {
 @Test fun availableItemsFollowSavedPlaylistOrder() {
  assertEquals(listOf("c","a"), LocalVideoPlaylistPolicy.availableInStoredOrder(listOf("c","missing","a"),listOf("a","b","c")) { it })
 }
 @Test fun unavailableAndDuplicateItemsAreIgnored() {
  assertEquals(listOf("a"), LocalVideoPlaylistPolicy.availableInStoredOrder(listOf("a","a","gone"),listOf("a")) { it })
 }
}