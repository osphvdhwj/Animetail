package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationLegacyMigrationBlankRecordTest {
    @Test fun rejectsBlankRecordsInsteadOfFilteringThem() {
        assertNull(
            LocalFileOperationLegacyMigrationPolicy.completedSources(
                "content://media/1\n\ncontent://media/2",
                "content://media/1\ncontent://media/2",
            ),
        )
    }
}
