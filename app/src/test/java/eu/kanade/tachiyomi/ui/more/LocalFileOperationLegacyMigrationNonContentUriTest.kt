package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationLegacyMigrationNonContentUriTest {
    @Test fun rejectsNonContentSources() {
        assertNull(
            LocalFileOperationLegacyMigrationPolicy.completedSources(
                "file:///storage/video.mp4",
                "file:///storage/video.mp4",
            ),
        )
    }
}
