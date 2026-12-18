package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationWorkerInputBlankEntryTest {
    @Test fun rejectsBlankEntry() {
        assertNull(LocalFileOperationRequest.parseSourceUris(arrayOf("content://media/1", "  ")))
    }
}
