package eu.kanade.tachiyomi.ui.more
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
class LocalVideoResumePolicyUpsertTest {
 @Test fun updateMovesEntryToFrontAndReplacesOldValue() { assertEquals(listOf("a|30","b|20"), LocalVideoResumePolicy.upsert("a|10\nb|20","a",30)) }
 @Test fun negativePositionIsStoredAsZero() { assertEquals(listOf("a|0"), LocalVideoResumePolicy.upsert("","a",-5)) }
}