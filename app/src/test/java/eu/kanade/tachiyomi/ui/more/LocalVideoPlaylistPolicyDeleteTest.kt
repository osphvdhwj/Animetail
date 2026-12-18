package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoPlaylistPolicyDeleteTest {
 data class P(val name:String)
 @Test fun deleteRemovesOnlyMatchingPlaylist() {
  assertEquals(listOf(P("B")), LocalVideoPlaylistPolicy.delete(listOf(P("A"),P("B")),"A") { it.name })
 }
 @Test fun deleteUnknownNameDoesNotChangeList() {
  assertEquals(listOf(P("A")), LocalVideoPlaylistPolicy.delete(listOf(P("A")),"missing") { it.name })
 }
 @Test fun deleteDoesNotMutateOriginalList() {
  val original = listOf(P("A"),P("B"))
  LocalVideoPlaylistPolicy.delete(original,"A") { it.name }
  assertEquals(listOf(P("A"),P("B")),original)
 }
}