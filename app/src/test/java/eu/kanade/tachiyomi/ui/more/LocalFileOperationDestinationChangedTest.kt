package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationDestinationChangedTest {
    @Test fun differentFolderResetsCompletedSources() {
        val oldTree = "content://com.android.externalstorage.documents/tree/primary%3ADownload"
        val newTree = "content://com.android.externalstorage.documents/tree/primary%3AMovies"
        assertTrue(LocalFileOperationDestinationPolicy.requiresProgressReset(oldTree, newTree))
    }
}
