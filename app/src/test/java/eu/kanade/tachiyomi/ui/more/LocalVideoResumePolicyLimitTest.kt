package eu.kanade.tachiyomi.ui.more
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
class LocalVideoResumePolicyLimitTest {
 @Test fun upsertKeepsNewestEntriesWithinLimit() { assertEquals(listOf("new|1","a|10"), LocalVideoResumePolicy.upsert("a|10\nb|20","new",1,2)) }
 @Test fun nonPositiveLimitReturnsNoEntries() { assertEquals(emptyList<String>(), LocalVideoResumePolicy.upsert("a|10","b",2,0)) }
}