package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationLegacyMigrationIncompleteTest {
    @Test fun rejectsA moveWithOneUncopiedSource() {
        assertNull(
            LocalFileOperationLegacyMigrationPolicy.completedSources(
                "content://media/1\ncontent://media/2",
                "content://media/1",
            ),
        )
    }
}
