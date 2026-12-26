package mihon.core.migration.migrations

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExternalRepoMigrationTest {

    @Test
    fun `legacy owner repository identifiers become raw GitHub repo URLs`() {
        assertEquals(
            "https://raw.githubusercontent.com/owner/repository/repo",
            normalizeExternalRepoUrl("owner/repository"),
        )
        assertEquals(
            "https://raw.githubusercontent.com/owner/repository/repo",
            normalizeExternalRepoUrl("https://github.com/owner/repository"),
        )
        assertEquals(
            "https://raw.githubusercontent.com/owner/repository/repo",
            normalizeExternalRepoUrl("owner/repository/repo"),
        )
    }

    @Test
    fun `already migrated raw GitHub URLs remain unchanged`() {
        val https = "https://raw.githubusercontent.com/owner/repository/repo"
        val httpsWithSlash = "$https/"
        val http = "http://raw.githubusercontent.com/owner/repository/repo"

        assertEquals(https, normalizeExternalRepoUrl(https))
        assertEquals(httpsWithSlash, normalizeExternalRepoUrl(httpsWithSlash))
        assertEquals(http, normalizeExternalRepoUrl(http))
    }

    @Test
    fun `normalization is idempotent across consecutive migration runs`() {
        val values = setOf(
            "owner/repository",
            "https://raw.githubusercontent.com/owner/other/repo",
        )

        val once = values.map(::normalizeExternalRepoUrl).toSet()
        val twice = once.map(::normalizeExternalRepoUrl).toSet()

        assertEquals(once, twice)
    }

    @Test
    fun `blank values remain blank instead of producing an invalid URL`() {
        assertEquals("", normalizeExternalRepoUrl(""))
        assertEquals("", normalizeExternalRepoUrl("  "))
    }
}
