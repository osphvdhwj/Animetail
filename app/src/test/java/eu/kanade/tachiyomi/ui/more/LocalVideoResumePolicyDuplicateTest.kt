package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoResumePolicyDuplicateTest {
 @Test fun upsertRemovesEveryOldRecordForUri() { assertEquals(listOf("a|9","b|2"), LocalVideoResumePolicy.upsert("a|1\nb|2\na|3","a",9)) }
}