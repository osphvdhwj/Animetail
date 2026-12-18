package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationLegacyMigrationDuplicateSourceTest {
    @Test fun rejectsDuplicateSourceRecords() {
        assertNull(
            LocalFileOperationLegacyMigrationPolicy.completedSources(
                "content://media/1\ncontent://media/1",
                "content://media/1\ncontent://media/1",
            ),
        )
    }
}
