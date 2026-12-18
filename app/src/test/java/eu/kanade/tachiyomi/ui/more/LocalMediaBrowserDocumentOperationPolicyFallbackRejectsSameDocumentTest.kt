package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyFallbackRejectsSameDocumentTest {
    @Test fun verifiesPolicy() {
        assertTrue(LocalMediaBrowserDocumentOperationPolicy.isSameOrDescendant("primary:Movies", "primary:Movies"))
    }
}
