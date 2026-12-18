package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserDocumentOperationPolicyDetectsNestedDestinationTest {
    
    @Test fun verifiesPolicy() {
        assertTrue(LocalMediaBrowserDocumentOperationPolicy.isSameOrDescendant("root/folder", "root/folder/child"))
    }
}
