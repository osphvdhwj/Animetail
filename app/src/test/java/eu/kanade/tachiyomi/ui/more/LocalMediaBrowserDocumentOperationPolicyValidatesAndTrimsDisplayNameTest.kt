package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyValidatesAndTrimsDisplayNameTest {
    @Test fun verifiesPolicy() {
        assertEquals("New folder", LocalMediaBrowserDocumentOperationPolicy.validatedDisplayName("  New folder  "))
    }
}
