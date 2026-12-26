package mihon.core.migration.migrations

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFailsWith
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrustExtensionRepositoryMigrationTest {

    @Test
    fun `only failed repository URLs remain for retry`() = runBlocking {
        val sources = linkedSetOf(
            "https://anime.example/index.min.json",
            "https://anime-failed.example/index.json",
        )
        val inserted = mutableListOf<Pair<String, String>>()
        val failures = mutableListOf<String>()

        val remaining = migrateLegacyExtensionRepositories(
            sources = sources,
            insert = { url, name ->
                if (url.startsWith("https://anime-failed")) error("database unavailable")
                inserted += url to name
            },
            onFailure = { source, _ -> failures += source },
        )

        assertEquals(setOf("https://anime-failed.example/index.json"), remaining)
        assertEquals(listOf("https://anime.example/repo.json" to "Repo #1"), inserted)
        assertEquals(listOf("https://anime-failed.example/index.json"), failures)
    }

    @Test
    fun `retrying failed URL is safe when repository upsert is idempotent`() = runBlocking {
        val stored = linkedSetOf<String>()
        val first = migrateLegacyExtensionRepositories(
            sources = setOf("https://repo.example/index.json"),
            insert = { url, _ ->
                stored += url
                error("simulated interruption after idempotent upsert")
            },
            onFailure = { _, _ -> },
        )
        assertEquals(setOf("https://repo.example/index.json"), first)
        assertEquals(setOf("https://repo.example/repo.json"), stored)

        val second = migrateLegacyExtensionRepositories(
            sources = first,
            insert = { url, _ -> stored += url },
            onFailure = { _, _ -> },
        )
        assertTrue(second.isEmpty())
        assertEquals(setOf("https://repo.example/repo.json"), stored)
    }

    @Test
    fun `cancellation propagates and does not become a retained failure`() {
        var failureCallbackCalled = false
        assertFailsWith<CancellationException> {
            runBlocking {
                migrateLegacyExtensionRepositories(
                    sources = setOf("https://repo.example/index.json"),
                    insert = { _, _ -> throw CancellationException("process stopped") },
                    onFailure = { _, _ -> failureCallbackCalled = true },
                )
            }
        }
        assertTrue(!failureCallbackCalled)
    }
    @Test
    fun `Anime and Manga failures are retained independently`() = runBlocking {
        val animeRemaining = migrateLegacyExtensionRepositories(
            sources = setOf("https://anime.example/index.json"),
            insert = { _, _ -> error("Anime store unavailable") },
            onFailure = { _, _ -> },
        )
        val mangaRemaining = migrateLegacyExtensionRepositories(
            sources = setOf("https://manga.example/index.json"),
            insert = { _, _ -> error("Manga store unavailable") },
            onFailure = { _, _ -> },
        )

        assertEquals(setOf("https://anime.example/index.json"), animeRemaining)
        assertEquals(setOf("https://manga.example/index.json"), mangaRemaining)
    }

}
