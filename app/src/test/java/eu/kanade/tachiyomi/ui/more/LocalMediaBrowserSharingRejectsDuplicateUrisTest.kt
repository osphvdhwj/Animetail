package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserSharingRejectsDuplicateUrisTest {
    @Test fun verifiesPolicy() {
        val uri = Uri.parse("content://provider/document/1")
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserSharing.validateSources(listOf(uri, uri))
        }
    }
}
