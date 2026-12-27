package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LocalMediaBrowserSharingRejectsFileSchemeTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserSharing.validateSources(listOf(Uri.parse("file:///Movies/a.mp4")))
        }
    }
}
