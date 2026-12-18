package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyRejectsBlankDisplayNameTest {
    @Test fun verifiesPolicy() {
        assertThrows(IllegalArgumentException::class.java) {
            LocalMediaBrowserDocumentOperationPolicy.validatedDisplayName("   ")
        }
    }
}
