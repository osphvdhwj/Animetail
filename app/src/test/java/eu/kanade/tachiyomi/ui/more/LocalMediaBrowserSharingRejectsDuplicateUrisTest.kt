package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LocalMediaBrowserSharingRejectsDuplicateUrisTest {
    @Test fun verifiesPolicy() {
        val uri = Uri.parse("content://provider/document/1")
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserSharing.validateSources(listOf(uri, uri))
        }
    }
}
