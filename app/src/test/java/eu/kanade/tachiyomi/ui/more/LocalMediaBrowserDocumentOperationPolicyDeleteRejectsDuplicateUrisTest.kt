package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyDeleteRejectsDuplicateUrisTest {
    @Test fun verifiesPolicy() {
        val item = Uri.parse("content://provider/document/1")
                assertThrows(IllegalArgumentException::class.java) {
                    LocalMediaBrowserDocumentOperationPolicy.validateDeleteRequest(listOf(item, item))
                }
    }
}
