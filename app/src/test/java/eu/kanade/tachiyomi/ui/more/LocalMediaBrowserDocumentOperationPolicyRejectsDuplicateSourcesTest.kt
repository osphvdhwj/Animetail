package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyRejectsDuplicateSourcesTest {
    private val source = Uri.parse("content://provider/document/1")
    private val dest = Uri.parse("content://provider/tree/root")
    private fun validate(operation: String) =
        LocalMediaBrowserDocumentOperationPolicy.validateRequest(listOf(source), null, dest, operation)
    
    @Test fun verifiesPolicy() {
        val duplicate = listOf(source, source)
                assertThrows(IllegalArgumentException::class.java) {
                    LocalMediaBrowserDocumentOperationPolicy.validateRequest(duplicate, null, dest, "copy")
                }
    }
}
