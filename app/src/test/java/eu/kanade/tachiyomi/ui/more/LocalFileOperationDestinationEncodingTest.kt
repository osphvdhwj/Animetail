package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationDestinationEncodingTest {
    @Test fun differentlyEncodedTreeIdsAreNotTreatedAsTheSameGrant() {
        val encoded = "content://provider/tree/primary%3AMovies"
        val differentlyEncoded = "content://provider/tree/primary:Movies"
        assertTrue(LocalFileOperationDestinationPolicy.requiresProgressReset(encoded, differentlyEncoded))
    }
}
