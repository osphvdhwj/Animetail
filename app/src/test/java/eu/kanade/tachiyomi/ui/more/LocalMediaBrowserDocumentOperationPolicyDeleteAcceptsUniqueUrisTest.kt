package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyDeleteAcceptsUniqueUrisTest {
    @Test fun verifiesPolicy() {
        LocalMediaBrowserDocumentOperationPolicy.validateDeleteRequest(
                    listOf(Uri.parse("content://provider/document/1"), Uri.parse("content://provider/document/2")),
                )
    }
}
