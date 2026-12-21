package eu.kanade.tachiyomi.ui.discover

import eu.kanade.tachiyomi.data.discover.tracking.TrackerCatalogSupport
import eu.kanade.tachiyomi.data.discover.tracking.trackerCatalogSupport
import eu.kanade.tachiyomi.data.track.TrackerManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TrackerProviderStateTest {
    @Test
    fun `connected provider with entries is connected`() {
        assertEquals(
            TrackerProviderUiState.CONNECTED,
            resolveTrackerProviderUiState(
                isSupported = true,
                isLoggedIn = true,
                hasEntries = true,
                syncError = null,
            ),
        )
    }

    @Test
    fun `connected provider without entries is empty`() {
        assertEquals(
            TrackerProviderUiState.EMPTY,
            resolveTrackerProviderUiState(true, true, false, null),
        )
    }

    @Test
    fun `disconnected provider without cached entries is disconnected`() {
        assertEquals(
            TrackerProviderUiState.DISCONNECTED,
            resolveTrackerProviderUiState(true, false, false, null),
        )
    }

    @Test
    fun `disconnected provider with cached entries remains available offline`() {
        assertEquals(
            TrackerProviderUiState.CACHED_OFFLINE,
            resolveTrackerProviderUiState(true, false, true, null),
        )
    }

    @Test
    fun `unsupported provider feature takes precedence over other states`() {
        assertEquals(
            TrackerProviderUiState.UNSUPPORTED,
            resolveTrackerProviderUiState(false, true, true, "request failed"),
        )
    }

    @Test
    fun `sync error takes precedence over cached offline state`() {
        assertEquals(
            TrackerProviderUiState.SYNC_ERROR,
            resolveTrackerProviderUiState(true, false, true, "network unavailable"),
        )
    }

    @Test
    fun `blank sync error does not mask connected state`() {
        assertEquals(
            TrackerProviderUiState.CONNECTED,
            resolveTrackerProviderUiState(true, true, true, "  "),
        )
    }

    @Test
    fun `Trakt exposes catalogue search but not account add`() {
        assertEquals(
            TrackerCatalogSupport(supportsSearch = true, supportsAdd = false),
            trackerCatalogSupport(TrackerManager.TRAKT),
        )
    }

    @Test
    fun `list providers expose catalogue search and account add`() {
        val supportedProviders = listOf(
            TrackerManager.MYANIMELIST,
            TrackerManager.ANILIST,
            TrackerManager.KITSU,
            TrackerManager.SHIKIMORI,
            TrackerManager.BANGUMI,
            7L, // MangaUpdates
            10L, // Hikka
            TrackerManager.MANGABAKA,
            TrackerManager.SIMKL,
            200L, // TMDB
        )

        supportedProviders.forEach { trackerId ->
            assertEquals(
                TrackerCatalogSupport(supportsSearch = true, supportsAdd = true),
                trackerCatalogSupport(trackerId),
                "Unexpected catalogue capability for tracker $trackerId",
            )
        }
    }

    @Test
    fun `self hosted server trackers do not expose catalogue search or account add`() {
        listOf(6L, TrackerManager.KAVITA, 9L, TrackerManager.JELLYFIN).forEach { trackerId ->
            assertEquals(
                TrackerCatalogSupport(supportsSearch = false, supportsAdd = false),
                trackerCatalogSupport(trackerId),
                "Unexpected catalogue capability for tracker $trackerId",
            )
        }
    }
}
