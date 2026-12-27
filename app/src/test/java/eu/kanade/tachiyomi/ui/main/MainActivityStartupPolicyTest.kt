package eu.kanade.tachiyomi.ui.main

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MainActivityStartupPolicyTest {

    @Test
    fun `Home content waits until database is ready`() {
        assertFalse(shouldShowMainContent(databaseReady = false, migrating = false))
    }

    @Test
    fun `Home content stays hidden during database migration`() {
        assertFalse(shouldShowMainContent(databaseReady = true, migrating = true))
    }

    @Test
    fun `Home content appears when database is ready and no migration is active`() {
        assertTrue(shouldShowMainContent(databaseReady = true, migrating = false))
    }
}
