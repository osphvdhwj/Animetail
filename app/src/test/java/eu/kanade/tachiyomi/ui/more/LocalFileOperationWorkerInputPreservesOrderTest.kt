package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationWorkerInputPreservesOrderTest {
    @Test fun preservesOriginalSourceOrder() {
        val first = "content://media/2"
        val second = "content://media/1"
        assertEquals(listOf(first, second), LocalFileOperationRequest.parseSourceUris(arrayOf(first, second)))
    }
}
