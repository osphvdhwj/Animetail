package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationLegacyMigrationDuplicateCompletionTest {
    @Test fun rejectsDuplicateCompletionMarkers() {
        assertNull(
            LocalFileOperationLegacyMigrationPolicy.completedSources(
                "content://media/1\ncontent://media/2",
                "content://media/1\ncontent://media/1",
            ),
        )
    }
}
