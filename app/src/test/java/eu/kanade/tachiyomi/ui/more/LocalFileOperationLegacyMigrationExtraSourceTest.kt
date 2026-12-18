package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationLegacyMigrationExtraSourceTest {
    @Test fun rejectsCompletionMarkersForUnknownSources() {
        assertNull(
            LocalFileOperationLegacyMigrationPolicy.completedSources(
                "content://media/1",
                "content://media/2",
            ),
        )
    }
}
