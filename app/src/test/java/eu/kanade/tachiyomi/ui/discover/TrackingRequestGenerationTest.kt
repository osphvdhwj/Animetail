package eu.kanade.tachiyomi.ui.discover

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrackingRequestGenerationTest {

    @Test
    fun `new request invalidates the previous generation`() {
        val generation = TrackingRequestGeneration()
        val first = generation.next()
        val second = generation.next()

        assertFalse(generation.isCurrent(first))
        assertTrue(generation.isCurrent(second))
    }

    @Test
    fun `clearing a request invalidates its in-flight generation`() {
        val generation = TrackingRequestGeneration()
        val request = generation.next()

        generation.next()

        assertFalse(generation.isCurrent(request))
    }
}
