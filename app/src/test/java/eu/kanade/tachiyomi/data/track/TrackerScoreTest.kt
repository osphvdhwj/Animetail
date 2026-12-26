package eu.kanade.tachiyomi.data.track

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class TrackerScoreTest {

    @Test
    fun `score lookup returns the selected score index`() {
        scoreIndexOrNull(listOf("0", "1", "2"), "2") shouldBe 2
    }

    @Test
    fun `score lookup rejects values absent from the tracker score list`() {
        scoreIndexOrNull(listOf("0", "1", "2"), "invalid") shouldBe null
    }
}
