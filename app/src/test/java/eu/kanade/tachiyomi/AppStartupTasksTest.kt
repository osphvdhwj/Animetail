package eu.kanade.tachiyomi

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class AppStartupTasksTest {

    @Test
    fun `one startup failure does not skip later tasks`() {
        val completed = mutableListOf<String>()
        val failures = mutableListOf<String>()

        runStartupTasks(
            tasks = listOf(
                "Manga" to { completed += "Manga"; throw IllegalStateException("widget failed") },
                "Anime" to { completed += "Anime" },
                "Sync" to { completed += "Sync" },
                "Airing" to { completed += "Airing" },
            ),
            onFailure = { name, _ -> failures += name },
        )

        completed shouldBe listOf("Manga", "Anime", "Sync", "Airing")
        failures shouldBe listOf("Manga")
    }

    @Test
    fun `startup cancellation propagates and skips later tasks`() {
        val completed = mutableListOf<String>()

        assertThrows(CancellationException::class.java) {
            runStartupTasks(
                tasks = listOf(
                    "Canceled" to { throw CancellationException("startup canceled") },
                    "Later" to { completed += "Later" },
                ),
                onFailure = { _, _ -> },
            )
        }

        completed shouldBe emptyList()
    }
}
