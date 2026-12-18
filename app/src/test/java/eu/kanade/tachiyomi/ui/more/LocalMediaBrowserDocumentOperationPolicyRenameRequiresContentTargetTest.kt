package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyRenameRequiresContentTargetTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserDocumentOperationPolicy.validateRename(Uri.parse("file:///Movies/a.mp4"), "b.mp4")
        }
    }
}
