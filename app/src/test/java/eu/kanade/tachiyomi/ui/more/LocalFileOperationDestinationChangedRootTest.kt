package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationDestinationChangedRootTest {
    @Test fun sameProviderWithDifferentRootResetsDestinationState() {
        val oldTree = "content://provider/tree/primary%3ADownload"
        val newTree = "content://provider/tree/primary%3A"
        assertTrue(LocalFileOperationDestinationPolicy.requiresProgressReset(oldTree, newTree))
    }
}
