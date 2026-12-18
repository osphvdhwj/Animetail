package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoPlaylistPolicyNameTest {
 @Test fun namesAreTrimmedAndWhitespaceCollapsed() {
  assertEquals("My Playlist", LocalVideoPlaylistPolicy.normalizeName("  My   Playlist  "))
 }
 @Test fun blankNamesStayBlank() {
  assertEquals("", LocalVideoPlaylistPolicy.normalizeName("   "))
 }
}