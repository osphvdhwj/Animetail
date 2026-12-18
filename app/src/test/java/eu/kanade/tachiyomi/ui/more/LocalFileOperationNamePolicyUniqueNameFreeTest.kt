package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicyUniqueNameFreeTest {
    @Test fun keepsOriginalWhenAvailable() {
        assertEquals("movie.mp4", LocalFileOperationNamePolicy.uniqueName("movie.mp4", listOf("other.mp4")))
    }

    @Test fun boundsAnUnoccupiedName() {
        assertEquals(240, LocalFileOperationNamePolicy.uniqueName("x".repeat(300), emptyList()).length)
    }
}
