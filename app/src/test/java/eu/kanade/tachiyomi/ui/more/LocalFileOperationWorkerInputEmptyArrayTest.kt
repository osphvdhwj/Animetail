package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationWorkerInputEmptyArrayTest {
    @Test fun rejectsEmptyArray() {
        assertNull(LocalFileOperationRequest.parseSourceUris(emptyArray()))
    }
}
