package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationLegacyMigrationCompleteTest {
    @Test fun acceptsOnlyWhenEverySourceHasACompletedCopy() {
        assertEquals(
            listOf("content://media/1", "content://media/2"),
            LocalFileOperationLegacyMigrationPolicy.completedSources(
                "content://media/1\ncontent://media/2",
                "content://media/2\ncontent://media/1",
            ),
        )
    }
}
