package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserSharingRejectsFileSchemeTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserSharing.validateSources(listOf(Uri.parse("file:///Movies/a.mp4")))
        }
    }
}
