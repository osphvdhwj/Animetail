package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationDestinationSameTest {
    @Test fun sameTreeKeepsCompletedSources() {
        val tree = "content://com.android.externalstorage.documents/tree/primary%3ADownload"
        assertFalse(LocalFileOperationDestinationPolicy.requiresProgressReset(tree, tree))
    }
}
