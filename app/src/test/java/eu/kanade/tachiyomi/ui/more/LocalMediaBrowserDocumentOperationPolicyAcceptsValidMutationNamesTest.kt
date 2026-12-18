package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyAcceptsValidMutationNamesTest {
    @Test fun verifiesPolicy() {
        val parent = Uri.parse("content://provider/tree/root")
        val target = Uri.parse("content://provider/document/1")
        assertEquals("Archive 2026", LocalMediaBrowserDocumentOperationPolicy.validateCreateFolder(parent, " Archive 2026 "))
        assertEquals("clip-final.mp4", LocalMediaBrowserDocumentOperationPolicy.validateRename(target, " clip-final.mp4 "))
    }
}
