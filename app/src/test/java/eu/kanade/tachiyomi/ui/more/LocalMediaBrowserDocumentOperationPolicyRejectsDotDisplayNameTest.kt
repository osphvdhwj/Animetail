package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyRejectsDotDisplayNameTest {
    @Test fun verifiesPolicy() {
        listOf(".", "..").forEach { name ->
            assertThrows(IllegalArgumentException::class.java) {
                LocalMediaBrowserDocumentOperationPolicy.validatedDisplayName(name)
            }
        }
    }
}
