package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationWorkerInputDuplicateTest {
    @Test fun rejectsDuplicateSourcesInsteadOfDroppingOne() {
        assertNull(LocalFileOperationRequest.parseSourceUris(arrayOf("content://media/1", "content://media/1")))
    }
}
