package mihon.core.migration.migrations

import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class NavigationOptionsMigrationTest {

    @Test
    fun `missing legacy start screen does not overwrite the current default`() {
        migratedStartScreen(null) shouldBe null
    }

    @Test
    fun `legacy library selection maps to the matching start screen`() {
        migratedStartScreen(defaultTabLibrary = false) shouldBe StartScreen.ANIME
        migratedStartScreen(defaultTabLibrary = true) shouldBe StartScreen.MANGA
    }

    @Test
    fun `missing legacy navigation style does not overwrite the current default`() {
        migratedNavStyle(null) shouldBe null
    }

    @Test
    fun `legacy navigation style indices retain their historical mapping`() {
        migratedNavStyle(0) shouldBe NavStyle.MOVE_HISTORY_TO_MORE
        migratedNavStyle(1) shouldBe NavStyle.MOVE_UPDATES_TO_MORE
        migratedNavStyle(2) shouldBe NavStyle.MOVE_MANGA_TO_MORE
        migratedNavStyle(-1) shouldBe NavStyle.MOVE_MANGA_TO_MORE
    }
}
