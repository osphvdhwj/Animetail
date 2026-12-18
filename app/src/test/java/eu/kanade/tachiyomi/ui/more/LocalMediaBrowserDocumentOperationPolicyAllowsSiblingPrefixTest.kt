package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyAllowsSiblingPrefixTest {
    
    @Test fun verifiesPolicy() {
        assertFalse(LocalMediaBrowserDocumentOperationPolicy.isSameOrDescendant("root/folder", "root/folder-backup"))
    }
}
