package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoPlaylistPolicyReplaceTest {
 data class P(val name:String,val items:List<String>)
 @Test fun replaceExistingKeepsItsPosition() {
  assertEquals(listOf(P("A",listOf("x")),P("B",listOf("y"))), LocalVideoPlaylistPolicy.replace(listOf(P("A",listOf("old")),P("B",listOf("y"))),P("A",listOf("x")),{it.name}))
 }
 @Test fun replaceAddsNewPlaylistAtEnd() {
  assertEquals(listOf(P("A",emptyList()),P("B",emptyList())), LocalVideoPlaylistPolicy.replace(listOf(P("A",emptyList())),P("B",emptyList()),{it.name}))
 }
 @Test fun mergeSelectionPreservesStoredOrderInsteadOfLibraryOrder() {
  assertEquals(listOf("b","a"), LocalVideoPlaylistPolicy.mergeSelection(listOf("b","a"),listOf("a","b"),setOf("a","b"),false) { it })
 }
}