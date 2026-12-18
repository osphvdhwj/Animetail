package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicyUniqueNameCollisionTest {
    @Test fun addsSuffixBeforeExtensionAndSkipsOccupiedNames() {
        assertEquals("movie (2).mp4", LocalFileOperationNamePolicy.uniqueName("movie.mp4", listOf("movie.mp4", "movie (1).mp4")))
    }

    @Test fun longCollisionKeepsExtensionWithinLimit() {
        val name = "m".repeat(235) + ".mp4"
        val result = LocalFileOperationNamePolicy.uniqueName(name, listOf(name))
        assertEquals(true, result.length <= 240)
        assertEquals(".mp4", result.takeLast(4))
        assertEquals(" (1)", result.dropLast(4).takeLast(4))
    }
}
