package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyFallbackAllowsSiblingPrefixTest {
    @Test fun verifiesPolicy() {
        assertFalse(LocalMediaBrowserDocumentOperationPolicy.isSameOrDescendant("primary:Movies", "primary:Movies-old"))
    }
}
