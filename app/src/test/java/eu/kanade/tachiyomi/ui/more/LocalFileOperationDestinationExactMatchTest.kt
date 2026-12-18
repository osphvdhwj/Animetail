package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationDestinationExactMatchTest {
    @Test fun changedDocumentProviderResetsDestinationSpecificState() {
        val oldTree = "content://old.provider/tree/primary%3AMovies"
        val newTree = "content://new.provider/tree/primary%3AMovies"
        assertTrue(LocalFileOperationDestinationPolicy.requiresProgressReset(oldTree, newTree))
    }
}
