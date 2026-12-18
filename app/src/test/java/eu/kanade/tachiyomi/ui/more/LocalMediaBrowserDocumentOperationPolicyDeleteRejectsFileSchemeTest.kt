package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyDeleteRejectsFileSchemeTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
                    LocalMediaBrowserDocumentOperationPolicy.validateDeleteRequest(listOf(Uri.parse("file:///video.mp4")))
                }
    }
}
