package eu.kanade.tachiyomi.ui.home

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeFeedUpdateGenerationTest {

    @Test
    fun `newer snapshots invalidate older background calculations`() {
        val generation = HomeFeedUpdateGeneration()
        val first = generation.next()
        val second = generation.next()

        assertFalse(generation.isCurrent(first))
        assertTrue(generation.isCurrent(second))
    }
}
