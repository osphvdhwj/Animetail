package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyCreateRequiresContentParentTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserDocumentOperationPolicy.validateCreateFolder(Uri.parse("file:///Movies"), "New")
        }
    }
}
