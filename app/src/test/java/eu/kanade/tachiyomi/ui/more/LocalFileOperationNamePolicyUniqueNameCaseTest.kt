package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicyUniqueNameCaseTest {
    @Test fun collisionCheckIgnoresCase() {
        assertEquals("Movie (1).MP4", LocalFileOperationNamePolicy.uniqueName("Movie.MP4", listOf("movie.mp4")))
    }

    @Test fun generatedSuffixCollisionAlsoIgnoresCase() {
        assertEquals("Movie (2).MP4", LocalFileOperationNamePolicy.uniqueName("Movie.MP4", listOf("movie.mp4", "MOVIE (1).mp4")))
    }
}
