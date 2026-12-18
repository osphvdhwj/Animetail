package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalVideoLibraryQueryWhitespaceTest {
 @Test fun repeatedWhitespaceDoesNotCreateEmptyTokens() {
  assertTrue(LocalVideoLibraryQuery.prepare("  anime   episode  ").matches("Episode 4", "Anime"))
 }
}