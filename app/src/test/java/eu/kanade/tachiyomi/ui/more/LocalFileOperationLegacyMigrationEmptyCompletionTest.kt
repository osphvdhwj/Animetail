package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationLegacyMigrationEmptyCompletionTest {
    @Test fun rejectsMissingCompletionJournal() {
        assertNull(
            LocalFileOperationLegacyMigrationPolicy.completedSources(
                "content://media/1",
                null,
            ),
        )
    }
}
