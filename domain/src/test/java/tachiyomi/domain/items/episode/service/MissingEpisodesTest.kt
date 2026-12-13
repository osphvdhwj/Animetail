package tachiyomi.domain.items.episode.service

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import tachiyomi.domain.items.episode.model.Episode

@Execution(ExecutionMode.CONCURRENT)
class MissingEpisodesTest {

    @Test
    fun `missingEntriesCount returns zero for empty and unknown lists`() {
        emptyList<Double>().missingEntriesCount() shouldBe 0
        listOf(-1.0, -1.0, -1.0).missingEntriesCount() shouldBe 0
    }

    @Test
    fun `missingEntriesCount ignores duplicate and fractional episode numbers`() {
        listOf(1.0, 1.0, 1.1, 1.5, 1.6, 1.99).missingEntriesCount() shouldBe 0
    }

    @Test
    fun `missingEntriesCount counts gaps between recognized episodes`() {
        listOf(-1.0, 1.0, 2.0, 2.2, 4.0, 6.0, 10.0, 10.0).missingEntriesCount() shouldBe 5
    }

    @Test
    fun `calculateEpisodeGap uses floor based episode numbers`() {
        calculateEpisodeGap(10.0, 9.0) shouldBe 0
        calculateEpisodeGap(10.0, 8.0) shouldBe 1
        calculateEpisodeGap(10.0, 8.5) shouldBe 1
        calculateEpisodeGap(10.0, 1.1) shouldBe 8
    }

    @Test
    fun `calculateEpisodeGap rejects unknown episode numbers`() {
        calculateEpisodeGap(-1.0, 10.0) shouldBe 0
        calculateEpisodeGap(99.0, -1.0) shouldBe 0
        calculateEpisodeGap(episode(-1.0), episode(10.0)) shouldBe 0
        calculateEpisodeGap(episode(99.0), episode(-1.0)) shouldBe 0
    }

    private fun episode(number: Double) = Episode.create().copy(
        episodeNumber = number,
    )
}
