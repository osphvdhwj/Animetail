package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
class LocalVideoPlaylistPolicyRenameTest {
 data class P(val name:String)
 @Test fun renamePreservesPositionAndOtherItems() {
  assertEquals(listOf(P("New"),P("B")), LocalVideoPlaylistPolicy.rename(listOf(P("A"),P("B")),"A","New",{it.name}) { p,n -> p.copy(name=n) })
 }
 @Test fun renameRejectsCaseInsensitiveCollision() {
  assertNull(LocalVideoPlaylistPolicy.rename(listOf(P("A"),P("b")),"A","B",{it.name}) { p,n -> p.copy(name=n) })
 }
 @Test fun renameNormalizesWhitespace() {
  assertEquals(listOf(P("New Name")), LocalVideoPlaylistPolicy.rename(listOf(P("Old")),"Old"," New   Name ",{it.name}) { p,n -> p.copy(name=n) })
 }
}