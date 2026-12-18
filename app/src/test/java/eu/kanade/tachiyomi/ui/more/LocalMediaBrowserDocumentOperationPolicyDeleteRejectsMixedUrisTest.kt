package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyDeleteRejectsMixedUrisTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
                    LocalMediaBrowserDocumentOperationPolicy.validateDeleteRequest(
                        listOf(Uri.parse("content://provider/document/1"), Uri.parse("file:///video.mp4")),
                    )
                }
    }
}
