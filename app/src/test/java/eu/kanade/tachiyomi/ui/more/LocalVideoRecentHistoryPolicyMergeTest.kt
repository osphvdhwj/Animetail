package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LocalVideoRecentHistoryPolicyMergeTest {

    @Test
    fun `recent entries retain order and resolve indexed and SAF-only items`() {
        val entries = listOf(
            LocalVideoRecentHistoryPolicy.Entry(200L, "encoded-library", "recent-library-title"),
            LocalVideoRecentHistoryPolicy.Entry(100L, "encoded-saf", "saf-title"),
        )

        val merged = LocalVideoRecentHistoryPolicy.mergeRecentEntries(
            entries = entries,
            availableByEncodedUri = mapOf("encoded-library" to "MediaStore item"),
            fallback = { "SAF item: ${it.encodedUri}" },
            mergeAvailable = { entry, item -> "$item: ${entry.encodedTitle}: ${entry.timestampSeconds}" },
        )

        assertEquals(
            listOf(
                "MediaStore item: recent-library-title: 200",
                "SAF item: encoded-saf",
            ),
            merged,
        )
    }

    @Test
    fun `recent page is not hidden by an empty MediaStore library`() {
        assertFalse(
            LocalVideoRecentHistoryPolicy.shouldShowMediaStoreEmptyState(
                videosEmpty = true,
                isRecentPage = true,
                isRecentFolder = false,
                isFilesPage = false,
                isPlaylistsPage = false,
            ),
        )
        assertTrue(
            LocalVideoRecentHistoryPolicy.shouldShowMediaStoreEmptyState(
                videosEmpty = true,
                isRecentPage = false,
                isRecentFolder = false,
                isFilesPage = false,
                isPlaylistsPage = false,
            ),
        )
        assertFalse(
            LocalVideoRecentHistoryPolicy.shouldShowMediaStoreEmptyState(
                videosEmpty = false,
                isRecentPage = false,
                isRecentFolder = false,
                isFilesPage = false,
                isPlaylistsPage = false,
            ),
        )
        assertFalse(
            LocalVideoRecentHistoryPolicy.shouldShowMediaStoreEmptyState(
                videosEmpty = true,
                isRecentPage = false,
                isRecentFolder = false,
                isFilesPage = false,
                isPlaylistsPage = true,
            ),
        )
    }

    @Test
    fun `stored recent and playlist pages do not require MediaStore permission`() {
        assertFalse(
            LocalVideoRecentHistoryPolicy.requiresVideoLibraryPermission(
                hasPermission = false,
                isRecentPage = true,
                isRecentFolder = false,
                isFilesPage = false,
                isPlaylistsPage = false,
            ),
        )
        assertFalse(
            LocalVideoRecentHistoryPolicy.requiresVideoLibraryPermission(
                hasPermission = false,
                isRecentPage = false,
                isRecentFolder = false,
                isFilesPage = false,
                isPlaylistsPage = true,
            ),
        )
        assertFalse(
            LocalVideoRecentHistoryPolicy.requiresVideoLibraryPermission(
                hasPermission = false,
                isRecentPage = false,
                isRecentFolder = true,
                isFilesPage = false,
                isPlaylistsPage = false,
            ),
        )
        assertTrue(
            LocalVideoRecentHistoryPolicy.requiresVideoLibraryPermission(
                hasPermission = false,
                isRecentPage = false,
                isRecentFolder = false,
                isFilesPage = false,
                isPlaylistsPage = false,
            ),
        )
    }

    @Test
    fun `invalid recent entries can be skipped without dropping other records`() {
        val entries = listOf(
            LocalVideoRecentHistoryPolicy.Entry(20L, "broken-uri", "Broken"),
            LocalVideoRecentHistoryPolicy.Entry(10L, "valid-uri", "Valid"),
        )

        val merged = LocalVideoRecentHistoryPolicy.mergeRecentEntries(
            entries = entries,
            availableByEncodedUri = emptyMap(),
            fallback = { entry -> entry.takeIf { it.encodedUri == "valid-uri" }?.encodedTitle },
            mergeAvailable = { _, item -> item },
        )

        assertEquals(listOf("Valid"), merged)
    }
}
