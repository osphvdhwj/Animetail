package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LocalMediaBrowserSharingRejectsEmptySelectionTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserSharing.validateSources(emptyList())
        }
    }
}
