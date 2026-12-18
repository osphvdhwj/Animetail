package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertThrows
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyRejectsPathSeparatorDisplayNameTest {
    @Test fun verifiesPolicy() {
        listOf("folder/name", "folder\\name").forEach { name ->
            assertThrows(IllegalArgumentException::class.java) {
                LocalMediaBrowserDocumentOperationPolicy.validatedDisplayName(name)
            }
        }
    }
}
