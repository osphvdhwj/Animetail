package eu.kanade.tachiyomi.ui.discover

import eu.kanade.tachiyomi.data.discover.tracking.TrackerCatalogSupport
import eu.kanade.tachiyomi.data.discover.tracking.trackerCatalogSupport
import eu.kanade.tachiyomi.data.track.TrackerManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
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
    fun `Trakt catalogue search remains available but add is explicitly unavailable`() {
        val policy = trackerCatalogUiPolicy(
            TrackerProviderCapabilities(
                trackerId = TrackerManager.TRAKT,
                name = "Trakt",
                supportsAnime = true,
                supportsManga = false,
                importsFullAccountLibrary = false,
                importsExistingAnimetailLinks = true,
                supportsQueuedUpdates = true,
                loggedIn = true,
                supportsCatalogSearch = true,
                supportsCatalogAdd = false,
            ),
            alreadyLinked = false,
        )

        assertTrue(policy.showSearch)
        assertTrue(policy.showAddUnavailable)
        assertFalse(policy.showConnectAccount)
        assertFalse(policy.canAdd)
    }

    @Test
    fun `catalogue add requires login and an unlinked result`() {
        val disconnected = trackerCatalogUiPolicy(
            TrackerProviderCapabilities(
                trackerId = TrackerManager.MYANIMELIST,
                name = "MyAnimeList",
                supportsAnime = true,
                supportsManga = true,
                importsFullAccountLibrary = true,
                importsExistingAnimetailLinks = true,
                supportsQueuedUpdates = true,
                loggedIn = false,
                supportsCatalogSearch = true,
                supportsCatalogAdd = true,
            ),
            alreadyLinked = false,
        )
        val alreadyLinked = trackerCatalogUiPolicy(
            TrackerProviderCapabilities(
                trackerId = TrackerManager.MYANIMELIST,
                name = "MyAnimeList",
                supportsAnime = true,
                supportsManga = true,
                importsFullAccountLibrary = true,
                importsExistingAnimetailLinks = true,
                supportsQueuedUpdates = true,
                loggedIn = true,
                supportsCatalogSearch = true,
                supportsCatalogAdd = true,
            ),
            alreadyLinked = true,
        )

        assertTrue(disconnected.showSearch)
        assertTrue(disconnected.showConnectAccount)
        assertFalse(disconnected.canAdd)
        assertFalse(alreadyLinked.showConnectAccount)
        assertFalse(alreadyLinked.canAdd)
    }

    @Test
    fun `catalogue search and add are hidden for unsupported media types`() {
        val animeOnly = TrackerProviderCapabilities(
            trackerId = TrackerManager.TRAKT,
            name = "Anime-only provider",
            supportsAnime = true,
            supportsManga = false,
            importsFullAccountLibrary = false,
            importsExistingAnimetailLinks = true,
            supportsQueuedUpdates = true,
            loggedIn = true,
            supportsCatalogSearch = true,
            supportsCatalogAdd = true,
        )
        val animePolicy = trackerCatalogUiPolicy(animeOnly, alreadyLinked = false, isManga = false)
        val mangaPolicy = trackerCatalogUiPolicy(animeOnly, alreadyLinked = false, isManga = true)

        assertTrue(animePolicy.showSearch)
        assertTrue(animePolicy.canAdd)
        assertFalse(mangaPolicy.showSearch)
        assertFalse(mangaPolicy.canAdd)
        assertFalse(mangaPolicy.showConnectAccount)
    }

    @Test
    fun `provider add block reason rejects unsupported and disconnected accounts`() {
        assertEquals(
            TrackerCatalogAddBlockReason.UNSUPPORTED,
            trackerCatalogAddBlockReason(
                TrackerCatalogSupport(supportsSearch = false, supportsAdd = false),
                loggedIn = true,
            ),
        )
        assertEquals(
            TrackerCatalogAddBlockReason.LOGIN_REQUIRED,
            trackerCatalogAddBlockReason(
                TrackerCatalogSupport(supportsSearch = true, supportsAdd = true),
                loggedIn = false,
            ),
        )
        assertEquals(
            null,
            trackerCatalogAddBlockReason(
                TrackerCatalogSupport(supportsSearch = true, supportsAdd = true),
                loggedIn = true,
            ),
        )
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
