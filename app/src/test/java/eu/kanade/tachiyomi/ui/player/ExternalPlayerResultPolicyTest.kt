package eu.kanade.tachiyomi.ui.player

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExternalPlayerResultPolicyTest {

    @Test
    fun `restored episode is loaded before external playback result is applied`() = runBlocking {
        val events = mutableListOf<String>()

        dispatchExternalPlayerResult(
            restoredIds = 12L to 34L,
            hasPartialSavedState = false,
            restore = { animeId, episodeId ->
                events += "restore:$animeId:$episodeId"
                true
            },
            onResult = { events += "result" },
        )

        assertEquals(listOf("restore:12:34", "result"), events)
    }

    @Test
    fun `partial saved state never applies result to stale singleton episode`() = runBlocking {
        val events = mutableListOf<String>()

        dispatchExternalPlayerResult(
            restoredIds = null,
            hasPartialSavedState = true,
            restore = { _, _ -> events += "restore"; true },
            onResult = { events += "result" },
        )

        assertEquals(emptyList<String>(), events)
    }

    @Test
    fun `missing saved state preserves existing singleton result path`() = runBlocking {
        val events = mutableListOf<String>()

        dispatchExternalPlayerResult(
            restoredIds = null,
            hasPartialSavedState = false,
            restore = { _, _ -> events += "restore"; true },
            onResult = { events += "result" },
        )

        assertEquals(listOf("result"), events)
    }

    @Test
    fun `failed restore skips result for deleted episode`() = runBlocking {
        val events = mutableListOf<String>()

        dispatchExternalPlayerResult(
            restoredIds = 12L to 34L,
            hasPartialSavedState = false,
            restore = { animeId, episodeId ->
                events += "restore:$animeId:$episodeId"
                false
            },
            onResult = { events += "result" },
        )

        assertEquals(listOf("restore:12:34"), events)
    }
}
