package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicyUniqueNameCollisionTest {
    @Test fun addsSuffixBeforeExtensionAndSkipsOccupiedNames() {
        assertEquals("movie (2).mp4", LocalFileOperationNamePolicy.uniqueName("movie.mp4", listOf("movie.mp4", "movie (1).mp4")))
    }
}
