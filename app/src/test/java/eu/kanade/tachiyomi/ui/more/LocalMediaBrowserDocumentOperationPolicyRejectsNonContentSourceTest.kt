package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyRejectsNonContentSourceTest {
    private val source = Uri.parse("content://provider/document/1")
    private val dest = Uri.parse("content://provider/tree/root")
    private fun validate(operation: String) =
        LocalMediaBrowserDocumentOperationPolicy.validateRequest(listOf(source), null, dest, operation)
    
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
                    LocalMediaBrowserDocumentOperationPolicy.validateRequest(listOf(Uri.parse("file:///video.mp4")), null, dest, "copy")
                }
    }
}
