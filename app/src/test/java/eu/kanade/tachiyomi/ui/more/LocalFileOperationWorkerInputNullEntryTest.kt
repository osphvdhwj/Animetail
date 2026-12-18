package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationWorkerInputNullEntryTest {
    @Test fun rejectsNullEntry() {
        assertNull(LocalFileOperationRequest.parseSourceUris(arrayOf("content://media/1", null)))
    }
}
