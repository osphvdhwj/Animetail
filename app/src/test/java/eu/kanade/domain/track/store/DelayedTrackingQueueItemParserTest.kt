package eu.kanade.domain.track.store

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DelayedTrackingQueueItemParserTest {
    @Test
    fun `parses numeric keys and float values`() {
        assertEquals(
            listOf(DelayedTrackingQueueEntry(trackId = 42L, position = 12.5f)),
            parseDelayedTrackingQueueEntries(mapOf("42" to 12.5f)),
        )
    }

    @Test
    fun `parses valid legacy numeric strings`() {
        assertEquals(
            listOf(DelayedTrackingQueueEntry(trackId = 42L, position = 12.5f)),
            parseDelayedTrackingQueueEntries(mapOf("42" to "12.5")),
        )
    }

    @Test
    fun `ignores malformed keys and values`() {
        assertEquals(
            emptyList<DelayedTrackingQueueEntry>(),
            parseDelayedTrackingQueueEntries(
                mapOf(
                    "not-a-track-id" to "12.5",
                    "43" to "episode:12.5",
                    "44" to "not-a-number",
                    "45" to true,
                ),
            ),
        )
    }

    @Test
    fun `ignores negative and non-finite positions`() {
        assertEquals(
            emptyList<DelayedTrackingQueueEntry>(),
            parseDelayedTrackingQueueEntries(
                mapOf(
                    "1" to -1f,
                    "2" to Float.NaN,
                    "3" to Float.POSITIVE_INFINITY,
                    "4" to "-2.0",
                    "5" to "NaN",
                    "6" to Double.NaN,
                    "7" to Double.POSITIVE_INFINITY,
                    "8" to -0.5,
                ),
            ),
        )
    }

    @Test
    fun `ignores non-positive track identifiers`() {
        assertEquals(
            emptyList<DelayedTrackingQueueEntry>(),
            parseDelayedTrackingQueueEntries(mapOf("0" to 1f, "-1" to 2f)),
        )
    }

    @Test
    fun `returns valid entries while skipping malformed neighbors`() {
        assertEquals(
            listOf(
                DelayedTrackingQueueEntry(trackId = 7L, position = 2.5f),
                DelayedTrackingQueueEntry(trackId = 8L, position = 3.5f),
            ),
            parseDelayedTrackingQueueEntries(
                linkedMapOf(
                    "7" to "2.5",
                    "bad-key" to "4.0",
                    "8" to 3.5f,
                    "9" to "bad",
                ),
            ),
        )
    }

    @Test
    fun `parses pre-v93 id position rows in key and value forms`() {
        assertEquals(
            listOf(
                LegacyDelayedTrackingQueueEntry(trackId = 42L, position = 12.5f, sourceKey = "42"),
                LegacyDelayedTrackingQueueEntry(trackId = 43L, position = 8.0f, sourceKey = "43:8.0"),
            ),
            parseLegacyDelayedTrackingQueueEntries(
                linkedMapOf(
                    "42" to "42:12.5",
                    "43:8.0" to true,
                ),
            ),
        )
    }

    @Test
    fun `legacy parser keeps highest duplicate position and ignores malformed rows`() {
        assertEquals(
            listOf(LegacyDelayedTrackingQueueEntry(trackId = 42L, position = 15f, sourceKey = "42:15")),
            parseLegacyDelayedTrackingQueueEntries(
                linkedMapOf(
                    "42" to 12f,
                    "42:15" to true,
                    "bad:20" to true,
                    "43" to "42:99",
                    "44" to "NaN",
                ),
            ),
        )
    }

    @Test
    fun `legacy queue ownership requires exactly one matching media database`() {
        assertEquals(
            DelayedTrackingMedia.ANIME,
            resolveLegacyDelayedTrackingOwner(42L, setOf(42L), emptySet()),
        )
        assertEquals(
            DelayedTrackingMedia.MANGA,
            resolveLegacyDelayedTrackingOwner(42L, emptySet(), setOf(42L)),
        )
        assertEquals(
            null,
            resolveLegacyDelayedTrackingOwner(42L, setOf(42L), setOf(42L)),
        )
        assertEquals(
            null,
            resolveLegacyDelayedTrackingOwner(42L, emptySet(), emptySet()),
        )
    }
}
