package eu.kanade.tachiyomi.data.discover.tracking

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TrackerLibraryCoordinatorTest {

    private fun capability(
        supportsAnime: Boolean = true,
        supportsManga: Boolean = true,
        supportsSearch: Boolean = true,
        supportsAdd: Boolean = true,
        loggedIn: Boolean = true,
    ) = TrackerProviderCapabilities(
        trackerId = 1L,
        name = "Test tracker",
        supportsAnime = supportsAnime,
        supportsManga = supportsManga,
        importsFullAccountLibrary = false,
        importsExistingAnimetailLinks = true,
        supportsQueuedUpdates = true,
        loggedIn = loggedIn,
        supportsCatalogSearch = supportsSearch,
        supportsCatalogAdd = supportsAdd,
    )

    @Test
    fun `shows connect account only when supported add requires login`() {
        assertEquals(
            TrackerCatalogUiPolicy(
                showSearch = true,
                showAddUnavailable = false,
                showConnectAccount = true,
                canAdd = false,
            ),
            trackerCatalogUiPolicy(capability(loggedIn = false), alreadyLinked = false),
        )
    }

    @Test
    fun `shows unavailable add for searchable read only providers`() {
        assertEquals(
            TrackerCatalogUiPolicy(
                showSearch = true,
                showAddUnavailable = true,
                showConnectAccount = false,
                canAdd = false,
            ),
            trackerCatalogUiPolicy(
                capability(supportsAdd = false),
                alreadyLinked = false,
            ),
        )
    }

    @Test
    fun `hides catalog actions for unsupported media types`() {
        assertEquals(
            TrackerCatalogUiPolicy(
                showSearch = false,
                showAddUnavailable = false,
                showConnectAccount = false,
                canAdd = false,
            ),
            trackerCatalogUiPolicy(
                capability(supportsManga = false),
                alreadyLinked = false,
                isManga = true,
            ),
        )
    }

    @Test
    fun `does not offer add or connect actions for an already linked entry`() {
        assertEquals(
            TrackerCatalogUiPolicy(
                showSearch = true,
                showAddUnavailable = false,
                showConnectAccount = false,
                canAdd = false,
            ),
            trackerCatalogUiPolicy(
                capability(loggedIn = false),
                alreadyLinked = true,
            ),
        )
    }
}
