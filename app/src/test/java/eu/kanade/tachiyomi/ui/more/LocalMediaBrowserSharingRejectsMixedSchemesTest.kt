package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserSharingRejectsMixedSchemesTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserSharing.validateSources(listOf(Uri.parse("content://provider/a"), Uri.parse("file:///b")))
        }
    }
}
